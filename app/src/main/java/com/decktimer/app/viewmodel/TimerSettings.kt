package com.decktimer.app.viewmodel

import android.content.Context
import androidx.core.content.edit

/** How the time of day is shown in the corner during a talk. */
enum class CornerClock { OFF, ANALOG, DIGITAL }

/**
 * Everything the speaker can configure before a talk.
 *
 * The yellow warning has two triggers, a share of the talk and an absolute time left, and fires at
 * whichever comes first. Zero turns a trigger off.
 */
data class TimerSettings(
    val durationSeconds: Int = 15 * 60,
    val warningPercent: Int = 20,
    val warningSeconds: Int = 2 * 60,
    val criticalSeconds: Int = 30,
    /** Shows the time elapsed instead of the time left. Warnings still follow the time left. */
    val countUp: Boolean = false,
    val countOvertime: Boolean = true,
    val hapticCues: Boolean = true,
    val trueBlack: Boolean = false,
    val cornerClock: CornerClock = CornerClock.OFF,
)

/** The remaining times, in seconds, at which a specific talk changes color. Zero means never. */
data class Thresholds(val warningSeconds: Int, val criticalSeconds: Int)

/**
 * Resolves the configured warnings against an actual talk length, so that short talks do not start
 * out already yellow or red: an absolute yellow time that is not shorter than the talk is ignored,
 * and red never covers more than the second half.
 */
fun TimerSettings.thresholdsFor(totalSeconds: Int): Thresholds {
    val critical = criticalSeconds.coerceAtMost(totalSeconds / 2)
    val byShare = totalSeconds * warningPercent / 100
    val byTime = if (warningSeconds < totalSeconds) warningSeconds else 0
    val warning = maxOf(byShare, byTime)
    return Thresholds(
        warningSeconds = if (warning > critical) warning else 0,
        criticalSeconds = critical,
    )
}

interface SettingsStore {
    fun load(): TimerSettings
    fun save(settings: TimerSettings)
}

class PreferencesSettingsStore(context: Context) : SettingsStore {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    override fun load(): TimerSettings {
        val defaults = TimerSettings()
        return TimerSettings(
            durationSeconds = prefs.getInt(DURATION, defaults.durationSeconds),
            warningPercent = prefs.getInt(WARNING_PERCENT, defaults.warningPercent),
            warningSeconds = prefs.getInt(WARNING_SECONDS, defaults.warningSeconds),
            criticalSeconds = prefs.getInt(CRITICAL_SECONDS, defaults.criticalSeconds),
            countUp = prefs.getBoolean(COUNT_UP, defaults.countUp),
            countOvertime = prefs.getBoolean(OVERTIME, defaults.countOvertime),
            hapticCues = prefs.getBoolean(HAPTICS, defaults.hapticCues),
            trueBlack = prefs.getBoolean(TRUE_BLACK, defaults.trueBlack),
            cornerClock = prefs.getString(CORNER_CLOCK, null)
                ?.let { saved -> CornerClock.entries.find { it.name == saved } }
                ?: defaults.cornerClock,
        )
    }

    override fun save(settings: TimerSettings) = prefs.edit {
        putInt(DURATION, settings.durationSeconds)
        putInt(WARNING_PERCENT, settings.warningPercent)
        putInt(WARNING_SECONDS, settings.warningSeconds)
        putInt(CRITICAL_SECONDS, settings.criticalSeconds)
        putBoolean(COUNT_UP, settings.countUp)
        putBoolean(OVERTIME, settings.countOvertime)
        putBoolean(HAPTICS, settings.hapticCues)
        putBoolean(TRUE_BLACK, settings.trueBlack)
        putString(CORNER_CLOCK, settings.cornerClock.name)
    }

    private companion object {
        const val DURATION = "duration_seconds"
        const val WARNING_PERCENT = "warning_percent"
        const val WARNING_SECONDS = "warning_seconds"
        const val CRITICAL_SECONDS = "critical_seconds"
        const val COUNT_UP = "count_up"
        const val OVERTIME = "count_overtime"
        const val HAPTICS = "haptic_cues"
        const val TRUE_BLACK = "true_black"
        const val CORNER_CLOCK = "corner_clock"
    }
}
