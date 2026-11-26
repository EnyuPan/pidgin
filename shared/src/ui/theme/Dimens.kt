package ca.uwaterloo.cs346.pidgin.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.unit.dp

/**
 * Pidgin's spacing scale: a 4-point grid. Prefer the semantic names (a screen's margins, the
 * gap between sections) and fall back to the raw steps for everything else.
 * Read it with PidginTheme.spacing.
 */
object PidginSpacing {
    // The raw scale.
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp

    // The semantic names.
    val screenHorizontal = 24.dp
    val screenVertical = 20.dp

    /** Side margins on a big window, from [wideBreakpoint] up. */
    val screenHorizontalWide = 48.dp

    /** From this window width up (desktop, tablets), screens get the wider margins. */
    val wideBreakpoint = 720.dp

    /** The gap between the sections of a screen. */
    val sectionGap = 32.dp

    /** The gap between the items inside a section. */
    val itemGap = 12.dp
}

/** Pidgin's shapes: pills for buttons and chips. */
object PidginShapes {
    val pill = CircleShape
}
