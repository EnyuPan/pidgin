package ca.uwaterloo.cs346.pidgin.desktop

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyShortcut
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.MenuBar
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import ca.uwaterloo.cs346.pidgin.di.initKoin
import ca.uwaterloo.cs346.pidgin.ui.navigation.AppCommand
import ca.uwaterloo.cs346.pidgin.ui.navigation.PidginApp
import java.awt.Dimension
import kotlinx.coroutines.flow.MutableSharedFlow

/**
 * The desktop entry point. Desktop apps are expected to have a menu bar, keyboard
 * shortcuts and a resizable window (CS 346 product requirements), so this wraps the
 * shared UI in all three.
 */
fun main() {
    initKoin()
    val commands = MutableSharedFlow<AppCommand>(extraBufferCapacity = 1)

    application {
        val state = rememberWindowState(size = DpSize(460.dp, 860.dp))
        Window(onCloseRequest = ::exitApplication, title = "Pidgin", state = state) {
            window.minimumSize = Dimension(380, 600)
            MenuBar {
                Menu("File") {
                    Item(
                        "New letter",
                        shortcut = KeyShortcut(Key.N, ctrl = true),
                        onClick = { commands.tryEmit(AppCommand.NewLetter) }
                    )
                    Separator()
                    Item(
                        "Quit",
                        shortcut = KeyShortcut(Key.Q, ctrl = true),
                        onClick = ::exitApplication
                    )
                }
                Menu("View") {
                    Item(
                        "Desk",
                        shortcut = KeyShortcut(Key.One, ctrl = true),
                        onClick = { commands.tryEmit(AppCommand.ShowDesk) }
                    )
                    Item(
                        "Sky",
                        shortcut = KeyShortcut(Key.Two, ctrl = true),
                        onClick = { commands.tryEmit(AppCommand.ShowSky) }
                    )
                    Item(
                        "Dovecote",
                        shortcut = KeyShortcut(Key.Three, ctrl = true),
                        onClick = { commands.tryEmit(AppCommand.ShowDovecote) }
                    )
                }
            }
            PidginApp(commands)
        }
    }
}
