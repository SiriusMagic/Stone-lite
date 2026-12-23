package com.zirakusa.stone.nativeapp.feature.player.tags

import android.app.Activity
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.zirakusa.stone.core.AudioTagRules
import com.zirakusa.stone.core.AudioTagRules.Problem
import com.zirakusa.stone.core.AudioTags
import com.zirakusa.stone.core.Song
import com.zirakusa.stone.core.TagField
import com.zirakusa.stone.nativeapp.R
import com.zirakusa.stone.nativeapp.data.library.tags.AudioTagWriter
import com.zirakusa.stone.nativeapp.data.library.tags.CoverChange
import com.zirakusa.stone.nativeapp.data.library.tags.EditBackup
import com.zirakusa.stone.nativeapp.data.library.tags.MediaFileIo
import com.zirakusa.stone.nativeapp.data.library.tags.TagWriteConsent
import com.zirakusa.stone.nativeapp.ui.components.StoneArtwork
import com.zirakusa.stone.nativeapp.ui.system.ImmersiveWindowEffect
import com.zirakusa.stone.nativeapp.ui.theme.StonePalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * «Editar etiquetas» of a song (MP3, M4A, FLAC, OGG): name, artist, album, album artist, genre, year, track and cover,
 * written inside the file without touching the audio. Nothing is written until Android (songs from the media index)
 * or the person (songs from a chosen folder) confirmed it: see [TagWriteConsent]. «Deshacer el último cambio» writes the
 * previous values back through the same confirmation.
 */
@Composable internal fun AudioTagEditorSheet(song: Song, close: () -> Unit, saved: () -> Unit) {
    val context = LocalContext.current
    val res = LocalResources.current
    val scope = rememberCoroutineScope()
    val writer = remember { AudioTagWriter(context.applicationContext) }
    var original by remember(song.id) { mutableStateOf(AudioTags()) }
    var draft by remember(song.id) { mutableStateOf(AudioTags(mapOf(TagField.TITLE to song.title))) }
    var cover by remember(song.id) { mutableStateOf<ByteArray?>(null) }
    var coverChange by remember(song.id) { mutableStateOf<CoverChange>(CoverChange.Keep) }
    var lastEdit by remember(song.id) { mutableStateOf<EditBackup?>(null) }
    var busy by remember(song.id) { mutableStateOf(true) }
    var error by remember(song.id) { mutableStateOf<String?>(null) }
    var path by remember(song.id) { mutableStateOf("") }
    var editable by remember(song.id) { mutableStateOf(true) }
    var askApp by remember { mutableStateOf<(() -> Unit)?>(null) }
    var askSystem by remember { mutableStateOf<(() -> Unit)?>(null) }
    LaunchedEffect(song.id) {
        withContext(Dispatchers.IO) {
            path = runCatching { MediaFileIo.displayPath(context, song.uri) }.getOrDefault("")
            editable = runCatching { writer.canEdit(song.uri) }.getOrDefault(false)
            if (editable) runCatching { writer.read(song.uri) }
                .onSuccess { original = it.tags; draft = it.tags; cover = it.cover }
                .onFailure { error = res.getString(R.string.tags_read_failed) }
            lastEdit = writer.lastEdit(song.uri)
        }
        busy = false
    }
    val systemDialog = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) askSystem?.invoke()
        askSystem = null
    }
    val route = TagWriteConsent.route(song.uri.toUri().authority == MediaStore.AUTHORITY, Build.VERSION.SDK_INT)
    /** Runs [write] only once someone confirmed it; never silently. */
    fun confirmed(write: () -> Unit) {
        when (route) {
            TagWriteConsent.Route.APP_DIALOG -> askApp = write
            TagWriteConsent.Route.SYSTEM_DIALOG -> {
                val sender = MediaFileIo.writeConsentRequest(context, listOf(song.uri)) ?: return
                askSystem = write
                systemDialog.launch(IntentSenderRequest.Builder(sender).build())
            }
            TagWriteConsent.Route.UNAVAILABLE -> error = res.getString(R.string.tags_needs_folder)
        }
    }
    fun run(message: Int, work: () -> Unit) = scope.launch {
        busy = true
        withContext(Dispatchers.IO) { runCatching(work) }
            .onSuccess { Toast.makeText(context, res.getString(message), Toast.LENGTH_SHORT).show(); saved() }
            .onFailure { error = MediaFileIo.describe(res, it) ?: res.getString(R.string.tags_save_failed, it.message.orEmpty()) }
        busy = false
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            withContext(Dispatchers.IO) { runCatching {
                AudioTagWriter.coverJpeg(context.contentResolver.openInputStream(uri)!!.use { it.readBytes() })
            } }.onSuccess { cover = it; coverChange = CoverChange.Set(it, "image/jpeg"); error = null }
                .onFailure { error = res.getString(R.string.video_metadata_image_failed) }
        }
    }
    val problems = AudioTagRules.problems(draft)
    val changed = AudioTagRules.changed(original, draft).isNotEmpty() || coverChange != CoverChange.Keep
    val messages = mapOf(Problem.REQUIRED to stringResource(R.string.tags_error_required),
        Problem.TOO_LONG to stringResource(R.string.tags_error_long), Problem.YEAR to stringResource(R.string.tags_error_year),
        Problem.TRACK to stringResource(R.string.tags_error_track))
    fun problemText(field: TagField): String? = problems[field]?.let(messages::getValue)
    TagEditorScreen(R.string.tags_edit_title, canSave = editable && changed && problems.isEmpty(), busy = busy,
        onBack = close, onSave = {
            val tags = draft; val change = coverChange
            confirmed { run(R.string.tags_saved_file) { writer.write(song.id, song.uri, tags, change) } }
        }) {
        if (!editable) {
            Text(stringResource(R.string.tags_not_editable), color = StonePalette.Muted, modifier = Modifier.padding(top = 16.dp))
            return@TagEditorScreen
        }
        Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(112.dp).clip(RoundedCornerShape(14.dp)).clickable { picker.launch("image/*") }) {
                val bitmap = remember(cover) { cover?.let { android.graphics.BitmapFactory.decodeByteArray(it, 0, it.size) } }
                if (bitmap != null) Image(bitmap.asImageBitmap(), null, Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop)
                else StoneArtwork(null, 0, Modifier.fillMaxSize(), seed = draft[TagField.TITLE])
                Icon(Icons.Default.Edit, null, tint = StonePalette.Yellow,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp).size(20.dp))
            }
            Column(Modifier.padding(start = 16.dp)) {
                FilledTonalButton(onClick = { picker.launch("image/*") }, enabled = !busy) {
                    Icon(Icons.Default.Image, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.tags_change))
                }
                if (cover != null) TextButton(onClick = { cover = null; coverChange = CoverChange.Remove }, enabled = !busy) {
                    Text(stringResource(R.string.custom_remove_image))
                }
            }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 10.dp)) }
        val suggestion = remember(song.title) { suggestionFromFileName(song.title) }
        var suggestionShown by remember(song.id) { mutableStateOf(true) }
        if (suggestion != null && suggestionShown && original[TagField.ARTIST].isBlank())
            SuggestionCard(suggestion.first, suggestion.second, onReplace = {
                draft = draft.with(TagField.TITLE, suggestion.first).with(TagField.ARTIST, suggestion.second)
                suggestionShown = false
            }, onDismiss = { suggestionShown = false })
        listOf(TagField.TITLE to R.string.tags_name, TagField.ARTIST to R.string.tags_artist,
            TagField.ALBUM to R.string.album, TagField.ALBUM_ARTIST to R.string.tags_album_artist,
            TagField.GENRE to R.string.video_metadata_genre).forEach { (field, label) ->
            UnderlineField(label, draft[field], error = problemText(field)) { draft = draft.with(field, it) }
        }
        UnderlineField(R.string.tags_year, draft[TagField.YEAR],
            error = problemText(TagField.YEAR)) { draft = draft.with(TagField.YEAR, it) }
        UnderlineField(R.string.tags_track, draft[TagField.TRACK],
            error = problemText(TagField.TRACK)) { draft = draft.with(TagField.TRACK, it) }
        lastEdit?.let { backup ->
            OutlinedButton(onClick = { confirmed { run(R.string.tags_undone) { writer.undo(backup) } } },
                enabled = !busy, modifier = Modifier.fillMaxWidth().padding(top = 24.dp)) {
                Icon(Icons.AutoMirrored.Filled.Undo, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.tags_undo))
            }
        }
        InfoRow(R.string.tags_path, path)
        Text(stringResource(R.string.tags_in_place_note), color = StonePalette.Muted, fontSize = 12.sp,
            modifier = Modifier.padding(top = 18.dp))
    }
    askApp?.let { write ->
        AlertDialog(onDismissRequest = { askApp = null },
            title = { ImmersiveWindowEffect(); Text(stringResource(R.string.tags_confirm_title)) },
            text = { Text(stringResource(R.string.tags_confirm_message)) },
            confirmButton = { TextButton(onClick = { askApp = null; write() }) { Text(stringResource(R.string.tags_change)) } },
            dismissButton = { TextButton(onClick = { askApp = null }) { Text(stringResource(R.string.cancel)) } })
    }
}
