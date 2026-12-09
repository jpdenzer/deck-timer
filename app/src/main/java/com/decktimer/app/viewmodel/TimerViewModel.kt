package com.decktimer.app.viewmodel

import android.os.SystemClock
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * The timer engine.
 *
 * A running timer is stored as the [SystemClock.elapsedRealtime] instant at which it reaches zero.
 * The coroutine ticker only decides when to recompute the remaining time from that instant, so a
 * late tick or a sleeping CPU delays a repaint but never makes the timer drift.
 */
class TimerViewModel(
    private val savedState: SavedStateHandle,
    private val settingsStore: SettingsStore,
    private val hapticCues: HapticCues,
    private val elapsedRealtime: () -> Long = SystemClock::elapsedRealtime,
) : ViewModel() {

    private val _settings = MutableStateFlow(settingsStore.load())
    val settings: StateFlow<TimerSettings> = _settings.asStateFlow()

    private val _timer = MutableStateFlow(TimerState())
    val timer: StateFlow<TimerState> = _timer.asStateFlow()

    /** When the running timer reaches zero, on the elapsedRealtime clock. */
    private var zeroAt = 0L
    private var ticker: Job? = null

    init {
        restore()
    }

    fun updateSettings(transform: (TimerSettings) -> TimerSettings) {
        val updated = transform(_settings.value)
        if (updated == _settings.value) return
        _settings.value = updated
        settingsStore.save(updated)
    }

    fun start() {
        if (_timer.value.runState != RunState.IDLE) return
        val totalMillis = _settings.value.durationSeconds * 1000L
        zeroAt = elapsedRealtime() + totalMillis
        setTimer(RunState.RUNNING, totalMillis, totalMillis)
        startTicker()
    }

    fun pause() {
        // Recompute first: the last tick can be up to a second old.
        tick()
        val current = _timer.value
        if (current.runState != RunState.RUNNING) return
        ticker?.cancel()
        setTimer(RunState.PAUSED, current.totalMillis, current.remainingMillis)
    }

    fun resume() {
        val current = _timer.value
        if (current.runState != RunState.PAUSED) return
        zeroAt = elapsedRealtime() + current.remainingMillis
        setTimer(RunState.RUNNING, current.totalMillis, current.remainingMillis)
        startTicker()
    }

    /** Extends the talk. A timer that stopped at 00:00 starts running again. */
    fun addMinute() {
        tick()
        val current = _timer.value
        val totalMillis = current.totalMillis + MINUTE_MILLIS
        val remainingMillis = current.remainingMillis + MINUTE_MILLIS
        when (current.runState) {
            RunState.IDLE -> return
            RunState.PAUSED -> setTimer(RunState.PAUSED, totalMillis, remainingMillis)
            RunState.RUNNING, RunState.FINISHED -> {
                zeroAt = elapsedRealtime() + remainingMillis
                setTimer(RunState.RUNNING, totalMillis, remainingMillis)
                startTicker()
            }
        }
    }

    fun reset() {
        ticker?.cancel()
        setTimer(RunState.IDLE, 0, 0)
    }

    /** Repaints immediately, for when the app returns after the CPU may have slept. */
    fun refresh() {
        if (_timer.value.runState == RunState.RUNNING) startTicker()
    }

    private fun startTicker() {
        ticker?.cancel()
        ticker = viewModelScope.launch {
            while (true) {
                tick()
                if (_timer.value.runState != RunState.RUNNING) break
                // Sleep exactly until the displayed second changes.
                val untilNextSecond = Math.floorMod(zeroAt - elapsedRealtime(), 1000L)
                delay(if (untilNextSecond == 0L) 1000L else untilNextSecond)
            }
        }
    }

    private fun tick() {
        val current = _timer.value
        if (current.runState != RunState.RUNNING) return
        val remainingMillis = zeroAt - elapsedRealtime()
        if (remainingMillis <= 0 && !_settings.value.countOvertime) {
            setTimer(RunState.FINISHED, current.totalMillis, 0)
        } else {
            setTimer(RunState.RUNNING, current.totalMillis, remainingMillis)
        }
        val phase = _timer.value.phase
        if (phase > current.phase && _settings.value.hapticCues) hapticCues.play(phase)
    }

    private fun setTimer(runState: RunState, totalMillis: Long, remainingMillis: Long) {
        _timer.value = TimerState(
            runState = runState,
            totalMillis = totalMillis,
            remainingMillis = remainingMillis,
            phase = if (runState == RunState.IDLE) {
                PacingPhase.NORMAL
            } else {
                phaseFor(totalMillis, remainingMillis)
            },
        )
        savedState[KEY_RUN_STATE] = runState.name
        savedState[KEY_TOTAL] = totalMillis
        savedState[KEY_REMAINING] = remainingMillis
        savedState[KEY_ZERO_AT] = zeroAt
    }

    private fun phaseFor(totalMillis: Long, remainingMillis: Long): PacingPhase {
        val thresholds = _settings.value.thresholdsFor((totalMillis / 1000).toInt())
        return when {
            remainingMillis <= 0 -> PacingPhase.OVERTIME
            remainingMillis <= thresholds.criticalSeconds * 1000L -> PacingPhase.CRITICAL
            remainingMillis <= thresholds.warningSeconds * 1000L -> PacingPhase.WARNING
            else -> PacingPhase.NORMAL
        }
    }

    /** Picks a talk back up if Android killed the process while the app was in the background. */
    private fun restore() {
        val runState = savedState.get<String>(KEY_RUN_STATE)?.let(RunState::valueOf) ?: return
        if (runState == RunState.IDLE) return
        zeroAt = savedState[KEY_ZERO_AT] ?: return
        setTimer(runState, savedState[KEY_TOTAL] ?: return, savedState[KEY_REMAINING] ?: return)
        if (runState == RunState.RUNNING) startTicker()
    }

    companion object {
        private const val MINUTE_MILLIS = 60_000L
        private const val KEY_RUN_STATE = "run_state"
        private const val KEY_TOTAL = "total_millis"
        private const val KEY_REMAINING = "remaining_millis"
        private const val KEY_ZERO_AT = "zero_at"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val context = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                TimerViewModel(
                    savedState = createSavedStateHandle(),
                    settingsStore = PreferencesSettingsStore(context),
                    hapticCues = VibratorHapticCues(context),
                )
            }
        }
    }
}
