package com.picky.domain

/** One fresh Android MediaStore observation, never a claim about another gallery. */
data class MediaEntry(val key: String, val folder: Folder?, val name: String, val trashed: Boolean)

fun Photo.canRequestTrash(entry: MediaEntry?) =
    folder != null && !folder.readOnlyShare && entry != null && entry.key == key &&
        entry.folder == folder && !entry.trashed

fun confirmedInTrash(reviewed: List<String>, entries: List<MediaEntry>): List<String> {
    val trashed = entries.filter { it.trashed && it.folder?.readOnlyShare == false }
        .mapTo(hashSetOf()) { it.key }
    return reviewed.distinct().filter { it in trashed }
}
