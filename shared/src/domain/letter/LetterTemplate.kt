package ca.uwaterloo.cs346.pidgin.domain.letter

import kotlinx.datetime.LocalDateTime

/**
 * A starting shape for a letter (docs/wire-vellum.png, screen 4). Each template is a first
 * line, not a form: choosing one pre-fills the paper with a date-and-time stamp, a greeting,
 * an opening line and a sign-off, and every line stays editable. It also picks the
 * [stationery] the letter starts on, which the writer can change too.
 */
data class LetterTemplate(
    val id: String,
    val title: String,
    /** The italic sample line shown on the template card. */
    val hint: String,
    val greeting: String,
    val opening: String,
    val closing: String,
    val stationery: Stationery = Stationery.Default
) {
    /**
     * The text that lands on the paper when this template is chosen: the greeting, the
     * opening line, room to write, and the sign-off. The paper itself carries the
     * date-and-time stamp, so the template does not repeat it.
     */
    fun prefill(): String = buildString {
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
        closing = "Happy birthday, with love,",
        stationery = Stationery(LetterPaper.Birthday, LetterFont.Handwritten)
    ),
    LetterTemplate(
        id = "apology",
        title = "An apology",
        hint = "I've been turning it over, and you were right.",
        greeting = "Dear ,",
        opening = "I've been turning it over, and you were right.",
        closing = "With all my regret, and more of my heart,",
        stationery = Stationery(LetterPaper.Parchment, LetterFont.Garamond)
    ),
    LetterTemplate(
        id = "thank-you",
        title = "A thank you",
        hint = "You didn't have to, and you did.",
        greeting = "Dear ,",
        opening = "You didn't have to, and you did.",
        closing = "Gratefully yours,",
        stationery = Stationery(LetterPaper.Notebook, LetterFont.Handwritten)
    ),
    LetterTemplate(
        id = "love-letter",
        title = "A love letter",
        hint = "I'll say it slowly this time.",
        greeting = "My dear ,",
        opening = "I'll say it slowly this time.",
        closing = "Yours, entirely,",
        stationery = Stationery(LetterPaper.Blush, LetterFont.Script)
    ),
    LetterTemplate(
        id = "invitation",
        title = "An invitation",
        hint = "Come. Bring nothing but yourself.",
        greeting = "Dear ,",
        opening = "Come. Bring nothing but yourself.",
        closing = "Hoping to see you soon,",
        stationery = Stationery(LetterPaper.Airmail, LetterFont.Garamond)
    ),
    LetterTemplate(
        id = "future-self",
        title = "To my future self",
        hint = "By the time this lands, I hope...",
        greeting = "Dear future me,",
        opening = "By the time this lands, I hope...",
        closing = "From who you were,",
        stationery = Stationery(LetterPaper.Notebook, LetterFont.Typewriter)
    )
)
