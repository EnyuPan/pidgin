package ca.uwaterloo.cs346.pidgin.data.local

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * Room table rows. These are storage shapes only; repositories map them to domain models
 * so nothing above the data layer depends on how the database is laid out.
 */
@Entity(tableName = "letters")
data class LetterEntity(
    @PrimaryKey val id: String,
    val direction: String,
    val correspondentName: String,
    val correspondentHandle: String?,
    val originId: String,
    val originName: String,
    val originCountry: String,
    val originLatitude: Double,
    val originLongitude: Double,
    val destinationId: String,
    val destinationName: String,
    val destinationCountry: String,
    val destinationLatitude: Double,
    val destinationLongitude: Double,
    val body: String,
    val writtenAtMillis: Long,
    val sentAtMillis: Long,
    val arrivesAtMillis: Long,
    val distanceKm: Double,
    val openedAtMillis: Long?,
    val toSelf: Boolean,
    /** False while a sent letter is still waiting to reach Supabase. */
    val uploaded: Boolean
)

@Entity(tableName = "drafts")
data class DraftEntity(
    @PrimaryKey val id: String,
    val body: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

/** There is only ever one profile on a device, stored with [id] 0. */
@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey val id: Int = 0,
    val displayName: String,
    val handle: String,
    val homeId: String,
    val homeName: String,
    val homeCountry: String,
    val homeLatitude: Double,
    val homeLongitude: Double,
    val bio: String,
    val mood: String,
    /** One interest per line. */
    val interests: String,
    val acceptsStrangers: Boolean
)
