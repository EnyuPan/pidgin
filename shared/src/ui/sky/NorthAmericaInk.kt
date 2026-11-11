package ca.uwaterloo.cs346.pidgin.ui.sky

/**
 * The ink lines of the Sky map: a hand-simplified North America, stored as latitude and
 * longitude pairs and projected at draw time. The wireframes ask for an ink-line map with
 * no satellite tiles, so a recognizable outline matters more than cartographic truth.
 */
object NorthAmericaInk {
    /** Polylines drawn in ink. The first and last point of a closed shape coincide. */
    val outlines: List<List<Pair<Double, Double>>> by lazy {
        listOf(mainland, newfoundland, vancouverIsland).map(::points)
    }

    /** Fainter inner lines: the Great Lakes and the land borders. */
    val details: List<List<Pair<Double, Double>>> by lazy {
        listOf(
            lakeSuperior,
            lakeMichigan,
            lakeHuron,
            lakeErie,
            lakeOntario,
            canadaBorder,
            alaskaBorder,
            mexicoBorder
        ).map(::points)
    }

    /** "lat,lon lat,lon ..." into coordinate pairs. */
    private fun points(line: String): List<Pair<Double, Double>> =
        line.split(Regex("\\s+")).filter { it.isNotBlank() }.map { pair ->
            val (latitude, longitude) = pair.split(",")
            latitude.toDouble() to longitude.toDouble()
        }
}

// Arctic coast from Utqiagvik, Hudson Bay, Labrador, the St. Lawrence and the Maritimes,
// the Atlantic seaboard, around Florida into the Gulf, the Yucatan, across the Guatemala
// border, up the Pacific coast of Mexico, around Baja, California to Washington, the BC
// coast, the Alaska Peninsula, and back along the Bering coast.
private val mainland =
    """
    71.3,-156.5 70.1,-148.0 69.6,-141.0 70.0,-135.0 69.4,-125.0 70.4,-115.0 69.0,-105.0
    68.2,-95.0 69.4,-85.0 66.5,-86.0 64.2,-88.0 61.0,-94.0 57.0,-92.5 54.8,-82.3
    51.3,-80.0 52.9,-79.0 55.0,-77.2 58.8,-78.5 61.8,-78.0 62.4,-74.0 60.0,-69.7
    58.4,-67.7 60.4,-64.7 57.5,-61.7 54.0,-57.0 52.3,-55.8 50.2,-60.0 50.0,-66.5
    48.5,-69.2 47.0,-70.6 48.9,-64.4 47.8,-64.8 46.1,-63.5 45.3,-64.8 43.6,-65.7
    45.0,-61.0 46.5,-60.3 45.6,-64.0 45.2,-66.3 44.4,-67.0 42.4,-70.9 41.5,-70.0
    41.0,-73.7 39.4,-74.5 37.0,-76.0 35.2,-75.6 33.8,-78.0 31.0,-81.3 28.5,-80.5
    25.2,-80.4 26.5,-82.0 27.9,-82.8 29.9,-84.3 30.3,-88.0 29.2,-90.1 29.6,-94.0
    27.8,-97.1 25.9,-97.2 22.2,-97.8 21.3,-97.3 18.7,-95.8 18.5,-91.5 19.8,-90.5
    21.2,-90.0 21.5,-87.0 19.6,-87.4 18.5,-88.3 17.8,-89.1 16.1,-90.4 15.3,-92.2
    15.7,-93.9 16.2,-95.0 17.6,-101.5 19.1,-104.3 21.5,-105.3 23.2,-106.4 25.6,-108.8
    28.0,-111.0 30.5,-113.0 31.7,-114.7 30.0,-114.4 28.0,-112.8 26.5,-111.3 24.3,-110.3
    23.0,-109.9 24.4,-112.1 26.7,-113.2 28.0,-114.1 29.8,-115.7 32.5,-117.1 33.7,-118.3
    34.4,-120.5 36.6,-121.9 37.8,-122.5 40.4,-124.4 43.3,-124.4 46.2,-124.0 48.4,-124.7
    49.3,-123.2 50.8,-127.5 53.6,-130.0 56.0,-131.8 58.4,-137.0 59.8,-140.0 60.1,-144.0
    60.8,-148.5 59.1,-151.5 58.0,-154.0 55.0,-162.0 56.9,-158.5 58.8,-158.0 60.5,-165.0
    62.8,-165.5 64.5,-166.3 66.1,-164.0 68.1,-165.8 70.3,-161.0 71.3,-156.5
    """.trimIndent()

private val newfoundland =
    """
    47.6,-52.8 46.8,-55.8 47.6,-59.2 49.5,-58.0 51.0,-55.9 49.9,-54.0 48.6,-53.0
    47.6,-52.8
    """.trimIndent()

private val vancouverIsland =
    """
    48.4,-123.4 48.6,-124.8 49.7,-126.7 50.8,-128.4 50.9,-127.5 50.0,-125.4 48.8,-123.5
    48.4,-123.4
    """.trimIndent()

private val lakeSuperior =
    """
    46.7,-92.1 47.9,-89.5 48.8,-87.5 47.5,-84.6 46.5,-84.5 46.6,-86.5 46.9,-89.5
    46.7,-92.1
    """.trimIndent()

private val lakeMichigan =
    """
    45.9,-85.0 45.7,-86.9 43.5,-87.5 41.7,-87.3 41.7,-86.6 43.5,-86.3 45.3,-85.2
    45.9,-85.0
    """.trimIndent()

private val lakeHuron =
    """
    46.0,-84.4 45.9,-81.8 44.6,-80.1 43.0,-82.2 44.1,-83.4 45.5,-84.7 46.0,-84.4
    """.trimIndent()

private val lakeErie =
    """
    42.9,-78.9 41.5,-81.6 41.7,-83.3 42.3,-83.1 42.9,-78.9
    """.trimIndent()

private val lakeOntario =
    """
    43.6,-79.5 43.3,-76.5 44.1,-76.3 43.9,-78.9 43.6,-79.5
    """.trimIndent()

// The 49th parallel to Lake of the Woods, then on towards Lake Superior.
private val canadaBorder =
    """
    49.0,-123.1 49.0,-95.2 48.6,-93.4 48.0,-89.6
    """.trimIndent()

// The Alaska-Yukon line.
private val alaskaBorder =
    """
    69.6,-141.0 60.3,-141.0
    """.trimIndent()

private val mexicoBorder =
    """
    32.5,-117.1 32.7,-114.7 31.3,-111.0 31.8,-108.2 31.8,-106.5 29.5,-104.0 29.1,-100.9
    26.3,-99.0 25.9,-97.2
    """.trimIndent()
