package ca.uwaterloo.cs346.pidgin.domain.model

import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

/**
 * "What time is it, and where?" Use cases and ViewModels ask this instead of reading the
 * system clock directly, so tests can freeze time with [fixed].
 */
class AppClock(
    private val clock: Clock = Clock.System,
    val zone: TimeZone = TimeZone.currentSystemDefault()
) {
    fun now(): Instant = clock.now()

    fun today(): LocalDate = clock.todayIn(zone)

    companion object {
        fun fixed(at: Instant, zone: TimeZone): AppClock = AppClock(
            clock = object : Clock {
                override fun now(): Instant = at
            },
            zone = zone
        )
    }
}
