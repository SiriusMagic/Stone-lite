package com.zirakusa.stone.nativeapp.data.library.lyrics

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.net.toUri
import com.zirakusa.stone.core.Song
import com.zirakusa.stone.nativeapp.data.persistence.StoneDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import kotlin.coroutines.coroutineContext

/**
 * Which songs have lyrics, for the "LETRAS" badge, the "Con letras" list and sorting. Combines
 * lyrics saved in Stone Lite (an empty one means deleted), lyrics read while scanning folders, and lyrics found
 * inside a file when it was shown ([EmbeddedLyrics]).
 */
object LyricsIndex {
    /** Song id → whether the lyrics saved in Stone have text. */
    var saved by mutableStateOf(emptyMap<String, Boolean>())
        private set
    /** Ids whose file carries lyrics (found by [EmbeddedLyrics]). */
    var embedded by mutableStateOf(emptySet<String>())
        private set
    private var loaded = false

    fun has(song: Song): Boolean = !song.isVideo && (saved[song.id] ?: (song.id in embedded ||
        song.lyrics.any(String::isNotBlank) || song.syncedLyrics.any { it.text.isNotBlank() }))

    /** For queue entries, which only carry the id. */
    fun has(id: String): Boolean = saved[id] ?: (id in embedded)

    fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        saved = runCatching {
            val json = JSONObject(StoneDatabase.get(context).getString("lyrics") ?: "{}")
            json.keys().asSequence().associateWith { json.optString(it).isNotBlank() }
        }.getOrDefault(emptyMap())
    }

    fun onEmbedded(id: String) { if (id !in embedded) embedded = embedded + id }

    /** Called by [LyricsOverrides] whenever Stone saves or deletes lyrics. */
    fun onSaved(id: String, text: String?) {
        saved = if (text == null) saved - id else saved + (id to text.isNotBlank())
    }


}
