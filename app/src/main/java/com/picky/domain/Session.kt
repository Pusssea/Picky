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
    val clusters = mutableMapOf<String, Int>()
    private val groupSizes = mutableMapOf<Int, Int>()
    val pk get() = clusters.isNotEmpty()
    val matches = ArrayDeque<List<Photo>>()
    val completedGroups = mutableSetOf<Int>()

    fun restoreGroups() {
        if (!pk) return
        lastCluster = clusters.values.maxOrNull() ?: 0
        clusters.values.groupingBy { it }.eachCountTo(groupSizes)
        val groups = remaining.groupBy { clusters.getValue(it.key) }
        remaining.clear()
        for ((id, group) in groups) {
            // A partial group must not commit a second winner after access is restored.
            if (group.size in 2..9 && group.size == groupSizes[id]) {
                matches.add(group)
                remaining.addAll(group)
            }
        }
        history.mapNotNullTo(completedGroups) { clusters[it.photo.key] }
    }

    private var lastCluster = 0
    val nextCluster get() = lastCluster + 1

    // A refresh only appends newcomers. Hidden photos retain their saved position on disk.
    fun newcomers(album: Album): List<Photo> {
        val queued = remaining.mapTo(hashSetOf()) { it.key }
        return album.photos.filter { eligible(it) && queued.add(it.key) }.shuffled()
    }

    fun candidates(album: Album) = album.photos.filter { eligible(it) && it.key !in clusters }

    fun appendGroups(groups: List<List<Photo>>) {
        if (!pk) {
            remaining.clear()
            history.clear()
        }
        for (group in groups) {
            val id = ++lastCluster
            groupSizes[id] = group.size
            for (photo in group) clusters[photo.key] = id
            matches.addLast(group)
            remaining.addAll(group)
        }
    }

    fun lastSteps(): List<Step> {
        val last = history.lastOrNull() ?: return emptyList()
        val cluster = clusters[last.photo.key]
        val steps = if (cluster == null) listOf(last) else
            history.takeLastWhile { clusters[it.photo.key] == cluster }
        if (cluster != null && (steps.size < 2 || steps.size != groupSizes[cluster])) return emptyList()
        // Explicit recovery or filing in review must win over old history.
        return steps.takeIf { list -> list.all { (previous(it.photo) ?: Decision.KEEP) == it.mark } }.orEmpty()
    }

    fun matchSteps(group: List<Photo>, winner: Photo, decision: Decision, target: Folder?): List<Step> {
        require(group == matches.firstOrNull() && winner in group)
        require(group.size in 2..9 && group.all(::eligible) && group.distinctBy { it.key }.size == group.size)
        val transfer = target?.let {
            require(decision == Decision.FAVORITE && it.accepts(winner.folder))
            Transfer(requireNotNull(winner.folder).path, it.path)
        }
        return group.filterNot { it == winner }.map { Step(it, Decision.REMOVE, null) } +
            Step(winner, decision, null, transfer)
    }

    fun applyMatch(steps: List<Step>) {
        val current = matches.first()
        check(current.size == steps.size && current.map { it.key }.toSet() == steps.map { it.photo.key }.toSet())
        completedGroups.add(clusters.getValue(current.first().key))
        matches.removeFirst()
        repeat(current.size) { remaining.removeFirst() }
        for (step in steps) {
            history.addLast(step)
            mark(step.photo, step.mark)
        }
    }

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
