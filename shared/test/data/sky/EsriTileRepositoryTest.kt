package ca.uwaterloo.cs346.pidgin.data.sky

import ca.uwaterloo.cs346.pidgin.domain.sky.MapLayer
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

class EsriTileRepositoryTest {
    @Test
    fun `tile urls pick tone and sheet and put the row before the column`() {
        assertEquals(
            "https://server.arcgisonline.com/ArcGIS/rest/services/Canvas/" +
                "World_Light_Gray_Base/MapServer/tile/10/374/282",
            EsriTileRepository.tileUrl(MapStyle.Light, MapLayer.Base, 10, 282, 374)
        )
        assertEquals(
            "https://server.arcgisonline.com/ArcGIS/rest/services/Canvas/" +
                "World_Dark_Gray_Reference/MapServer/tile/3/3/1",
            EsriTileRepository.tileUrl(MapStyle.Dark, MapLayer.Labels, 3, 1, 3)
        )
    }

    @Test
    fun `a fetched tile comes back as its bytes`() = runTest {
        val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())
        val client = HttpClient(
            MockEngine { request ->
                assertEquals(
                    "/ArcGIS/rest/services/Canvas/World_Light_Gray_Base/MapServer/tile/10/374/282",
                    request.url.encodedPath
                )
                respond(jpeg)
            }
        )
        client.use {
            assertContentEquals(
                jpeg,
                EsriTileRepository(client).tile(MapStyle.Light, MapLayer.Base, 10, 282, 374)
            )
        }
    }

    @Test
    fun `a missing tile is an error, not an empty picture`() = runTest {
        val client = HttpClient(MockEngine { respond("", HttpStatusCode.NotFound) })
        client.use {
            assertFailsWith<IllegalStateException> {
                EsriTileRepository(client).tile(MapStyle.Light, MapLayer.Base, 1, 0, 0)
            }
        }
    }
}
