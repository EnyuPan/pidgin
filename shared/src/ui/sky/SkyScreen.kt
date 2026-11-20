package ca.uwaterloo.cs346.pidgin.ui.sky

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.uwaterloo.cs346.pidgin.domain.letter.Letter
import ca.uwaterloo.cs346.pidgin.domain.letter.flightProgress
import ca.uwaterloo.cs346.pidgin.domain.sky.Coordinates
import ca.uwaterloo.cs346.pidgin.domain.sky.MapLayer
import ca.uwaterloo.cs346.pidgin.domain.sky.MapStyle
import ca.uwaterloo.cs346.pidgin.domain.sky.SkyLetter
import ca.uwaterloo.cs346.pidgin.ui.components.PaperScreen
import ca.uwaterloo.cs346.pidgin.ui.components.PidginBottomBar
import ca.uwaterloo.cs346.pidgin.ui.components.Rule
import ca.uwaterloo.cs346.pidgin.ui.components.Tab
import ca.uwaterloo.cs346.pidgin.ui.components.TextAction
import ca.uwaterloo.cs346.pidgin.ui.components.WaxSeal
import ca.uwaterloo.cs346.pidgin.ui.format.LetterTimeFormats
import ca.uwaterloo.cs346.pidgin.ui.sky.SkyMapProjection.Camera
import ca.uwaterloo.cs346.pidgin.ui.sky.SkyMapProjection.TileKey
import ca.uwaterloo.cs346.pidgin.ui.sky.SkyMapProjection.Viewport
import ca.uwaterloo.cs346.pidgin.ui.theme.Midnight
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.decodeToImageBitmap

/** Loads one sheet of one basemap tile, or null when it can't be fetched. */
typealias TileLoader = suspend (MapStyle, MapLayer, TileKey) -> ByteArray?

/**
 * The Sky (docs/wire-vellum.png, screen 6): a real map of North America, from the whole
 * continent down to street level, toned to the paper. Skywritings hang on it as wax
 * seals that gather into bubbles when zoomed out, the way Find My and Life360 group
 * people; tap one to read what was posted there. Your pigeons in flight arc across it.
 */
@Composable
fun SkyScreen(
    state: SkyUiState,
    inFlight: List<Letter>,
    onRefresh: () -> Unit,
    onDismissPosted: () -> Unit,
    onLocate: () -> Unit,
    loadTile: TileLoader,
    onTabSelected: (Tab) -> Unit
) {
    var camera by remember { mutableStateOf(Camera()) }
    var viewport by remember { mutableStateOf<Viewport?>(null) }
    var selectedPlaceId by remember { mutableStateOf<String?>(null) }
    var selectedFlightId by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    var flight by remember { mutableStateOf<Job?>(null) }

    fun flyTo(target: Camera) {
        val view = viewport ?: return
        val start = SkyMapProjection.clamp(camera, view)
        flight?.cancel()
        flight = scope.launch {
            animate(0f, 1f, animationSpec = tween(900, easing = FastOutSlowInEasing)) { t, _ ->
                camera = Camera(
                    start.centerLatitude + (target.centerLatitude - start.centerLatitude) * t,
                    start.centerLongitude + (target.centerLongitude - start.centerLongitude) * t,
                    start.zoom + (target.zoom - start.zoom) * t
                )
            }
        }
    }

    // Your own skywriting just went up: fly to it and open it.
    LaunchedEffect(state.postedLetterId, viewport != null) {
        val posted =
            state.letters.firstOrNull { it.id == state.postedLetterId } ?: return@LaunchedEffect
        flyTo(Camera(posted.place.latitude, posted.place.longitude, CITY_ZOOM))
        selectedPlaceId = posted.place.id
    }
    // "Near me" found the device: fly there.
    LaunchedEffect(state.myLocation, viewport != null) {
        val me = state.myLocation ?: return@LaunchedEffect
        flyTo(Camera(me.latitude, me.longitude, CITY_ZOOM))
    }

    val byPlace = state.letters.groupBy { it.place.id }
    PaperScreen(bottomBar = { PidginBottomBar(Tab.Sky, onTabSelected) }) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                "The sky",
                style = MaterialTheme.typography.headlineMedium,
                color = PidginTheme.colors.ink
            )
            TextAction(
                if (state.refreshing) "Looking up..." else "Look again",
                onClick = { if (!state.refreshing) onRefresh() }
            )
        }
        Text(
            skyCaption(inFlight.size, state.letters.size, state.loading),
            style = MaterialTheme.typography.bodyMedium,
            color = PidginTheme.colors.ink2
        )
        if (state.postedLetterId != null) {
            Text(
                "Your skywriting is up.",
                style = MaterialTheme.typography.bodyMedium,
                color = PidginTheme.colors.seal,
                modifier = Modifier.clickable(role = Role.Button, onClick = onDismissPosted)
            )
        }
        state.message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        SkyMap(
            camera = camera,
            onCamera = {
                flight?.cancel()
                camera = it
            },
            onViewport = { viewport = it },
            places = byPlace,
            inFlight = inFlight,
            me = state.myLocation,
            locating = state.locating,
            onLocate = {
                state.myLocation?.let { flyTo(Camera(it.latitude, it.longitude, CITY_ZOOM)) }
                onLocate()
            },
            loadTile = loadTile,
            onSelectPlace = {
                selectedPlaceId = it
                selectedFlightId = null
            },
            onSelectFlight = {
                selectedFlightId = it
                selectedPlaceId = null
            },
            modifier = Modifier.weight(1f).fillMaxWidth()
        )
        state.locationNote?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = PidginTheme.colors.ink2)
        }
        selectedPlaceId?.let { placeId ->
            byPlace[placeId]?.let { letters ->
                SkyLetterCard(letters = letters, onClose = { selectedPlaceId = null })
            }
        }
        selectedFlightId?.let { letterId ->
            inFlight.firstOrNull { it.id == letterId }?.let { letter ->
                FlightCard(letter, onClose = { selectedFlightId = null })
            }
        }
    }
}

private const val CITY_ZOOM = 11.0

private fun skyCaption(inFlightCount: Int, skyCount: Int, loading: Boolean): String {
    if (loading) return "Looking up at the sky..."
    val yours = when (inFlightCount) {
        0 -> "None of yours in flight"
        1 -> "One of yours in flight"
        else -> "$inFlightCount of yours in flight"
    }
    val writings = when (skyCount) {
        0 -> "No skywritings yet"
        1 -> "1 skywriting over North America"
        else -> "$skyCount skywritings over North America"
    }
    return "$yours. $writings."
}

@OptIn(ExperimentalResourceApi::class)
@Composable
private fun SkyMap(
    camera: Camera,
    onCamera: (Camera) -> Unit,
    onViewport: (Viewport) -> Unit,
    places: Map<String, List<SkyLetter>>,
    inFlight: List<Letter>,
    me: Coordinates?,
    locating: Boolean,
    onLocate: () -> Unit,
    loadTile: TileLoader,
    onSelectPlace: (String?) -> Unit,
    onSelectFlight: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnSelectFlight by rememberUpdatedState(onSelectFlight)
    val colors = PidginTheme.colors
    val density = LocalDensity.current
    val tileSize = with(density) { TILE_SIZE.toPx() }
    val clusterRadius = with(density) { 44.dp.toPx() }
    val thinLine = with(density) { 1.dp.toPx() }
    val style = if (colors == Midnight) MapStyle.Dark else MapStyle.Light

    // The clock the pigeons fly by: ticks while the Sky is open so they creep forward.
    var now by remember { mutableStateOf(Clock.System.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(PIGEON_TICK_MILLIS)
            now = Clock.System.now()
        }
    }

    var size by remember { mutableStateOf(IntSize.Zero) }
    val viewport = Viewport(size.width.toFloat(), size.height.toFloat(), tileSize)
    val ready = size.width > 0 && size.height > 0
    val view = if (ready) SkyMapProjection.clamp(camera, viewport) else camera

    // Gestures read the latest camera, not the one from when they started.
    val currentView by rememberUpdatedState(view)
    val currentViewport by rememberUpdatedState(viewport)
    val currentOnCamera by rememberUpdatedState(onCamera)
    val currentOnSelect by rememberUpdatedState(onSelectPlace)

    // Tiles: decoded bitmaps kept while they're useful, fetched a few at a time.
    val bitmaps = remember(style) { mutableStateMapOf<SheetTile, ImageBitmap>() }
    val requested = remember(style) { HashSet<SheetTile>() }
    val visibleNow = remember { VisibleTiles() }
    val gate = remember { Semaphore(MAX_TILE_REQUESTS) }
    val scope = rememberCoroutineScope()
    val currentLoad by rememberUpdatedState(loadTile)
    val placed = if (ready) SkyMapProjection.visibleTiles(view, viewport) else emptyList()
    val placedKeys = placed.map { it.key }.toSet()

    LaunchedEffect(placedKeys, style) {
        visibleNow.keys = placedKeys
        // Land first, then names, so the map fills in before its labels.
        val wanted = MapLayer.entries.flatMap { layer -> placedKeys.map { SheetTile(layer, it) } }
        wanted.forEach { sheetTile ->
            if (!requested.add(sheetTile)) return@forEach
            scope.launch {
                gate.withPermit {
                    // Panned away while waiting: let it go, it can be asked for again.
                    if (sheetTile.key !in visibleNow.keys) {
                        requested.remove(sheetTile)
                        return@withPermit
                    }
                    val bytes = currentLoad(style, sheetTile.layer, sheetTile.key)
                    val bitmap = bytes?.let {
                        withContext(Dispatchers.Default) {
                            runCatching { it.decodeToImageBitmap() }.getOrNull()
                        }
                    }
                    if (bitmap != null) {
                        bitmaps[sheetTile] = bitmap
                    } else {
                        requested.remove(sheetTile)
                    }
                }
            }
        }
        // Keep memory bounded: forget tiles far from view once there are plenty.
        if (bitmaps.size > MAX_CACHED_TILES) {
            val keep = placedKeys + placedKeys.mapNotNull { it.parent }
            bitmaps.keys
                .filter { it.key !in keep }
                .take(bitmaps.size - MAX_CACHED_TILES)
                .forEach {
                    bitmaps.remove(it)
                    requested.remove(it)
                }
        }
    }

    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .border(1.dp, colors.rule, MaterialTheme.shapes.medium)
            .background(colors.paper2)
            .onSizeChanged {
                size = it
                onViewport(Viewport(it.width.toFloat(), it.height.toFloat(), tileSize))
            }
            .pointerInput(Unit) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    var next = currentView
                    if (zoom != 1f) {
                        next = SkyMapProjection.zoomAround(
                            next,
                            zoom.toDouble(),
                            centroid.x,
                            centroid.y,
                            currentViewport
                        )
                    }
                    currentOnCamera(SkyMapProjection.pan(next, pan.x, pan.y, currentViewport))
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { at ->
                        currentOnCamera(
                            SkyMapProjection.zoomAround(
                                currentView,
                                2.0,
                                at.x,
                                at.y,
                                currentViewport
                            )
                        )
                    },
                    onTap = { currentOnSelect(null) }
                )
            }
            .pointerInput(Unit) {
                // The scroll wheel zooms around the cursor on desktop.
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type != PointerEventType.Scroll) continue
                        val change = event.changes.firstOrNull() ?: continue
                        val factor = 2.0.pow(-change.scrollDelta.y * SCROLL_ZOOM_PER_NOTCH)
                        currentOnCamera(
                            SkyMapProjection.zoomAround(
                                currentView,
                                factor,
                                change.position.x,
                                change.position.y,
                                currentViewport
                            )
                        )
                        event.changes.forEach { it.consume() }
                    }
                }
            }
    ) {
        if (!ready) return@Box
        Canvas(Modifier.fillMaxSize()) {
            fun screen(latitude: Double, longitude: Double): Offset {
                val point = SkyMapProjection.toScreen(latitude, longitude, view, viewport)
                return Offset(point.x, point.y)
            }
            // The ink outline sits beneath the tiles and shows wherever one hasn't landed.
            NorthAmericaInk.outlines.forEach { line ->
                drawInkLine(line.map { (lat, lon) -> screen(lat, lon) }, colors.ink2, thinLine)
            }
            // Tone the grey map to the paper. Modulate multiplies colour and alpha alike, so
            // the transparent parts of the name sheet stay transparent; Multiply and Screen
            // would fill them with solid paper and hide the land beneath.
            val landTint = if (style == MapStyle.Light) {
                ColorFilter.tint(colors.paper, BlendMode.Modulate)
            } else {
                ColorFilter.tint(colors.paper, BlendMode.Screen)
            }
            val nameTint = if (style == MapStyle.Light) landTint else null
            placed.forEach { tile -> drawTile(tile, MapLayer.Base, bitmaps, landTint) }
            // Names are drawn only from their own tiles: stretched lettering reads badly.
            placed.forEach { tile ->
                drawTile(tile, MapLayer.Labels, bitmaps, nameTint, maxFallbackLevels = 0)
            }
            // Your pigeons in flight: dashed arcs from origin to destination.
            val pigeonSize = with(density) { 28.dp.toPx() }
            val pigeonColor = Color(0xFFA0A0A8)
            inFlight.forEach { letter ->
                drawFlightArc(
                    from = SkyMapProjection.toScreen(
                        letter.origin.latitude,
                        letter.origin.longitude,
                        view,
                        viewport
                    ),
                    to = SkyMapProjection.toScreen(
                        letter.destination.latitude,
                        letter.destination.longitude,
                        view,
                        viewport
                    ),
                    progress = flightProgress(letter.sentAt, letter.arrivesAt, now).toFloat(),
                    ink = colors.ink,
                    pigeon = pigeonColor,
                    paper = colors.paper,
                    width = thinLine * 1.5f,
                    pigeonSize = pigeonSize
                )
            }
        }
        // You, roughly: a soft halo and a dot.
        me?.let {
            val point = SkyMapProjection.toScreen(it.latitude, it.longitude, view, viewport)
            MapMarker(point, 36.dp) {
                Box(
                    Modifier.size(36.dp).background(colors.accent.copy(alpha = 0.22f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .size(14.dp)
                            .background(colors.accent, CircleShape)
                            .border(2.dp, colors.paper, CircleShape)
                    )
                }
            }
        }
        // Your pigeons can be tapped: a generous touch target over each one mid-air.
        inFlight.forEach { letter ->
            val from = SkyMapProjection.toScreen(
                letter.origin.latitude,
                letter.origin.longitude,
                view,
                viewport
            )
            val to = SkyMapProjection.toScreen(
                letter.destination.latitude,
                letter.destination.longitude,
                view,
                viewport
            )
            val progress = flightProgress(letter.sentAt, letter.arrivesAt, now).toFloat()
            val pigeon = SkyMapProjection.arcPoint(from, to, progress)
            if (pigeon.x in 0f..viewport.width && pigeon.y in 0f..viewport.height) {
                MapMarker(pigeon, 40.dp) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clickable(role = Role.Button) { currentOnSelectFlight(letter.id) }
                    )
                }
            }
        }
        // Skywritings: one seal per place, gathered into bubbles when they crowd.
        val pins = places.map { (placeId, letters) ->
            val place = letters.first().place
            placeId to SkyMapProjection.toScreen(place.latitude, place.longitude, view, viewport)
        }.filter { (_, p) ->
            p.x in -80f..viewport.width + 80f && p.y in -80f..viewport.height + 80f
        }
        SkyMapProjection.cluster(pins, clusterRadius).forEach { cluster ->
            if (cluster.members.size == 1) {
                val placeId = cluster.members.single()
                val letters = places.getValue(placeId)
                MapMarker(cluster.center, 40.dp) {
                    SealPin(letters, onClick = { currentOnSelect(placeId) })
                }
            } else {
                val count = cluster.members.sumOf { places.getValue(it).size }
                MapMarker(cluster.center, 44.dp) {
                    ClusterPin(
                        count,
                        onClick = {
                            currentOnCamera(
                                SkyMapProjection.zoomAround(
                                    currentView,
                                    CLUSTER_ZOOM_STEP,
                                    cluster.center.x,
                                    cluster.center.y,
                                    currentViewport
                                )
                            )
                        }
                    )
                }
            }
        }
        MapControls(
            locating = locating,
            onZoomIn = {
                currentOnCamera(
                    SkyMapProjection.zoomAround(
                        currentView,
                        2.0,
                        viewport.width / 2,
                        viewport.height / 2,
                        viewport
                    )
                )
            },
            onZoomOut = {
                currentOnCamera(
                    SkyMapProjection.zoomAround(
                        currentView,
                        0.5,
                        viewport.width / 2,
                        viewport.height / 2,
                        viewport
                    )
                )
            },
            onLocate = onLocate,
            modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
        )
        // Required credit for the map data and tiles.
        Text(
            "Powered by Esri · Esri, HERE, Garmin, © OpenStreetMap contributors",
            fontSize = 10.sp,
            color = colors.ink2,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .background(colors.paper.copy(alpha = 0.8f))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

private const val MAX_TILE_REQUESTS = 6
private const val PIGEON_TICK_MILLIS = 15_000L

// The tiles are 256 pixels; drawn a little smaller than 256 dp, street names stay readable
// on high-density phones without the blur of stretching them to full size.
private val TILE_SIZE = 192.dp
private const val MAX_CACHED_TILES = 160
private const val SCROLL_ZOOM_PER_NOTCH = 0.35
private const val CLUSTER_ZOOM_STEP = 2.5

/** Which tiles are on screen right now, read by fetches that waited their turn. */
private class VisibleTiles {
    var keys: Set<TileKey> = emptySet()
}

/** Places [content] of [size] centred on [point]. */
@Composable
private fun MapMarker(
    point: SkyMapProjection.ScreenPoint,
    size: androidx.compose.ui.unit.Dp,
    content: @Composable () -> Unit
) {
    val half = with(LocalDensity.current) { size.toPx() / 2 }
    Box(
        Modifier.offset {
            IntOffset((point.x - half).roundToInt(), (point.y - half).roundToInt())
        }
    ) { content() }
}

@Composable
private fun SealPin(letters: List<SkyLetter>, onClick: () -> Unit) {
    val colors = PidginTheme.colors
    Box(
        modifier = Modifier.size(40.dp).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        WaxSeal(letters.first().authorName, size = 34.dp)
        if (letters.size > 1) {
            Text(
                "${letters.size}",
                fontSize = 10.sp,
                color = colors.paper,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .background(colors.ink, CircleShape)
                    .padding(horizontal = 5.dp)
            )
        }
    }
}

@Composable
private fun ClusterPin(count: Int, onClick: () -> Unit) {
    val colors = PidginTheme.colors
    Box(
        modifier = Modifier
            .size(44.dp)
            .background(colors.seal, CircleShape)
            .border(2.dp, colors.paper, CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text("$count", style = MaterialTheme.typography.labelLarge, color = colors.onSeal)
    }
}

@Composable
private fun MapControls(
    locating: Boolean,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onLocate: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MapChip(if (locating) "Finding you..." else "Near me", onClick = onLocate)
        MapChip("+", onClick = onZoomIn)
        MapChip("−", onClick = onZoomOut)
    }
}

@Composable
private fun MapChip(label: String, onClick: () -> Unit) {
    val colors = PidginTheme.colors
    Text(
        label,
        style = MaterialTheme.typography.labelMedium,
        color = colors.ink,
        modifier = Modifier
            .clip(CircleShape)
            .background(colors.paper)
            .border(1.dp, colors.rule, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp)
    )
}

/** One sheet's tile: the land or the place names at one address. */
private data class SheetTile(val layer: MapLayer, val key: TileKey)

/** Draws a tile, or a stretched piece of a coarser one while it is still on its way. */
private fun DrawScope.drawTile(
    tile: SkyMapProjection.PlacedTile,
    layer: MapLayer,
    bitmaps: Map<SheetTile, ImageBitmap>,
    tint: ColorFilter?,
    maxFallbackLevels: Int = MAX_FALLBACK_LEVELS
) {
    val left = tile.left.roundToInt()
    val top = tile.top.roundToInt()
    // Rounding each edge separately keeps neighbouring tiles from leaving hairline seams.
    val dstSize = IntSize(
        (tile.left + tile.size).roundToInt() - left,
        (tile.top + tile.size).roundToInt() - top
    )
    var key: TileKey? = tile.key
    var levelsUp = 0
    while (key != null && levelsUp <= maxFallbackLevels) {
        val bitmap = bitmaps[SheetTile(layer, key)]
        if (bitmap != null) {
            val part = bitmap.width shr levelsUp
            val span = 1 shl levelsUp
            val srcOffset = IntOffset(
                (tile.key.x % span) * part,
                (tile.key.y % span) * part
            )
            drawImage(
                bitmap,
                srcOffset = srcOffset,
                srcSize = IntSize(part, part),
                dstOffset = IntOffset(left, top),
                dstSize = dstSize,
                colorFilter = tint,
                filterQuality = FilterQuality.Medium
            )
            return
        }
        key = key.parent
        levelsUp++
    }
}

private const val MAX_FALLBACK_LEVELS = 3

/**
 * A pigeon's route: a dashed arc from where it left to where it lands, with the pigeon
 * itself drawn [progress] of the way along.
 */
private fun DrawScope.drawFlightArc(
    from: SkyMapProjection.ScreenPoint,
    to: SkyMapProjection.ScreenPoint,
    progress: Float,
    ink: Color,
    pigeon: Color,
    paper: Color,
    width: Float,
    pigeonSize: Float = 28f
) {
    val control = SkyMapProjection.arcControl(from, to)
    val path = Path().apply {
        moveTo(from.x, from.y)
        quadraticTo(control.x, control.y, to.x, to.y)
    }
    drawPath(
        path,
        ink,
        style = Stroke(width = width, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
    )
    drawCircle(ink, radius = width * 2.5f, center = Offset(from.x, from.y))
    drawCircle(ink, radius = width * 2.5f, center = Offset(to.x, to.y), style = Stroke(width))
    val now = SkyMapProjection.arcPoint(from, to, progress)
    val angle = SkyMapProjection.arcAngle(from, to, progress)
    drawPigeon(
        center = Offset(now.x, now.y),
        angleDegrees = angle,
        color = pigeon,
        paperColor = paper,
        size = pigeonSize
    )
}

/**
 * A pigeon in flight, drawn centered on [center] and rotated
 * along the direction of flight ([angleDegrees]).
 */
private fun DrawScope.drawPigeon(
    center: Offset,
    angleDegrees: Float,
    color: Color,
    paperColor: Color,
    size: Float
) {
    val scale = size / 24f
    withTransform({
        translate(left = center.x, top = center.y)
        rotate(degrees = angleDegrees, pivot = Offset.Zero)
    }) {
        val bodyPath = Path().apply {
            moveTo(12f * scale, 0f)
            lineTo(8f * scale, -2f * scale)
            lineTo(5f * scale, -2.5f * scale)
            // Top (left) wing leading edge curved outward
            quadraticTo(3f * scale, -9.5f * scale, -1f * scale, -13f * scale)
            // Top wing tip curve
            quadraticTo(-2.5f * scale, -13.5f * scale, -3.5f * scale, -12.5f * scale)
            // Top wing trailing edge curve
            quadraticTo(-3.8f * scale, -7.5f * scale, -5f * scale, -3f * scale)
            lineTo(-8f * scale, -2f * scale)
            lineTo(-13f * scale, -4.5f * scale)
            lineTo(-11.5f * scale, 0f)
            lineTo(-13f * scale, 4.5f * scale)
            lineTo(-8f * scale, 2f * scale)
            lineTo(-5f * scale, 3f * scale)
            // Bottom (right) wing trailing edge curve
            quadraticTo(-3.8f * scale, 7.5f * scale, -3.5f * scale, 12.5f * scale)
            // Bottom wing tip curve
            quadraticTo(-2.5f * scale, 13.5f * scale, -1f * scale, 13f * scale)
            // Bottom wing leading edge curved outward
            quadraticTo(3f * scale, 9.5f * scale, 5f * scale, 2.5f * scale)
            lineTo(8f * scale, 2f * scale)
            close()
        }

        // Paper halo / background outline so the pigeon stands out cleanly over dark map lines
        drawPath(
            bodyPath,
            color = paperColor,
            style = Stroke(width = 3.5f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Main pigeon body
        drawPath(bodyPath, color = color)
        // Black border
        drawPath(
            bodyPath,
            color = Color.Black,
            style = Stroke(width = 1.2f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Wing fold lines
        val detailStroke = Stroke(width = 1f * scale, cap = StrokeCap.Round)
        val leftWingLine = Path().apply {
            moveTo(4f * scale, -2.5f * scale)
            quadraticTo(0.5f * scale, -6.5f * scale, -2f * scale, -10f * scale)
        }
        val rightWingLine = Path().apply {
            moveTo(4f * scale, 2.5f * scale)
            quadraticTo(0.5f * scale, 6.5f * scale, -2f * scale, 10f * scale)
        }
        drawPath(leftWingLine, color = Color(0xFF707078), style = detailStroke)
        drawPath(rightWingLine, color = Color(0xFF707078), style = detailStroke)

        // Black eyes
        drawCircle(
            color = Color.Black,
            radius = 1f * scale,
            center = Offset(7.5f * scale, -1.3f * scale)
        )
        drawCircle(
            color = Color.Black,
            radius = 1f * scale,
            center = Offset(7.5f * scale, 1.3f * scale)
        )
    }
}

private fun DrawScope.drawInkLine(points: List<Offset>, color: Color, width: Float) {
    if (points.size < 2) return
    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        points.drop(1).forEach { lineTo(it.x, it.y) }
    }
    drawPath(path, color, style = Stroke(width = width))
}

/**
 * What a pigeon carries, seen from the ground: who it's for and when it lands. The letter
 * itself stays sealed until it lands, as a letter in the post would.
 */
@Composable
private fun FlightCard(letter: Letter, onClose: () -> Unit) {
    val colors = PidginTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.rule)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "To ${letter.recipientName}, ${letter.destination.name}",
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink
            )
            TextAction("Close", onClick = onClose)
        }
        Text(
            "${LetterTimeFormats.lands(Clock.System.now(), letter.arrivesAt)}. " +
                "${letter.distanceKm.roundToInt()} km from ${letter.origin.name}.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.ink2
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WaxSeal(letter.senderName, size = 28.dp)
            Text(
                "Sealed. It opens when it lands.",
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = FontStyle.Italic,
                color = colors.ink2
            )
        }
    }
}

@Composable
private fun SkyLetterCard(letters: List<SkyLetter>, onClose: () -> Unit) {
    val place = letters.first().place
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, PidginTheme.colors.rule)
            .padding(12.dp)
            .heightIn(max = 220.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                "Over ${place.name}, ${place.country}",
                style = MaterialTheme.typography.titleMedium,
                color = PidginTheme.colors.ink
            )
            TextAction("Close", onClick = onClose)
        }
        letters.forEach { letter ->
            Rule()
            Text(
                "${letter.authorName} (@${letter.authorHandle})",
                style = MaterialTheme.typography.labelMedium,
                color = PidginTheme.colors.ink2
            )
            Text(
                letter.body,
                style = MaterialTheme.typography.bodyMedium,
                color = PidginTheme.colors.ink
            )
        }
    }
}
