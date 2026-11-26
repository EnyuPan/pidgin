package ca.uwaterloo.cs346.pidgin.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.sp

private val LocalPalette = staticCompositionLocalOf { Vellum }
private val LocalScript = staticCompositionLocalOf<ScriptStyles> { error("No PidginTheme") }

/** The palettes a person can choose between, as in the wireframes' toggle. */
enum class ThemePreference { System, Vellum, Midnight }

/**
 * Which palette the person asked for. Presentation state only, held app-wide so the
 * welcome screen and the dovecote can both flip it.
 */
object ThemeState {
    var preference by mutableStateOf(ThemePreference.System)
}

/**
 * Wraps the app in Pidgin's look. Material components get a colour scheme built from the
 * palette; custom components read the palette directly through [PidginTheme.colors].
 */
@Composable
fun PidginTheme(content: @Composable () -> Unit) {
    val darkTheme = when (ThemeState.preference) {
        ThemePreference.System -> isSystemInDarkTheme()
        ThemePreference.Vellum -> false
        ThemePreference.Midnight -> true
    }
    val palette = if (darkTheme) Midnight else Vellum
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.ink,
            onPrimary = palette.paper,
            secondary = palette.ink2,
            tertiary = palette.seal,
            onTertiary = palette.onSeal,
            background = palette.paper,
            onBackground = palette.ink,
            surface = palette.paper,
            onSurface = palette.ink,
            surfaceVariant = palette.paper2,
            onSurfaceVariant = palette.ink2,
            surfaceContainerHigh = palette.paper2,
            surfaceContainerHighest = palette.paper2,
            outline = palette.rule,
            outlineVariant = palette.rule,
            error = palette.sealInk
        )
    } else {
        lightColorScheme(
            primary = palette.ink,
            onPrimary = palette.paper,
            secondary = palette.ink2,
            tertiary = palette.seal,
            onTertiary = palette.onSeal,
            background = palette.paper,
            onBackground = palette.ink,
            surface = palette.paper,
            onSurface = palette.ink,
            surfaceVariant = palette.paper2,
            onSurfaceVariant = palette.ink2,
            surfaceContainerHigh = palette.paper2,
            surfaceContainerHighest = palette.paper2,
            outline = palette.rule,
            outlineVariant = palette.rule,
            error = palette.sealInk
        )
    }

    val body = cormorantFamily()
    val script = scriptFamily()
    val typography = remember(body, script) { pidginTypography(body, script) }
    val scriptStyles = remember(script) { ScriptStyles(script) }

    CompositionLocalProvider(LocalPalette provides palette, LocalScript provides scriptStyles) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}

object PidginTheme {
    val colors: PidginPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalPalette.current

    /** The spacing scale. It never changes, so it needs no composition local. */
    val spacing = PidginSpacing

    val shapes = PidginShapes

    /** Italic metadata lines ("Landed 11 days ago", "@handle") in the quieter ink. */
    val meta: TextStyle
        @Composable
        @ReadOnlyComposable
        get() = MaterialTheme.typography.labelMedium.copy(
            fontStyle = FontStyle.Italic,
            lineHeight = 22.sp,
            color = colors.ink2
        )

    val script: ScriptStyles
        @Composable
        @ReadOnlyComposable
        get() = LocalScript.current
}
