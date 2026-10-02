package ca.uwaterloo.cs346.pidgin.data.repository

import ca.uwaterloo.cs346.pidgin.data.local.BuiltInContent
import ca.uwaterloo.cs346.pidgin.data.local.DraftDao
import ca.uwaterloo.cs346.pidgin.data.local.ProfileDao
import ca.uwaterloo.cs346.pidgin.data.local.toDomain
import ca.uwaterloo.cs346.pidgin.data.local.toEntity
import ca.uwaterloo.cs346.pidgin.domain.model.Draft
import ca.uwaterloo.cs346.pidgin.domain.model.LetterTemplate
import ca.uwaterloo.cs346.pidgin.domain.model.Place
import ca.uwaterloo.cs346.pidgin.domain.model.Profile
import ca.uwaterloo.cs346.pidgin.domain.repository.DraftRepository
import ca.uwaterloo.cs346.pidgin.domain.repository.PlaceRepository
import ca.uwaterloo.cs346.pidgin.domain.repository.ProfileRepository
import ca.uwaterloo.cs346.pidgin.domain.repository.TemplateRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DraftRepositoryImpl(private val dao: DraftDao) : DraftRepository {
    override suspend fun get(id: String): Draft? = dao.get(id)?.toDomain()

    override suspend fun save(draft: Draft) = dao.upsert(draft.toEntity())

    override suspend fun delete(id: String) = dao.delete(id)
}

class ProfileRepositoryImpl(private val dao: ProfileDao) : ProfileRepository {
    override fun observeProfile(): Flow<Profile?> = dao.observe().map { it?.toDomain() }

    override suspend fun save(profile: Profile) = dao.upsert(profile.toEntity())
}

class PlaceRepositoryImpl : PlaceRepository {
    override suspend fun places(): List<Place> = BuiltInContent.places.sortedBy { it.name }
}

class TemplateRepositoryImpl : TemplateRepository {
    override suspend fun templates(): List<LetterTemplate> = BuiltInContent.templates
}
