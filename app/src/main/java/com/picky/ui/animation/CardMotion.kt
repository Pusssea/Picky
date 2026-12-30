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
import com.picky.domain.*
import com.picky.ui.gesture.DragPhysics
import com.picky.ui.gesture.MotionSpec as Spec
import com.picky.ui.gesture.SwipeRules
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max

@Stable
class CardMotion(private val scope: CoroutineScope, private val strength: Float, targets: Targets,
                 private val selection: Boolean = false, private val allowRemove: Boolean = !selection,
                 private val haptic: () -> Unit) {
    var targets by mutableStateOf(targets)
    var bounds = IntSize.Zero
    var cell: IntSize? = null
    var releaseOffset = Offset.Zero
        private set
    private var rawOffset = Offset.Zero
    var visualOffset by mutableStateOf(Offset.Zero)
        private set
    var progress by mutableFloatStateOf(0f)
        private set
    var emit by mutableStateOf<Decision?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var undoing by mutableStateOf(false)
        private set
    val angle: Float get() = DragPhysics.angle(visualOffset, bounds.width)

    var target by mutableStateOf<Folder?>(null)
        private set
    private var drag by mutableStateOf<SwipeRules?>(null)
    val dragging: Boolean get() = drag != null
    private val velocity = VelocityTracker()
    private var lastEvent = 0L
    private var goldAccent = false

    internal fun takeGoldAccent(): Boolean {
        val pending = goldAccent
        goldAccent = false
        return pending
    }

    fun begin(density: Float) {
        if (busy || bounds == IntSize.Zero) return
        busy = true
        target = null
        rawOffset = Offset.Zero
        goldAccent = false
        val area = cell ?: bounds
        drag = SwipeRules(area.width.toFloat(), area.height.toFloat(), density, strength, allowRemove = allowRemove)
        velocity.resetTracking()
    }

    fun move(change: Offset, position: Offset, time: Long) {
        val rules = drag ?: return
        velocity.addPosition(time, position)
        lastEvent = time
        rawOffset += change
        // After crossing the upward threshold, sweep horizontally between albums.
        val aiming = targets.slots.size > 1 && rules.direction == Decision.FAVORITE &&
            -rawOffset.y >= rules.verticalThreshold
        val x = if (aiming) 0f else rawOffset.x
        if (rules.move(x, rawOffset.y)) {
            goldAccent = rules.direction == Decision.FAVORITE
            haptic()
        }
        target = if (rules.direction == Decision.FAVORITE && rules.progress >= 1f)
            targets.nearest(position.x / bounds.width) else null
        if (rules.direction != Decision.FAVORITE || rules.progress < 1f) goldAccent = false
        visualOffset = DragPhysics.visual(rawOffset, rules.verticalThreshold)
        progress = rules.progress
        emit = rules.direction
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
            target = null
            goldAccent = false
            emit = null
            scope.launch { settle() }
        } else if (selection) {
            releaseOffset = visualOffset
            emit = null
            progress = 0f
            visualOffset = Offset.Zero
            busy = false
            commit(action)
        } else {
            val speedPx = DragPhysics.flightSpeed(action, rawOffset, rules.verticalThreshold, vx, vy)
            fly(action, speedPx, commit)
        }
    }

    private fun exit(action: Decision): Offset {
        val width = bounds.width * Spec.exitFactor
        val height = bounds.height * Spec.exitFactor
        return when (action) {
            Decision.FAVORITE -> Offset(visualOffset.x * Spec.crossDrift, -max(height, abs(visualOffset.y) + 1f))
            Decision.KEEP -> Offset(max(width, visualOffset.x + 1f), visualOffset.y * Spec.crossDrift)
            Decision.REMOVE -> Offset(-max(width, -visualOffset.x + 1f), visualOffset.y * Spec.crossDrift)
        }
    }

    fun choose(action: Decision, commit: (Decision) -> Unit) {
        if (busy || bounds == IntSize.Zero) return
        busy = true
        haptic()
        fly(action, 0f, commit)
    }

    private fun fly(action: Decision, speed: Float, commit: (Decision) -> Unit) {
        val from = visualOffset
        val target = exit(action)
        val start = progress
        val remaining = (target - from).getDistance()
        val duration = (1000f * remaining / max(1f, speed + remaining * DragPhysics.flightRate(action)))
            .toInt().coerceIn(Spec.minFlightMs, Spec.maxFlightMs)
        emit = action
        // Match initial slope to the outgoing velocity rather than stopping at release.
        val slope = (speed * duration / (1000f * remaining.coerceAtLeast(1f))).coerceIn(0f, 2.4f)
        val easing = CubicBezierEasing(.25f, .25f * slope, .64f, .56f)
        scope.launch {
            Animatable(0f).animateTo(1f, tween(duration, easing = easing)) {
                visualOffset = from + (target - from) * value
                progress = (start + value * Spec.liftRate).coerceAtMost(1f)
                if (value > Spec.stopEmission) emit = null
            }
            commit(action)
        }
    }

    fun undo(action: Decision, commit: () -> Unit) {
        if (busy || bounds == IntSize.Zero) return
        busy = true
        visualOffset = exit(action)
        progress = 1f
        undoing = true
        scope.launch {
            settle()
            commit()
        }
    }

    private suspend fun settle() {
        val from = visualOffset
        val start = progress
        Animatable(1f).animateTo(0f, spring(Spec.springDamping, Spec.springStiffness)) {
            visualOffset = from * value
            progress = (start * value).coerceIn(0f, 1f)
        }
        if (!undoing) busy = false
    }
}

fun Modifier.swipe(motion: CardMotion, enabled: Boolean,
                   grab: (Offset) -> Boolean = { true }, commit: (Decision) -> Unit): Modifier =
    pointerInput(motion, enabled) {
        if (!enabled) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (motion.busy || !grab(down.position)) return@awaitEachGesture
            val start = awaitTouchSlopOrCancellation(down.id) { change, beyondSlop ->
                change.consume()
                motion.begin(density)
                motion.move(beyondSlop, change.position, change.uptimeMillis)
            } ?: return@awaitEachGesture

            var pointer = start.id
            while (true) {
                val change = awaitDragOrCancellation(pointer)
                if (change == null || change.isConsumed || change.id != start.id || currentEvent.changes.size > 1) {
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
