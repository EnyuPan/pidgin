package ca.uwaterloo.cs346.pidgin.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ca.uwaterloo.cs346.pidgin.domain.model.Place
import ca.uwaterloo.cs346.pidgin.ui.components.PaperScreen
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButton
import ca.uwaterloo.cs346.pidgin.ui.components.PlacePicker
import ca.uwaterloo.cs346.pidgin.ui.components.TextAction
import ca.uwaterloo.cs346.pidgin.ui.components.UnderlineField
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.ProfileSetupUiState
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.ProfileSetupViewModel
import org.koin.compose.viewmodel.koinViewModel

/** Connects the setup screen to its ViewModel. */
@Composable
fun ProfileSetupRoute(
    onSaved: () -> Unit,
    onBack: () -> Unit,
    viewModel: ProfileSetupViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.saved.collect { onSaved() } }
    ProfileSetupScreen(
        state = state,
        onBack = onBack,
        onDisplayNameChange = viewModel::onDisplayNameChange,
        onHandleChange = viewModel::onHandleChange,
        onHomeChange = viewModel::onHomeChange,
        onMoodChange = viewModel::onMoodChange,
        onInterestsChange = viewModel::onInterestsChange,
        onBioChange = viewModel::onBioChange,
        onAcceptsStrangersChange = viewModel::onAcceptsStrangersChange,
        onSave = viewModel::onSave
    )
}

/**
 * Not in the wireframes: the app needs a name, a Pigeon ID and a home city before the
 * first letter can be written, so "Begin" leads here.
 */
@Composable
fun ProfileSetupScreen(
    state: ProfileSetupUiState,
    onBack: () -> Unit,
    onDisplayNameChange: (String) -> Unit,
    onHandleChange: (String) -> Unit,
    onHomeChange: (Place) -> Unit,
    onMoodChange: (String) -> Unit,
    onInterestsChange: (String) -> Unit,
    onBioChange: (String) -> Unit,
    onAcceptsStrangersChange: (Boolean) -> Unit,
    onSave: () -> Unit
) {
    val colors = PidginTheme.colors
    PaperScreen {
        TextAction("Back", onClick = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                if (state.isEditing) "Your dovecote" else "Build your dovecote",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.ink
            )
            Text(
                "Where your pigeons fly home to. Only your city is ever shown.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.ink2
            )
            UnderlineField(
                "Name",
                state.displayName,
                onDisplayNameChange,
                placeholder = "What should letters call you?",
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
            )
            UnderlineField(
                "Pigeon ID",
                state.handle,
                onHandleChange,
                placeholder = "lacia",
                helper = "Friends use this to send you letters.",
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None)
            )
            PlacePicker("Home", state.home, state.places, onHomeChange)
            UnderlineField("This week", state.mood, onMoodChange, placeholder = "Missing the sea.")
            UnderlineField(
                "Likes letters about",
                state.interests,
                onInterestsChange,
                placeholder = "cities, cooking"
            )
            UnderlineField(
                "About you",
                state.bio,
                onBioChange,
                placeholder = "Writes in English and a little French."
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Letters from strangers",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.ink
                    )
                    Text(
                        "You can change this any time.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.ink2
                    )
                }
                Switch(
                    checked = state.acceptsStrangers,
                    onCheckedChange = onAcceptsStrangersChange,
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = colors.ink,
                        checkedThumbColor = colors.paper
                    )
                )
            }
            state.error?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = colors.seal)
            }
        }
        PidginButton(
            text = if (state.isEditing) "Save" else "Open my dovecote",
            onClick = onSave,
            enabled = state.canSave,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
        )
    }
}

@Preview
@Composable
private fun ProfileSetupPreview() {
    PidginTheme {
        ProfileSetupScreen(
            state = ProfileSetupUiState(
                loading = false,
                displayName = "Lacia",
                handle = "lacia",
                home = Place("waterloo", "Waterloo", "Canada", 43.46, -80.52)
            ),
            onBack = {},
            onDisplayNameChange = {},
            onHandleChange = {},
            onHomeChange = {},
            onMoodChange = {},
            onInterestsChange = {},
            onBioChange = {},
            onAcceptsStrangersChange = {},
            onSave = {}
        )
    }
}
