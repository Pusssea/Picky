package com.picky.ui.gesture

import com.picky.domain.Decision
import kotlin.math.abs

object MotionSpec {
    const val horizontal = .28f
    const val vertical = .23f
    const val axisSwitch = 1.24f
    const val flingDp = 1050f
    const val minFlingDp = 36f
    const val minFlingFraction = .32f
    const val rotation = 8f
    const val minFlightMs = 180
    const val maxFlightMs = 275
    const val springDamping = .79f
    const val springStiffness = 430f
    const val tiltReach = .72f
    const val speedWindowMs = 100L
    const val crossDrift = 1.15f
    const val stopEmission = .58f
    const val liftRate = 3f
    const val exitFactor = 1.32f
    const val dustMinCount = 10
    const val dustCount = 84
    const val glowStart = .80f
    const val glowFadeMs = 150f
}

/** One instance per pointer sequence. Axis hysteresis survives a brief diagonal wobble. */
class SwipeRules(width: Float, height: Float, private val density: Float, private val strength: Float = 1f,
                 private val allowRemove: Boolean = true) {
    private val horizontal = width * MotionSpec.horizontal * strength
    internal val verticalThreshold = height * MotionSpec.vertical * strength
    private var alongX: Boolean? = null
    private var vibrated = false
    var direction: Decision? = null
        private set
    var progress = 0f
        private set
    private var distance = 0f

    fun move(x: Float, y: Float): Boolean {
        val ax = abs(x)
        val ay = abs(y)
        alongX = when {
            ax > ay * MotionSpec.axisSwitch -> true
            ay > ax * MotionSpec.axisSwitch -> false
            else -> alongX ?: (ax >= ay)
        }
        direction = when {
            alongX == true && x < 0 && allowRemove -> Decision.REMOVE
            alongX == true && x > 0 -> Decision.KEEP
            alongX == false && y < 0 -> Decision.FAVORITE
            else -> null
        }
        distance = if (alongX == true) ax else ay
        val threshold = if (alongX == true) horizontal else verticalThreshold
        progress = if (direction == null) 0f else (distance / threshold).coerceIn(0f, 1f)
        if (progress < 1f || vibrated) return false
        vibrated = true
        return true
    }

    fun release(vx: Float, vy: Float): Decision? {
        val speed = when (direction) {
            Decision.REMOVE -> -vx
            Decision.KEEP -> vx
            Decision.FAVORITE -> -vy
            null -> return null
        }
        val cross = if (alongX == true) abs(vy) else abs(vx)
        val fling = speed > MotionSpec.flingDp * density * strength && speed > cross &&
            distance >= MotionSpec.minFlingDp * density * strength && progress >= MotionSpec.minFlingFraction
        return direction.takeIf { progress >= 1f || fling }
    }
}
