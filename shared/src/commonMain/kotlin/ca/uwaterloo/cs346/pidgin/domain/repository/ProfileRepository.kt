package ca.uwaterloo.cs346.pidgin.domain.repository

import ca.uwaterloo.cs346.pidgin.domain.model.Profile
import kotlinx.coroutines.flow.Flow

interface ProfileRepository {
    /** Emits null until the user has set up their dovecote. */
    fun observeProfile(): Flow<Profile?>

    suspend fun save(profile: Profile)
}
