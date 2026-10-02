package ca.uwaterloo.cs346.pidgin.ui.navigation

import kotlinx.serialization.Serializable

/**
 * Every screen in the app. Navigation Compose turns these into routes, so arguments such
 * as [Write.draftId] are type-checked instead of being pasted into strings.
 */
sealed interface Destination {
    @Serializable data object Welcome : Destination

    @Serializable data object ProfileSetup : Destination

    @Serializable data object Desk : Destination

    @Serializable data object Sky : Destination

    @Serializable data object Dovecote : Destination

    @Serializable data object Templates : Destination

    @Serializable data class Write(val draftId: String) : Destination

    @Serializable data class Seal(val draftId: String) : Destination

    @Serializable data class Landed(val letterId: String) : Destination

    @Serializable data class Reading(val letterId: String) : Destination
}
