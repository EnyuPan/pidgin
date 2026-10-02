package ca.uwaterloo.cs346.pidgin.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ca.uwaterloo.cs346.pidgin.ui.components.PaperScreen
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButton
import ca.uwaterloo.cs346.pidgin.ui.components.TextAction
import ca.uwaterloo.cs346.pidgin.ui.components.WaxSeal
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.LandedUiState
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.LandedViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun LandedRoute(
    letterId: String,
    onOpened: (letterId: String) -> Unit,
    onLeave: () -> Unit,
    viewModel: LandedViewModel = koinViewModel { parametersOf(letterId) }
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.opened.collect(onOpened) }
    LandedScreen(state = state, onBreakSeal = viewModel::onBreakSeal, onLeave = onLeave)
}

/** Wireframe 7. The arrival moment. Opening is a choice. */
@Composable
fun LandedScreen(state: LandedUiState, onBreakSeal: () -> Unit, onLeave: () -> Unit) {
    val colors = PidginTheme.colors
    PaperScreen(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.weight(1f))
        if (state.missing) {
            Text(
                "This letter can't be found.",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.ink2
            )
        } else {
            Text(
                "A pigeon has landed",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.ink
            )
            Envelope(initial = state.sealInitial)
            Text(
                "${state.fromLine}\n${state.detailLine}",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.ink,
                textAlign = TextAlign.Center
            )
        }
        Spacer(Modifier.weight(1.4f))
        PidginButton(
            "Break the seal",
            onClick = onBreakSeal,
            enabled = !state.loading && !state.missing,
            modifier = Modifier.fillMaxWidth()
        )
        TextAction("Or leave it for later. It will wait.", onClick = onLeave)
    }
}

/** A closed envelope with a wax seal where the flap meets the body. */
@Composable
private fun Envelope(initial: String) {
    val colors = PidginTheme.colors
    Box(
        Modifier
            .fillMaxWidth()
            .height(130.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.matchParentSize()) {
            val stroke = Stroke(width = 1.dp.toPx())
            val radius = CornerRadius(4.dp.toPx())
            drawRoundRect(colors.paper2, cornerRadius = radius)
            drawRoundRect(colors.rule, cornerRadius = radius, style = stroke)
            val flap = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width / 2, size.height * 0.55f)
                close()
            }
            drawPath(flap, colors.paper)
            drawPath(flap, colors.rule, style = stroke)
            drawLine(colors.rule, Offset(0f, 0f), Offset(size.width, 0f), stroke.width)
        }
        WaxSeal(initial.ifBlank { "P" }, size = 40.dp)
    }
}

@Preview
@Composable
private fun LandedPreview() {
    PidginTheme {
        LandedScreen(
            state = LandedUiState(
                loading = false,
                sealInitial = "Daniel",
                fromLine = "From Daniel, Lisbon.",
                detailLine = "Written 6 days ago. Flew 5,700 km."
            ),
            onBreakSeal = {},
            onLeave = {}
        )
    }
}
