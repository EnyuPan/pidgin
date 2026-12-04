package ca.uwaterloo.cs346.pidgin.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Process
import ca.uwaterloo.cs346.pidgin.domain.sky.Coordinates
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * What the location lookup needs from the running app. The activity sets these once at
 * startup: shared code cannot reach a Context or show a permission prompt on its own.
 */
object DeviceLocationHost {
    lateinit var applicationContext: Context

    /** Shows the coarse-location prompt and reports whether it was granted. */
    var requestPermission: ((onResult: (Boolean) -> Unit) -> Unit)? = null
}

actual suspend fun approximateDeviceLocation(): Coordinates? {
    val context = DeviceLocationHost.applicationContext
    if (!hasCoarsePermission(context) && !askForPermission()) return null
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        ?: return null
    val location = try {
        currentLocation(context, manager) ?: lastKnownLocation(manager)
    } catch (e: SecurityException) {
        null
    }
    return location?.let { Coordinates(it.latitude, it.longitude) }
}

private fun hasCoarsePermission(context: Context): Boolean = context.checkPermission(
    Manifest.permission.ACCESS_COARSE_LOCATION,
    Process.myPid(),
    Process.myUid()
) == PackageManager.PERMISSION_GRANTED

private suspend fun askForPermission(): Boolean {
    val request = DeviceLocationHost.requestPermission ?: return false
    return withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { continuation ->
            request { granted -> if (continuation.isActive) continuation.resume(granted) }
        }
    }
}

@SuppressLint("MissingPermission")
private suspend fun currentLocation(context: Context, manager: LocationManager): Location? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
    val providers = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
        add(LocationManager.NETWORK_PROVIDER)
        add(LocationManager.GPS_PROVIDER)
    }
    val provider = providers.firstOrNull { manager.isProviderEnabled(it) } ?: return null
    return withTimeoutOrNull(LOCATION_TIMEOUT_MILLIS) {
        suspendCancellableCoroutine { continuation ->
            val cancel = CancellationSignal()
            continuation.invokeOnCancellation { cancel.cancel() }
            manager.getCurrentLocation(provider, cancel, context.mainExecutor) { location ->
                if (continuation.isActive) continuation.resume(location)
            }
        }
    }
}

@SuppressLint("MissingPermission")
private fun lastKnownLocation(manager: LocationManager): Location? = manager
    .getProviders(true)
    .mapNotNull { manager.getLastKnownLocation(it) }
    .maxByOrNull { it.time }

private const val LOCATION_TIMEOUT_MILLIS = 6_000L

actual val deviceHasLocationService: Boolean = true
