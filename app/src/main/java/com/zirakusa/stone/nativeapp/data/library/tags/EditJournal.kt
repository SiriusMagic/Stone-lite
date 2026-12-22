package com.zirakusa.stone.nativeapp.data.library.tags

import android.content.Context
import com.zirakusa.stone.nativeapp.data.persistence.StoneDatabase
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** What a tag edit (fields and cover) replaced, so «Deshacer» can write it back. */
data class EditBackup(
    val id: String,
    val timeMs: Long,
    /** Edits saved together share a batch id: undoing the batch reverts all of them. */
    val batch: String,
    val songId: String,
    val uri: String,
    val title: String,
    /** audio (the only kind written today). */
    val kind: String,
    val before: JSONObject,
    /** True when the edit changed the cover; [coverFile] then holds the previous one (null = there was none). */
    val coverChanged: Boolean = false,
    val coverFile: String? = null,
) {
    fun json(): JSONObject = JSONObject().put("id", id).put("time", timeMs).put("batch", batch).put("songId", songId)
        .put("uri", uri).put("title", title).put("kind", kind).put("before", before).put("coverChanged", coverChanged)
        .apply { coverFile?.let { put("coverFile", it) } }

    companion object {
        fun from(json: JSONObject) = EditBackup(json.getString("id"), json.optLong("time"), json.optString("batch"),
            json.optString("songId"), json.optString("uri"), json.optString("title"), json.optString("kind"),
            json.optJSONObject("before") ?: JSONObject(), json.optBoolean("coverChanged"),
            json.optString("coverFile").takeIf { it.isNotBlank() })
    }
}

/**
 * Backups of tag edits, newest first, kept in Stone Lite's database (previous covers as files in private storage).
 * Only the last [LIMIT] edits are kept; they stay on the phone and are not part of a local copy.
 */
class EditJournal(context: Context) {
    private val database = StoneDatabase.get(context)
    private val folder = File(context.filesDir, "tag-backups").also { it.mkdirs() }

    fun list(): List<EditBackup> = runCatching {
        val array = JSONArray(database.getString(KEY) ?: "[]")
        (0 until array.length()).map { EditBackup.from(array.getJSONObject(it)) }
    }.getOrDefault(emptyList())

    @Synchronized fun add(backup: EditBackup) {
        val all = listOf(backup) + list()
        // At most [LIMIT] entries and [MAX_DISK_BYTES] of previous covers: the oldest go first.
        var disk = 0L
        val kept = all.take(LIMIT).takeWhile { entry ->
            disk += entry.coverFile?.let { File(it).length() } ?: 0L
            entry === backup || disk <= MAX_DISK_BYTES
        }
        (all - kept.toSet()).forEach { old -> old.coverFile?.let { File(it).delete() } }
        save(kept)
    }

    /** Bytes of previous covers kept on disk. */
    fun diskBytes(): Long = folder.listFiles().orEmpty().sumOf { it.length() }

    /** Forgets entries once undone; their cover copies are deleted too. */
    @Synchronized fun remove(ids: Set<String>) {
        val (gone, kept) = list().partition { it.id in ids }
        gone.forEach { it.coverFile?.let { path -> File(path).delete() } }
        save(kept)
    }

    fun saveCover(id: String, bytes: ByteArray): String =
        File(folder, "$id.img").also { it.writeBytes(bytes) }.absolutePath

    private fun save(entries: List<EditBackup>) = database.putString(KEY, JSONArray(entries.map { it.json() }).toString())

    companion object {
        const val KEY = "tags.journal"
        const val LIMIT = 300
        const val MAX_DISK_BYTES = 20L * 1024 * 1024
    }
}
