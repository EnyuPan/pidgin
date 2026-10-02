package ca.uwaterloo.cs346.pidgin.domain.usecase

import ca.uwaterloo.cs346.pidgin.domain.model.AppClock
import ca.uwaterloo.cs346.pidgin.domain.model.Draft
import ca.uwaterloo.cs346.pidgin.domain.repository.DraftRepository
import kotlin.uuid.Uuid

/** Starts a new draft, optionally beginning with a template's first line. */
class StartDraftUseCase(private val drafts: DraftRepository, private val clock: AppClock) {
    suspend operator fun invoke(opening: String? = null): String {
        val now = clock.now()
        val draft = Draft(
            id = Uuid.random().toString(),
            body = opening.orEmpty(),
            createdAt = now,
            updatedAt = now
        )
        drafts.save(draft)
        return draft.id
    }
}

class GetDraftUseCase(private val drafts: DraftRepository) {
    suspend operator fun invoke(id: String): Draft? = drafts.get(id)
}

/** Saves new words into a draft. Called as the user types, so nothing is lost. */
class SaveDraftUseCase(private val drafts: DraftRepository, private val clock: AppClock) {
    suspend operator fun invoke(draft: Draft, body: String) {
        drafts.save(draft.copy(body = body, updatedAt = clock.now()))
    }
}
