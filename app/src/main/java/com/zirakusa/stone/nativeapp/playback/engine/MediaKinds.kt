package com.zirakusa.stone.nativeapp.playback.engine

import android.net.Uri

/** Qué es un archivo según su tipo o su extensión. Reglas puras, sin Android. */
object MediaKinds {
    private val VIDEO_EXTENSIONS = setOf("mp4", "m4v", "mkv", "webm", "mov", "3gp", "ts")

    fun isVideoUri(uri: String, mimeType: String? = null): Boolean =
        mimeType?.startsWith("video/") == true || Uri.decode(uri).lowercase().substringBefore('?')
            .substringAfterLast('.', "") in VIDEO_EXTENSIONS
}
