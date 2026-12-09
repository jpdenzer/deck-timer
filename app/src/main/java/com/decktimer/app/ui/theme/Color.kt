package com.decktimer.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.decktimer.app.viewmodel.PacingPhase
import com.decktimer.app.viewmodel.RunState
import com.decktimer.app.viewmodel.TimerState

val Green = Color(0xFF4ADE80)
val Amber = Color(0xFFFFB300)
val LightRed = Color(0xFFFF5252)
val DeepRed = Color(0xFFB71C1C)
val AlertRed = Color(0xFFD50000)
val Charcoal = Color(0xFF101412)

@Immutable
data class PacingColors(val background: Color, val content: Color)

/**
 * Colors for the running timer. Normally the whole screen takes the pacing color; in true black
 * mode the background stays black and only the digits change.
 *
 * Overtime alternates between two looks on each second, slow enough to be safe for photosensitive
 * viewers. Once the timer has stopped at 00:00 it holds steady.
 */
fun pacingColors(timer: TimerState, trueBlack: Boolean): PacingColors {
    val alternate = timer.runState == RunState.RUNNING && timer.displaySeconds % 2 == 1
    return if (trueBlack) {
        PacingColors(
            background = Color.Black,
            content = when (timer.phase) {
                PacingPhase.NORMAL -> Green
                PacingPhase.WARNING -> Amber
                PacingPhase.CRITICAL -> LightRed
                PacingPhase.OVERTIME -> if (alternate) Color.White else LightRed
            },
        )
    } else {
        when (timer.phase) {
            PacingPhase.NORMAL -> PacingColors(Charcoal, Color.White)
            PacingPhase.WARNING -> PacingColors(Amber, Color.Black)
            PacingPhase.CRITICAL -> PacingColors(DeepRed, Color.White)
            PacingPhase.OVERTIME ->
                if (alternate) PacingColors(Color.Black, LightRed) else PacingColors(AlertRed, Color.White)
        }
    }
}
