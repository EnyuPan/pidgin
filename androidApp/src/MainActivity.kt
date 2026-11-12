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

class MainActivity : ComponentActivity() {
    private var onLocationPermission: ((Boolean) -> Unit)? = null
    private val locationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            onLocationPermission?.invoke(granted)
            onLocationPermission = null
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Shared code launches the share sheet and asks for location through these.
        ShareTextContext.applicationContext = applicationContext
        DeviceLocationHost.applicationContext = applicationContext
        DeviceLocationHost.requestPermission = { onResult ->
            onLocationPermission = onResult
            locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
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
