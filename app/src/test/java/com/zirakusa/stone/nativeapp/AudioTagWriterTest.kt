package com.zirakusa.stone.nativeapp

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.zirakusa.stone.core.AudioTags
import com.zirakusa.stone.core.TagField
import com.zirakusa.stone.nativeapp.data.library.tags.AudioTagWriter
import com.zirakusa.stone.nativeapp.data.library.tags.CoverChange
import com.zirakusa.stone.nativeapp.data.persistence.StoneDatabase
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * «Editar etiquetas» on a real (tiny, silent) MP3: the fields are written inside the file, the audio frames stay byte
 * for byte, and «Deshacer» puts back exactly what the edit changed.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AudioTagWriterTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var file: File
    private lateinit var audio: ByteArray

    /** 40 frames of MPEG-1 Layer III, 128 kbit/s, 44.1 kHz (417 bytes each), all silence. */
    private fun silentMp3(): ByteArray {
        val frame = ByteArray(417).also { it[0] = 0xFF.toByte(); it[1] = 0xFB.toByte(); it[2] = 0x90.toByte(); it[3] = 0x44 }
        return ByteArray(417 * 40).also { out -> repeat(40) { frame.copyInto(out, it * 417) } }
    }

    @Before fun setUp() {
        // Robolectric reports a full disk unless told otherwise: 1 GB free for the safe copy.
        org.robolectric.shadows.ShadowStatFs.registerStats(context.filesDir, 262_144, 262_144, 262_144)
        StoneDatabase.get(context).clearAll()
        audio = silentMp3()
        file = File(context.cacheDir, "song.mp3").apply { writeBytes(audio) }
    }

    private fun tags(vararg pairs: Pair<TagField, String>) = AudioTags(pairs.toMap())
    private val uri get() = "file://${file.absolutePath}"

    @Test fun writesTheFieldsInPlaceAndKeepsTheAudio() {
        val writer = AudioTagWriter(context)
        assertTrue(writer.canEdit(uri))
        writer.write("local:$uri", uri, tags(TagField.TITLE to "Luz", TagField.ARTIST to "Ana", TagField.ALBUM to "Día",
            TagField.ALBUM_ARTIST to "Varios", TagField.GENRE to "Folk", TagField.YEAR to "1998",
            TagField.TRACK to "3/12"), CoverChange.Keep)
        val read = writer.read(uri).tags
        assertEquals("Luz", read[TagField.TITLE]); assertEquals("Ana", read[TagField.ARTIST])
        assertEquals("Día", read[TagField.ALBUM]); assertEquals("Varios", read[TagField.ALBUM_ARTIST])
        assertEquals("Folk", read[TagField.GENRE]); assertEquals("1998", read[TagField.YEAR])
        assertEquals("3/12", read[TagField.TRACK])
        val bytes = file.readBytes()
        assertTrue("the audio frames are copied as they were", bytes.size >= audio.size &&
            bytes.copyOfRange(bytes.size - audio.size, bytes.size).contentEquals(audio))
    }

    @Test fun undoPutsBackOnlyWhatTheEditChangedIncludingTheCover() {
        val writer = AudioTagWriter(context)
        writer.write("local:$uri", uri, tags(TagField.TITLE to "Primero", TagField.ARTIST to "Ana"), CoverChange.Keep)
        val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 1, 2, 3, 4)
        writer.write("local:$uri", uri, tags(TagField.TITLE to "Segundo", TagField.ARTIST to "Ana", TagField.YEAR to "2001"),
            CoverChange.Set(jpeg, "image/jpeg"))
        assertArrayEquals(jpeg, writer.read(uri).cover)
        val last = writer.lastEdit(uri)
        assertNotNull(last)
        writer.undo(last!!)
        val back = writer.read(uri)
        assertEquals("Primero", back.tags[TagField.TITLE])
        assertEquals("Ana", back.tags[TagField.ARTIST])
        assertEquals("", back.tags[TagField.YEAR])
        assertNull("there was no cover before", back.cover)
        // The first edit can still be undone, back to a file without a title.
        writer.undo(writer.lastEdit(uri)!!)
        assertEquals("", writer.read(uri).tags[TagField.TITLE])
        assertNull(writer.lastEdit(uri))
    }

    @Test fun clearingTheTrackTotalKeepsTheNumber() {
        val writer = AudioTagWriter(context)
        writer.write("local:$uri", uri, tags(TagField.TITLE to "a", TagField.TRACK to "3/12"), CoverChange.Keep)
        writer.write("local:$uri", uri, tags(TagField.TITLE to "a", TagField.TRACK to "4"), CoverChange.Keep)
        assertEquals("4", writer.read(uri).tags[TagField.TRACK])
    }

    @Test fun everyFieldHasItsOwnKey() {
        assertEquals(TagField.entries.toSet(), AudioTagWriter.keys.keys)
        assertEquals(TagField.entries.size, AudioTagWriter.keys.values.toSet().size)
    }

    /** Nobody writes a file silently: Android's dialog, Stone Lite's question, or not offered at all. */
    @Test fun everyWriteHasSomeoneWhoConfirmsIt() {
        val c = com.zirakusa.stone.nativeapp.data.library.tags.TagWriteConsent
        assertEquals(com.zirakusa.stone.nativeapp.data.library.tags.TagWriteConsent.Route.SYSTEM_DIALOG, c.route(fromMediaStore = true, sdk = 30))
        assertEquals(com.zirakusa.stone.nativeapp.data.library.tags.TagWriteConsent.Route.SYSTEM_DIALOG, c.route(fromMediaStore = true, sdk = 35))
        assertEquals(com.zirakusa.stone.nativeapp.data.library.tags.TagWriteConsent.Route.UNAVAILABLE, c.route(fromMediaStore = true, sdk = 29))
        assertEquals(com.zirakusa.stone.nativeapp.data.library.tags.TagWriteConsent.Route.APP_DIALOG, c.route(fromMediaStore = false, sdk = 26))
        assertEquals(com.zirakusa.stone.nativeapp.data.library.tags.TagWriteConsent.Route.APP_DIALOG, c.route(fromMediaStore = false, sdk = 35))
    }

    /** Lyrics stored inside the file are read in place (no copy), only for formats jaudiotagger handles. */
    @Test fun embeddedLyricsAreRead() {
        AudioTagWriter.configure()
        val audio = org.jaudiotagger.audio.AudioFileIO.read(file)
        audio.tagOrCreateAndSetDefault.setField(org.jaudiotagger.tag.FieldKey.LYRICS, "Primera línea\r\nSegunda")
        audio.commit()
        assertEquals("Primera línea\nSegunda", com.zirakusa.stone.nativeapp.data.library.lyrics.EmbeddedLyrics.readFile(file))
        val wav = File(context.cacheDir, "x.wav").apply { writeBytes(ByteArray(10)) }
        assertNull(com.zirakusa.stone.nativeapp.data.library.lyrics.EmbeddedLyrics.readFile(wav))
    }

    /** The undo journal keeps at most its disk budget of previous covers; the newest entry always stays. */
    @Test fun theUndoJournalStaysWithinItsDiskBudget() {
        val journal = com.zirakusa.stone.nativeapp.data.library.tags.EditJournal(context)
        val cover = ByteArray(AudioTagWriter.MAX_COVER_BYTES)
        repeat(15) { i ->
            val id = "e$i"
            journal.add(com.zirakusa.stone.nativeapp.data.library.tags.EditBackup(id, i.toLong(), id, "s", uri, "t", "audio",
                org.json.JSONObject(), true, journal.saveCover(id, cover)))
        }
        val kept = journal.list()
        assertEquals("e14", kept.first().id)
        assertTrue(kept.size < 15)
        assertTrue(journal.diskBytes() <= com.zirakusa.stone.nativeapp.data.library.tags.EditJournal.MAX_DISK_BYTES + cover.size)
    }

    /**
     * M4A, FLAC and OGG (tiny silent files made with ffmpeg, in test resources): every field and the cover round-trip,
     * the audio keeps its length and rate, and «Deshacer» brings the empty tags back.
     */
    @Test fun m4aFlacAndOggRoundTrip() {
        listOf("m4a", "flac", "ogg").forEach { ext ->
            val f = File(context.cacheDir, "fixture.$ext")
            f.outputStream().use { out -> javaClass.getResourceAsStream("/tags/silence.$ext")!!.use { it.copyTo(out) } }
            val u = "file://${f.absolutePath}"
            AudioTagWriter.configure()
            val header = org.jaudiotagger.audio.AudioFileIO.read(f).audioHeader
            val length = header.preciseTrackLength; val rate = header.sampleRateAsNumber
            val tail = f.readBytes().takeLast(200)
            val writer = AudioTagWriter(context)
            val jpeg = javaClass.getResourceAsStream("/tags/cover.jpg")!!.use { it.readBytes() }
            writer.write("local:$u", u, tags(TagField.TITLE to "Luz", TagField.ARTIST to "Ana", TagField.ALBUM to "Día",
                TagField.ALBUM_ARTIST to "Varios", TagField.GENRE to "Folk", TagField.YEAR to "1998",
                TagField.TRACK to "3/12"), CoverChange.Set(jpeg, "image/jpeg"))
            val read = writer.read(u)
            TagField.entries.forEach { field ->
                assertEquals("$ext $field", mapOf(TagField.TITLE to "Luz", TagField.ARTIST to "Ana", TagField.ALBUM to "Día",
                    TagField.ALBUM_ARTIST to "Varios", TagField.GENRE to "Folk", TagField.YEAR to "1998",
                    TagField.TRACK to "3/12")[field], read.tags[field])
            }
            assertArrayEquals(ext, jpeg, read.cover)
            val after = org.jaudiotagger.audio.AudioFileIO.read(f).audioHeader
            assertEquals(ext, length, after.preciseTrackLength, 0.0)
            assertEquals(ext, rate, after.sampleRateAsNumber)
            if (ext == "flac") assertEquals("the FLAC frames are copied as they were", tail, f.readBytes().takeLast(200))
            writer.undo(writer.lastEdit(u)!!)
            assertEquals(ext, "", writer.read(u).tags[TagField.TITLE])
            assertNull(ext, writer.read(u).cover)
        }
    }
}
