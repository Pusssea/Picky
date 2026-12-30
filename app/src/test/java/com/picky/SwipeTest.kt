package com.picky

import com.picky.domain.Decision.*
import com.picky.ui.gesture.SwipeRules
import org.junit.Assert.*
import org.junit.Test

class SwipeTest {
    @Test fun strengthChangesBothAxesAndFling() {
        val light = SwipeRules(1000f, 1500f, 2f, .6f)
        val firm = SwipeRules(1000f, 1500f, 2f, 1.5f)
        light.move(200f, 0f)
        firm.move(200f, 0f)
        assertEquals(KEEP, light.release(0f, 0f))
        assertNull(firm.release(2400f, 0f))
        light.move(0f, -300f)
        firm.move(0f, -300f)
        assertEquals(FAVORITE, light.release(0f, 0f))
        assertNull(firm.release(0f, 0f))
    }

    private val swipe = SwipeRules(1000f, 1500f, 2f)

    @Test fun thresholdAndHapticsAreIndependentOfCommit() {
        assertFalse(swipe.move(-279f, 5f))
        assertTrue(swipe.move(-280f, 2f))
        assertEquals(REMOVE, swipe.release(0f, 0f))
        swipe.move(-240f, 5f)
        assertFalse(swipe.move(-300f, 5f))
        swipe.move(-15f, 0f)
        assertNull(swipe.release(-8000f, 0f))
    }

    @Test fun axisHasHysteresisButCanChange() {
        swipe.move(80f, -40f)
        swipe.move(300f, -325f)
        assertEquals(KEEP, swipe.release(0f, 0f))
        swipe.move(260f, -350f)
        assertEquals(FAVORITE, swipe.release(0f, 0f))
        swipe.move(240f, 600f)
        assertNull(swipe.release(0f, 4000f))
        assertEquals(0f, swipe.progress)
    }

    @Test fun flingNeedsAlignedSpeedAndDistance() {
        swipe.move(100f, 15f)
        assertNull(swipe.release(-3000f, 0f))
        assertNull(swipe.release(3000f, 3100f))
        assertEquals(KEEP, swipe.release(3000f, 0f))
        swipe.move(0f, -100f)
        assertNull(swipe.release(0f, -5000f))
        swipe.move(0f, -120f)
        assertEquals(FAVORITE, swipe.release(0f, -5000f))
    }

    @Test fun lastSampleCanCompleteOrReverseASparseDrag() {
        val rules = SwipeRules(720f, 1040f, 2f)
        assertFalse(rules.move(-197.4f, -12.1f))
        assertNull(rules.release(0f, 0f))
        assertTrue(rules.move(-310f, -19.1f))
        assertEquals(REMOVE, rules.release(0f, 0f))
        assertFalse(rules.move(4f, 0f))
        assertNull(rules.release(0f, 0f))
    }

    @Test fun leftDoesNotSelectOrStarInRecovery() {
        val pick = SwipeRules(220f, 360f, 2f, allowRemove = false)
        assertFalse(pick.move(-190f, -100f))
        assertNull(pick.release(-4000f, -2000f))
        assertTrue(pick.move(70f, 0f))
        assertEquals(KEEP, pick.release(0f, 0f))
        pick.move(3f, -90f)
        assertEquals(FAVORITE, pick.release(0f, 0f))
        pick.move(1f, 90f)
        assertNull(pick.release(0f, 0f))
    }

    @Test fun pkCanReverseFromRemoveToKeepAndCancelBelowThreshold() {
        val pk = SwipeRules(300f, 400f, 2f, allowRemove = true)
        assertTrue(pk.move(-100f, 6f))
        assertEquals(REMOVE, pk.release(0f, 0f))
        pk.move(-40f, 0f)
        assertNull(pk.release(0f, 0f))
        assertFalse(pk.move(110f, 4f))
        assertEquals(KEEP, pk.release(0f, 0f))
    }
}
