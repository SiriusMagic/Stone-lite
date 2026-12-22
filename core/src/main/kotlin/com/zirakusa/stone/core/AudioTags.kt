package com.zirakusa.stone.core

/**
 * «Editar etiquetas» of a song (owner's decision, 1.0.0): the fields Stone Lite writes inside MP3, M4A, FLAC and OGG
 * files, in place, without touching the audio. Pure: validation, which fields changed and what «Deshacer» restores.
 * The file is written by the app (jaudiotagger) only after Android, or the person, confirmed the change.
 */
enum class TagField(val key: String) {
    TITLE("title"), ARTIST("artist"), ALBUM("album"), ALBUM_ARTIST("albumArtist"), GENRE("genre"), YEAR("year"),
    TRACK("track");

    companion object {
        fun fromKey(key: String): TagField? = entries.firstOrNull { it.key == key }
    }
}

/** The editable fields of one file; an empty text means «no value» (the field is removed from the file). */
data class AudioTags(val values: Map<TagField, String> = emptyMap()) {
    operator fun get(field: TagField): String = values[field].orEmpty()
    fun with(field: TagField, value: String) = AudioTags(values + (field to value))

    /** Trimmed, control characters out, so a copied text never writes invisible bytes into the file. */
    fun normalized() = AudioTags(TagField.entries.associateWith { field ->
        get(field).filterNot { it.isISOControl() }.trim()
    })

    /** Stable text form (key → value) for the undo journal. */
    fun toMap(): Map<String, String> = TagField.entries.associate { it.key to get(it) }

    companion object {
        fun fromMap(map: Map<String, String>) =
            AudioTags(map.mapNotNull { (k, v) -> TagField.fromKey(k)?.let { it to v } }.toMap())
    }
}

object AudioTagRules {
    /** Formats whose tags are rewritten in place. Others (WAV, Opus, video) are not offered. */
    val editableExtensions = setOf("mp3", "m4a", "flac", "ogg")
    const val MAX_LENGTH = 250

    enum class Problem { REQUIRED, TOO_LONG, YEAR, TRACK }

    fun canEdit(extension: String) = extension.lowercase().removePrefix(".") in editableExtensions

    /**
     * What is wrong with each field, empty when the tags can be saved. The title is required; the year is four
     * digits (1000–2999); the track is a number from 1 to 999, optionally «n/total» with total ≥ n.
     */
    fun problems(tags: AudioTags): Map<TagField, Problem> {
        val t = tags.normalized()
        return buildMap {
            TagField.entries.forEach { field -> if (t[field].length > MAX_LENGTH) put(field, Problem.TOO_LONG) }
            if (t[TagField.TITLE].isEmpty()) put(TagField.TITLE, Problem.REQUIRED)
            val year = t[TagField.YEAR]
            if (year.isNotEmpty() && !(year.length == 4 && year.all(Char::isDigit) && year.toInt() in 1000..2999))
                put(TagField.YEAR, Problem.YEAR)
            if (!validTrack(t[TagField.TRACK])) put(TagField.TRACK, Problem.TRACK)
        }
    }

    private fun validTrack(value: String): Boolean {
        if (value.isEmpty()) return true
        val parts = value.split('/')
        if (parts.size > 2 || parts.any { p -> p.isEmpty() || p.length > 3 || !p.all(Char::isDigit) }) return false
        val number = parts[0].toInt()
        val total = parts.getOrNull(1)?.toInt()
        return number in 1..999 && (total == null || total >= number)
    }

    /** The track number alone and the total, as tag libraries keep them apart («3/12» → 3 and 12). */
    fun splitTrack(value: String): Pair<String, String> {
        val parts = value.trim().split('/')
        return parts[0].trim() to parts.getOrNull(1)?.trim().orEmpty()
    }

    fun changed(before: AudioTags, after: AudioTags): Set<TagField> {
        val b = before.normalized(); val a = after.normalized()
        return TagField.entries.filterTo(mutableSetOf()) { b[it] != a[it] }
    }

    /**
     * What «Deshacer» writes back: the previous value of every field the edit changed, and nothing else, so an undo
     * never overwrites a field the person did not touch.
     */
    fun undo(before: AudioTags, after: AudioTags): AudioTags =
        AudioTags(changed(before, after).associateWith { before.normalized()[it] })
}
