package ca.uwaterloo.cs346.pidgin.ui.components

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Shows a short message at the bottom of the screen (a snackbar). Provided by PidginApp,
 * so any screen can call `LocalShowMessage.current("...")` on any platform.
 */
val LocalShowMessage = staticCompositionLocalOf<(String) -> Unit> { {} }
