package ca.uwaterloo.cs346.pidgin.domain.usecase

import ca.uwaterloo.cs346.pidgin.domain.model.DeliveryTiming
import ca.uwaterloo.cs346.pidgin.fakes.TestData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant

class PlanFlightUseCaseTest {
    private val planFlight = PlanFlightUseCase(TestData.clock())

    @Test
    fun pigeonSpeedFromWaterlooToSeoulTakesAboutFiveAndAHalfDays() {
        val plan = planFlight(TestData.waterloo, TestData.seoul, DeliveryTiming.PigeonSpeed)

        assertTrue(plan.distanceKm in 10_300.0..10_800.0, "distance was ${plan.distanceKm}")
        assertEquals(TestData.now, plan.departsAt)
        val days = plan.duration.inWholeHours / 24.0
        assertTrue(days in 5.3..5.7, "flight took $days days")
    }

    @Test
    fun pigeonSpeedIsDistanceDividedBy80KmPerHour() {
        assertEquals(10.hours, PlanFlightUseCase.pigeonFlightTime(800.0))
    }

    @Test
    fun veryShortFlightsStillTakeTheMinimumFlightTime() {
        val plan = planFlight(TestData.waterloo, TestData.waterloo, DeliveryTiming.PigeonSpeed)

        assertEquals(0.0, plan.distanceKm, 0.001)
        assertEquals(PlanFlightUseCase.MIN_FLIGHT, plan.duration)
    }

    @Test
    fun straightAwayLandsWithinTheHour() {
        val plan = planFlight(TestData.waterloo, TestData.seoul, DeliveryTiming.StraightAway)

        assertEquals(1.hours, plan.duration)
    }

    @Test
    fun aChosenDateLandsWithTheMorningPostInTheSendersTimeZone() {
        val date = LocalDate(2031, 9, 11)
        val plan = planFlight(TestData.waterloo, TestData.seoul, DeliveryTiming.OnDate(date))

        val expected = date.atTime(PlanFlightUseCase.DELIVERY_TIME).toInstant(TestData.zone)
        assertEquals(expected, plan.arrivesAt)
    }

    @Test
    fun aDateThatHasAlreadyPassedIsRejected() {
        assertFailsWith<IllegalArgumentException> {
            planFlight(
                TestData.waterloo,
                TestData.seoul,
                DeliveryTiming.OnDate(LocalDate(2026, 9, 1))
            )
        }
    }
}
