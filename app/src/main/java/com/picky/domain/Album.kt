package com.picky.domain

import kotlin.random.Random

fun Set<Int>.toggleMonth(month: Int): Set<Int> =
    if (month in this) this - month else this + month

class Album(val photos: List<Photo>, created: Set<Folder> = emptySet()) {
    val folders = photos.filter { it.folder != null }.groupBy { it.folder!! }
        .toSortedMap(compareBy({ it.name.lowercase() }, { it.id }))
        .apply {
            for (folder in created) {
                if (folder.suggested && keys.none { it.id.equals(folder.id, ignoreCase = true) }) {
                    put(folder, emptyList())
                }
            }
        }
    val destinations = folders.keys.filter { it.suggested }
    val months = photos.groupBy { it.month }
    val years = months.keys.map { it / 100 }.distinct().sorted()
    fun count(range: Set<Int>) =
        months.entries.sumOf { if (it.key in range) it.value.size else 0 }

    fun shuffle(range: Set<Int>, random: Random = Random.Default) =
        photos.filter { it.month in range }.shuffled(random)
}
