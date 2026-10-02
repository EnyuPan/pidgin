package ca.uwaterloo.cs346.pidgin.domain.usecase

import ca.uwaterloo.cs346.pidgin.domain.model.AppClock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Emits the current time immediately and then every [period]. Letters land as time
 * passes, so anything that depends on "now" combines with this flow to stay fresh.
 */
fun AppClock.ticks(period: Duration = 1.minutes): Flow<Instant> = flow {
    while (true) {
        emit(now())
        delay(period)
    }
}
