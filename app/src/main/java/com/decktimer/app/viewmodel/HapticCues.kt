package com.decktimer.app.viewmodel

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

fun interface HapticCues {
    fun play(phase: PacingPhase)
}

/** One pulse for yellow, two for red, three longer ones at 00:00. Silent without a vibrator. */
class VibratorHapticCues(context: Context) : HapticCues {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        context.getSystemService(Vibrator::class.java)
    }

    override fun play(phase: PacingPhase) {
        val device = vibrator?.takeIf { it.hasVibrator() } ?: return
        val (pulses, pulseMillis, amplitude) = when (phase) {
            PacingPhase.NORMAL -> return
            PacingPhase.WARNING -> Triple(1, 150L, 110)
            PacingPhase.CRITICAL -> Triple(2, 150L, 150)
            PacingPhase.OVERTIME -> Triple(3, 300L, 200)
        }
        // Alternating gap and pulse lengths, starting with no initial delay.
        val timings = LongArray(pulses * 2) { i ->
            if (i % 2 == 1) pulseMillis else if (i == 0) 0L else GAP_MILLIS
        }
        val effect = if (device.hasAmplitudeControl()) {
            val amplitudes = IntArray(timings.size) { i -> if (i % 2 == 1) amplitude else 0 }
            VibrationEffect.createWaveform(timings, amplitudes, NO_REPEAT)
        } else {
            VibrationEffect.createWaveform(timings, NO_REPEAT)
        }
        device.vibrateAsAlarm(effect)
    }

    /** Alarm usage, so cues still fire when the user has turned touch feedback off. */
    private fun Vibrator.vibrateAsAlarm(effect: VibrationEffect) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
        } else {
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            @Suppress("DEPRECATION") // The replacement above needs API 33.
            vibrate(effect, attributes)
        }
    }

    private companion object {
        const val GAP_MILLIS = 120L
        const val NO_REPEAT = -1
    }
}
