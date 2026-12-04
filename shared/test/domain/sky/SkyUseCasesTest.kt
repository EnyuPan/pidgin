package ca.uwaterloo.cs346.pidgin.domain.sky

import ca.uwaterloo.cs346.pidgin.domain.auth.AuthRepository
import ca.uwaterloo.cs346.pidgin.domain.auth.AuthUser
import ca.uwaterloo.cs346.pidgin.domain.letter.LetterClock
import ca.uwaterloo.cs346.pidgin.domain.letter.LetterFont
import ca.uwaterloo.cs346.pidgin.domain.letter.LetterPaper
import ca.uwaterloo.cs346.pidgin.domain.letter.Stationery
import ca.uwaterloo.cs346.pidgin.domain.letter.letterPlaces
import ca.uwaterloo.cs346.pidgin.domain.profile.Profile
import ca.uwaterloo.cs346.pidgin.domain.profile.ProfileRepository
import ca.uwaterloo.cs346.pidgin.domain.profile.ProfileUseCases
import ca.uwaterloo.cs346.pidgin.domain.voice.EnclosedVoiceMemo
import ca.uwaterloo.cs346.pidgin.domain.voice.VoiceMemo
import ca.uwaterloo.cs346.pidgin.domain.voice.VoiceMemoRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest

class SkyUseCasesTest {
    private val now = Instant.parse("2026-11-11T12:00:00Z")
    private val author = Profile("author-id", "author", "Author")
    private val posted = mutableListOf<SkyLetter>()

    private val profiles = ProfileUseCases(
        object : ProfileRepository {
            override suspend fun getProfile(id: String) = author.takeIf { it.id == id }
            override suspend fun findByHandle(handle: String) =
                author.takeIf { it.handle == handle }
            override suspend fun searchByHandle(handlePrefix: String, limit: Int) =
                listOf(author).filter { it.handle.startsWith(handlePrefix) }
            override suspend fun createProfile(profile: Profile) = profile
            override suspend fun updateProfile(profile: Profile) = profile
        },
        object : AuthRepository {
            override val user =
                MutableStateFlow<AuthUser?>(AuthUser(author.id, "author@example.com"))
            override suspend fun signIn(email: String, password: String) = Unit
            override suspend fun signUp(email: String, password: String) = Unit
            override suspend fun signOut() = Unit
        }
    )

    private var devicePosition: Coordinates? = null
    private var locationFails = false
    private val fetchedTiles = mutableListOf<List<Int>>()

    private val useCases = SkyUseCases(
        sky = object : SkyRepository {
            override suspend fun post(letter: SkyLetter) =
                letter.copy(id = "sky-1").also { posted += it }

            override suspend fun recent(limit: Int) = posted.take(limit).toList()
        },
        profiles = profiles,
        clock = LetterClock { now },
        locations = LocationSource {
            if (locationFails) error("Location services are off.")
            devicePosition
        },
        tiles = object : MapTileRepository {
            override suspend fun tile(
                style: MapStyle,
                layer: MapLayer,
                zoom: Int,
                x: Int,
                y: Int
            ): ByteArray {
                fetchedTiles += listOf(zoom, x, y)
                return byteArrayOf(1)
            }
        },
        voiceMemos = object : VoiceMemoRepository {
            override suspend fun upload(ownerId: String, memo: VoiceMemo) = "$ownerId/memo.wav"
            override suspend fun download(path: String) = ByteArray(0)
        }
    )

    @Test
    fun `post uploads an enclosed voice memo for the sky to hear`() = runTest {
        useCases.post(
            "Hear the lake",
            letterPlaces[0],
            voiceMemo = VoiceMemo(byteArrayOf(1), 3_000)
        )

        assertEquals(EnclosedVoiceMemo("author-id/memo.wav", 3_000), posted.single().voiceMemo)
    }

    @Test
    fun `posting from here pins the skywriting to roughly where the device is`() = runTest {
        devicePosition = Coordinates(43.46612, -80.52211)

        val letter = useCases.postFromHere("Hello from uptown.", fallback = letterPlaces.last())

        assertEquals("geo:43.5,-80.5", letter.place.id)
        assertEquals("Waterloo", letter.place.name)
    }

    @Test
    fun `posting from here falls back to the chosen place when the device won't say`() = runTest {
        val fallback = letterPlaces.first { it.id == "halifax" }

        assertEquals(fallback, useCases.postFromHere("No location.", fallback).place)

        locationFails = true
        assertEquals(fallback, useCases.postFromHere("Location broke.", fallback).place)
    }

    @Test
    fun `tiles outside the world grid are refused before any request`() = runTest {
        assertFailsWith<IllegalArgumentException> {
            useCases.tile(MapStyle.Light, MapLayer.Base, 2, 4, 0)
        }
        assertFailsWith<IllegalArgumentException> {
            useCases.tile(MapStyle.Light, MapLayer.Base, 17, 0, 0)
        }
        assertEquals(emptyList(), fetchedTiles)

        useCases.tile(MapStyle.Light, MapLayer.Labels, 2, 3, 1)
        assertEquals(listOf(listOf(2, 3, 1)), fetchedTiles)
    }

    @Test
    fun `post signs the skywriting with the current profile and the moment`() = runTest {
        val letter = useCases.post("  Missing the sea.  ", letterPlaces.first())

        assertEquals("sky-1", letter.id)
        assertEquals(author.id, letter.authorId)
        assertEquals(author.handle, letter.authorHandle)
        assertEquals("Missing the sea.", letter.body)
        assertEquals(letterPlaces.first(), letter.place)
        assertEquals(now, letter.postedAt)
    }

    @Test
    fun `post puts the chosen stationery on the skywriting`() = runTest {
        val stationery = Stationery(LetterPaper.Birthday, LetterFont.Handwritten)

        useCases.post("Happy birthday.", letterPlaces.first(), stationery)
        useCases.post("Plain one.", letterPlaces.first())

        assertEquals(listOf(stationery, Stationery.Default), posted.map { it.stationery })
    }

    @Test
    fun `posting from here passes the stationery through`() = runTest {
        val stationery = Stationery(LetterPaper.Airmail, LetterFont.Typewriter)

        val letter = useCases.postFromHere("Hello.", letterPlaces.first(), stationery)

        assertEquals(stationery, letter.stationery)
        assertEquals(stationery, posted.single().stationery)
    }

    @Test
    fun `post rejects blank skywritings`() = runTest {
        assertFailsWith<IllegalArgumentException> {
            useCases.post("   ", letterPlaces.first())
        }
        assertEquals(emptyList(), posted)
    }

    @Test
    fun `post rejects skywritings that run too long`() = runTest {
        assertFailsWith<IllegalArgumentException> {
            useCases.post("a".repeat(SkyUseCases.MAX_BODY_LENGTH + 1), letterPlaces.first())
        }
    }

    @Test
    fun `browse returns what hangs in the sky`() = runTest {
        useCases.post("Over my city.", letterPlaces.first())

        val sky = useCases.browse()

        assertEquals(listOf("Over my city."), sky.map { it.body })
    }
}
