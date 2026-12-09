package com.decktimer.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.decktimer.app.ui.theme.ClockTextStyle

private val ReferenceSize = 100.sp

/** Height of the digits relative to the font size, plus a little breathing room. */
private const val DIGIT_HEIGHT_EM = 0.8f

/** Draws [text] on one line, as large as the available width and height allow. */
@Composable
fun CountdownText(
    text: String,
    color: () -> Color,
    description: String,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        // All digits are equally wide, so the size only depends on the shape of the text. Keying on
        // the shape keeps the size rock steady from one second to the next.
        val shape = text.replace(Regex("\\d"), "0")
        val fontSize = remember(shape, constraints, density) {
            val reference = measurer.measure(shape, ClockTextStyle.copy(fontSize = ReferenceSize))
            with(density) {
                val byWidth = ReferenceSize.toPx() * constraints.maxWidth / reference.size.width
                val byHeight = constraints.maxHeight / DIGIT_HEIGHT_EM
                // One percent of slack absorbs rounding between the two measurements.
                (minOf(byWidth, byHeight) * 0.99f).toSp()
            }
        }
        Box(Modifier.clearAndSetSemantics { contentDescription = description }) {
            Text(
                text = text,
                color = color(),
                fontSize = fontSize,
                style = ClockTextStyle,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Visible,
                // The line box is taller than the digits; let it spill rather than shrink the text.
                modifier = Modifier.wrapContentSize(unbounded = true),
            )
        }
    }
}
