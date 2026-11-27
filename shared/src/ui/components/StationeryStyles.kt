package ca.uwaterloo.cs346.pidgin.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.uwaterloo.cs346.pidgin.domain.letter.LetterFont
import ca.uwaterloo.cs346.pidgin.domain.letter.LetterPaper
import ca.uwaterloo.cs346.pidgin.domain.letter.Stationery
import ca.uwaterloo.cs346.pidgin.resources.Res
import ca.uwaterloo.cs346.pidgin.resources.courier_prime_regular
import ca.uwaterloo.cs346.pidgin.resources.kalam_regular
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme
import kotlin.math.max
import kotlin.random.Random
import org.jetbrains.compose.resources.Font

/*
 * How each piece of stationery looks. The domain only names a paper and a typeface
 * (domain/letter/Stationery.kt); this file turns those names into colours, fonts and
 * drawings. Everything is drawn with Compose, so there are no image files to ship.
 *
 * Plain paper follows the app's light or dark palette, like the paper letters were
 * always written on. The other papers are physical objects with their own colours, so
 * a birthday card stays a birthday card in dark mode.
 */

/** The colours and text style a letter is written in on a piece of stationery. */
@Immutable
data class StationeryLook(
    val background: Color,
    val ink: Color,
    val ink2: Color,
    val rule: Color,
    val textStyle: TextStyle
)

/** Resolves [stationery] into colours and a text style. [compact] shrinks the type for previews. */
@Composable
fun stationeryLook(stationery: Stationery, compact: Boolean = false): StationeryLook {
    val theme = PidginTheme.colors
    val colors = when (stationery.paper) {
        LetterPaper.Plain -> PaperColors(theme.paper, theme.ink, theme.ink2, theme.rule)
        LetterPaper.Birthday -> BirthdayColors
        LetterPaper.Blush -> BlushColors
        LetterPaper.Parchment -> ParchmentColors
        LetterPaper.Airmail -> AirmailColors
        LetterPaper.Notebook -> NotebookColors
    }
    val style = fontStyle(stationery.font).let { style ->
        if (compact) {
            style.copy(fontSize = style.fontSize * 0.8f, lineHeight = style.lineHeight * 0.8f)
        } else {
            style
        }
    }
    return StationeryLook(
        background = colors.background,
        ink = colors.ink,
        ink2 = colors.ink2,
        rule = colors.rule,
        textStyle = style.copy(color = colors.ink)
    )
}

/** The typeface behind each [LetterFont], sized so each reads about the same. */
@Composable
private fun fontStyle(font: LetterFont): TextStyle = when (font) {
    LetterFont.Garamond -> MaterialTheme.typography.bodyLarge
    LetterFont.Handwritten -> TextStyle(
        fontFamily = FontFamily(Font(Res.font.kalam_regular)),
        fontSize = 18.sp,
        lineHeight = 28.sp
    )
    LetterFont.Script -> TextStyle(
        fontFamily = PidginTheme.script.family,
        fontSize = 25.sp,
        lineHeight = 34.sp
    )
    LetterFont.Typewriter -> TextStyle(
        fontFamily = FontFamily(Font(Res.font.courier_prime_regular)),
        fontSize = 16.sp,
        lineHeight = 26.sp
    )
}

/**
 * A sheet of stationery: the paper's colour and decoration, with [content] placed where
 * the writing goes. When [ruled] is set, rules are drawn [lineHeight] apart so the writing
 * sits on them. [compact] is for small previews such as the template cards.
 */
@Composable
fun StationerySheet(
    stationery: Stationery,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    ruled: Boolean = !compact,
    lineHeight: TextUnit = stationeryLook(stationery, compact).textStyle.lineHeight,
    content: @Composable BoxScope.() -> Unit
) {
    val look = stationeryLook(stationery, compact)
    val paper = stationery.paper
    // Plain paper at full size is the screen itself, exactly as letters looked before
    // stationery existed. Everything else is a sheet laid on the desk.
    val onTheDesk = paper != LetterPaper.Plain || compact
    val inset = writingInset(paper, compact)
    Box(
        modifier = modifier
            .then(
                if (onTheDesk) {
                    // Clipped so the decoration never draws past the edge of the sheet.
                    Modifier
                        .clipToBounds()
                        .background(look.background)
                        .border(1.dp, PidginTheme.colors.rule)
                } else {
                    Modifier
                }
            )
            .drawBehind {
                drawPaper(paper, look, compact)
                if (ruled) {
                    // Notebook rules run edge to edge; on other papers they stop at the margins.
                    val fullWidth = paper == LetterPaper.Notebook
                    drawRules(
                        rule = look.rule,
                        step = lineHeight.toPx(),
                        top = inset.calculateTopPadding().toPx(),
                        left = if (fullWidth) {
                            0f
                        } else {
                            inset.calculateLeftPadding(
                                layoutDirection
                            ).toPx()
                        },
                        right = size.width -
                            if (fullWidth) {
                                0f
                            } else {
                                inset.calculateRightPadding(
                                    layoutDirection
                                ).toPx()
                            }
                    )
                }
            }
            .padding(inset),
        content = content
    )
}

/** Where the writing starts on each paper, clear of its decoration. */
private fun writingInset(paper: LetterPaper, compact: Boolean): PaddingValues {
    if (compact) {
        return when (paper) {
            LetterPaper.Birthday -> PaddingValues(
                start = 12.dp,
                top = 22.dp,
                end = 12.dp,
                bottom = 10.dp
            )
            LetterPaper.Airmail -> PaddingValues(14.dp)
            LetterPaper.Notebook -> PaddingValues(
                start = 22.dp,
                top = 10.dp,
                end = 10.dp,
                bottom = 10.dp
            )
            else -> PaddingValues(12.dp)
        }
    }
    return when (paper) {
        LetterPaper.Plain -> PaddingValues(0.dp)
        LetterPaper.Birthday -> PaddingValues(
            start = 24.dp,
            top = 44.dp,
            end = 24.dp,
            bottom = 24.dp
        )
        LetterPaper.Blush -> PaddingValues(22.dp)
        LetterPaper.Parchment -> PaddingValues(20.dp)
        LetterPaper.Airmail -> PaddingValues(26.dp)
        LetterPaper.Notebook -> PaddingValues(
            start = 44.dp,
            top = 18.dp,
            end = 16.dp,
            bottom = 16.dp
        )
    }
}

private fun DrawScope.drawRules(rule: Color, step: Float, top: Float, left: Float, right: Float) {
    // The first rule sits under the first line of text, just below its baseline.
    var y = top + step * 0.92f
    while (y < size.height) {
        drawLine(rule, Offset(left, y), Offset(right, y), 1f)
        y += step
    }
}

private fun DrawScope.drawPaper(paper: LetterPaper, look: StationeryLook, compact: Boolean) {
    val scale = if (compact) 0.55f else 1f
    when (paper) {
        LetterPaper.Plain -> Unit
        LetterPaper.Birthday -> drawBirthdayCard(scale)
        LetterPaper.Blush -> drawBlushBorder(scale)
        LetterPaper.Parchment -> drawRect(
            Brush.radialGradient(
                listOf(Color.Transparent, Color(0x33805A2A)),
                center = Offset(size.width / 2, size.height / 2),
                radius = max(size.width, size.height) * 0.75f
            )
        )
        LetterPaper.Airmail -> drawAirmailBorder(scale)
        LetterPaper.Notebook -> {
            val margin = (if (compact) 16.dp else 32.dp).toPx()
            drawLine(NotebookMargin, Offset(margin, 0f), Offset(margin, size.height), 1.5f)
        }
    }
}

/** Bunting strung across the top and confetti scattered around the edges. */
private fun DrawScope.drawBirthdayCard(scale: Float) {
    val flagWidth = 20.dp.toPx() * scale
    val flagHeight = 18.dp.toPx() * scale
    val gap = 6.dp.toPx() * scale
    val top = 8.dp.toPx() * scale
    val sag = 10.dp.toPx() * scale
    fun stringY(x: Float): Float {
        val t = x / size.width
        return top + sag * 4 * t * (1 - t)
    }
    drawPath(
        Path().apply {
            moveTo(0f, stringY(0f))
            var x = 0f
            while (x <= size.width) {
                lineTo(x, stringY(x))
                x += 4f
            }
        },
        BirthdayString,
        style = Stroke(1.dp.toPx())
    )
    var x = gap
    var colour = 0
    while (x + flagWidth < size.width) {
        val y = stringY(x + flagWidth / 2)
        drawPath(
            Path().apply {
                moveTo(x, stringY(x))
                lineTo(x + flagWidth, stringY(x + flagWidth))
                lineTo(x + flagWidth / 2, y + flagHeight)
                close()
            },
            ConfettiColours[colour % ConfettiColours.size]
        )
        x += flagWidth + gap
        colour++
    }

    // Confetti only in a band around the edges, so it never sits under the writing.
    val band = 18.dp.toPx() * scale
    val piece = 5.dp.toPx() * scale
    val random = Random(CONFETTI_SEED)
    repeat(70) { i ->
        val edge = random.nextInt(3)
        val along = random.nextFloat()
        val across = random.nextFloat() * band
        val centre = when (edge) {
            0 -> Offset(across, top + sag + flagHeight + along * size.height)
            1 -> Offset(size.width - across, top + sag + flagHeight + along * size.height)
            else -> Offset(along * size.width, size.height - across)
        }
        if (centre.y > size.height) return@repeat
        val colour = ConfettiColours[i % ConfettiColours.size]
        rotate(random.nextFloat() * 180f, centre) {
            if (i % 3 == 0) {
                drawCircle(colour, piece * 0.45f, centre)
            } else {
                drawRect(
                    colour,
                    topLeft = centre - Offset(piece / 2, piece / 5),
                    size = Size(piece, piece * 0.4f)
                )
            }
        }
    }
}

/** A double rose border, as on good writing paper. */
private fun DrawScope.drawBlushBorder(scale: Float) {
    val outer = 8.dp.toPx() * scale
    val inner = 12.dp.toPx() * scale
    listOf(outer to 1.5f, inner to 0.75f).forEach { (inset, width) ->
        drawRect(
            BlushBorder,
            topLeft = Offset(inset, inset),
            size = Size(size.width - inset * 2, size.height - inset * 2),
            style = Stroke(width.dp.toPx())
        )
    }
}

/** Red and blue airmail stripes around the edge. */
private fun DrawScope.drawAirmailBorder(scale: Float) {
    val band = 10.dp.toPx() * scale
    val stripe = 9.dp.toPx() * scale
    clipRect(band, band, size.width - band, size.height - band, clipOp = ClipOp.Difference) {
        val period = stripe * 4
        var x = -size.height
        var i = 0
        while (x < size.width + size.height) {
            val colour = if (i % 2 == 0) AirmailRed else AirmailBlue
            drawLine(
                colour,
                Offset(x, size.height),
                Offset(x + size.height, 0f),
                strokeWidth = stripe
            )
            x += period / 2
            i++
        }
    }
}

private data class PaperColors(
    val background: Color,
    val ink: Color,
    val ink2: Color,
    val rule: Color
)

private val BirthdayColors = PaperColors(
    background = Color(0xFFFFF7E6),
    ink = Color(0xFF2E2A3D),
    ink2 = Color(0xFF6E6878),
    rule = Color(0xFFF0DFC0)
)
private val BlushColors = PaperColors(
    background = Color(0xFFF8E8E6),
    ink = Color(0xFF4A2231),
    ink2 = Color(0xFF85606B),
    rule = Color(0xFFEBCACB)
)
private val ParchmentColors = PaperColors(
    background = Color(0xFFEEDFBF),
    ink = Color(0xFF3B2716),
    ink2 = Color(0xFF6E5638),
    rule = Color(0xFFDCC79F)
)
private val AirmailColors = PaperColors(
    background = Color(0xFFFAF8F2),
    ink = Color(0xFF1C2A4A),
    ink2 = Color(0xFF59647D),
    rule = Color(0xFFE2E0D8)
)
private val NotebookColors = PaperColors(
    background = Color(0xFFFCFCF8),
    ink = Color(0xFF1F2D4D),
    ink2 = Color(0xFF5B6680),
    rule = Color(0xFFBCD0E6)
)

private val ConfettiColours = listOf(
    Color(0xFFE58FA6),
    Color(0xFF6CC1B6),
    Color(0xFFF2C14E),
    Color(0xFF9B8FD9),
    Color(0xFFEF8A5B)
)
private val BirthdayString = Color(0xFFB9A88C)
private val BlushBorder = Color(0xFFC98A93)
private val AirmailRed = Color(0xFFC8423F)
private val AirmailBlue = Color(0xFF27477F)
private val NotebookMargin = Color(0xFFE2999B)

private const val CONFETTI_SEED = 49
