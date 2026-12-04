package ca.uwaterloo.cs346.pidgin.ui.letter

import ca.uwaterloo.cs346.pidgin.domain.letter.Place
import ca.uwaterloo.cs346.pidgin.domain.profile.Profile

/** Short notes under the route on the seal screen, saying why an end is blank. */
object RouteHints {
    /** Shown while the sender has no home city, so pigeons don't know where to start. */
    fun origin(senderHome: Place?): String? = if (senderHome == null) {
        "Set your home city in your profile so pigeons know where to fly from."
    } else {
        null
    }

    /** Shown when the recipient is known but hasn't set a home city, until one is chosen. */
    fun destination(recipient: Profile?, destination: Place?): String? =
        if (recipient != null && recipient.homeCity == null && destination == null) {
            "@${recipient.handle} hasn't set a home city. Choose where it flies to."
        } else {
            null
        }
}
