package ca.uwaterloo.cs346.pidgin

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import java.awt.Dimension

fun main() = application {
    val windowState = rememberWindowState(size = DpSize(1100.dp, 780.dp))
    Window(onCloseRequest = ::exitApplication, title = "Pidgin", state = windowState) {
        // Keep the layout from being crushed below a phone-ish size.
        window.minimumSize = Dimension(420, 600)
        App()
    }
}
