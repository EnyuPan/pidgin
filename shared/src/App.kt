package ca.uwaterloo.cs346.pidgin

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ca.uwaterloo.cs346.pidgin.di.authModule
import ca.uwaterloo.cs346.pidgin.di.friendModule
import ca.uwaterloo.cs346.pidgin.di.letterModule
import ca.uwaterloo.cs346.pidgin.di.profileModule
import ca.uwaterloo.cs346.pidgin.di.skyModule
import ca.uwaterloo.cs346.pidgin.di.voiceModule
import ca.uwaterloo.cs346.pidgin.ui.auth.AuthScreen
import ca.uwaterloo.cs346.pidgin.ui.auth.AuthViewModel
import ca.uwaterloo.cs346.pidgin.ui.screens.PidginHome
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme
import org.jetbrains.compose.reload.DevelopmentEntryPoint
import org.koin.compose.KoinApplication
import org.koin.compose.viewmodel.koinViewModel
import org.koin.dsl.koinConfiguration

/** The app's root on every platform: log in first, then the Desk and the other screens. */
@Composable
@DevelopmentEntryPoint
fun App() {
    KoinApplication(
        configuration = koinConfiguration {
            modules(authModule, profileModule, friendModule, letterModule, skyModule, voiceModule)
        }
    ) {
        PidginTheme {
            Surface(color = MaterialTheme.colorScheme.background) {
                val auth: AuthViewModel = koinViewModel()
                val user by auth.user.collectAsStateWithLifecycle()
                when (val signedIn = user) {
                    null -> AuthScreen(auth)
                    else -> PidginHome(
                        email = signedIn.email,
                        // Keyed by user so a new sign-in never shows the previous user's profile.
                        profile = koinViewModel(key = "profile:${signedIn.id}"),
                        onSignOut = auth::signOut
                    )
                }
            }
        }
    }
}
