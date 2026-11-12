package ca.uwaterloo.cs346.pidgin.ui.sky

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ca.uwaterloo.cs346.pidgin.domain.letter.Letter
import ca.uwaterloo.cs346.pidgin.domain.sky.SkyLetter
import ca.uwaterloo.cs346.pidgin.ui.components.PaperScreen
import ca.uwaterloo.cs346.pidgin.ui.components.PidginBottomBar
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButton
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButtonStyle
import ca.uwaterloo.cs346.pidgin.ui.components.Rule
import ca.uwaterloo.cs346.pidgin.ui.components.Tab
import ca.uwaterloo.cs346.pidgin.ui.components.TextAction
import ca.uwaterloo.cs346.pidgin.ui.sky.SkyMapProjection.Camera
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme

/**
 * The Sky (docs/wire-vellum.png, screen 6): an ink-line map of North America. Skywritings
 * sit on it as seals; tap one to read what someone posted over their city. Your own
 * pigeons in flight cross it as dashed lines.
 */
@Composable
fun SkyScreen(
    state: SkyUiState,
    inFlight: List<Letter>,
    onRefresh: () -> Unit,
    onDismissPosted: () -> Unit,
    onTabSelected: (Tab) -> Unit
) {
    var camera by remember { mutableStateOf(Camera()) }
    var selectedPlaceId by remember { mutableStateOf<String?>(null) }

    val byPlace = state.letters.groupBy { it.place.id }
    PaperScreen(bottomBar = { PidginBottomBar(Tab.Sky, onTabSelected) }) {
        Text(
            "The sky",
            style = MaterialTheme.typography.headlineMedium,
            color = PidginTheme.colors.ink
        )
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
            onCamera = { camera = it },
            letters = byPlace,
            inFlight = inFlight,
            onSelectPlace = { selectedPlaceId = it },
            modifier = Modifier.weight(1f).fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PidginButton(
                "Closer",
                style = PidginButtonStyle.Outlined,
                onClick = { camera = camera.zoomedBy(ZOOM_STEP) }
            )
            PidginButton(
                "Higher",
                style = PidginButtonStyle.Outlined,
                onClick = { camera = camera.zoomedBy(1 / ZOOM_STEP) }
            )
            PidginButton(
                if (state.refreshing) "Looking up..." else "Look again",
                style = PidginButtonStyle.Outlined,
                onClick = onRefresh,
                enabled = !state.refreshing
            )
        }
        selectedPlaceId?.let { placeId ->
            byPlace[placeId]?.let { letters ->
                SkyLetterCard(letters = letters, onClose = { selectedPlaceId = null })
            }
        }
    }
}

private const val ZOOM_STEP = 1.5f

private fun Camera.zoomedBy(factor: Float): Camera =
    copy(zoom = (zoom * factor).coerceIn(SkyMapProjection.MIN_ZOOM, SkyMapProjection.MAX_ZOOM))

private fun skyCaption(inFlightCount: Int, skyCount: Int, loading: Boolean): String {
    if (loading) return "Looking up at the sky..."
    val yours = when (inFlightCount) {
        0 -> "None of yours in flight"
        1 -> "One of yours in flight"
        else -> "$inFlightCount of yours in flight"
    }
    val writings = when (skyCount) {
        0 -> "an empty sky over North America"
        1 -> "1 skywriting over North America"
        else -> "$skyCount skywritings over North America"
    }
    return "$yours. Tap a seal to read $writings."
}

@Composable
private fun SkyMap(
    camera: Camera,
    onCamera: (Camera) -> Unit,
    letters: Map<String, List<SkyLetter>>,
    inFlight: List<Letter>,
    onSelectPlace: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PidginTheme.colors
    val pinRadius = with(LocalDensity.current) { 5.dp.toPx() }
    val tapRadius = with(LocalDensity.current) { 20.dp.toPx() }
    val thinLine = with(LocalDensity.current) { 1.dp.toPx() }

    Box(
        modifier = modifier
            .border(1.dp, colors.rule)
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val zoomed = camera.copy(zoom = camera.zoom * zoom)
                    onCamera(
                        SkyMapProjection.pan(
                            SkyMapProjection.clamp(
                                zoomed,
                                size.width.toFloat(),
                                size.height.toFloat()
                            ),
                            pan.x,
                            pan.y,
                            size.width.toFloat(),
                            size.height.toFloat()
                        )
                    )
                }
            }
            .pointerInput(letters) {
                detectTapGestures { tap ->
                    // Project pins exactly as the canvas draws them, from the clamped camera.
                    val clamped = SkyMapProjection.clamp(
                        camera,
                        size.width.toFloat(),
                        size.height.toFloat()
                    )
                    val pins = letters.map { (placeId, atPlace) ->
                        val place = atPlace.first().place
                        placeId to SkyMapProjection.toScreen(
                            place.latitude,
                            place.longitude,
                            clamped,
                            size.width.toFloat(),
                            size.height.toFloat()
                        )
                    }
                    onSelectPlace(SkyMapProjection.hitTest(tap.x, tap.y, pins, tapRadius))
                }
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val clamped = SkyMapProjection.clamp(camera, size.width, size.height)
            fun screen(latitude: Double, longitude: Double): Offset {
                val point = SkyMapProjection.toScreen(
                    latitude,
                    longitude,
                    clamped,
                    size.width,
                    size.height
                )
                return Offset(point.x, point.y)
            }
            // The coastlines in ink, the lakes and borders a shade fainter.
            NorthAmericaInk.outlines.forEach { line ->
                drawInkLine(line.map { (lat, lon) -> screen(lat, lon) }, colors.ink, thinLine)
            }
            NorthAmericaInk.details.forEach { line ->
                drawInkLine(line.map { (lat, lon) -> screen(lat, lon) }, colors.ink2, thinLine)
            }
            // Your pigeons in flight: dashed lines from origin to destination.
            inFlight.forEach { letter ->
                val path = Path().apply {
                    val from = screen(letter.origin.latitude, letter.origin.longitude)
                    val to = screen(letter.destination.latitude, letter.destination.longitude)
                    moveTo(from.x, from.y)
                    lineTo(to.x, to.y)
                }
                drawPath(
                    path,
                    colors.ink2,
                    style = Stroke(
                        width = thinLine,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                    )
                )
            }
            // Every place with skywritings gets a seal.
            letters.values.forEach { atPlace ->
                val place = atPlace.first().place
                drawCircle(
                    colors.seal,
                    radius = pinRadius,
                    center = screen(place.latitude, place.longitude)
                )
            }
        }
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
