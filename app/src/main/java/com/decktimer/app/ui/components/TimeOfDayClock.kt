package com.decktimer.app.ui.components

import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.decktimer.app.R
import com.decktimer.app.viewmodel.CornerClock
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

private const val MINUTE_MILLIS = 60_000L

/** A small clock showing the current time of day. Draws nothing when [style] is off. */
@Composable
fun TimeOfDayClock(style: CornerClock, color: Color, modifier: Modifier = Modifier) {
    if (style == CornerClock.OFF) return
    val time by currentMinute()
    // Follows the phone's 12 or 24 hour setting. AM and PM are left out to keep the clock small.
    val pattern = if (DateFormat.is24HourFormat(LocalContext.current)) "HH:mm" else "h:mm"
    val text = time.format(DateTimeFormatter.ofPattern(pattern))
    val description = stringResource(R.string.clock_description, text)

    if (style == CornerClock.ANALOG) {
        Canvas(
            modifier
                .size(40.dp)
                .semantics { contentDescription = description },
        ) { drawClockFace(time, color) }
    } else {
        Text(
            text = text,
            color = color,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = modifier.semantics { contentDescription = description },
        )
    }
}

/** Updates as each minute begins, and whenever the app comes back to the foreground. */
@Composable
private fun currentMinute(): State<LocalTime> {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val time = remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                time.value = LocalTime.now()
                delay(MINUTE_MILLIS - System.currentTimeMillis() % MINUTE_MILLIS)
            }
        }
    }
    return time
}

/** No second hand: constant motion in the corner would compete with the countdown. */
private fun DrawScope.drawClockFace(time: LocalTime, color: Color) {
    val rim = 2.dp.toPx()
    val radius = size.minDimension / 2 - rim / 2

    /** A line pointing at [turn] (0 is twelve o'clock, 0.25 is three), between two radii. */
    fun ray(turn: Float, from: Float, to: Float, width: Float) {
        val angle = turn * 2 * PI.toFloat()
        val direction = Offset(sin(angle), -cos(angle))
        drawLine(color, center + direction * from, center + direction * to, width, StrokeCap.Round)
    }

    drawCircle(color, radius, style = Stroke(rim))
    for (quarter in 0 until 4) ray(quarter / 4f, radius * 0.82f, radius * 0.88f, 1.5.dp.toPx())
    ray((time.hour % 12 + time.minute / 60f) / 12f, 0f, radius * 0.48f, 3.dp.toPx())
    ray(time.minute / 60f, 0f, radius * 0.74f, 2.dp.toPx())
}
