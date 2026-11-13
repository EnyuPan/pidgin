package ca.uwaterloo.cs346.pidgin.data.sky

import ca.uwaterloo.cs346.pidgin.domain.sky.MapLayer
import ca.uwaterloo.cs346.pidgin.domain.sky.MapStyle
import ca.uwaterloo.cs346.pidgin.domain.sky.MapTileRepository
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.UserAgent
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.isSuccess

/**
 * Basemap tiles from Esri's Light and Dark Gray Canvas: quiet, grey, label-light maps
 * built for drawing on, which sit well under ink. They need no key, reach street level at
 * zoom 16, and come as a land sheet plus a transparent place-name sheet. The map must
 * credit "Powered by Esri" and its data sources wherever it is shown.
 */
class EsriTileRepository(private val client: HttpClient) : MapTileRepository {
    override suspend fun tile(
        style: MapStyle,
        layer: MapLayer,
        zoom: Int,
        x: Int,
        y: Int
    ): ByteArray {
        val response = client.get(tileUrl(style, layer, zoom, x, y))
        check(response.status.isSuccess()) { "Could not fetch the map." }
        return response.bodyAsBytes()
    }

    companion object {
        const val MAX_ZOOM = 16

        fun tileUrl(style: MapStyle, layer: MapLayer, zoom: Int, x: Int, y: Int): String {
            val tone = when (style) {
                MapStyle.Light -> "Light"
                MapStyle.Dark -> "Dark"
            }
            val sheet = when (layer) {
                MapLayer.Base -> "Base"
                MapLayer.Labels -> "Reference"
            }
            // Esri addresses tiles row before column.
            return "https://server.arcgisonline.com/ArcGIS/rest/services/Canvas/" +
                "World_${tone}_Gray_$sheet/MapServer/tile/$zoom/$y/$x"
        }
    }
}

/** A plain client for map tiles, kept apart from the signed-in Supabase client. */
fun tileHttpClient() = HttpClient {
    install(HttpTimeout) { requestTimeoutMillis = 15_000 }
    install(UserAgent) { agent = "Pidgin/0.20 (CS346 student project)" }
}
