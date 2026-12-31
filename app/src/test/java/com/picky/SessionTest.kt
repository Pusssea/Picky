package com.picky

import com.picky.domain.*
import com.picky.domain.Decision.*
import org.junit.Assert.*
import org.junit.Test

class SessionTest {
    private val a = Photo(1, "content://example/1", 202511, 12)
    private val b = Photo(2, "content://example/2", 202511, 14)
    private val round = Session().apply { remaining.addAll(listOf(a, b)) }

    @Test fun processedSurvivesNewRoundsAndKeepsSourceAlbumsSeparate() {
        val source = Folder("phone", "DCIM/Camera/")
        val custom = Folder("phone", "Pictures/Travel/")
        val photos = listOf(a,b,a.copy(uri = "travel", folder = custom), b.copy(uri = "camera", folder = source))
        round.apply(Step(a, KEEP, null))
        round.mark(b, FAVORITE)
        assertEquals(listOf(photos.last()), round.pending(Album(photos)).photos)
        round.rewind()
        assertTrue(round.eligible(a))
        round.mark(a, REMOVE)
        assertFalse(round.eligible(a))
        assertTrue(round.eligible(a.copy(generation = 123)))
        assertEquals(listOf(b), round.queue(FAVORITE).toList())
    }

    @Test fun allPhotosIncludesNewMonthsButSkipsEveryMarkAndCustomAlbums() {
        val fresh = b.copy(uri = "fresh", month = 202601)
        val star = b.copy(uri = "star")
        val trash = b.copy(uri = "trash")
        val custom = b.copy(uri = "custom", folder = Folder("phone", "Pictures/Travel/"))
        round.apply(Step(a, KEEP, null))
        round.mark(star, FAVORITE)
        round.mark(trash, REMOVE)
        val album = Album(listOf(a, b, fresh, star, trash, custom))
        assertEquals(listOf(fresh), round.newcomers(album))
        round.remaining.addAll(round.newcomers(album))
        assertEquals(round.pending(album).photos, round.remaining.toList())
        assertTrue(round.newcomers(album).isEmpty())
        assertEquals(b, round.remaining.first())
    }

    @Test fun undoRestoresOrderAndEarlierQueueMembership() {
        round.mark(a, FAVORITE)
        round.apply(Step(a, REMOVE, round.previous(a)))
        round.apply(Step(b, KEEP, null))
        assertEquals(listOf(a), round.queue(REMOVE).toList())
        assertTrue(round.queue(FAVORITE).isEmpty())
        round.rewind()
        round.rewind()
        assertEquals(listOf(a,b), round.remaining.toList())
        assertEquals(listOf(a), round.queue(FAVORITE).toList())
        assertTrue(round.queue(REMOVE).isEmpty())
    }

    @Test fun cancelledMarkAndReusedId() {
        round.mark(a, REMOVE)
        assertNull(round.previous(a.copy(generation = 15)))
        round.mark(a, null)
        assertNull(round.previous(a))
    }

    @Test(expected = IllegalStateException::class)
    fun rejectsStaleCard() {
        round.apply(Step(a, KEEP, null))
        round.apply(Step(a, REMOVE, null))
    }
}
