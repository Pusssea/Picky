package com.picky.ui.animation

import androidx.compose.animation.core.*
import androidx.compose.foundation.gestures.awaitDragOrCancellation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.IntSize
import com.picky.domain.Decision
import com.picky.ui.gesture.MotionSpec as Spec
import com.picky.ui.gesture.SwipeRules
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max

@Stable
class CardMotion(private val scope: CoroutineScope, private val haptic: () -> Unit) {
    var bounds = IntSize.Zero
    var offset by mutableStateOf(Offset.Zero)
        private set
    var progress by mutableFloatStateOf(0f)
        private set
    var emit by mutableStateOf<Decision?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var undoing by mutableStateOf(false)
        private set
    private var horizontal by mutableStateOf(false)
    val angle: Float get() = if (!horizontal) 0f else
        (offset.x / max(1f, bounds.width * Spec.tiltReach)).coerceIn(-1f, 1f) * Spec.rotation

    private var drag: SwipeRules? = null
    val dragging: Boolean get() = drag != null
    private val velocity = VelocityTracker()
    private var lastEvent = 0L

    fun begin(density: Float) {
        if (busy || bounds == IntSize.Zero) return
        busy = true
        drag = SwipeRules(bounds.width.toFloat(), bounds.height.toFloat(), density)
        velocity.resetTracking()
    }

    fun move(change: Offset, position: Offset, time: Long) {
        val rules = drag ?: return
        velocity.addPosition(time, position)
        lastEvent = time
        offset += change
        if (rules.move(offset.x, offset.y)) haptic()
        progress = rules.progress
        emit = rules.direction
        horizontal = emit == Decision.REMOVE || emit == Decision.KEEP
    }

    fun end(cancelled: Boolean, commit: (Decision) -> Unit) {
        val rules = drag ?: return
        drag = null
        val speed = velocity.calculateVelocity()
        val recent = android.os.SystemClock.uptimeMillis() - lastEvent < Spec.speedWindowMs
        val vx = if (recent) speed.x else 0f
        val vy = if (recent) speed.y else 0f
        val action = if (cancelled) null else rules.release(vx, vy)
        if (action == null) {
            emit = null
            scope.launch { settle() }
        } else fly(action, when (action) {
            Decision.KEEP -> vx.coerceAtLeast(0f)
            Decision.REMOVE -> (-vx).coerceAtLeast(0f)
            Decision.FAVORITE -> (-vy).coerceAtLeast(0f)
        }, commit)
    }

    private fun exit(action: Decision): Offset {
        val width = bounds.width * Spec.exitFactor
        val height = bounds.height * Spec.exitFactor
        return when (action) {
            Decision.FAVORITE -> Offset(offset.x * Spec.crossDrift, -max(height, abs(offset.y) + 1f))
            Decision.KEEP -> Offset(max(width, offset.x + 1f), offset.y * Spec.crossDrift)
            Decision.REMOVE -> Offset(-max(width, -offset.x + 1f), offset.y * Spec.crossDrift)
        }
    }

    fun choose(action: Decision, commit: (Decision) -> Unit) {
        if (busy || bounds == IntSize.Zero) return
        busy = true
        haptic()
        fly(action, 0f, commit)
    }

    private fun fly(action: Decision, speed: Float, commit: (Decision) -> Unit) {
        val from = offset
        val target = exit(action)
        val start = progress
        val remaining = (target - from).getDistance()
        val duration = (1000f * remaining / max(1f, speed + remaining * 3.7f))
            .toInt().coerceIn(Spec.minFlightMs, Spec.maxFlightMs)
        horizontal = action != Decision.FAVORITE
        emit = action
        // Match initial slope to the outgoing velocity rather than stopping at release.
        val slope = (speed * duration / (1000f * remaining.coerceAtLeast(1f))).coerceIn(0f, 2.4f)
        val easing = CubicBezierEasing(.25f, .25f * slope, .64f, .56f)
        scope.launch {
            Animatable(0f).animateTo(1f, tween(duration, easing = easing)) {
                offset = from + (target - from) * value
                progress = (start + value * Spec.liftRate).coerceAtMost(1f)
                if (value > Spec.stopEmission) emit = null
            }
            commit(action)
        }
    }

    fun undo(action: Decision, commit: () -> Unit) {
        if (busy || bounds == IntSize.Zero) return
        busy = true
        horizontal = action != Decision.FAVORITE
        offset = exit(action)
        progress = 1f
        undoing = true
        scope.launch {
            settle()
            commit()
        }
    }

    private suspend fun settle() {
        val from = offset
        val start = progress
        Animatable(1f).animateTo(0f, spring(Spec.springDamping, Spec.springStiffness)) {
            offset = from * value
            progress = (start * value).coerceIn(0f, 1f)
        }
        if (!undoing) busy = false
    }
}

fun Modifier.swipe(motion: CardMotion, enabled: Boolean, commit: (Decision) -> Unit): Modifier =
    pointerInput(motion, enabled) {
        if (!enabled) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val start = awaitTouchSlopOrCancellation(down.id) { change, beyondSlop ->
                change.consume()
                motion.begin(density)
                motion.move(beyondSlop, change.position, change.uptimeMillis)
            } ?: return@awaitEachGesture

            var pointer = start.id
            while (true) {
                val change = awaitDragOrCancellation(pointer)
                if (change == null) {
                    motion.end(true, commit)
                    break
                }
                // UP can carry the final part of a drag even when MOVE events are sparse.
                // Apply only the remaining delta, preserving slop and pointer handoffs.
                val delta = change.positionChange()
                if (delta != Offset.Zero) {
                    motion.move(delta, change.position, change.uptimeMillis)
                }
                if (!change.pressed) {
                    motion.end(false, commit)
                    break
                }
                change.consume()
                pointer = change.id
            }
        }
    }
