package ca.uwaterloo.cs346.pidgin.data.sky

import ca.uwaterloo.cs346.pidgin.domain.sky.MapStyle
import ca.uwaterloo.cs346.pidgin.domain.sky.MapTileRepository
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.UserAgent
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.isSuccess

/**
 * Basemap tiles from CARTO's free basemaps, drawn from OpenStreetMap data. Positron
 * (light) and Dark Matter (dark) are quiet, label-light styles that sit well under ink.
 * The map must credit "© OpenStreetMap contributors © CARTO" wherever it is shown.
 */
class CartoTileRepository(private val client: HttpClient) : MapTileRepository {
    override suspend fun tile(style: MapStyle, zoom: Int, x: Int, y: Int): ByteArray {
        val response = client.get(tileUrl(style, zoom, x, y))
        check(response.status.isSuccess()) { "Could not fetch the map." }
        return response.bodyAsBytes()
    }

    companion object {
        /** Spreads requests over CARTO's four tile hosts, as their usage notes ask. */
        fun tileUrl(style: MapStyle, zoom: Int, x: Int, y: Int): String {
            val host = "abcd"[(x + y).mod(4)]
            val path = when (style) {
                MapStyle.Light -> "light_all"
                MapStyle.Dark -> "dark_all"
            }
            // @2x tiles are 512 pixels, so labels stay crisp on high-density phones.
            return "https://$host.basemaps.cartocdn.com/$path/$zoom/$x/$y@2x.png"
        }
    }
}

/** A plain client for map tiles, kept apart from the signed-in Supabase client. */
fun tileHttpClient() = HttpClient {
    install(HttpTimeout) { requestTimeoutMillis = 15_000 }
    install(UserAgent) { agent = "Pidgin/0.20 (CS346 student project)" }
}
