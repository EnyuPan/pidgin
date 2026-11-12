package ca.uwaterloo.cs346.pidgin.data.sky

import ca.uwaterloo.cs346.pidgin.domain.sky.MapStyle
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.runTest

class CartoTileRepositoryTest {
    @Test
    fun `tile urls pick the style, spread hosts, and ask for crisp tiles`() {
        assertEquals(
            "https://a.basemaps.cartocdn.com/light_all/10/282/374@2x.png",
            CartoTileRepository.tileUrl(MapStyle.Light, 10, 282, 374)
        )
        assertEquals(
            "https://a.basemaps.cartocdn.com/dark_all/3/1/3@2x.png",
            CartoTileRepository.tileUrl(MapStyle.Dark, 3, 1, 3)
        )
    }

    @Test
    fun `a fetched tile comes back as its bytes`() = runTest {
        val png =
            byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte())
        val client = HttpClient(
            MockEngine { request ->
                assertEquals("/light_all/10/282/374@2x.png", request.url.encodedPath)
                respond(png)
            }
        )
        client.use {
            assertContentEquals(png, CartoTileRepository(client).tile(MapStyle.Light, 10, 282, 374))
        }
    }

    @Test
    fun `a missing tile is an error, not an empty picture`() = runTest {
        val client = HttpClient(MockEngine { respond("", HttpStatusCode.NotFound) })
        client.use {
            assertFailsWith<IllegalStateException> {
                CartoTileRepository(client).tile(MapStyle.Light, 1, 0, 0)
            }
        }
    }
}
