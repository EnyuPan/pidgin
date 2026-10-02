package ca.uwaterloo.cs346.pidgin.domain.model

/**
 * The person using this device. [handle] is their Pigeon ID, which other users type to
 * send them a letter.
 */
data class Profile(
    val displayName: String,
    val handle: String,
    val home: Place,
    val bio: String = "",
    val mood: String = "",
    val interests: List<String> = emptyList(),
    val acceptsStrangers: Boolean = false
)
