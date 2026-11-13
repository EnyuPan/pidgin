package ca.uwaterloo.cs346.pidgin.ui.format

import ca.uwaterloo.cs346.pidgin.domain.letter.Letter
import kotlin.math.roundToInt
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * How a letter reads once it leaves Pidgin for another app. Pure functions of their
 * inputs, so they are easy to unit test.
 */
object LetterShareFormats {
    /** "A letter from Daniel" — labels the platform share sheet. */
    fun shareTitle(letter: Letter): String = "A letter from ${letter.senderName}"

    /**
     * The letter as plain text any app can hold: who wrote it and where, the date in
     * letter style, the body, and the flight it took.
     */
    fun shareText(letter: Letter, zone: TimeZone): String {
        val written = letter.writtenAt.toLocalDateTime(zone)
        return buildString {
            appendLine("A letter from ${letter.senderName} (@${letter.senderHandle})")
            appendLine("${letter.origin.name} · ${DeskFormats.scriptDate(written.date)}")
            appendLine()
            appendLine(letter.body)
            appendLine()
            append(
                "Sent by pigeon with Pidgin. " +
                    "Flew ${letter.distanceKm.roundToInt()} km " +
                    "from ${letter.origin.name} to ${letter.destination.name}."
            )
        }
    }
}
