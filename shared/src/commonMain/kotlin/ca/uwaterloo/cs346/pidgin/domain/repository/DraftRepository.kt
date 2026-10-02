package ca.uwaterloo.cs346.pidgin.domain.repository

import ca.uwaterloo.cs346.pidgin.domain.model.Draft

interface DraftRepository {
    suspend fun get(id: String): Draft?

    /** Inserts or replaces the draft with the same id. */
    suspend fun save(draft: Draft)

    suspend fun delete(id: String)
}
