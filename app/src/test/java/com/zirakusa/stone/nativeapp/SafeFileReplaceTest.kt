package com.zirakusa.stone.nativeapp

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.zirakusa.stone.nativeapp.data.library.tags.SafeFileReplace
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile

/** A tag save never leaves the person's file broken: a failure anywhere, or the app dying, ends with the original. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SafeFileReplaceTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var folder: File
    private lateinit var song: File
    private lateinit var replacement: File
    private val original = ByteArray(300_000) { (it * 7).toByte() }
    private val edited = ByteArray(310_000) { (it * 13).toByte() }

    /** Stands for the app being killed: not an Exception, so nothing in the app catches it. */
    private class ProcessDeath : Error()

    private enum class Fail { NONE, FIRST_BYTE, MIDDLE, TRUNCATE, SYNC, DEATH }

    /** The song as a plain file whose writer can fail at a chosen point (and then fails only once). */
    private inner class FaultyTarget(var fail: Fail) : SafeFileReplace.Target {
        override val key = "file://${song.absolutePath}"
        override fun read() = song.inputStream()
        override fun open(): SafeFileReplace.Sink {
            val file = RandomAccessFile(song, "rw")
            val mode = fail.also { fail = Fail.NONE }
            var written = 0L
            return object : SafeFileReplace.Sink {
                override fun write(bytes: ByteArray, length: Int) {
                    if (mode == Fail.FIRST_BYTE) throw IOException("disk full")
                    if ((mode == Fail.MIDDLE || mode == Fail.DEATH) && written > 100_000) {
                        file.write(bytes, 0, length / 2)                        // half a buffer reached the disk
                        if (mode == Fail.DEATH) throw ProcessDeath() else throw IOException("access revoked")
                    }
                    file.write(bytes, 0, length); written += length
                }
                override fun truncate(size: Long) { if (mode == Fail.TRUNCATE) throw IOException("truncate"); file.setLength(size) }
                override fun sync() { if (mode == Fail.SYNC) throw IOException("sync"); file.fd.sync() }
                override fun close() = file.close()
            }
        }
    }

    @Before fun setUp() {
        folder = File(context.filesDir, "safety-test").apply { deleteRecursively(); mkdirs() }
        song = File(context.cacheDir, "song.mp3").apply { writeBytes(original) }
        replacement = File(context.cacheDir, "new.mp3").apply { writeBytes(edited) }
    }

    private fun safety(free: Long = Long.MAX_VALUE) = SafeFileReplace(folder) { free }
    private fun leftovers() = folder.listFiles().orEmpty().map { it.name }

    @Test fun aGoodSaveWritesTheNewBytesAndLeavesNothingBehind() {
        safety().replace(FaultyTarget(Fail.NONE), replacement)
        assertArrayEquals(edited, song.readBytes())
        assertEquals(emptyList<String>(), leftovers())
    }

    @Test fun aFailureAnywhereGivesTheOriginalBack() {
        listOf(Fail.FIRST_BYTE, Fail.MIDDLE, Fail.TRUNCATE, Fail.SYNC).forEach { fail ->
            song.writeBytes(original)
            assertThrows(fail.name, SafeFileReplace.Restored::class.java) { safety().replace(FaultyTarget(fail), replacement) }
            assertArrayEquals(fail.name, original, song.readBytes())
            assertEquals(fail.name, emptyList<String>(), leftovers())
        }
    }

    @Test fun whenTheAppDiesMidWriteTheNextStartPutsTheOriginalBack() {
        assertThrows(ProcessDeath::class.java) { safety().replace(FaultyTarget(Fail.DEATH), replacement) }
        assertFalse("the file is broken right now", original.contentEquals(song.readBytes()))
        assertTrue("backup and marker survive", leftovers().any { it.endsWith(".pending") } && leftovers().any { it.endsWith(".bak") })
        val restart = safety()                                                          // a new process
        val pending = restart.pending().single()
        assertTrue(restart.recover(pending, FaultyTarget(Fail.NONE)))
        assertArrayEquals(original, song.readBytes())
        assertEquals(emptyList<String>(), leftovers())
    }

    @Test fun aRecoveryThatCannotWriteKeepsTheBackup() {
        assertThrows(ProcessDeath::class.java) { safety().replace(FaultyTarget(Fail.DEATH), replacement) }
        val restart = safety()
        assertThrows(SecurityException::class.java) {
            restart.recover(restart.pending().single(), object : SafeFileReplace.Target by FaultyTarget(Fail.NONE) {
                override fun open(): SafeFileReplace.Sink = throw SecurityException("access lost")
            })
        }
        assertEquals("nothing is thrown away until the file is good", 2, leftovers().size)
        assertTrue(restart.recover(restart.pending().single(), FaultyTarget(Fail.NONE)))     // access given again
        assertArrayEquals(original, song.readBytes())
    }

    @Test fun aSaveThatHadFinishedIsLeftAlone() {
        assertThrows(ProcessDeath::class.java) { safety().replace(FaultyTarget(Fail.DEATH), replacement) }
        song.writeBytes(edited)                                // as if the write completed just before the app died
        val restart = safety()
        assertTrue(restart.recover(restart.pending().single(), FaultyTarget(Fail.NONE)))
        assertArrayEquals(edited, song.readBytes())
        assertEquals(emptyList<String>(), leftovers())
    }

    @Test fun withoutRoomForTheBackupNothingIsTouched() {
        assertThrows(SafeFileReplace.NotEnoughSpace::class.java) { safety(free = 1_000).replace(FaultyTarget(Fail.NONE), replacement) }
        assertArrayEquals(original, song.readBytes())
        assertEquals(emptyList<String>(), leftovers())
    }
}
