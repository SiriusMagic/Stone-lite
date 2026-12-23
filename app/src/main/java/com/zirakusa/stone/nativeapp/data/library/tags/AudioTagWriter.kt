package com.zirakusa.stone.nativeapp.data.library.tags

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.graphics.scale
import androidx.core.net.toUri
import com.zirakusa.stone.core.AudioTagRules
import com.zirakusa.stone.core.AudioTags
import com.zirakusa.stone.core.TagField
import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.tag.FieldKey
import org.jaudiotagger.tag.Tag
import org.jaudiotagger.tag.TagOptionSingleton
import org.jaudiotagger.tag.images.AndroidArtwork
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import java.util.logging.Level
import java.util.logging.Logger

/** What the editor shows of a file: its fields and its cover (null = none). */
class AudioTagDocument(val tags: AudioTags, val cover: ByteArray?)

/** The cover in a save: keep it, put a new JPEG/PNG, or take it out. */
sealed interface CoverChange {
    data object Keep : CoverChange
    class Set(val bytes: ByteArray, val mime: String) : CoverChange
    data object Remove : CoverChange
}

/**
 * Reads and writes the tags of MP3, M4A, FLAC and OGG files with jaudiotagger (LGPL 2.1, unmodified). The file is copied
 * to private storage, its tags are rewritten there (the audio frames are copied byte for byte, never decoded) and the
 * result replaces the original in place. Only called after Android's write dialog (MediaStore) or the person's own
 * «Guardar» confirmation (a folder they chose): see AudioTagEditorSheet. Before each write the previous values go to
 * [EditJournal] so «Deshacer» can put them back.
 */
class AudioTagWriter(context: Context) {
    private val app = context.applicationContext
    private val journal = EditJournal(app)

    init { configure() }

    fun canEdit(uri: String) = AudioTagRules.canEdit(MediaFileIo.extension(app, uri))

    fun read(uri: String): AudioTagDocument = withCopy(uri) { file ->
        val tag = AudioFileIO.read(file).tag
        AudioTagDocument(tag?.let(::tagsOf) ?: AudioTags(), tag?.firstArtwork?.binaryData)
    }

    /**
     * Writes [after]. The undo entry is recorded only once the file was written and checked; a crash in between is
     * covered by [SafeFileReplace]. A previous cover over [MAX_COVER_BYTES] is not kept: «Deshacer» then restores the
     * fields only. Returns the entry id (for «Deshacer»).
     */
    fun write(songId: String, uri: String, after: AudioTags, cover: CoverChange): String {
        val before = read(uri)
        val fields = AudioTagRules.changed(before.tags, after)
        check(fields.isNotEmpty() || cover != CoverChange.Keep) { "Nothing to save" }
        apply(uri, AudioTags(after.normalized().values.filterKeys { it in fields }), cover)
        val id = UUID.randomUUID().toString()
        val oldCover = before.cover?.takeIf { it.size <= MAX_COVER_BYTES }
        val coverUndoable = cover != CoverChange.Keep && (before.cover == null || oldCover != null)
        journal.add(EditBackup(id, System.currentTimeMillis(), id, songId, uri, before.tags[TagField.TITLE], "audio",
            JSONObject(AudioTagRules.undo(before.tags, after).values.mapKeys { it.key.key }), coverUndoable,
            if (coverUndoable) oldCover?.let { journal.saveCover(id, it) } else null))
        return id
    }

    /** The newest edit of [uri] that «Deshacer» can still revert, or null. */
    fun lastEdit(uri: String): EditBackup? = journal.list().firstOrNull { it.uri == uri && it.kind == "audio" }

    /** Puts back what [backup] replaced and forgets it. */
    fun undo(backup: EditBackup) {
        val fields = AudioTags.fromMap(backup.before.keys().asSequence().associateWith { backup.before.optString(it) })
        val cover = when {
            !backup.coverChanged -> CoverChange.Keep
            backup.coverFile == null -> CoverChange.Remove
            else -> File(backup.coverFile).readBytes().let { CoverChange.Set(it, mimeOf(it)) }
        }
        apply(backup.uri, fields, cover)
        journal.remove(setOf(backup.id))
    }

    private fun apply(uri: String, fields: AudioTags, cover: CoverChange) = withCopy(uri) { file ->
        val audio = AudioFileIO.read(file)
        val tag = audio.tagOrCreateAndSetDefault
        writeFields(tag, fields)
        when (cover) {
            CoverChange.Keep -> Unit
            CoverChange.Remove -> tag.deleteArtworkField()
            is CoverChange.Set -> {
                tag.deleteArtworkField()
                tag.setField(CoverArtwork(cover.bytes, cover.mime))
            }
        }
        audio.commit()
        MediaFileIo.replaceWith(app, uri.toUri(), file)
        MediaFileIo.rescan(app, uri)
    }

    private fun <T> withCopy(uri: String, block: (File) -> T): T {
        val extension = MediaFileIo.extension(app, uri)
        check(AudioTagRules.canEdit(extension)) { "Format not editable: $extension" }
        clearLeftovers(app)
        val folder = File(app.cacheDir, LEFTOVERS).apply { mkdirs() }
        val file = File(folder, "${UUID.randomUUID()}.$extension")
        try {
            MediaFileIo.open(app, uri.toUri()).use { input -> file.outputStream().use { input.copyTo(it) } }
            return block(file)
        } finally {
            file.delete()
        }
    }

    companion object {
        const val MAX_COVER_BYTES = 2 * 1024 * 1024

        private const val LEFTOVERS = "tag-edit"
        private val leftoversLock = Any()
        @Volatile private var leftoversCleared = false

        /**
         * Copies left in the cache by a save the app could not finish (the original is safe: see [SafeFileReplace]).
         * Once per process, off the main thread, and always before the first copy of the process: every read or write
         * calls it before making its copy and waits here while it runs, so it never deletes a live copy.
         */
        fun clearLeftovers(context: Context) {
            if (leftoversCleared) return
            synchronized(leftoversLock) {
                if (!leftoversCleared) { File(context.cacheDir, LEFTOVERS).deleteRecursively(); leftoversCleared = true }
            }
        }

        /** Tag field ↔ jaudiotagger key. The track goes in two keys («3/12» → TRACK 3, TRACK_TOTAL 12). */
        val keys: Map<TagField, FieldKey> = mapOf(
            TagField.TITLE to FieldKey.TITLE, TagField.ARTIST to FieldKey.ARTIST, TagField.ALBUM to FieldKey.ALBUM,
            TagField.ALBUM_ARTIST to FieldKey.ALBUM_ARTIST, TagField.GENRE to FieldKey.GENRE,
            TagField.YEAR to FieldKey.YEAR, TagField.TRACK to FieldKey.TRACK)

        fun configure() {
            TagOptionSingleton.getInstance().isAndroid = true
            Logger.getLogger("org.jaudiotagger").level = Level.OFF
        }

        fun tagsOf(tag: Tag): AudioTags = AudioTags(keys.mapValues { (field, key) ->
            val value = runCatching { tag.getFirst(key) }.getOrNull().orEmpty().trim()
            if (field != TagField.TRACK) value else {
                // A removed total reads back as «0» in ID3 («4/0»): that is no total.
                val total = runCatching { tag.getFirst(FieldKey.TRACK_TOTAL) }.getOrNull().orEmpty().trim()
                    .takeUnless { it.isEmpty() || it.all { c -> c == '0' } }.orEmpty()
                // Some files keep «3/12» in TRACK itself.
                if (total.isEmpty() || '/' in value || value.isEmpty()) value else "$value/$total"
            }
        }).normalized()

        /** Sets (or, for an empty value, removes) every field in [fields]. */
        fun writeFields(tag: Tag, fields: AudioTags) {
            fields.values.forEach { (field, raw) ->
                val value = raw.trim()
                if (field == TagField.TRACK) {
                    val (number, total) = AudioTagRules.splitTrack(value)
                    if (number.isEmpty()) tag.deleteField(FieldKey.TRACK) else tag.setField(FieldKey.TRACK, number)
                    if (total.isEmpty()) runCatching { tag.deleteField(FieldKey.TRACK_TOTAL) }
                    else tag.setField(FieldKey.TRACK_TOTAL, total)
                } else {
                    val key = keys.getValue(field)
                    if (value.isEmpty()) tag.deleteField(key) else tag.setField(key, value)
                }
            }
        }

        fun mimeOf(bytes: ByteArray): String =
            if (bytes.size > 3 && bytes[0] == 0x89.toByte() && bytes[1] == 'P'.code.toByte()) "image/png" else "image/jpeg"

        /** A picked image as a JPEG of at most 1000 px, the size players show. */
        fun coverJpeg(bytes: ByteArray): ByteArray {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 1000) sample *= 2
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size,
                BitmapFactory.Options().apply { inSampleSize = sample }) ?: error("Not an image")
            val scale = 1000f / maxOf(bitmap.width, bitmap.height)
            val sized = if (scale < 1f) bitmap.scale((bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1)) else bitmap
            return ByteArrayOutputStream().use { out -> sized.compress(Bitmap.CompressFormat.JPEG, 90, out); out.toByteArray() }
        }
    }
}

/**
 * Front cover for jaudiotagger. FLAC and OGG store the picture size, which the library's Android artwork cannot
 * measure (it throws); the size is read here with Android's decoder (bounds only, the picture is not decoded).
 */
internal class CoverArtwork(bytes: ByteArray, mime: String) : AndroidArtwork() {
    init { binaryData = bytes; mimeType = mime; pictureType = 3 }

    override fun setImageFromData(): Boolean {
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeByteArray(binaryData, 0, binaryData.size, bounds)
        width = bounds.outWidth.coerceAtLeast(0); height = bounds.outHeight.coerceAtLeast(0)
        return true
    }
}
