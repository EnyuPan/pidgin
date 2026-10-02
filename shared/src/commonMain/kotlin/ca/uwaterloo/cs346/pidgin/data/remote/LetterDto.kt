package ca.uwaterloo.cs346.pidgin.data.remote

import ca.uwaterloo.cs346.pidgin.data.local.LetterEntity
import ca.uwaterloo.cs346.pidgin.domain.model.Letter
import ca.uwaterloo.cs346.pidgin.domain.model.LetterDirection
import ca.uwaterloo.cs346.pidgin.domain.model.Profile
import kotlin.time.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A row in the Supabase `letters` table. See docs/supabase.md for the schema. */
@Serializable
data class LetterDto(
    val id: String,
    @SerialName("sender_handle") val senderHandle: String,
    @SerialName("sender_name") val senderName: String,
    @SerialName("recipient_handle") val recipientHandle: String,
    @SerialName("recipient_name") val recipientName: String,
    @SerialName("origin_id") val originId: String,
    @SerialName("origin_name") val originName: String,
    @SerialName("origin_country") val originCountry: String,
    @SerialName("origin_latitude") val originLatitude: Double,
    @SerialName("origin_longitude") val originLongitude: Double,
    @SerialName("destination_id") val destinationId: String,
    @SerialName("destination_name") val destinationName: String,
    @SerialName("destination_country") val destinationCountry: String,
    @SerialName("destination_latitude") val destinationLatitude: Double,
    @SerialName("destination_longitude") val destinationLongitude: Double,
    val body: String,
    @SerialName("written_at") val writtenAt: String,
    @SerialName("sent_at") val sentAt: String,
    @SerialName("arrives_at") val arrivesAt: String,
    @SerialName("distance_km") val distanceKm: Double
)

fun Letter.toDto(sender: Profile): LetterDto = LetterDto(
    id = id,
    senderHandle = sender.handle,
    senderName = sender.displayName,
    recipientHandle = checkNotNull(correspondentHandle) {
        "Only letters with a Pigeon ID are uploaded."
    },
    recipientName = correspondentName,
    originId = origin.id,
    originName = origin.name,
    originCountry = origin.country,
    originLatitude = origin.latitude,
    originLongitude = origin.longitude,
    destinationId = destination.id,
    destinationName = destination.name,
    destinationCountry = destination.country,
    destinationLatitude = destination.latitude,
    destinationLongitude = destination.longitude,
    body = body,
    writtenAt = writtenAt.toString(),
    sentAt = sentAt.toString(),
    arrivesAt = arrivesAt.toString(),
    distanceKm = distanceKm
)

/** A downloaded letter, stored locally as one we received. */
fun LetterDto.toReceivedEntity(): LetterEntity = LetterEntity(
    id = id,
    direction = LetterDirection.RECEIVED.name,
    correspondentName = senderName,
    correspondentHandle = senderHandle,
    originId = originId,
    originName = originName,
    originCountry = originCountry,
    originLatitude = originLatitude,
    originLongitude = originLongitude,
    destinationId = destinationId,
    destinationName = destinationName,
    destinationCountry = destinationCountry,
    destinationLatitude = destinationLatitude,
    destinationLongitude = destinationLongitude,
    body = body,
    writtenAtMillis = parseTimestamp(writtenAt).toEpochMilliseconds(),
    sentAtMillis = parseTimestamp(sentAt).toEpochMilliseconds(),
    arrivesAtMillis = parseTimestamp(arrivesAt).toEpochMilliseconds(),
    distanceKm = distanceKm,
    openedAtMillis = null,
    toSelf = false,
    uploaded = true
)

/** Supabase returns timestamps with an offset, such as 2026-09-11T09:00:00+00:00. */
private fun parseTimestamp(value: String): Instant = Instant.parse(value)
