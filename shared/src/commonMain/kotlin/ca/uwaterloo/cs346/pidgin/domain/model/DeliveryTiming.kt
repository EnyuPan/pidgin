package ca.uwaterloo.cs346.pidgin.domain.model

import kotlinx.datetime.LocalDate

/** The "When should it land?" choice on the seal screen. */
sealed interface DeliveryTiming {
    /** Arrives as fast as a real pigeon could fly the distance. */
    data object PigeonSpeed : DeliveryTiming

    /** Arrives on a chosen day, such as a birthday or years from now. */
    data class OnDate(val date: LocalDate) : DeliveryTiming

    /** Arrives within the hour. */
    data object StraightAway : DeliveryTiming
}
