package ca.uwaterloo.cs346.pidgin.domain.usecase

import ca.uwaterloo.cs346.pidgin.domain.model.AppClock
import ca.uwaterloo.cs346.pidgin.domain.model.DeliveryTiming
import ca.uwaterloo.cs346.pidgin.domain.model.FlightPlan
import ca.uwaterloo.cs346.pidgin.domain.model.GreatCircle
import ca.uwaterloo.cs346.pidgin.domain.model.Place
import kotlin.math.roundToLong
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant

/** Works out when a letter sealed now would land. */
class PlanFlightUseCase(private val clock: AppClock) {
    operator fun invoke(origin: Place, destination: Place, timing: DeliveryTiming): FlightPlan {
        val now = clock.now()
        val distanceKm = GreatCircle.distanceKm(origin, destination)
        val arrivesAt = when (timing) {
            DeliveryTiming.PigeonSpeed -> now + pigeonFlightTime(distanceKm)
            DeliveryTiming.StraightAway -> now + STRAIGHT_AWAY
            is DeliveryTiming.OnDate -> {
                val landing = timing.date.atTime(DELIVERY_TIME).toInstant(clock.zone)
                require(landing > now) { "Choose a day in the future." }
                landing
            }
        }
        return FlightPlan(distanceKm = distanceKm, departsAt = now, arrivesAt = arrivesAt)
    }

    companion object {
        /** Racing pigeons average about 80 km/h. */
        const val PIGEON_SPEED_KMH = 80.0

        /** Even a letter across town takes a pigeon some time. */
        val MIN_FLIGHT: Duration = 1.hours

        val STRAIGHT_AWAY: Duration = 1.hours

        /** Letters for a chosen day land with the morning post. */
        val DELIVERY_TIME: LocalTime = LocalTime(9, 0)

        fun pigeonFlightTime(distanceKm: Double): Duration {
            val flight = (distanceKm / PIGEON_SPEED_KMH * 3600).roundToLong().seconds
            return maxOf(flight, MIN_FLIGHT)
        }
    }
}
