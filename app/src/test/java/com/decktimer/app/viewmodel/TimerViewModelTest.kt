package com.decktimer.app.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TimerViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val cues = mutableListOf<PacingPhase>()

    /** Time the CPU spent asleep: elapsedRealtime advances, coroutine delays do not. */
    private var sleptMillis = 0L

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(
        settings: TimerSettings,
        savedState: SavedStateHandle = SavedStateHandle(),
    ) = TimerViewModel(
        savedState = savedState,
        settingsStore = object : SettingsStore {
            override fun load() = settings
            override fun save(settings: TimerSettings) = Unit
        },
        hapticCues = { cues += it },
        elapsedRealtime = { dispatcher.scheduler.currentTime + sleptMillis },
    )

    /** Runs [body], then stops the endless ticker so that runTest can finish. */
    private fun timerTest(
        settings: TimerSettings = TimerSettings(durationSeconds = 300),
        body: TestScope.(TimerViewModel) -> Unit,
    ) = runTest(dispatcher) {
        val viewModel = viewModel(settings)
        body(viewModel)
        viewModel.viewModelScope.cancel()
    }

    private fun TestScope.advance(millis: Long) {
        advanceTimeBy(millis)
        runCurrent()
    }

    private val TimerViewModel.text get() = timer.value.displayText(countUp = false)
    private val TimerViewModel.countUpText get() = timer.value.displayText(countUp = true)
    private val TimerViewModel.phase get() = timer.value.phase
    private val TimerViewModel.runState get() = timer.value.runState

    @Test
    fun `counts down one second at a time`() = timerTest { vm ->
        vm.start()
        advance(0)
        assertEquals("05:00", vm.text)
        advance(1_000)
        assertEquals("04:59", vm.text)
        advance(59_000)
        assertEquals("04:00", vm.text)
        assertEquals(0.2f, vm.timer.value.progress, 0.0001f)
    }

    @Test
    fun `walks through every phase with one cue each`() = timerTest { vm ->
        vm.start()
        advance(179_000)
        assertEquals(PacingPhase.NORMAL, vm.phase)
        advance(1_000)
        assertEquals("02:00", vm.text)
        assertEquals(PacingPhase.WARNING, vm.phase)
        advance(90_000)
        assertEquals("00:30", vm.text)
        assertEquals(PacingPhase.CRITICAL, vm.phase)
        advance(30_000)
        assertEquals("+00:00", vm.text)
        assertEquals(PacingPhase.OVERTIME, vm.phase)
        advance(61_000)
        assertEquals("+01:01", vm.text)
        assertEquals(
            listOf(PacingPhase.WARNING, PacingPhase.CRITICAL, PacingPhase.OVERTIME),
            cues,
        )
    }

    @Test
    fun `stops at zero when overtime is off, and a minute restarts it`() =
        timerTest(TimerSettings(durationSeconds = 60, countOvertime = false)) { vm ->
            vm.start()
            advance(90_000)
            assertEquals("00:00", vm.text)
            assertEquals(RunState.FINISHED, vm.runState)
            vm.addMinute()
            advance(1_000)
            assertEquals("00:59", vm.text)
            assertEquals(RunState.RUNNING, vm.runState)
        }

    @Test
    fun `pause keeps sub-second progress and resume continues from it`() = timerTest { vm ->
        vm.start()
        advance(1_500)
        vm.pause()
        assertEquals(298_500L, vm.timer.value.remainingMillis)
        advance(60_000)
        assertEquals("04:59", vm.text)
        vm.resume()
        advance(500)
        assertEquals("04:58", vm.text)
        assertEquals(298_000L, vm.timer.value.remainingMillis)
    }

    @Test
    fun `does not drift when the CPU sleeps`() = timerTest { vm ->
        vm.start()
        advance(10_000)
        sleptMillis = 275_000
        vm.refresh()
        advance(0)
        assertEquals("00:15", vm.text)
        // Yellow was skipped while asleep, so only the current state is signalled.
        assertEquals(listOf(PacingPhase.CRITICAL), cues)
    }

    @Test
    fun `adding a minute leaves overtime and re-arms the cues`() = timerTest { vm ->
        vm.start()
        advance(310_000)
        assertEquals("+00:10", vm.text)
        vm.addMinute()
        assertEquals("00:50", vm.text)
        assertEquals(PacingPhase.WARNING, vm.phase)
        cues.clear()
        advance(20_000)
        assertEquals(listOf(PacingPhase.CRITICAL), cues)
    }

    @Test
    fun `adding a minute while paused stays paused`() = timerTest { vm ->
        vm.start()
        advance(60_000)
        vm.pause()
        vm.addMinute()
        assertEquals("05:00", vm.text)
        assertEquals(RunState.PAUSED, vm.runState)
    }

    @Test
    fun `haptics can be turned off`() =
        timerTest(TimerSettings(durationSeconds = 300, hapticCues = false)) { vm ->
            vm.start()
            advance(301_000)
            assertEquals(emptyList<PacingPhase>(), cues)
        }

    @Test
    fun `counting up shows elapsed time and carries on past the end`() = timerTest { vm ->
        vm.start()
        advance(0)
        assertEquals("00:00", vm.countUpText)
        advance(999)
        assertEquals("00:00", vm.countUpText)
        advance(1)
        assertEquals("00:01", vm.countUpText)
        advance(179_000)
        assertEquals("03:00", vm.countUpText)
        assertEquals(PacingPhase.WARNING, vm.phase)
        advance(120_000)
        assertEquals("05:00", vm.countUpText)
        assertEquals(PacingPhase.OVERTIME, vm.phase)
        advance(10_000)
        assertEquals("05:10", vm.countUpText)
    }

    @Test
    fun `counting up, an added minute or a pause leaves elapsed time alone`() = timerTest { vm ->
        vm.start()
        advance(310_500)
        vm.addMinute()
        assertEquals("05:10", vm.countUpText)
        vm.pause()
        advance(60_000)
        assertEquals("05:10", vm.countUpText)
        assertEquals("00:50", vm.text)
    }

    @Test
    fun `counting up stops at the talk length when overtime is off`() =
        timerTest(TimerSettings(durationSeconds = 60, countOvertime = false)) { vm ->
            vm.start()
            advance(90_000)
            assertEquals("01:00", vm.countUpText)
            assertEquals(RunState.FINISHED, vm.runState)
        }

    @Test
    fun `reset returns to idle`() = timerTest { vm ->
        vm.start()
        advance(10_000)
        vm.reset()
        advance(10_000)
        assertEquals(TimerState(), vm.timer.value)
    }

    @Test
    fun `a running timer survives process death`() = runTest(dispatcher) {
        val settings = TimerSettings(durationSeconds = 300)
        val savedState = SavedStateHandle()
        val first = viewModel(settings, savedState)
        first.start()
        advance(10_000)
        first.viewModelScope.cancel()

        sleptMillis = 50_000
        val second = viewModel(settings, savedState)
        advance(0)
        assertEquals("04:00", second.text)
        assertEquals(RunState.RUNNING, second.runState)
        second.viewModelScope.cancel()
    }

    @Test
    fun `yellow uses whichever trigger comes first`() {
        val settings = TimerSettings()
        assertEquals(Thresholds(120, 30), settings.thresholdsFor(5 * 60))
        assertEquals(Thresholds(720, 30), settings.thresholdsFor(60 * 60))
    }

    @Test
    fun `short talks never start in a warning state`() {
        val settings = TimerSettings()
        assertEquals(Thresholds(0, 30), settings.thresholdsFor(120))
        assertEquals(Thresholds(0, 10), settings.thresholdsFor(20))
        assertEquals(Thresholds(0, 0), settings.thresholdsFor(1))
    }

    @Test
    fun `clock keeps counting minutes past an hour`() {
        assertEquals("60:00", formatClock(3600))
        assertEquals("125:07", formatClock(7507))
    }
}
