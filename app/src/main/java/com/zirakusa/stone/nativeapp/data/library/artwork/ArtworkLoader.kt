package com.zirakusa.stone.nativeapp.data.library.artwork

import android.content.ComponentCallbacks2
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import androidx.core.graphics.scale
import androidx.core.net.toUri
import com.zirakusa.stone.nativeapp.playback.engine.MediaKinds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/** Portadas y fotogramas: solo lo visible, con memoria acotada. Usa las APIs del teléfono (sin formato propio). */
object ArtworkLoader {
    data class VideoFrame(val bitmap: Bitmap?, val width: Int, val height: Int)

    private val cache = object : LruCache<String, Bitmap>(3 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }
    private val videoCache = object : LruCache<String, VideoFrame>(3 * 1024 * 1024) {
        override fun sizeOf(key: String, value: VideoFrame) = value.bitmap?.allocationByteCount ?: 1
    }
    private val missing = LruCache<String, Boolean>(256)
    private val slots = Semaphore(2)
    @Volatile private var configured = false

    /** Ajusta la caché al tamaño de memoria del teléfono y la libera al salir de la app. */
    fun configure(context: Context) {
        if (configured) return
        synchronized(this) {
            if (configured) return
            val memoryClassMb = context.getSystemService(android.app.ActivityManager::class.java)?.memoryClass ?: 128
            val totalCacheMb = when {
                memoryClassMb <= 64 -> 4
                memoryClassMb <= 128 -> 6
                else -> 8
            }
            cache.resize(totalCacheMb * 1024 * 1024 / 2)
            videoCache.resize(totalCacheMb * 1024 * 1024 / 2)
            context.applicationContext.registerComponentCallbacks(object : ComponentCallbacks2 {
                override fun onConfigurationChanged(newConfig: Configuration) = Unit
                @Suppress("OVERRIDE_DEPRECATION")
                override fun onLowMemory() = trimMemory()
                override fun onTrimMemory(level: Int) {
                    if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) trimMemory()
                }
            })
            configured = true
        }
    }

    private fun trimMemory() {
        cache.evictAll()
        videoCache.evictAll()
        missing.evictAll()
    }

    /** Portada de una canción (embebida en el archivo) o de una imagen. Null si no hay. */
    suspend fun load(context: Context, uri: String, modified: Long): Bitmap? = withContext(Dispatchers.IO) {
        val key = "$uri:$modified"
        cache.get(key)?.let { return@withContext it }
        if (missing.get(key) == true) return@withContext null
        slots.withPermit {
            currentCoroutineContext().ensureActive()
            cache.get(key)?.let { return@withPermit it }
            val bitmap = runCatching {
                val source = uri.toUri()
                val bytes = if (MediaKinds.isVideoUri(uri)) null else embeddedPicture(context, source)
                bytes?.let { decodeSampled(it) } ?: decodeImage(context, source)
            }.getOrNull()
            currentCoroutineContext().ensureActive()
            if (bitmap != null) cache.put(key, bitmap) else missing.put(key, true)
            bitmap
        }
    }

    suspend fun loadVideoFrame(context: Context, uri: String, modified: Long): VideoFrame =
        loadVideoFrameAt(context, uri, modified, 0L, maxDimension = 384)

    /** Fotograma de un video en una posición, reducido a [maxDimension] px. */
    suspend fun loadVideoFrameAt(context: Context, uri: String, modified: Long,
        positionMs: Long, maxDimension: Int = 512): VideoFrame =
        withContext(Dispatchers.IO) {
            val safePosition = positionMs.coerceAtLeast(0L)
            val safeDimension = maxDimension.coerceIn(96, 512)
            val key = "$uri:$modified:$safePosition:$safeDimension"
            videoCache.get(key)?.let { return@withContext it }
            slots.withPermit {
                currentCoroutineContext().ensureActive()
                videoCache.get(key)?.let { return@withPermit it }
                val frame = runCatching {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(context, uri.toUri())
                        val full = retriever.getFrameAtTime(safePosition * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        if (full == null) VideoFrame(null, 0, 0) else {
                            val scale = minOf(1f, safeDimension.toFloat() / maxOf(full.width, full.height))
                            val small = if (scale < 1f) full.scale((full.width * scale).toInt(),
                                (full.height * scale).toInt(), true).also { full.recycle() } else full
                            VideoFrame(small, small.width, small.height)
                        }
                    } finally {
                        retriever.release()
                    }
                }.getOrDefault(VideoFrame(null, 0, 0))
                currentCoroutineContext().ensureActive()
                videoCache.put(key, frame)
                frame
            }
        }

    private fun embeddedPicture(context: Context, source: Uri): ByteArray? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, source)
            retriever.embeddedPicture
        } finally {
            retriever.release()
        }
    }

    private fun decodeImage(context: Context, source: Uri): Bitmap? {
        if (context.contentResolver.getType(source)?.startsWith("image/") != true && source.scheme != "file") return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val options = BitmapFactory.Options().apply { inSampleSize = sampleFor(bounds.outWidth, bounds.outHeight) }
        return context.contentResolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, options) }
    }

    private fun decodeSampled(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleFor(bounds.outWidth, bounds.outHeight) })
    }

    /** Lado mayor como mucho de 512 px (potencia de 2). */
    private fun sampleFor(width: Int, height: Int): Int {
        var sample = 1
        while (maxOf(width, height) / sample > 512) sample *= 2
        return sample
    }
}
