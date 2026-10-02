package ca.uwaterloo.cs346.pidgin.data.local

import ca.uwaterloo.cs346.pidgin.domain.model.Draft
import ca.uwaterloo.cs346.pidgin.domain.model.Letter
import ca.uwaterloo.cs346.pidgin.domain.model.LetterDirection
import ca.uwaterloo.cs346.pidgin.domain.model.Place
import ca.uwaterloo.cs346.pidgin.domain.model.Profile
import kotlin.time.Instant

fun LetterEntity.toDomain() = Letter(
    id = id,
    direction = LetterDirection.valueOf(direction),
    correspondentName = correspondentName,
    correspondentHandle = correspondentHandle,
    origin = Place(originId, originName, originCountry, originLatitude, originLongitude),
    destination = Place(
        destinationId,
        destinationName,
        destinationCountry,
        destinationLatitude,
        destinationLongitude
    ),
    body = body,
    writtenAt = Instant.fromEpochMilliseconds(writtenAtMillis),
    sentAt = Instant.fromEpochMilliseconds(sentAtMillis),
    arrivesAt = Instant.fromEpochMilliseconds(arrivesAtMillis),
    distanceKm = distanceKm,
    openedAt = openedAtMillis?.let(Instant::fromEpochMilliseconds),
    toSelf = toSelf
)

fun Letter.toEntity(uploaded: Boolean) = LetterEntity(
    id = id,
    direction = direction.name,
    correspondentName = correspondentName,
    correspondentHandle = correspondentHandle,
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
    writtenAtMillis = writtenAt.toEpochMilliseconds(),
    sentAtMillis = sentAt.toEpochMilliseconds(),
    arrivesAtMillis = arrivesAt.toEpochMilliseconds(),
    distanceKm = distanceKm,
    openedAtMillis = openedAt?.toEpochMilliseconds(),
    toSelf = toSelf,
    uploaded = uploaded
)

fun DraftEntity.toDomain() = Draft(
    id = id,
    body = body,
    createdAt = Instant.fromEpochMilliseconds(createdAtMillis),
    updatedAt = Instant.fromEpochMilliseconds(updatedAtMillis)
)

fun Draft.toEntity() = DraftEntity(
    id = id,
    body = body,
    createdAtMillis = createdAt.toEpochMilliseconds(),
    updatedAtMillis = updatedAt.toEpochMilliseconds()
)

fun ProfileEntity.toDomain() = Profile(
    displayName = displayName,
    handle = handle,
    home = Place(homeId, homeName, homeCountry, homeLatitude, homeLongitude),
    bio = bio,
    mood = mood,
    interests = interests.lines().filter { it.isNotBlank() },
    acceptsStrangers = acceptsStrangers
)

fun Profile.toEntity() = ProfileEntity(
    displayName = displayName,
    handle = handle,
    homeId = home.id,
    homeName = home.name,
    homeCountry = home.country,
    homeLatitude = home.latitude,
    homeLongitude = home.longitude,
    bio = bio,
    mood = mood,
    interests = interests.joinToString("\n"),
    acceptsStrangers = acceptsStrangers
)
