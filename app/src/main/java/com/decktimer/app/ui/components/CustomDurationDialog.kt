package com.decktimer.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.decktimer.app.R

private const val MAX_MINUTES_DIGITS = 3
private const val MAX_SECONDS_DIGITS = 2

/** Asks for minutes and seconds. Only a length above zero with seconds below 60 can be set. */
@Composable
fun CustomDurationDialog(
    initialSeconds: Int,
    onDismiss: () -> Unit,
    onConfirm: (totalSeconds: Int) -> Unit,
) {
    var minutes by rememberSaveable { mutableStateOf((initialSeconds / 60).toString()) }
    var seconds by rememberSaveable { mutableStateOf((initialSeconds % 60).toString()) }

    // An empty field counts as zero.
    val secondsValue = seconds.toIntOrNull() ?: 0
    val totalSeconds = (minutes.toIntOrNull() ?: 0) * 60 + secondsValue
    val valid = secondsValue < 60 && totalSeconds > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.custom_title)) },
        text = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NumberField(
                    label = stringResource(R.string.custom_minutes),
                    value = minutes,
                    maxDigits = MAX_MINUTES_DIGITS,
                    imeAction = ImeAction.Next,
                    onValueChange = { minutes = it },
                    modifier = Modifier.weight(1f),
                )
                NumberField(
                    label = stringResource(R.string.custom_seconds),
                    value = seconds,
                    maxDigits = MAX_SECONDS_DIGITS,
                    imeAction = ImeAction.Done,
                    isError = secondsValue >= 60,
                    onValueChange = { seconds = it },
                    onDone = { if (valid) onConfirm(totalSeconds) },
                    modifier = Modifier.weight(1f),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(totalSeconds) }, enabled = valid) {
                Text(stringResource(R.string.custom_set))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun NumberField(
    label: String,
    value: String,
    maxDigits: Int,
    imeAction: ImeAction,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    onDone: () -> Unit = {},
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            if (input.length <= maxDigits && input.all { it in '0'..'9' }) onValueChange(input)
        },
        label = { Text(label) },
        isError = isError,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = modifier,
    )
}
