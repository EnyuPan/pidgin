package ca.uwaterloo.cs346.pidgin.domain.model

import kotlin.time.Instant

/** An unsealed letter. Drafts can change freely; sealing turns one into a [Letter]. */
data class Draft(val id: String, val body: String, val createdAt: Instant, val updatedAt: Instant)
