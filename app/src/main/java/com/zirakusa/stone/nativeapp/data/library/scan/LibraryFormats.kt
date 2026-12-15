package com.zirakusa.stone.nativeapp.data.library.scan

/**
 * Formatos que la biblioteca acepta (regla pura, sin Android). Son los que Android decodifica directamente
 * (ExoPlayer); no hay conversión ni formato propio.
 */
object LibraryFormats {
    enum class Kind { AUDIO, VIDEO }

    private val AUDIO = setOf("mp3", "m4a", "aac", "flac", "ogg", "oga", "opus", "wav")
    private val VIDEO = setOf("mp4", "m4v", "mkv", "webm", "mov", "3gp")

    /** Tipo de biblioteca del [name], o null si la biblioteca no lo lee. Sin distinguir mayúsculas. */
    fun kindOf(name: String): Kind? = when (name.substringAfterLast('.', "").lowercase()) {
        in AUDIO -> Kind.AUDIO
        in VIDEO -> Kind.VIDEO
        else -> null
    }

    /**
     * true si la dirección guardada apunta a un archivo que la biblioteca lee (por su último tramo, ya decodificado:
     * `…/document/primary%3AMusic%2Fa.mp3` → `a.mp3`). Una dirección sin nombre de archivo (MediaStore) no pasa.
     */
    fun acceptsUri(uri: String): Boolean {
        val decoded = runCatching { java.net.URLDecoder.decode(uri.replace("+", "%2B"), "UTF-8") }.getOrDefault(uri)
        return kindOf(decoded.substringAfterLast('/')) != null
    }
}
