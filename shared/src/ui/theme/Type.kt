package ca.uwaterloo.cs346.pidgin.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import ca.uwaterloo.cs346.pidgin.resources.Res
import ca.uwaterloo.cs346.pidgin.resources.cormorant_garamond_italic
import ca.uwaterloo.cs346.pidgin.resources.cormorant_garamond_medium
import ca.uwaterloo.cs346.pidgin.resources.cormorant_garamond_regular
import ca.uwaterloo.cs346.pidgin.resources.cormorant_garamond_semibold
import ca.uwaterloo.cs346.pidgin.resources.pinyon_script_regular
import org.jetbrains.compose.resources.Font

/*
 * Fonts are Compose Multiplatform resources (shared/composeResources/font),
 * so the same files are used on every platform. Loading a resource font is @Composable,
 * which is why the typography is built inside PidginTheme rather than as a constant.
 */

/** Cormorant Garamond for everything people read. */
@Composable
internal fun cormorantFamily(): FontFamily = FontFamily(
    Font(Res.font.cormorant_garamond_regular, FontWeight.Normal),
    Font(Res.font.cormorant_garamond_medium, FontWeight.Medium),
    Font(Res.font.cormorant_garamond_semibold, FontWeight.SemiBold),
    Font(Res.font.cormorant_garamond_italic, FontWeight.Normal, FontStyle.Italic)
)

/** Pinyon Script for the handwritten touches: the wordmark, dates and signatures. */
@Composable
internal fun scriptFamily(): FontFamily = FontFamily(Font(Res.font.pinyon_script_regular))

internal fun pidginTypography(body: FontFamily, script: FontFamily) = Typography(
    // The "Pidgin" wordmark on the welcome screen.
    displayLarge = TextStyle(fontFamily = script, fontSize = 84.sp, lineHeight = 88.sp),
    // Screen titles such as "Seal and send".
    headlineMedium = TextStyle(
        fontFamily = body,
        fontWeight = FontWeight.Medium,
        fontSize = 34.sp,
        lineHeight = 38.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = body,
        fontWeight = FontWeight.Medium,
        fontSize = 27.sp,
        lineHeight = 31.sp
    ),
    // Section headings such as "In flight".
    titleLarge = TextStyle(
        fontFamily = body,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp
    ),
    // Row titles such as "From Enyu Pan, Waterloo".
    titleMedium = TextStyle(fontFamily = body, fontSize = 20.sp, lineHeight = 26.sp),
    bodyLarge = TextStyle(fontFamily = body, fontSize = 19.sp, lineHeight = 28.sp),
    bodyMedium = TextStyle(fontFamily = body, fontSize = 17.sp, lineHeight = 24.sp),
    bodySmall = TextStyle(fontFamily = body, fontSize = 15.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontFamily = body, fontWeight = FontWeight.Medium, fontSize = 19.sp),
    labelMedium = TextStyle(fontFamily = body, fontSize = 16.sp),
    labelSmall = TextStyle(fontFamily = body, fontSize = 14.sp)
)

/** Script styles that have no Material equivalent. Read them with PidginTheme.script. */
@Immutable
data class ScriptStyles(
    val family: FontFamily,
    val date: TextStyle = TextStyle(fontFamily = family, fontSize = 30.sp, lineHeight = 34.sp),
    val stamp: TextStyle = TextStyle(fontFamily = family, fontSize = 23.sp, lineHeight = 30.sp),
    val signature: TextStyle = TextStyle(fontFamily = family, fontSize = 30.sp, lineHeight = 34.sp)
)
