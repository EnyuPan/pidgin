package ca.uwaterloo.cs346.pidgin.domain.model

import kotlin.time.Duration
import kotlin.time.Instant

/** When a sealed letter leaves, when it lands, and how far it flies. */
data class FlightPlan(val distanceKm: Double, val departsAt: Instant, val arrivesAt: Instant) {
    val duration: Duration get() = arrivesAt - departsAt
}
