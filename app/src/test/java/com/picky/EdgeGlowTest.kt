package com.picky

import com.picky.domain.Decision.*
import com.picky.ui.animation.DustPool
import com.picky.ui.animation.EdgeGlow
import org.junit.Assert.*
import org.junit.Test

class EdgeGlowTest {
    @Test fun densityControlsBirthsAndZeroAlsoSuppressesAccent() {
        val counts = listOf(0f, .5f, 1f, 1.5f).map {
            val pool = DustPool(it)
            pool.frame(80f, FAVORITE, 1f, true)
            pool.liveCount(FAVORITE)
        }
        assertEquals(0, counts.first())
        assertTrue(counts.zipWithNext().all { (a, b) -> b > a })
    }

    @Test fun onlyTheApproachingEdgeLightsUp() {
        val glow = EdgeGlow()
        glow.frame(16f, REMOVE, .7f)
        assertFalse(glow.visible)
        glow.frame(16f, REMOVE, .9f)
        assertEquals(.5f, glow[REMOVE], .001f)
        glow.frame(16f, REMOVE, 1f)
        assertEquals(1f, glow[REMOVE], .001f)
        assertEquals(0f, glow[FAVORITE], .001f)
        assertEquals(0f, glow[KEEP], .001f)
    }

    @Test fun reversalAndReleaseFadeWithoutRelighting() {
        val glow = EdgeGlow()
        glow.frame(16f, KEEP, 1f)
        glow.frame(50f, FAVORITE, 1f)
        assertTrue(glow[KEEP] in 0.1f..0.9f)
        assertEquals(1f, glow[FAVORITE], .001f)
        glow.frame(120f, FAVORITE, .2f)
        assertEquals(0f, glow[KEEP], .001f)
        glow.frame(160f, null, 1f)
        assertFalse(glow.visible)
    }

    @Test fun equalElapsedTimeGivesEqualBirthsAndOldEdgesFadeIndependently() {
        val slow = DustPool()
        val fast = DustPool()
        repeat(6) { slow.frame(16f, REMOVE, 1f) }
        repeat(12) { fast.frame(8f, REMOVE, 1f) }
        val red = slow.liveCount(REMOVE)
        assertTrue(red > 0)
        assertEquals(red, fast.liveCount(REMOVE))
        slow.frame(32f, KEEP, 1f)
        slow.frame(32f, FAVORITE, 1f)
        assertEquals(red, slow.liveCount(REMOVE))
        assertTrue(slow.liveCount(KEEP) > 0 && slow.liveCount(FAVORITE) > 0)
        repeat(9) { slow.frame(80f, null, 0f) }
        assertFalse(slow.alive)
        slow.frame(16f, FAVORITE, 1f)
        assertTrue(slow.alive)
    }

    @Test fun oneAccentSharesTheRawThresholdEventAndDoesNotGrowThePool() {
        val rules = com.picky.ui.gesture.SwipeRules(720f, 1040f, 2f)
        val pool = DustPool()
        val plain = DustPool()
        for (y in listOf(-220f, -240f, -270f, -160f, -250f)) {
            val crossed = rules.move(0f, y)
            pool.frame(16f, rules.direction, rules.progress, crossed)
            plain.frame(16f, rules.direction, rules.progress)
        }
        assertEquals(5, pool.liveCount(FAVORITE) - plain.liveCount(FAVORITE))
        repeat(100) {
            pool.frame(16f, FAVORITE, 1f)
            assertTrue(pool.liveCount(FAVORITE) <= com.picky.ui.gesture.MotionSpec.dustCount)
        }
    }
}
