package ca.uwaterloo.cs346.pidgin.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme

/*
 * The physical-letter pieces of the wireframes (docs/wire-vellum.png): the ruled paper a
 * letter is written and read on, the wax seal, the envelope a landed letter waits in, and
 * the postmark stamped on a letter once it has flown.
 */

/**
 * Draws the faint ruled lines of letter paper behind the content, one per line of text.
 * [lineHeight] must match the text's line height so the writing sits on the lines.
 */
@Composable
fun Modifier.ruledPaper(lineHeight: TextUnit = 27.sp): Modifier {
    val rule = PidginTheme.colors.rule
    return drawBehind {
        val step = lineHeight.toPx()
        // The first rule sits under the first line of text, just below its baseline.
        var y = step * 0.92f
        while (y < size.height) {
            drawLine(rule, Offset(0f, y), Offset(size.width, y), 1f)
            y += step
        }
    }
}

/** The one moment of colour: a wax seal pressed with an initial. */
@Composable
fun WaxSeal(name: String, modifier: Modifier = Modifier, size: Dp = 68.dp) {
    val colors = PidginTheme.colors
    Box(
        modifier = modifier
            .size(size)
            .background(colors.seal, CircleShape)
            .border(1.dp, colors.onSeal.copy(alpha = 0.35f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            name.firstOrNull()?.uppercase() ?: "P",
            // The initial scales with the seal, so a small seal stays legible.
            style = PidginTheme.script.date.copy(
                fontSize = (size.value * 0.44f).sp,
                lineHeight = TextUnit.Unspecified
            ),
            color = colors.onSeal
        )
    }
}

/**
 * A closed envelope, flap down, sealed with the sender's initial. [sealScale] and
 * [sealAlpha] let the seal break apart when the letter is opened.
 */
@Composable
fun Envelope(
    sealName: String,
    modifier: Modifier = Modifier,
    sealScale: Float = 1f,
    sealAlpha: Float = 1f
) {
    val colors = PidginTheme.colors
    Box(
        modifier = modifier
            .background(colors.paper2)
            .border(1.dp, colors.rule)
            .drawBehind {
                // The flap: two ink-line folds meeting under the seal.
                val fold = Offset(size.width / 2, size.height * 0.56f)
                drawLine(colors.rule, Offset(0f, 0f), fold, 2f)
                drawLine(colors.rule, Offset(size.width, 0f), fold, 2f)
            },
        contentAlignment = Alignment.Center
    ) {
        WaxSeal(
            sealName,
            modifier = Modifier.graphicsLayer {
                scaleX = sealScale
                scaleY = sealScale
                alpha = sealAlpha
            }
        )
    }
}

/** The postmark on a landed letter: where and when it was written, stamped at a tilt. */
@Composable
fun Postmark(lines: List<String>, modifier: Modifier = Modifier) {
    val colors = PidginTheme.colors
    Column(
        modifier = modifier
            .rotate(-7f)
            .border(1.dp, colors.accent)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        lines.forEach { line ->
            Text(line, style = MaterialTheme.typography.labelSmall, color = colors.accent)
        }
    }
}
