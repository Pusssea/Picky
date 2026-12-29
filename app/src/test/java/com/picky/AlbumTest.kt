package com.picky

import com.picky.domain.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class AlbumTest {
    private val album = Album(listOf(202412, 202501, 202501, 202503, 202504)
        .mapIndexed { i, month -> Photo(i.toLong(), "test-$i", month) })

    @Test fun reverseRangeCrossesYearAndEmptyMonth() {
        val selection = MonthRange.tap(MonthRange(202503), 202412)!!
        assertEquals(4, album.count(selection))
        assertEquals(MonthRange(202501), MonthRange.tap(selection, 202501))
        assertNull(MonthRange.tap(MonthRange(202501), 202501))
        assertEquals(listOf(2024, 2025), album.years)
    }

    @Test fun shuffleVisitsEachSelectedPhotoOnce() {
        val result = album.shuffle(MonthRange(202501, 202503), Random(22))
        assertEquals(setOf(1L, 2L, 3L), result.map { it.id }.toSet())
        assertEquals(3, result.size)
        assertEquals(5, album.count(MonthRange.Everything))
    }
}
