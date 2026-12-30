package com.picky.domain

data class Folder(val volume: String, val path: String) {
    val id = "$volume:$path"
    val name = path.trimEnd('/').substringAfterLast('/')
    val movable = path.substringBefore('/').lowercase() in setOf("pictures", "dcim") &&
        path.endsWith('/') && path.split('/').none { it == ".." || it == "." }

    fun accepts(source: Folder?) = source != null && source.movable && movable &&
        source.volume == volume && !source.path.equals(path, ignoreCase = true)
}

data class Transfer(val from: String, val to: String) {
    fun reverse() = Transfer(to, from)
}

/** Keep the centre reserved for temporary stars, even with an odd number of folders. */
class Targets(folders: List<Folder>) {
    private val side = (folders.size + 1) / 2
    val slots = folders.take(side) + listOf<Folder?>(null) + folders.drop(side)
    val units = 2 * side + 1
    fun weight(index: Int) = if (index == side) 1 + units - slots.size else 1
    fun nearest(fraction: Float): Folder? {
        var x = fraction.coerceIn(0f, 1f) * units
        slots.forEachIndexed { index, folder ->
            x -= weight(index)
            if (x < 0f) return folder
        }
        return slots.last()
    }
}
