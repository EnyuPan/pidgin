package ca.uwaterloo.cs346.pidgin.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButton
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButtonStyle
import ca.uwaterloo.cs346.pidgin.ui.components.Tab
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** Every screen reachable once signed in. */
enum class HomeScreen { Desk, Sky, Dovecote, Write }

/**
 * The signed-in app: the three main screens behind the bottom bar, plus writing a letter.
 * Which screen is showing is purely presentational state (ARCHITECTURE.md, section 7), so
 * it lives here rather than in a ViewModel.
 */
@Composable
fun PidginHome(email: String, onSignOut: () -> Unit) {
    var screen by rememberSaveable { mutableStateOf(HomeScreen.Desk) }
    val openTab: (Tab) -> Unit = { screen = it.toHomeScreen() }

    when (screen) {
        HomeScreen.Desk -> {
            val now = remember {
                Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
            }
            DeskScreen(
                now = now,
                onWriteLetter = { screen = HomeScreen.Write },
                onTabSelected = openTab
            )
        }

        HomeScreen.Sky -> PlaceholderScreen(
            title = "The sky",
            description = "Your pigeons in flight, and everyone else's, on an ink-line map.",
            tab = Tab.Sky,
            onTabSelected = openTab
        )

        HomeScreen.Dovecote -> PlaceholderScreen(
            title = "Dovecote",
            description = "Your profile: what strangers see, and the kinds of letters you'd like.",
            tab = Tab.Dovecote,
            onTabSelected = openTab
        ) {
            Text(
                "Signed in as $email",
                style = MaterialTheme.typography.bodyMedium,
                color = PidginTheme.colors.ink2
            )
            PidginButton("Sign out", onClick = onSignOut, style = PidginButtonStyle.Outlined)
        }

        HomeScreen.Write -> PlaceholderScreen(
            title = "Write a letter",
            description = "Paper is the whole screen, and the date stamps itself in script.",
            onBack = { screen = HomeScreen.Desk }
        )
    }
}

private fun Tab.toHomeScreen(): HomeScreen = when (this) {
    Tab.Desk -> HomeScreen.Desk
    Tab.Sky -> HomeScreen.Sky
    Tab.Dovecote -> HomeScreen.Dovecote
}
