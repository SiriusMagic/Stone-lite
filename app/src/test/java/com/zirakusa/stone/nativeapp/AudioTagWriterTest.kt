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
}
