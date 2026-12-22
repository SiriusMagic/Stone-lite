package com.zirakusa.stone.nativeapp.data.library.lyrics

import android.content.Context
import android.util.LruCache
import androidx.core.net.toUri
import com.zirakusa.stone.core.AudioTagRules
import com.zirakusa.stone.core.Song
import com.zirakusa.stone.nativeapp.data.library.tags.AudioTagWriter
import com.zirakusa.stone.nativeapp.data.library.tags.MediaFileIo
import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.tag.FieldKey
import java.io.File

/**
 * Lyrics stored inside the song file (ID3 USLT, MP4 ©lyr, Vorbis/FLAC LYRICS), read with jaudiotagger only when the
 * song is shown and only when the file can be read in place by its path (no copy), so it stays cheap. Remembered in
 * memory for the session; a song found with lyrics also lights up the «LETRAS» badge ([LyricsIndex.embedded]).
 */
object EmbeddedLyrics {
    private val cache = LruCache<String, String>(200)
    private const val NONE = ""

    fun cached(song: Song): String? = cache.get(song.id)?.takeIf { it.isNotEmpty() }

    fun read(context: Context, song: Song): String? {
        if (song.isVideo) return null
        cache.get(song.id)?.let { return it.ifEmpty { null } }
        val text = runCatching { readFile(file(context, song.uri) ?: return@runCatching null) }.getOrNull()
        cache.put(song.id, text ?: NONE)
        if (text != null) LyricsIndex.onEmbedded(song.id)
        return text
    }

    /** The lyrics field of [file], or null; the file is only read. */
    fun readFile(file: File): String? {
        if (!AudioTagRules.canEdit(file.extension) || !file.canRead()) return null
        AudioTagWriter.configure()
        val tag = AudioFileIO.read(file).tag ?: return null
        return tag.getFirst(FieldKey.LYRICS)?.replace("\r\n", "\n")?.replace('\r', '\n')?.trim()?.ifEmpty { null }
    }

    private fun file(context: Context, uri: String): File? {
        val path = if (uri.toUri().scheme == "file") uri.toUri().path else MediaFileIo.displayPath(context, uri)
        return path?.takeIf { it.startsWith("/") }?.let(::File)?.takeIf { it.isFile && it.canRead() }
    }
}
