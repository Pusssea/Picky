package com.picky.ui.gesture

import androidx.compose.ui.geometry.Offset
import com.picky.domain.Decision
import kotlin.math.abs
import kotlin.math.max

/** Display coordinates only. SwipeRules and the velocity tracker always use raw input. */
internal object DragPhysics {
    private const val leftGain = .995f
    private const val rightGain = .98f
    private const val resistance = .45f
    private const val releaseSpan = .20f
    private const val crossResistance = .40f

    private fun gain(x: Float) = if (x < 0f) leftGain else rightGain

    // Integrate a quadratic loss of speed up to the threshold. Beyond it the
    // slope recovers from 1 - resistance to 1 without a position or speed step.
    fun lift(p: Float): Float {
        if (p <= 1f) return p - resistance * p * p * p / 3f
        val extra = p - 1f
        return p - resistance / 3f - resistance * extra / (1f + extra / releaseSpan)
    }

    fun liftSlope(p: Float): Float {
        if (p <= 1f) return 1f - resistance * p * p
        val divisor = 1f + (p - 1f) / releaseSpan
        return 1f - resistance / (divisor * divisor)
    }

    fun visual(raw: Offset, threshold: Float): Offset {
        val x = raw.x
        val y = raw.y
        // Continuous axis weighting avoids a snap when directional hysteresis changes.
        val horizontal = x * x / max(1f, x * x + y * y)
        val dy = if (y < 0f) -threshold * lift(-y / threshold) else y
        return Offset(x * gain(x), dy * (1f - crossResistance * horizontal))
    }

    fun angle(offset: Offset, width: Int): Float {
        val x = offset.x
        val dominance = (1f - abs(offset.y) / max(1f, abs(x))).coerceIn(0f, 1f)
        val turn = (x / max(1f, width * MotionSpec.tiltReach)).coerceIn(-1f, 1f)
        return turn * MotionSpec.rotation * dominance
    }

    fun flightSpeed(action: Decision, raw: Offset, threshold: Float, vx: Float, vy: Float) =
        when (action) {
            Decision.REMOVE -> (-vx).coerceAtLeast(0f) * leftGain
            Decision.KEEP -> vx.coerceAtLeast(0f) * rightGain
            Decision.FAVORITE -> (-vy).coerceAtLeast(0f) * liftSlope(-raw.y / threshold)
        }

    fun flightRate(action: Decision) = when (action) {
        Decision.REMOVE -> 4.05f
        Decision.KEEP -> 3.75f
        Decision.FAVORITE -> 4.5f
    }
}
