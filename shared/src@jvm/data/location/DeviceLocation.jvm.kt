package ca.uwaterloo.cs346.pidgin.data.location

import ca.uwaterloo.cs346.pidgin.domain.sky.Coordinates

// The desktop JVM has no location service, so skywritings fall back to the chosen place.
actual suspend fun approximateDeviceLocation(): Coordinates? = null

actual val deviceHasLocationService: Boolean = false
