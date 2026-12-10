package com.decktimer.app.viewmodel

import java.util.Locale

enum class RunState {
    /** No talk in progress; the setup screen is showing. */
    IDLE,
    RUNNING,
    PAUSED,

    /** Reached 00:00 with overtime counting turned off. */
    FINISHED,
}

/** Pacing states in order of urgency; a move to a later entry triggers a haptic cue. */
enum class PacingPhase { NORMAL, WARNING, CRITICAL, OVERTIME }

data class TimerState(
    val runState: RunState = RunState.IDLE,
    val totalMillis: Long = 0,
    /** Negative once the talk is in overtime. */
    val remainingMillis: Long = 0,
    val phase: PacingPhase = PacingPhase.NORMAL,
) {
    val isOvertime: Boolean get() = phase == PacingPhase.OVERTIME && runState != RunState.FINISHED

    /**
     * Whole seconds from the end of the talk: remaining before zero, elapsed overtime after it. Remaining time
     * rounds up, so 00:00 appears exactly when time runs out.
     */
    val displaySeconds: Int
        get() = if (remainingMillis > 0) {
            ((remainingMillis + 999) / 1000).toInt()
        } else {
            (-remainingMillis / 1000).toInt()
        }

    /**
     * Whole seconds since the start, without pauses. Derived from [displaySeconds] so that counting
     * up and down change on the same beat.
     */
    val elapsedSeconds: Int
        get() = (totalMillis / 1000).toInt() + if (remainingMillis > 0) -displaySeconds else displaySeconds

    /**
     * The main clock. Counting down, it shows the time left and then the overtime with a plus.
     * Counting up, it shows the time elapsed and simply carries on past the end of the talk.
     */
    fun displayText(countUp: Boolean): String = when {
        countUp -> formatClock(elapsedSeconds)
        isOvertime -> "+" + formatClock(displaySeconds)
        else -> formatClock(displaySeconds)
    }

    /** Elapsed share of the talk, from 0 to 1. */
    val progress: Float
        get() = if (totalMillis <= 0) {
            0f
        } else {
            ((totalMillis - remainingMillis).toFloat() / totalMillis).coerceIn(0f, 1f)
        }
}

/** Formats as MM:SS. Minutes keep counting past 59, so an hour reads 60:00. */
fun formatClock(totalSeconds: Int): String =
    String.format(Locale.ROOT, "%02d:%02d", totalSeconds / 60, totalSeconds % 60)
