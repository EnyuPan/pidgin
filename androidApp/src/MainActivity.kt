package ca.uwaterloo.cs346.pidgin

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import ca.uwaterloo.cs346.pidgin.data.location.DeviceLocationHost
import ca.uwaterloo.cs346.pidgin.data.voice.VoiceHost

class MainActivity : ComponentActivity() {
    private var onLocationPermission: ((Boolean) -> Unit)? = null
    private val locationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            onLocationPermission?.invoke(granted)
            onLocationPermission = null
        }
    private var onMicrophonePermission: ((Boolean) -> Unit)? = null
    private val microphonePermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            onMicrophonePermission?.invoke(granted)
            onMicrophonePermission = null
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Shared code launches the share sheet, and asks for location and the microphone,
        // through these.
        ShareTextContext.applicationContext = applicationContext
        DeviceLocationHost.applicationContext = applicationContext
        DeviceLocationHost.requestPermission = { onResult ->
            onLocationPermission = onResult
            locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        VoiceHost.applicationContext = applicationContext
        VoiceHost.requestPermission = { onResult ->
            onMicrophonePermission = onResult
            microphonePermission.launch(Manifest.permission.RECORD_AUDIO)
        }
        setContent {
            App()
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
