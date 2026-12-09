package com.decktimer.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Replay
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val HOLD_MILLIS = 800L

/**
 * A reset button that only fires after being held, while a ring fills around it. A short tap calls
 * [onTap] instead, so the screen can explain the gesture.
 *
 * Screen readers get a plain click: activating a control there already takes two deliberate steps.
 */
@Composable
fun HoldToResetButton(
    description: String,
    color: Color,
    onReset: () -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val ring = remember { Animatable(0f) }
    val currentOnReset by rememberUpdatedState(onReset)
    val currentOnTap by rememberUpdatedState(onTap)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .semantics {
                role = Role.Button
                contentDescription = description
                onClick {
                    currentOnReset()
                    true
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        val ringJob = scope.launch {
                            ring.animateTo(1f, tween(HOLD_MILLIS.toInt(), easing = LinearEasing))
                        }
                        // Timed separately from the ring: with system animations turned off the ring
                        // completes at once, and a tap must still not reset the timer.
                        val holdJob = scope.launch {
                            delay(HOLD_MILLIS)
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            currentOnReset()
                        }
                        val released = tryAwaitRelease()
                        if (holdJob.isActive) {
                            holdJob.cancel()
                            if (released) currentOnTap()
                        }
                        ringJob.cancel()
                        scope.launch { ring.animateTo(0f, tween(150)) }
                    },
                )
            }
            .drawBehind {
                drawCircle(color.copy(alpha = 0.14f))
                if (ring.value > 0f) {
                    val stroke = 4.dp.toPx()
                    drawArc(
                        color = color,
                        startAngle = -90f,
                        sweepAngle = 360f * ring.value,
                        useCenter = false,
                        topLeft = Offset(stroke / 2, stroke / 2),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
            },
    ) {
        Icon(Icons.Filled.Replay, contentDescription = null, tint = color)
    }
}
