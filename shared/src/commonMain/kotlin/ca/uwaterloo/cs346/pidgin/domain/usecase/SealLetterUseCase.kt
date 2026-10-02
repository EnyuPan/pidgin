package ca.uwaterloo.cs346.pidgin.domain.usecase

import ca.uwaterloo.cs346.pidgin.domain.model.DeliveryTiming
import ca.uwaterloo.cs346.pidgin.domain.model.Letter
import ca.uwaterloo.cs346.pidgin.domain.model.LetterDirection
import ca.uwaterloo.cs346.pidgin.domain.model.Recipient
import ca.uwaterloo.cs346.pidgin.domain.repository.DraftRepository
import ca.uwaterloo.cs346.pidgin.domain.repository.LetterRepository
import ca.uwaterloo.cs346.pidgin.domain.repository.ProfileRepository
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.first

/**
 * Seals a draft and sends it. Sealing is permanent: the draft is deleted and the letter
 * can no longer be edited.
 */
class SealLetterUseCase(
    private val drafts: DraftRepository,
    private val letters: LetterRepository,
    private val profiles: ProfileRepository,
    private val planFlight: PlanFlightUseCase
) {
    suspend operator fun invoke(
        draftId: String,
        recipient: Recipient,
        timing: DeliveryTiming
    ): Letter {
        val draft = checkNotNull(drafts.get(draftId)) { "This draft no longer exists." }
        require(draft.body.isNotBlank()) { "A letter needs some words before it can be sealed." }
        val profile =
            checkNotNull(profiles.observeProfile().first()) { "Set up your dovecote first." }
        if (recipient is Recipient.Person) {
            require(recipient.name.isNotBlank()) { "Who is this letter for?" }
        }

        val destination = when (recipient) {
            Recipient.Self -> profile.home
            is Recipient.Person -> recipient.place
        }
        val plan = planFlight(profile.home, destination, timing)
        val letter = Letter(
            id = Uuid.random().toString(),
            direction = LetterDirection.SENT,
            correspondentName = when (recipient) {
                Recipient.Self -> profile.displayName
                is Recipient.Person -> recipient.name.trim()
            },
            correspondentHandle = (recipient as? Recipient.Person)?.handle?.takeIf {
                it.isNotBlank()
            },
            origin = profile.home,
            destination = destination,
            body = draft.body.trim(),
            writtenAt = draft.createdAt,
            sentAt = plan.departsAt,
            arrivesAt = plan.arrivesAt,
            distanceKm = plan.distanceKm,
            toSelf = recipient == Recipient.Self
        )
        letters.send(letter, profile)
        drafts.delete(draftId)
        return letter
    }
}
