package ca.uwaterloo.cs346.pidgin.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Pidgin's colours, taken from the wireframes (docs/wire-vellum.png and
 * docs/pigeon-wireframes.html). Paper and ink do almost all the work; [seal] is the one
 * moment of colour.
 */
@Immutable
data class PidginPalette(
    val paper: Color,
    val paper2: Color,
    val ink: Color,
    val ink2: Color,
    val rule: Color,
    val accent: Color,
    val seal: Color,
    val onSeal: Color,
    /** Wax-red *text* that stays legible on paper: errors and destructive actions. */
    val sealInk: Color
)

/** The light direction. */
val Vellum = PidginPalette(
    paper = Color(0xFFF5F0E6),
    paper2 = Color(0xFFEEE7DA),
    ink = Color(0xFF1E2235),
    ink2 = Color(0xFF5A5E6E),
    rule = Color(0xFFD8CFBF),
    accent = Color(0xFFB07C86),
    seal = Color(0xFF8A3A44),
    onSeal = Color(0xFFF5F0E6),
    sealInk = Color(0xFF8A3A44)
)

/** The dark direction, used when the system is in dark mode. */
val Midnight = PidginPalette(
    paper = Color(0xFF161B2C),
    paper2 = Color(0xFF1E2438),
    ink = Color(0xFFEAE2D0),
    ink2 = Color(0xFFA39A88),
    rule = Color(0xFF2E3550),
    accent = Color(0xFFC48C96),
    seal = Color(0xFF8A3A44),
    onSeal = Color(0xFFF5F0E6),
    sealInk = Color(0xFFE0909A)
)
