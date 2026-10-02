package ca.uwaterloo.cs346.pidgin.domain.repository

import ca.uwaterloo.cs346.pidgin.domain.model.LetterTemplate

interface TemplateRepository {
    suspend fun templates(): List<LetterTemplate>
}
