package com.decktimer.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.decktimer.app.R
import com.decktimer.app.ui.components.CountdownText
import com.decktimer.app.ui.components.EdgeProgressBar
import com.decktimer.app.ui.components.HoldToResetButton
import com.decktimer.app.ui.components.TimeOfDayClock
import com.decktimer.app.ui.theme.DeckTimerTheme
import com.decktimer.app.ui.theme.pacingColors
import com.decktimer.app.viewmodel.CornerClock
import com.decktimer.app.viewmodel.PacingPhase
import com.decktimer.app.viewmodel.RunState
import com.decktimer.app.viewmodel.TimerState
import com.decktimer.app.viewmodel.formatClock
import kotlinx.coroutines.delay

private const val HINT_MILLIS = 2500L

@Composable
fun TimerScreen(
    timer: TimerState,
    trueBlack: Boolean,
    countUp: Boolean,
    cornerClock: CornerClock,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onAddMinute: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = pacingColors(timer, trueBlack)
    // Overtime changes look every second, so it needs a quicker fade than a one-off phase change.
    val fade = tween<Color>(if (timer.isOvertime) 250 else 800)
    val background by animateColorAsState(colors.background, fade, label = "background")
    val content by animateColorAsState(colors.content, fade, label = "content")

    // Counts requests rather than storing a flag, so that asking again restarts the timeout.
    var hintRequests by remember { mutableIntStateOf(0) }
    var dismissedHints by remember { mutableIntStateOf(0) }
    val showHint = hintRequests > dismissedHints
    LaunchedEffect(hintRequests) {
        delay(HINT_MILLIS)
        dismissedHints = hintRequests
    }

    // A stray back gesture must not leave the timer mid-talk.
    BackHandler { hintRequests++ }

    Box(
        modifier
            .fillMaxSize()
            .drawBehind { drawRect(background) },
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp),
        ) {
            Row(Modifier.heightIn(min = 32.dp)) {
                // Equal weights on both sides keep the status centered, with or without a clock.
                Spacer(Modifier.weight(1f))
                Text(
                    text = if (showHint) stringResource(R.string.hold_to_reset) else statusText(timer, countUp),
                    color = content,
                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                )
                Box(Modifier.weight(1f), contentAlignment = Alignment.TopEnd) {
                    TimeOfDayClock(cornerClock, content)
                }
            }
            CountdownText(
                text = timer.displayText(countUp),
                color = { content },
                description = when {
                    countUp -> stringResource(R.string.elapsed_description, formatClock(timer.elapsedSeconds))
                    timer.isOvertime ->
                        stringResource(R.string.overtime_description, formatClock(timer.displaySeconds))
                    else -> stringResource(R.string.remaining_description, formatClock(timer.displaySeconds))
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
            Controls(
                runState = timer.runState,
                color = content,
                onPause = onPause,
                onResume = onResume,
                onAddMinute = onAddMinute,
                onReset = onReset,
                onResetTap = { hintRequests++ },
            )
        }
        EdgeProgressBar(
            progress = timer.progress,
            color = { content },
            description = stringResource(R.string.progress_description),
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

/** Says in words what the color says, for color-blind speakers. Empty while all is well. */
@Composable
private fun statusText(timer: TimerState, countUp: Boolean): String = when {
    timer.runState == RunState.PAUSED -> stringResource(R.string.status_paused)
    timer.runState == RunState.FINISHED -> stringResource(R.string.status_finished)
    else -> when (timer.phase) {
        PacingPhase.NORMAL -> ""
        PacingPhase.WARNING -> stringResource(R.string.status_warning)
        PacingPhase.CRITICAL -> stringResource(R.string.status_critical)
        // Counting up, the main clock does not show how far over the talk is, so say it here.
        PacingPhase.OVERTIME -> if (countUp) {
            stringResource(R.string.status_overtime_amount, formatClock(timer.displaySeconds))
        } else {
            stringResource(R.string.status_overtime)
        }
    }
}

@Composable
private fun Controls(
    runState: RunState,
    color: Color,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onAddMinute: () -> Unit,
    onReset: () -> Unit,
    onResetTap: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(28.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(bottom = 8.dp),
    ) {
        HoldToResetButton(
            description = stringResource(R.string.reset),
            color = color,
            onReset = onReset,
            onTap = onResetTap,
            modifier = Modifier.size(64.dp),
        )
        // Nothing is left to pause once the timer has stopped at 00:00.
        if (runState == RunState.FINISHED) {
            Spacer(Modifier.size(76.dp))
        } else {
            val running = runState == RunState.RUNNING
            Surface(
                onClick = if (running) onPause else onResume,
                shape = CircleShape,
                color = color.copy(alpha = 0.14f),
                contentColor = color,
                modifier = Modifier.size(76.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        if (running) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        stringResource(if (running) R.string.pause else R.string.resume),
                        Modifier.size(40.dp),
                    )
                }
            }
        }
        val addMinuteDescription = stringResource(R.string.add_minute_description)
        Surface(
            onClick = onAddMinute,
            shape = CircleShape,
            color = color.copy(alpha = 0.14f),
            contentColor = color,
            // Grows sideways into a pill when the system font is too large for a circle.
            modifier = Modifier
                .height(64.dp)
                .widthIn(min = 64.dp)
                .semantics { contentDescription = addMinuteDescription },
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                Text(
                    stringResource(R.string.add_minute),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    modifier = Modifier.clearAndSetSemantics {},
                )
            }
        }
    }
}

@Preview(widthDp = 400, heightDp = 800)
@Preview(widthDp = 800, heightDp = 360)
@Composable
private fun TimerScreenPreview() {
    DeckTimerTheme(trueBlack = false) {
        TimerScreen(
            timer = TimerState(RunState.RUNNING, 900_000, 107_000, PacingPhase.WARNING),
            trueBlack = false,
            countUp = false,
            cornerClock = CornerClock.ANALOG,
            onPause = {},
            onResume = {},
            onAddMinute = {},
            onReset = {},
        )
    }
}
