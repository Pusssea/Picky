package com.picky.domain

import kotlin.random.Random

data class MonthRange(val start: Int, val end: Int = start, val all: Boolean = false) {
    operator fun contains(month: Int) = all || month in start..end

    companion object {
        val Everything = MonthRange(0, 0, true)

        fun tap(previous: MonthRange?, month: Int): MonthRange? = when {
            previous == null || previous.all || previous.start != previous.end -> MonthRange(month)
            month == previous.start -> null
            else -> MonthRange(minOf(month, previous.start), maxOf(month, previous.start))
        }
    }
}

class Album(val photos: List<Photo>) {
    val months = photos.groupBy { it.month }
    val years = months.keys.map { it / 100 }.distinct().sorted()
    fun count(range: MonthRange?) = if (range == null) 0 else
        months.entries.sumOf { if (it.key in range) it.value.size else 0 }

    fun shuffle(range: MonthRange, random: Random = Random.Default) =
        photos.filter { it.month in range }.shuffled(random)
}
