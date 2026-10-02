package ca.uwaterloo.cs346.pidgin.ui.viewmodel

import ca.uwaterloo.cs346.pidgin.domain.model.Letter
import ca.uwaterloo.cs346.pidgin.ui.format.LetterFormats
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** One row in a list of letters, already worded for display. */
data class LetterRowUi(
    val id: String,
    val title: String,
    val subtitle: String,
    /** Set while a received letter is still sealed. */
    val sealInitial: String? = null
)

fun Letter.toInFlightRow(now: Instant, zone: TimeZone) = LetterRowUi(
    id = id,
    title = if (toSelf) "To yourself" else "To $correspondentName, ${destination.name}",
    subtitle = LetterFormats.landsIn(arrivesAt, now, zone)
)

fun Letter.toReceivedRow(now: Instant, zone: TimeZone): LetterRowUi {
    val title = if (toSelf) {
        "From yourself, ${writtenAt.toLocalDateTime(zone).year}"
    } else {
        "From $correspondentName, ${origin.name}"
    }
    val landed = LetterFormats.landedAgo(arrivesAt, now, zone)
    return LetterRowUi(
        id = id,
        title = title,
        subtitle = if (isOpened) landed else "$landed. Unopened.",
        sealInitial = if (isOpened) null else correspondentName
    )
}
