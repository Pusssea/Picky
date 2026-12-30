package com.picky

import com.picky.domain.*
import org.junit.Assert.*
import org.junit.Test

class SimilarTest {
    private val photos = List(22) { Photo(it.toLong(), "test-$it", 202501) }
    private fun sample(shade: Int, aspect: Float = 1f) =
        Signature(IntArray(72) { (shade + it % 9 * 4) * 0x010101 }, aspect)

    @Test fun pairsSimilarImagesButDoesNotFillGroupsWithUnrelatedPhotos() {
        val groups = SimilarGroups()
        groups.add(photos[0], sample(70))
        groups.add(photos[1], sample(153))
        groups.add(photos[2], sample(75))
        groups.add(photos[3], sample(70, 2f))
        assertEquals(listOf(listOf(photos[0], photos[2])), groups.result())
    }

    @Test fun boundedDisjointGroups() {
        val groups = SimilarGroups()
        photos.forEach { groups.add(it, sample(70)) }
        assertEquals(listOf(9,9,4), groups.result().map { it.size })
        assertEquals(photos, groups.result().flatten())
    }

    @Test fun winnerIsLastForUndoAndOnlyLosersAreQueued() {
        val session = Session()
        val group = photos.take(3)
        session.matches.add(group)
        val result = session.matchSteps(group, photos[1], Decision.KEEP, null)
        assertEquals(listOf(Decision.REMOVE, Decision.REMOVE, Decision.KEEP), result.map { it.direction })
        assertEquals(photos[1], result.last().photo)
    }

    @Test(expected = IllegalArgumentException::class)
    fun protectedStarCannotLose() {
        val session = Session()
        val group = photos.take(3)
        session.matches.add(group)
        session.mark(group[1], Decision.FAVORITE)
        session.matchSteps(group, group[0], Decision.KEEP, null)
    }

    @Test fun hiddenPeersDoNotMakeAPhotoLoseByDefault() {
        val session = Session()
        session.clusters[photos.first().key] = 1
        session.remaining.add(photos.first())
        session.restoreGroups()
        assertTrue(session.matches.isEmpty())
        assertTrue(session.eligible(photos.first()))
    }

    @Test fun onlyCompleteGroupsCanCommitAndManualRescueDisablesGroupUndo() {
        val session = Session()
        photos.take(6).forEachIndexed { i, p -> session.clusters[p.key] = i / 3 + 1 }
        session.remaining.addAll(photos.take(5))
        session.restoreGroups()
        val group = photos.take(3)
        assertEquals(listOf(group), session.matches.toList())
        val steps = session.matchSteps(group, group[1], Decision.FAVORITE, null)
        session.applyMatch(steps)
        assertEquals(steps, session.lastSteps())
        assertEquals(listOf(group[1]), session.queue(Decision.FAVORITE).toList())
        assertEquals(2, session.queue(Decision.REMOVE).size)
        assertTrue(session.remaining.isEmpty())
        assertEquals(photos.drop(3), session.pending(Album(photos)).photos)
        session.mark(group[0], Decision.FAVORITE)
        assertTrue(session.lastSteps().isEmpty())
        assertFalse(session.eligible(group[0]))
    }

    @Test fun publishedGroupsStayFixedWhileSingletonsCanMatchLater() {
        val matcher = SimilarGroups()
        matcher.add(photos[0], sample(70))
        matcher.add(photos[1], sample(73))
        matcher.add(photos[2], sample(155))
        val first = matcher.drain()
        matcher.add(photos[3], sample(70))
        matcher.add(photos[4], sample(155))
        assertEquals(listOf(photos.take(2)), first)
        assertEquals(listOf(listOf(photos[2], photos[4])), matcher.drain())
        assertTrue(matcher.drain().isEmpty())
    }

    @Test fun allRemovedIsOneUndoableDecisionEvenAsLaterBatchesArrive() {
        val s = Session()
        val group = photos.take(3)
        s.appendGroups(listOf(group))
        val steps = s.matchSteps(group, group[1], Decision.REMOVE, null)
        s.applyMatch(steps)
        s.appendGroups(listOf(photos.slice(3..5)))
        assertEquals(group.toSet(), s.queue(Decision.REMOVE).toSet())
        assertEquals(steps, s.lastSteps())
        assertEquals(photos.slice(3..5), s.matches.first())
        assertEquals(photos.drop(6), s.candidates(Album(photos)))
        s.mark(group[2], Decision.FAVORITE)
        assertTrue(s.lastSteps().isEmpty())
    }

    @Test fun restoredRoundAppendsAfterHiddenGroupsWithoutMixingTheirPhotos() {
        val s = Session()
        photos.take(3).forEach { s.clusters[it.key] = 8 }
        s.remaining.addAll(photos.take(2))
        s.restoreGroups()
        assertEquals(9, s.nextCluster)
        assertEquals(photos.drop(3), s.candidates(Album(photos)))
        s.appendGroups(listOf(photos.slice(3..5)))
        assertEquals(9, s.clusters[photos[4].key])
        assertEquals(1, s.matches.size)
    }

    @Test fun recoveredGroupCannotBeRemovedAgainOrPartlyUndone() {
        val group = photos.take(3)
        val s = Session()
        s.appendGroups(listOf(group))
        s.applyMatch(s.matchSteps(group, group.first(), Decision.REMOVE, null))
        assertTrue(runCatching { s.matchSteps(group, group.first(), Decision.REMOVE, null) }.isFailure)
        val partial = Session()
        partial.clusters.putAll(s.clusters)
        s.history.take(2).forEach {
            partial.history.add(it)
            partial.mark(it.photo, it.mark)
        }
        partial.restoreGroups()
        assertTrue(partial.lastSteps().isEmpty())
        assertEquals(2, partial.queue(Decision.REMOVE).size)
    }
}
