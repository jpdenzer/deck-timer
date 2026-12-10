package com.decktimer.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.decktimer.app.R
import com.decktimer.app.ui.components.AboutDialog
import com.decktimer.app.ui.components.ChoiceRow
import com.decktimer.app.ui.components.CustomDurationDialog
import com.decktimer.app.ui.components.SectionHeader
import com.decktimer.app.ui.components.StepperRow
import com.decktimer.app.ui.components.SwitchRow
import com.decktimer.app.ui.theme.ClockTextStyle
import com.decktimer.app.ui.theme.DeckTimerTheme
import com.decktimer.app.viewmodel.CornerClock
import com.decktimer.app.viewmodel.TimerSettings
import com.decktimer.app.viewmodel.formatClock
import com.decktimer.app.viewmodel.thresholdsFor

private const val LIGHTNING_MINUTES = 5
private val PresetMinutes = listOf(LIGHTNING_MINUTES, 15, 20, 30, 45, 60)

@Composable
fun SetupScreen(
    settings: TimerSettings,
    versionName: String,
    onSettingsChange: ((TimerSettings) -> TimerSettings) -> Unit,
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.safeDrawingPadding(),
        ) {
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                Column(
                    Modifier
                        .widthIn(max = 600.dp)
                        .padding(horizontal = 24.dp),
                ) {
                    DurationSection(settings, onSettingsChange)
                    WarningSection(settings, onSettingsChange)
                    OptionSection(settings, onSettingsChange)
                    AboutRow(versionName)
                }
            }
            Button(
                onClick = onStart,
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
                    .height(64.dp),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, Modifier.size(28.dp))
                Text(
                    stringResource(R.string.start),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DurationSection(
    settings: TimerSettings,
    onSettingsChange: ((TimerSettings) -> TimerSettings) -> Unit,
) {
    var showCustomDialog by rememberSaveable { mutableStateOf(false) }
    val isPreset = PresetMinutes.any { it * 60 == settings.durationSeconds }

    SectionHeader(stringResource(R.string.setup_length))
    Text(
        formatClock(settings.durationSeconds),
        style = MaterialTheme.typography.displayLarge.merge(ClockTextStyle),
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 8.dp),
    ) {
        PresetMinutes.forEach { minutes ->
            val label = if (minutes == LIGHTNING_MINUTES) R.string.preset_lightning else R.string.preset_minutes
            FilterChip(
                selected = settings.durationSeconds == minutes * 60,
                onClick = { onSettingsChange { it.copy(durationSeconds = minutes * 60) } },
                label = { Text(stringResource(label, minutes)) },
            )
        }
        FilterChip(
            selected = !isPreset,
            onClick = { showCustomDialog = true },
            label = { Text(stringResource(R.string.preset_custom)) },
        )
    }

    if (showCustomDialog) {
        CustomDurationDialog(
            initialSeconds = settings.durationSeconds,
            onDismiss = { showCustomDialog = false },
            onConfirm = { seconds ->
                onSettingsChange { it.copy(durationSeconds = seconds) }
                showCustomDialog = false
            },
        )
    }
}

@Composable
private fun WarningSection(
    settings: TimerSettings,
    onSettingsChange: ((TimerSettings) -> TimerSettings) -> Unit,
) {
    val off = stringResource(R.string.threshold_off)

    SectionHeader(stringResource(R.string.setup_warnings))
    StepperRow(
        title = stringResource(R.string.warning_percent),
        value = settings.warningPercent,
        valueText = if (settings.warningPercent == 0) {
            off
        } else {
            stringResource(R.string.percent_value, settings.warningPercent)
        },
        range = 0..50,
        step = 5,
        onValueChange = { value -> onSettingsChange { it.copy(warningPercent = value) } },
    )
    StepperRow(
        title = stringResource(R.string.warning_time),
        value = settings.warningSeconds,
        valueText = if (settings.warningSeconds == 0) off else formatClock(settings.warningSeconds),
        range = 0..15 * 60,
        step = 30,
        onValueChange = { value -> onSettingsChange { it.copy(warningSeconds = value) } },
    )
    StepperRow(
        title = stringResource(R.string.critical_time),
        value = settings.criticalSeconds,
        valueText = if (settings.criticalSeconds == 0) off else formatClock(settings.criticalSeconds),
        range = 0..5 * 60,
        step = 10,
        onValueChange = { value -> onSettingsChange { it.copy(criticalSeconds = value) } },
    )

    val (warning, critical) = settings.thresholdsFor(settings.durationSeconds)
    Text(
        text = when {
            warning > 0 && critical > 0 ->
                stringResource(R.string.warning_summary, formatClock(warning), formatClock(critical))
            warning > 0 -> stringResource(R.string.warning_summary_yellow_only, formatClock(warning))
            critical > 0 -> stringResource(R.string.warning_summary_red_only, formatClock(critical))
            else -> stringResource(R.string.warning_summary_none)
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
private fun OptionSection(
    settings: TimerSettings,
    onSettingsChange: ((TimerSettings) -> TimerSettings) -> Unit,
) {
    SectionHeader(stringResource(R.string.setup_options))
    SwitchRow(
        title = stringResource(R.string.option_count_up),
        detail = stringResource(R.string.option_count_up_detail),
        checked = settings.countUp,
        onCheckedChange = { value -> onSettingsChange { it.copy(countUp = value) } },
    )
    SwitchRow(
        title = stringResource(R.string.option_overtime),
        detail = stringResource(R.string.option_overtime_detail),
        checked = settings.countOvertime,
        onCheckedChange = { value -> onSettingsChange { it.copy(countOvertime = value) } },
    )
    SwitchRow(
        title = stringResource(R.string.option_haptics),
        detail = stringResource(R.string.option_haptics_detail),
        checked = settings.hapticCues,
        onCheckedChange = { value -> onSettingsChange { it.copy(hapticCues = value) } },
    )
    SwitchRow(
        title = stringResource(R.string.option_black),
        detail = stringResource(R.string.option_black_detail),
        checked = settings.trueBlack,
        onCheckedChange = { value -> onSettingsChange { it.copy(trueBlack = value) } },
    )
    ChoiceRow(
        title = stringResource(R.string.option_clock),
        detail = stringResource(R.string.option_clock_detail),
        options = listOf(
            CornerClock.OFF to stringResource(R.string.clock_off),
            CornerClock.ANALOG to stringResource(R.string.clock_analog),
            CornerClock.DIGITAL to stringResource(R.string.clock_digital),
        ),
        selected = settings.cornerClock,
        onSelect = { value -> onSettingsChange { it.copy(cornerClock = value) } },
    )
}

@Composable
private fun AboutRow(versionName: String) {
    var showAbout by rememberSaveable { mutableStateOf(false) }

    Column(
        Modifier
            .padding(top = 24.dp)
            .fillMaxWidth()
            .clickable(role = Role.Button) { showAbout = true }
            .padding(vertical = 10.dp),
    ) {
        Text(stringResource(R.string.about), style = MaterialTheme.typography.bodyLarge)
        Text(
            stringResource(R.string.version, versionName),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (showAbout) AboutDialog(versionName, onDismiss = { showAbout = false })
}

@Preview(heightDp = 900)
@Composable
private fun SetupScreenPreview() {
    DeckTimerTheme(trueBlack = false) {
        SetupScreen(TimerSettings(), versionName = "1.0.0", onSettingsChange = {}, onStart = {})
    }
}
