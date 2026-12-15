package com.zirakusa.stone.nativeapp.data.library.scan

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.zirakusa.stone.core.Song

/**
 * Ficha de un archivo normal (MP3, M4A, FLAC, MP4…) leída con las APIs de Android: título, artista, álbum,
 * género, duración y si tiene video. No se carga el audio: solo las etiquetas.
 */
class MediaInfo(private val context: Context) {
    data class Info(val title: String, val artist: String, val album: String, val genre: String,
        val durationMs: Long, val hasVideo: Boolean)

    fun info(uri: Uri): Info? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            Info(
                title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE).orEmpty(),
                artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST).orEmpty(),
                album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM).orEmpty(),
                genre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE).orEmpty(),
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L,
                hasVideo = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) == "yes",
            )
        } catch (_: RuntimeException) {
            null
        } finally {
            retriever.release()
        }
    }

    /** Canción de un archivo; si no trae título, usa el nombre del archivo sin extensión. */
    fun readFile(uri: Uri, name: String, folder: String, size: Long, modified: Long): Song? {
        val info = info(uri) ?: return null
        return Song(
            uri = uri.toString(),
            title = info.title.ifBlank { name.substringBeforeLast('.') },
            artist = info.artist,
            album = info.album,
            folder = folder,
            durationMs = info.durationMs,
            size = size,
            modifiedMs = modified,
            genre = info.genre,
            isVideo = info.hasVideo,
        )
    }
}
