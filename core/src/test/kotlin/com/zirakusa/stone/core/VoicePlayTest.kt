package com.zirakusa.stone.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoicePlayTest {
    private fun song(n: Int, artist: String = "Otro", title: String = "Canción $n", genre: String = "", video: Boolean = false) =
        Song("content://m/$n", title, artist, "Álbum $n", "Music", 200_000, 1, 1, isVideo = video, genre = genre)
    private val songs = (1..60).map { song(it) } + listOf(song(100, "Soda Stéreo", "De música ligera"), song(101, "Gustavo Cerati", "Crimen"),
        song(102, "Otro", "Soda en la playa"), song(103, "Soda Stereo", "Clip", video = true), song(104, "Café Tacvba", genre = "Rock"))

    @Test fun everythingShuffledWithoutVideos() {
        val all = VoicePlay.search(songs, "  ", seed = 1)
        assertEquals(songs.count { !it.isVideo }, all.size); assertTrue(all.none { it.isVideo })
        assertNotEquals(songs.filter { !it.isVideo }, all)                                  // mixed
    }

    @Test fun searchArtistFirstAccentsIgnored() {
        val soda = VoicePlay.search(songs, "soda stereo")
        assertEquals(listOf("De música ligera"), soda.map { it.title })                     // «Stéreo» matches «stereo»; no videos
        assertEquals(listOf("De música ligera", "Soda en la playa"), VoicePlay.search(songs, "soda").map { it.title })
        assertEquals(listOf("Canción 104"), VoicePlay.search(songs, "rock").map { it.title })
        assertTrue(VoicePlay.search(songs, "metallica").isEmpty())
    }
}
