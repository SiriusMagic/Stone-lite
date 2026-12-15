package com.zirakusa.stone.nativeapp

import com.zirakusa.stone.nativeapp.data.library.scan.LibraryFormats
import com.zirakusa.stone.nativeapp.data.library.scan.LibraryFormats.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** La biblioteca acepta los formatos que Android decodifica (audio y video), sin distinguir mayúsculas. */
class LibraryFormatsTest {
    @Test fun knownAudioAndVideoFormatsAreKindedWithoutCaringAboutCase() {
        assertEquals(Kind.AUDIO, LibraryFormats.kindOf("cancion.mp3"))
        assertEquals(Kind.AUDIO, LibraryFormats.kindOf("Disco (2).FLAC"))
        assertEquals(Kind.AUDIO, LibraryFormats.kindOf("a.m4a"))
        assertEquals(Kind.VIDEO, LibraryFormats.kindOf("clip.MP4"))
        assertEquals(Kind.VIDEO, LibraryFormats.kindOf("pelicula.mkv"))
    }

    @Test fun otherFilesAreNotLibraryFiles() {
        listOf("k.mpt4", "l.lrc", "m.txt", "sin_extension", "n.mmpt2", "o.mmpt5", "p.exe", "q.pdf").forEach {
            assertNull(it, LibraryFormats.kindOf(it))
        }
    }

    @Test fun savedAddressesKeepOnlyLibraryFiles() {
        val tree = "content://com.android.externalstorage.documents/tree/primary%3AMusic/document/primary%3AMusic%2F"
        assertTrue(LibraryFormats.acceptsUri(tree + "Mi%20canci%C3%B3n%2B1.mp3"))
        assertTrue(LibraryFormats.acceptsUri(tree + "clip.MP4"))
        assertFalse(LibraryFormats.acceptsUri(tree + "notas.txt"))
        assertFalse(LibraryFormats.acceptsUri(tree + "viejo.mmpt2"))
        assertFalse(LibraryFormats.acceptsUri("content://media/external/audio/media/42"))
    }
}
