package com.picky.domain

// Volume-specific URI plus generation avoids matching a reused numeric ID after a rescan.
val Photo.key: String get() = "$uri#$generation"

data class Step(val photo: Photo, val direction: Decision, val before: Decision?, val transfer: Transfer? = null) {
    val mark get() = if (transfer == null) direction else Decision.KEEP
}
data class Mark(val photo: Photo, val kind: Decision)

/** Only authorized photos are present in this projection. Hidden rows stay on disk. */
class Session {
    val remaining = ArrayDeque<Photo>()
    val history = ArrayDeque<Step>()
    private val processed = hashSetOf<String>()
    fun eligible(photo: Photo) = photo.folder?.organized != true && photo.key !in processed
    fun pending(album: Album) = Album(album.photos.filter(::eligible))

    private val marks = mapOf(
        Decision.REMOVE to linkedMapOf<String, Photo>(),
        Decision.FAVORITE to linkedMapOf()
    )
    fun queue(kind: Decision): Collection<Photo> = marks.getValue(kind).values
    fun previous(photo: Photo) = marks.entries.firstOrNull { it.value.containsKey(photo.key) }?.key

    fun mark(photo: Photo, kind: Decision?) {
        if (kind == null) processed.remove(photo.key) else processed.add(photo.key)
        marks.values.forEach { it.remove(photo.key) }
        if (kind != null && kind != Decision.KEEP) marks.getValue(kind)[photo.key] = photo
    }

    fun apply(step: Step) {
        check(remaining.first() == step.photo)
        remaining.removeFirst()
        history.addLast(step)
        mark(step.photo, step.mark)
    }

    fun rewind() {
        val last = history.removeLast()
        remaining.addFirst(last.photo)
        mark(last.photo, last.before)
    }
}
