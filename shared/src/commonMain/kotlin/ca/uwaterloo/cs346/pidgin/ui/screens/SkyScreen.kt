package ca.uwaterloo.cs346.pidgin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ca.uwaterloo.cs346.pidgin.domain.model.Place
import ca.uwaterloo.cs346.pidgin.ui.components.LetterRow
import ca.uwaterloo.cs346.pidgin.ui.components.PaperScreen
import ca.uwaterloo.cs346.pidgin.ui.components.PidginBottomBar
import ca.uwaterloo.cs346.pidgin.ui.components.Rule
import ca.uwaterloo.cs346.pidgin.ui.components.StatusPill
import ca.uwaterloo.cs346.pidgin.ui.components.Tab
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.FlightUi
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.LetterRowUi
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.SkyUiState
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.SkyViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SkyRoute(onTabSelected: (Tab) -> Unit, viewModel: SkyViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SkyScreen(state = state, onTabSelected = onTabSelected)
}

/** Wireframe 6. Your pigeons drawn as solid arcs over a plain ink map. */
@Composable
fun SkyScreen(state: SkyUiState, onTabSelected: (Tab) -> Unit) {
    val colors = PidginTheme.colors
    val shape = RoundedCornerShape(8.dp)
    PaperScreen(bottomBar = { PidginBottomBar(Tab.Sky, onTabSelected) }) {
        Text("The sky", style = MaterialTheme.typography.headlineMedium, color = colors.ink)
        Text(state.summary, style = MaterialTheme.typography.bodyMedium, color = colors.ink2)
        Box(
            Modifier
                .weight(1f)
                .heightIn(min = 200.dp)
                .fillMaxWidth()
                .clip(shape)
                .background(colors.paper2)
                .border(1.dp, colors.rule, shape)
        ) {
            SkyMap(state.flights, Modifier.fillMaxSize())
        }
        Column(
            Modifier
                .heightIn(max = 220.dp)
                .verticalScroll(rememberScrollState())
        ) {
            state.flights.forEachIndexed { index, flight ->
                LetterRow(flight.row.title, flight.row.subtitle, trailing = {
                    StatusPill("Yours", emphasized = true)
                })
                if (index < state.flights.lastIndex) Rule()
            }
        }
    }
}

@Preview
@Composable
private fun SkyPreview() {
    val waterloo = Place("waterloo", "Waterloo", "Canada", 43.46, -80.52)
    val seoul = Place("seoul", "Seoul", "South Korea", 37.57, 126.98)
    val halifax = Place("halifax", "Halifax", "Canada", 44.65, -63.58)
    PidginTheme {
        SkyScreen(
            state = SkyUiState(
                loading = false,
                summary = "2 of yours in flight.",
                flights = listOf(
                    FlightUi(
                        LetterRowUi("1", "To Min-ji, Seoul", "Lands Tuesday. 40% of the way."),
                        waterloo,
                        seoul,
                        0.4,
                        62.0,
                        -150.0
                    ),
                    FlightUi(
                        LetterRowUi(
                            "2",
                            "To Mum, Halifax",
                            "Lands tomorrow morning. 90% of the way."
                        ),
                        waterloo,
                        halifax,
                        0.9,
                        44.5,
                        -65.5
                    )
                )
            ),
            onTabSelected = {}
        )
    }
}
