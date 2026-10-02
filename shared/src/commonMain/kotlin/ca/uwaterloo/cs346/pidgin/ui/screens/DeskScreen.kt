package ca.uwaterloo.cs346.pidgin.ui.screens

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ca.uwaterloo.cs346.pidgin.ui.components.LetterRow
import ca.uwaterloo.cs346.pidgin.ui.components.PaperScreen
import ca.uwaterloo.cs346.pidgin.ui.components.PidginBottomBar
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButton
import ca.uwaterloo.cs346.pidgin.ui.components.Rule
import ca.uwaterloo.cs346.pidgin.ui.components.StatusPill
import ca.uwaterloo.cs346.pidgin.ui.components.Tab
import ca.uwaterloo.cs346.pidgin.ui.components.WaxSeal
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.DeskUiState
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.DeskViewModel
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.LetterRowUi
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun DeskRoute(
    onWriteLetter: () -> Unit,
    onOpenLetter: (LetterRowUi) -> Unit,
    onTabSelected: (Tab) -> Unit,
    viewModel: DeskViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DeskScreen(
        state = state,
        onWriteLetter = onWriteLetter,
        onOpenLetter = onOpenLetter,
        onRefresh = viewModel::refresh,
        onTabSelected = onTabSelected
    )
}

/** Wireframe 2. Today's date in script, then what's flying and what's landed. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeskScreen(
    state: DeskUiState,
    onWriteLetter: () -> Unit,
    onOpenLetter: (LetterRowUi) -> Unit,
    onRefresh: () -> Unit,
    onTabSelected: (Tab) -> Unit
) {
    val colors = PidginTheme.colors
    PaperScreen(bottomBar = { PidginBottomBar(Tab.Desk, onTabSelected) }) {
        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(Modifier.fillMaxSize()) {
                item {
                    Text(state.dateLine, style = PidginTheme.script.date, color = colors.ink)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        state.greeting,
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.ink
                    )
                    Spacer(Modifier.height(14.dp))
                    PidginButton("Write a letter", onClick = onWriteLetter)
                    Spacer(Modifier.height(18.dp))
                    Rule()
                }
                letterSection(
                    title = "In flight",
                    rows = state.inFlight,
                    emptyText = "No pigeons out. Write someone a letter.",
                    onClick = null,
                    trailing = { StatusPill("In flight") }
                )
                letterSection(
                    title = "Received",
                    rows = state.received,
                    emptyText = "Nothing has landed yet.",
                    onClick = onOpenLetter,
                    trailing = { row -> row.sealInitial?.let { WaxSeal(it, size = 30.dp) } }
                )
            }
        }
    }
}

private fun LazyListScope.letterSection(
    title: String,
    rows: List<LetterRowUi>,
    emptyText: String,
    onClick: ((LetterRowUi) -> Unit)?,
    trailing: @Composable (LetterRowUi) -> Unit
) {
    item {
        Spacer(Modifier.height(18.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = PidginTheme.colors.ink)
        if (rows.isEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                emptyText,
                style = MaterialTheme.typography.bodyMedium,
                color = PidginTheme.colors.ink2
            )
        }
    }
    items(rows, key = { it.id }) { row ->
        LetterRow(
            title = row.title,
            subtitle = row.subtitle,
            onClick = onClick?.let { { it(row) } },
            trailing = { trailing(row) }
        )
        if (row != rows.last()) Rule()
    }
}

@Preview
@Composable
private fun DeskPreview() {
    PidginTheme {
        DeskScreen(
            state = DeskUiState(
                loading = false,
                dateLine = "Friday, the 11th of September",
                greeting = "Good morning, Lacia.",
                inFlight = listOf(
                    LetterRowUi("1", "To Min-ji, Seoul", "Lands Tuesday, 3 days to go"),
                    LetterRowUi("2", "To Mum, Halifax", "Lands tomorrow morning")
                ),
                received = listOf(
                    LetterRowUi(
                        "3",
                        "From Daniel, Lisbon",
                        "Landed this morning. Unopened.",
                        sealInitial = "Daniel"
                    ),
                    LetterRowUi("4", "From yourself, 2024", "Landed last week")
                )
            ),
            onWriteLetter = {},
            onOpenLetter = {},
            onRefresh = {},
            onTabSelected = {}
        )
    }
}
