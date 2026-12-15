package com.zirakusa.stone.nativeapp.data.library.user

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import org.json.JSONObject
import java.io.File

object SongActions {
    fun share(context: Context, uri: String, title: String) {
        val source = uri.toUri()
        val shareUri = if (source.scheme == "content") source else {
            val file = source.path?.let(::File) ?: error("La canción no tiene una ruta válida")
            require(file.exists()) { "La canción ya no está disponible." }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = context.contentResolver.getType(shareUri) ?: audioMime(uri)
            putExtra(Intent.EXTRA_STREAM, shareUri)
            clipData = ClipData.newUri(context.contentResolver, title, shareUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Compartir canción"))
    }

    /** Shares several songs or videos in one chooser. */
    fun shareMany(context: Context, songs: List<com.zirakusa.stone.core.Song>) {
        if (songs.size == 1) return share(context, songs.first().uri, songs.first().title)
        val uris = ArrayList(songs.map { song ->
            val source = song.uri.toUri()
            if (source.scheme == "content") source
            else FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(source.path!!))
        })
        val send = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = if (songs.all { it.isVideo }) "video/*" else if (songs.none { it.isVideo }) "audio/*" else "*/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            clipData = ClipData.newUri(context.contentResolver, "Stone", uris.first()).apply {
                uris.drop(1).forEach { addItem(ClipData.Item(it)) }
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Compartir"))
    }

    fun requestWriteSettings(context: Context) {
        context.startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
            "package:${context.packageName}".toUri()))
    }

    private fun audioMime(value: String) = when (value.substringAfterLast('.', "").lowercase()) {
        "mp3" -> "audio/mpeg"
        "m4a", "aac" -> "audio/mp4"
        "flac" -> "audio/flac"
        "ogg", "oga", "opus" -> "audio/ogg"
        "wav" -> "audio/wav"
        "mp4", "m4v" -> "video/mp4"
        else -> "application/octet-stream"
    }
}
