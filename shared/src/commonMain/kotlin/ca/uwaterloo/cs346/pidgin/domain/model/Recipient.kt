package ca.uwaterloo.cs346.pidgin.domain.model

/** Who a letter is addressed to. */
sealed interface Recipient {
    /** A letter to your future self. It lands in your own Desk. */
    data object Self : Recipient

    /**
     * Someone else. [handle] is their Pigeon ID; without one the letter is only kept
     * on this device.
     */
    data class Person(val name: String, val place: Place, val handle: String?) : Recipient
}
