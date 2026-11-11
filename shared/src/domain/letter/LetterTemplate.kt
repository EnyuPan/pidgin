package ca.uwaterloo.cs346.pidgin.domain.letter

import kotlinx.datetime.LocalDateTime

/**
 * A starting shape for a letter (docs/wire-vellum.png, screen 4). Each template is a first
 * line, not a form: choosing one pre-fills the paper with a date-and-time stamp, a greeting,
 * an opening line and a sign-off, and every line stays editable.
 */
data class LetterTemplate(
    val id: String,
    val title: String,
    /** The italic sample line shown on the template card. */
    val hint: String,
    val greeting: String,
    val opening: String,
    val closing: String
) {
    /**
     * The text that lands on the paper when this template is chosen: the moment of writing
     * stamped in full, then the greeting, the opening line, room to write, and the sign-off.
     */
    fun prefill(writtenAt: LocalDateTime): String = buildString {
        appendLine(stamp(writtenAt))
        appendLine()
        appendLine(greeting)
        appendLine()
        appendLine(opening)
        appendLine()
        appendLine()
        append(closing)
    }

    companion object {
        /** "11 September 2026, 9:41 AM" — the stamp at the top of the paper. */
        fun stamp(writtenAt: LocalDateTime): String {
            val month = writtenAt.month.name.lowercase().replaceFirstChar(Char::uppercase)
            val hour = when (writtenAt.hour % 12) {
                0 -> 12
                else -> writtenAt.hour % 12
            }
            val minute = writtenAt.minute.toString().padStart(2, '0')
            val period = if (writtenAt.hour < 12) "AM" else "PM"
            return "${writtenAt.day} $month ${writtenAt.year}, $hour:$minute $period"
        }
    }
}

/** The built-in templates, in the order they appear on the picker. */
val letterTemplates = listOf(
    LetterTemplate(
        id = "birthday",
        title = "A birthday",
        hint = "Another year of you, which I count as luck.",
        greeting = "Dear ,",
        opening = "Another year of you, which I count as luck.",
        closing = "Happy birthday, with love,"
    ),
    LetterTemplate(
        id = "apology",
        title = "An apology",
        hint = "I've been turning it over, and you were right.",
        greeting = "Dear ,",
        opening = "I've been turning it over, and you were right.",
        closing = "With all my regret, and more of my heart,"
    ),
    LetterTemplate(
        id = "thank-you",
        title = "A thank you",
        hint = "You didn't have to, and you did.",
        greeting = "Dear ,",
        opening = "You didn't have to, and you did.",
        closing = "Gratefully yours,"
    ),
    LetterTemplate(
        id = "love-letter",
        title = "A love letter",
        hint = "I'll say it slowly this time.",
        greeting = "My dear ,",
        opening = "I'll say it slowly this time.",
        closing = "Yours, entirely,"
    ),
    LetterTemplate(
        id = "invitation",
        title = "An invitation",
        hint = "Come. Bring nothing but yourself.",
        greeting = "Dear ,",
        opening = "Come. Bring nothing but yourself.",
        closing = "Hoping to see you soon,"
    ),
    LetterTemplate(
        id = "future-self",
        title = "To my future self",
        hint = "By the time this lands, I hope...",
        greeting = "Dear future me,",
        opening = "By the time this lands, I hope...",
        closing = "From who you were,"
    )
)
