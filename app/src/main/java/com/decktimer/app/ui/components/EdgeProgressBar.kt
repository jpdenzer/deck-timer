package com.decktimer.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** A thin full-width bar that fills up as the talk goes on. */
@Composable
fun EdgeProgressBar(
    progress: Float,
    color: () -> Color,
    description: String,
    modifier: Modifier = Modifier,
) {
    // The timer updates once a second; gliding between updates hides the steps on short talks.
    val animated by animateFloatAsState(progress, tween(1000, easing = LinearEasing), label = "progress")
    val rightToLeft = LocalLayoutDirection.current == LayoutDirection.Rtl
    Spacer(
        modifier
            .fillMaxWidth()
            .height(6.dp)
            .semantics {
                contentDescription = description
                progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
            }
            .drawBehind {
                val filled = size.width * animated
                drawRect(color().copy(alpha = 0.2f))
                drawRect(
                    color = color().copy(alpha = 0.8f),
                    topLeft = Offset(if (rightToLeft) size.width - filled else 0f, 0f),
                    size = Size(filled, size.height),
                )
            },
    )
}
