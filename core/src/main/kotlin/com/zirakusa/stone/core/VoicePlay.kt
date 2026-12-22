package com.zirakusa.stone.core

import java.text.Normalizer
import kotlin.random.Random

/**
 * What to play for Android's standard «play from search» order (which the «Mezclar todo» shortcut also uses): an empty
 * query is everything shuffled; otherwise what matches, accents ignored, the artist first. Songs only, never videos.
 * Pure; unit tested.
 */
object VoicePlay {
    private fun plain(s: String) = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").trim()

    fun shuffled(songs: List<Song>, seed: Long): List<Song> = songs.filter { !it.isVideo }.shuffled(Random(seed))

    /** What matches [query]: the artist first, then title, album and genre. Empty when nothing matches. */
    fun search(songs: List<Song>, query: String, seed: Long = 0): List<Song> {
        val q = plain(query)
        if (q.isEmpty()) return shuffled(songs, seed)
        val audio = songs.filter { !it.isVideo }
        fun rank(s: Song) = when {
            plain(s.artist) == q -> 0
            plain(s.artist).contains(q) -> 1
            plain(s.title).contains(q) -> 2
            plain(s.album).contains(q) -> 3
            plain(s.genre).contains(q) -> 4
            else -> 9
        }
        return audio.map { it to rank(it) }.filter { it.second < 9 }.sortedBy { it.second }.map { it.first }
    }
}
