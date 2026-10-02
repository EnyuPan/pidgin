package ca.uwaterloo.cs346.pidgin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ca.uwaterloo.cs346.pidgin.ui.navigation.PidginApp

/** The Android entry point: shows the shared app full-screen. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { PidginApp() }
    }
}
