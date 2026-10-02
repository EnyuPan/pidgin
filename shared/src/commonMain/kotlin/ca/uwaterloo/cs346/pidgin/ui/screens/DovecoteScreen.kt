package ca.uwaterloo.cs346.pidgin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ca.uwaterloo.cs346.pidgin.ui.components.PaperScreen
import ca.uwaterloo.cs346.pidgin.ui.components.PidginBottomBar
import ca.uwaterloo.cs346.pidgin.ui.components.Rule
import ca.uwaterloo.cs346.pidgin.ui.components.Tab
import ca.uwaterloo.cs346.pidgin.ui.components.TextAction
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.DovecoteUiState
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.DovecoteViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun DovecoteRoute(
    onEdit: () -> Unit,
    onTabSelected: (Tab) -> Unit,
    viewModel: DovecoteViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DovecoteScreen(state = state, onEdit = onEdit, onTabSelected = onTabSelected)
}

/** Wireframe 9. What strangers see, and what stays private. */
@Composable
fun DovecoteScreen(state: DovecoteUiState, onEdit: () -> Unit, onTabSelected: (Tab) -> Unit) {
    val colors = PidginTheme.colors
    PaperScreen(bottomBar = { PidginBottomBar(Tab.Dovecote, onTabSelected) }) {
        Column(
            Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
                Box(
                    Modifier
                        .size(68.dp)
                        .background(colors.paper2, CircleShape)
                        .border(1.dp, colors.rule, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        state.displayName.take(1),
                        style = PidginTheme.script.signature.copy(fontSize = 34.sp),
                        color = colors.ink
                    )
                }
                Spacer(Modifier.weight(1f))
                TextAction("Edit", onClick = onEdit)
            }
            Text(
                state.displayName,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.ink
            )
            Text(
                listOfNotNull(
                    state.homeLine.ifBlank {
                        null
                    },
                    state.bio.ifBlank { null }
                ).joinToString(". "),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.ink2
            )
            Text(
                "Pigeon ID @${state.handle}",
                style = MaterialTheme.typography.labelMedium,
                color = colors.ink2
            )
            Rule()
            ProfileLine("This week", state.mood.ifBlank { "Not said" })
            ProfileLine("Likes letters about", state.interests.ifBlank { "Anything" })
            ProfileLine(
                "Letters from strangers",
                if (state.acceptsStrangers) "Welcome" else "Not right now"
            )
            ProfileLine("Address and phone", "Hidden until you both agree")
            Spacer(Modifier.padding(2.dp))
            Rule()
            StatLine("Letters sent", state.lettersSent)
            StatLine("Letters received", state.lettersReceived)
            StatLine("Waiting for future you", state.waitingForFutureYou)
        }
    }
}

@Composable
private fun ProfileLine(label: String, value: String) {
    val colors = PidginTheme.colors
    Column {
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = colors.ink2)) { append("$label ") }
                append(value)
            },
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
            modifier = Modifier.padding(vertical = 4.dp)
        )
        Rule()
    }
}

@Composable
private fun StatLine(label: String, count: Int) {
    Row(Modifier.fillMaxWidth()) {
        Text(
            label,
            style = MaterialTheme.typography.titleMedium,
            color = PidginTheme.colors.ink,
            modifier = Modifier.weight(1f)
        )
        Text(
            count.toString(),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = PidginTheme.colors.ink
        )
    }
}

@Preview
@Composable
private fun DovecotePreview() {
    PidginTheme {
        DovecoteScreen(
            state = DovecoteUiState(
                loading = false,
                displayName = "Lacia",
                handle = "lacia",
                homeLine = "Waterloo, Canada",
                bio = "Writes in English and a little French.",
                mood = "Missing the sea.",
                interests = "cities, cooking, small mercies",
                acceptsStrangers = true,
                lettersSent = 23,
                lettersReceived = 19,
                waitingForFutureYou = 2
            ),
            onEdit = {},
            onTabSelected = {}
        )
    }
}
