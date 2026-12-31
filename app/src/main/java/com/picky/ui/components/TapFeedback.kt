package com.picky.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role

// Keep Material's ripple and let the control decide when a click is accepted.
// A disabled button, a cancelled press or a drag never triggers this tick.
@Composable
internal fun withTap(action: () -> Unit): () -> Unit {
    val view = LocalView.current
    return {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        action()
    }
}

@Composable
internal fun Modifier.tapTarget(
    enabled: Boolean = true, onClickLabel: String? = null, role: Role? = null, onClick: () -> Unit
): Modifier = clickable(enabled, onClickLabel, role, withTap(onClick))

@Composable
internal fun Modifier.toggleTarget(
    value: Boolean, enabled: Boolean = true, role: Role, change: (Boolean) -> Unit
): Modifier {
    val view = LocalView.current
    return toggleable(value, enabled, role) {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        change(it)
    }
}
