package ca.uwaterloo.cs346.pidgin

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import ca.uwaterloo.cs346.pidgin.di.authModule
import ca.uwaterloo.cs346.pidgin.ui.auth.AuthScreen
import org.jetbrains.compose.reload.DevelopmentEntryPoint
import org.koin.compose.KoinApplication
import org.koin.dsl.koinConfiguration

@Composable
@DevelopmentEntryPoint
fun App() {
    KoinApplication(configuration = koinConfiguration { modules(authModule) }) {
        MaterialTheme { AuthScreen() }
    }
}
