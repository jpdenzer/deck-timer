package com.decktimer.app

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.decktimer.app.ui.screens.SetupScreen
import com.decktimer.app.ui.screens.TimerScreen
import com.decktimer.app.ui.theme.DeckTimerTheme
import com.decktimer.app.viewmodel.RunState
import com.decktimer.app.viewmodel.TimerViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: TimerViewModel by viewModels { TimerViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val darkBars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = darkBars, navigationBarStyle = darkBars)

        val versionName = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val timer by viewModel.timer.collectAsStateWithLifecycle()
            val running = timer.runState == RunState.RUNNING
            val presenting = timer.runState != RunState.IDLE

            DisposableEffect(running) {
                if (running) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                onDispose { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
            }
            LaunchedEffect(presenting) { setPresentationMode(presenting) }

            DeckTimerTheme(trueBlack = settings.trueBlack) {
                if (presenting) {
                    TimerScreen(
                        timer = timer,
                        trueBlack = settings.trueBlack,
                        countUp = settings.countUp,
                        cornerClock = settings.cornerClock,
                        onPause = viewModel::pause,
                        onResume = viewModel::resume,
                        onAddMinute = viewModel::addMinute,
                        onReset = viewModel::reset,
                    )
                } else {
                    SetupScreen(
                        settings = settings,
                        versionName = versionName,
                        onSettingsChange = viewModel::updateSettings,
                        onStart = viewModel::start,
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.refresh()
    }

    /**
     * During a talk, hides the system bars and shows the timer above the lock screen, so a bumped
     * power button does not force the speaker to unlock the phone.
     */
    private fun setPresentationMode(enabled: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) setShowWhenLocked(enabled)
        with(WindowCompat.getInsetsController(window, window.decorView)) {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (enabled) hide(WindowInsetsCompat.Type.systemBars()) else show(WindowInsetsCompat.Type.systemBars())
        }
    }
}
