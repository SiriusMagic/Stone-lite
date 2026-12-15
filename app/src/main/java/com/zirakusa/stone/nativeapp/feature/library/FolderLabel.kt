package com.zirakusa.stone.nativeapp.feature.library

import android.provider.DocumentsContract
import androidx.core.net.toUri

/** Nombre corto de una carpeta elegida con el selector de Android (p. ej. «Music/Discos»). */
internal fun folderLabel(folder: String): String = runCatching {
    DocumentsContract.getTreeDocumentId(folder.toUri()).substringAfter(':').ifEmpty { "/" }
}.getOrDefault(folder)
