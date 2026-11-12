package ca.uwaterloo.cs346.pidgin.data.location

import ca.uwaterloo.cs346.pidgin.domain.sky.Coordinates
import ca.uwaterloo.cs346.pidgin.domain.sky.LocationSource

/**
 * Asks the platform where the device roughly is, asking the person's permission first
 * where the platform needs it. Null when there is no location service, permission is
 * refused, or no fix arrives in time.
 */
expect suspend fun approximateDeviceLocation(): Coordinates?

class DeviceLocationSource : LocationSource {
    override suspend fun approximate(): Coordinates? = approximateDeviceLocation()
}
