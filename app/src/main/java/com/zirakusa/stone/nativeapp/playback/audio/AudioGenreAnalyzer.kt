package com.zirakusa.stone.nativeapp.playback.audio

import android.content.Context
import androidx.core.net.toUri
import com.zirakusa.stone.nativeapp.data.library.scan.MediaInfo

data class AudioAnalysis(val genre: String?, val bitrate: String?, val durationMs: Long)

/** Género y duración de una canción, desde las etiquetas del archivo (sin cargar el audio). */
class AudioGenreAnalyzer(private val context: Context) {
    fun analyze(uri: String): AudioAnalysis = MediaInfo(context).info(uri.toUri())
        ?.let { AudioAnalysis(normalize(it.genre.trim().ifEmpty { null }), null, it.durationMs) }
        ?: AudioAnalysis(null, null, 0)

    /** The genre tag exactly as the file has it (null when empty or unreadable). */
    fun rawGenre(uri: String): String? = MediaInfo(context).info(uri.toUri())?.genre?.trim()?.takeIf { it.isNotEmpty() }

    private fun normalize(value: String?): String? {
        val genre = value?.lowercase() ?: return null
        return when {
            "elect" in genre || "techno" in genre || "house" in genre -> "Electrónica"
            "rock" in genre || "metal" in genre -> "Rock"
            "hip" in genre || "rap" in genre -> "HipHop"
            "r&b" in genre || "rnb" in genre || "soul" in genre -> "R&B"
            "jazz" in genre -> "Jazz"
            "class" in genre || "orches" in genre -> "Clásico"
            "folk" in genre -> "Folk"
            "latin" in genre || "latino" in genre -> "Latín"
            "pop" in genre -> "Pop"
            "dance" in genre -> "Baile"
            else -> value
        }
    }
}
