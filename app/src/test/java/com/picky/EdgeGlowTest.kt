package com.picky

import com.picky.domain.Decision.*
import com.picky.ui.animation.DustPool
import com.picky.ui.animation.EdgeGlow
import org.junit.Assert.*
import org.junit.Test

class EdgeGlowTest {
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
}
