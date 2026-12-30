package com.picky

import com.picky.domain.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class AlbumTest {
    private val album = Album(listOf(202412, 202501, 202501, 202503, 202504)
        .mapIndexed { i, month -> Photo(i.toLong(), "test-$i", month) })

    @Test fun independentTapsAcrossYears() {
        val selection = setOf(202503).toggleMonth(202412)
        assertEquals(2, album.count(selection))
        assertEquals(setOf(202412), selection.toggleMonth(202503))
        assertTrue(selection.toggleMonth(202503).toggleMonth(202412).isEmpty())
        assertEquals(listOf(2024, 2025), album.years)
    }

    @Test fun shuffleVisitsEachSelectedPhotoOnce() {
        val result = album.shuffle(setOf(202501, 202503), Random(22))
        assertEquals(setOf(1L, 2L, 3L), result.map { it.id }.toSet())
        assertEquals(3, result.size)
        assertEquals(5, album.count(album.months.keys))
    }
}
