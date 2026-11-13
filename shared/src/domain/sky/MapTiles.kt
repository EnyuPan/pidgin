package ca.uwaterloo.cs346.pidgin.domain.sky

/** The two looks of the Sky's basemap, following the Vellum and Midnight palettes. */
enum class MapStyle { Light, Dark }

/** The basemap comes in two sheets: the land itself, and the place names laid over it. */
enum class MapLayer { Base, Labels }

/**
 * The square map images the Sky is drawn from. Each tile is addressed the standard way:
 * a zoom level, then column [x] and row [y] of the 2^zoom by 2^zoom grid at that level.
 */
interface MapTileRepository {
    /** The tile's image bytes. Throws when the tile cannot be fetched. */
    suspend fun tile(style: MapStyle, layer: MapLayer, zoom: Int, x: Int, y: Int): ByteArray
}
