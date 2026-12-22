package com.zirakusa.stone.core

import com.zirakusa.stone.core.AudioTagRules.Problem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioTagsTest {
    private fun tags(vararg pairs: Pair<TagField, String>) = AudioTags(pairs.toMap())

    @Test fun onlyFormatsWithInPlaceTagsAreOffered() {
        listOf("mp3", "M4A", ".flac", "ogg").forEach { assertTrue(it, AudioTagRules.canEdit(it)) }
        listOf("wav", "opus", "mp4", "mkv", "").forEach { assertFalse(it, AudioTagRules.canEdit(it)) }
    }

    @Test fun validation() {
        assertEquals(emptyMap<TagField, Problem>(), AudioTagRules.problems(tags(TagField.TITLE to "Luz",
            TagField.YEAR to "1998", TagField.TRACK to "3/12")))
        assertEquals(Problem.REQUIRED, AudioTagRules.problems(tags(TagField.TITLE to "   "))[TagField.TITLE])
        listOf("98", "19x8", "0999", "3000", "2024-01").forEach {
            assertEquals(it, Problem.YEAR, AudioTagRules.problems(tags(TagField.TITLE to "a", TagField.YEAR to it))[TagField.YEAR])
        }
        listOf("0", "1000", "a", "3/", "/3", "5/4", "1/2/3").forEach {
            assertEquals(it, Problem.TRACK, AudioTagRules.problems(tags(TagField.TITLE to "a", TagField.TRACK to it))[TagField.TRACK])
        }
        listOf("", "1", "12", "7/7").forEach {
            assertFalse(it, TagField.TRACK in AudioTagRules.problems(tags(TagField.TITLE to "a", TagField.TRACK to it)))
        }
        assertEquals(Problem.TOO_LONG, AudioTagRules.problems(tags(TagField.TITLE to "a",
            TagField.ALBUM to "x".repeat(AudioTagRules.MAX_LENGTH + 1)))[TagField.ALBUM])
    }

    @Test fun normalizingTrimsAndDropsInvisibleBytes() {
        assertEquals("Luz", tags(TagField.TITLE to "  L\u0000uz\n ").normalized()[TagField.TITLE])
        assertEquals("", AudioTags()[TagField.GENRE])
    }

    @Test fun mappingRoundTripsThroughTheJournalForm() {
        val t = tags(TagField.TITLE to "Luz", TagField.ALBUM_ARTIST to "Varios", TagField.TRACK to "2")
        val map = t.normalized().toMap()
        assertEquals(TagField.entries.map { it.key }.toSet(), map.keys)
        assertEquals(t.normalized(), AudioTags.fromMap(map))
        assertEquals(AudioTags(mapOf(TagField.TITLE to "x")), AudioTags.fromMap(mapOf("title" to "x", "unknown" to "y")))
        assertEquals("3" to "12", AudioTagRules.splitTrack("3/12"))
        assertEquals("3" to "", AudioTagRules.splitTrack(" 3 "))
    }

    @Test fun undoRestoresOnlyWhatTheEditChanged() {
        val before = tags(TagField.TITLE to "Old", TagField.ARTIST to "A", TagField.YEAR to "")
        val after = tags(TagField.TITLE to "New", TagField.ARTIST to "A ", TagField.YEAR to "2001")
        assertEquals(setOf(TagField.TITLE, TagField.YEAR), AudioTagRules.changed(before, after))
        val undo = AudioTagRules.undo(before, after)
        assertEquals(setOf(TagField.TITLE, TagField.YEAR), undo.values.keys)
        assertEquals("Old", undo[TagField.TITLE])
        assertEquals("", undo[TagField.YEAR])                       // the year did not exist: undo removes it again
        assertEquals(emptySet<TagField>(), AudioTagRules.changed(before, before))
    }
}
