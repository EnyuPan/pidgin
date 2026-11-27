package ca.uwaterloo.cs346.pidgin.domain.letter

/**
 * What a letter is written on: the paper and the hand it is written in. A template comes
 * with its own stationery (a birthday letter arrives on a birthday card), the writer can
 * change it, and the recipient reads the letter on the same stationery.
 *
 * This is a domain model, so it only names the choices. How each paper and typeface
 * looks is decided in the UI layer (ui/components/StationeryStyles.kt), and how they are
 * stored is decided in the data layer (the letters.paper and letters.font columns).
 */
data class Stationery(
    val paper: LetterPaper = LetterPaper.Plain,
    val font: LetterFont = LetterFont.Garamond
) {
    companion object {
        val Default = Stationery()
    }
}

/**
 * The papers a letter can be written on. [id] is what is stored in the database, so it
 * must never change once letters have been sent with it.
 */
enum class LetterPaper(val id: String, val label: String) {
    Plain("plain", "Plain"),
    Birthday("birthday", "Birthday card"),
    Blush("blush", "Blush"),
    Parchment("parchment", "Parchment"),
    Airmail("airmail", "Airmail"),
    Notebook("notebook", "Notebook");

    companion object {
        /** Unknown or missing ids (say, from a newer app version) fall back to plain paper. */
        fun fromId(id: String?): LetterPaper = entries.firstOrNull { it.id == id } ?: Plain
    }
}

/**
 * The hands a letter can be written in. [id] is what is stored in the database, so it
 * must never change once letters have been sent with it.
 */
enum class LetterFont(val id: String, val label: String) {
    Garamond("garamond", "Book"),
    Handwritten("handwritten", "Handwritten"),
    Script("script", "Script"),
    Typewriter("typewriter", "Typewriter");

    companion object {
        /** Unknown or missing ids fall back to the book face. */
        fun fromId(id: String?): LetterFont = entries.firstOrNull { it.id == id } ?: Garamond
    }
}
