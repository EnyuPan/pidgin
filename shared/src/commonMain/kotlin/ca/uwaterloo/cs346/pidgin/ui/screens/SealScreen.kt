package ca.uwaterloo.cs346.pidgin.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ca.uwaterloo.cs346.pidgin.domain.model.Place
import ca.uwaterloo.cs346.pidgin.ui.components.OptionRow
import ca.uwaterloo.cs346.pidgin.ui.components.PaperScreen
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButton
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButtonStyle
import ca.uwaterloo.cs346.pidgin.ui.components.PlacePicker
import ca.uwaterloo.cs346.pidgin.ui.components.Rule
import ca.uwaterloo.cs346.pidgin.ui.components.TextAction
import ca.uwaterloo.cs346.pidgin.ui.components.UnderlineField
import ca.uwaterloo.cs346.pidgin.ui.components.WaxSeal
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.SealUiState
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.SealViewModel
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.TimingChoice
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun SealRoute(
    draftId: String,
    onSealed: () -> Unit,
    onBack: () -> Unit,
    viewModel: SealViewModel = koinViewModel { parametersOf(draftId) }
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.sealed.collect { onSealed() } }
    SealScreen(
        state = state,
        onBack = onBack,
        onSendToSelfChange = viewModel::onSendToSelfChange,
        onRecipientNameChange = viewModel::onRecipientNameChange,
        onRecipientPlaceChange = viewModel::onRecipientPlaceChange,
        onRecipientHandleChange = viewModel::onRecipientHandleChange,
        onTimingChange = viewModel::onTimingChange,
        onDateChosen = viewModel::onDateChosen,
        onSeal = viewModel::onSeal
    )
}

/** Wireframe 5. Pigeon speed is the default; the seal is the one moment of colour. */
@Composable
fun SealScreen(
    state: SealUiState,
    onBack: () -> Unit,
    onSendToSelfChange: (Boolean) -> Unit,
    onRecipientNameChange: (String) -> Unit,
    onRecipientPlaceChange: (Place) -> Unit,
    onRecipientHandleChange: (String) -> Unit,
    onTimingChange: (TimingChoice) -> Unit,
    onDateChosen: (LocalDate) -> Unit,
    onSeal: () -> Unit
) {
    val colors = PidginTheme.colors
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    PaperScreen {
        TextAction("Back to letter", onClick = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Seal and send",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.ink
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OptionRow("Someone else", "", selected = !state.sendToSelf, onClick = {
                    onSendToSelfChange(false)
                }, modifier = Modifier.weight(1f))
                OptionRow("Future me", "", selected = state.sendToSelf, onClick = {
                    onSendToSelfChange(true)
                }, modifier = Modifier.weight(1f))
            }

            if (state.sendToSelf) {
                LabelledValue("To", "yourself")
            } else {
                UnderlineField(
                    "To",
                    state.recipientName,
                    onRecipientNameChange,
                    placeholder = "Min-ji Park",
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words
                    )
                )
                PlacePicker("In", state.recipientPlace, state.places, onRecipientPlaceChange)
                UnderlineField(
                    "Pigeon ID",
                    state.recipientHandle,
                    onRecipientHandleChange,
                    placeholder = "optional",
                    helper = "With a Pigeon ID the letter flies to their Desk. " +
                        "Without one it stays here.",
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None)
                )
            }
            LabelledValue("From", state.fromName)

            Text(
                "When should it land?",
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink,
                modifier = Modifier.padding(top = 6.dp)
            )
            OptionRow(
                "Pigeon speed",
                state.pigeonSpeedLabel,
                selected = state.timing == TimingChoice.PigeonSpeed,
                onClick = { onTimingChange(TimingChoice.PigeonSpeed) }
            )
            OptionRow(
                "A date",
                state.dateLabel,
                selected = state.timing == TimingChoice.OnDate,
                onClick = { showDatePicker = true }
            )
            OptionRow(
                "Straight away",
                "Within the hour",
                selected = state.timing == TimingChoice.StraightAway,
                onClick = { onTimingChange(TimingChoice.StraightAway) }
            )
            Text(
                "Sealed letters can't be edited or called back.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.ink2
            )
            state.error?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = colors.seal)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            WaxSeal(state.fromName.ifBlank { "P" })
            Spacer(Modifier.width(10.dp))
            PidginButton(
                "Seal with wax",
                onClick = onSeal,
                style = PidginButtonStyle.Seal,
                enabled = state.canSeal,
                modifier = Modifier.weight(1f)
            )
        }
    }

    if (showDatePicker) {
        LandingDatePicker(
            earliest = state.earliestDate,
            initial = state.chosenDate,
            onDismiss = { showDatePicker = false },
            onConfirm = {
                showDatePicker = false
                onDateChosen(it)
            }
        )
    }
}

@Composable
private fun LabelledValue(label: String, value: String) {
    val colors = PidginTheme.colors
    Column {
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = colors.ink2)) { append("$label ") }
                append(value)
            },
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
            modifier = Modifier.padding(vertical = 8.dp)
        )
        Rule()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LandingDatePicker(
    earliest: LocalDate,
    initial: LocalDate?,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit
) {
    // The Material date picker works in UTC milliseconds at midnight.
    fun LocalDate.toUtcMillis() = atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
    val earliestMillis = earliest.toUtcMillis()
    val selectable = remember(earliestMillis) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= earliestMillis
        }
    }
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = (initial ?: earliest).toUtcMillis(),
        selectableDates = selectable
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    pickerState.selectedDateMillis?.let {
                        onConfirm(
                            Instant.fromEpochMilliseconds(it).toLocalDateTime(TimeZone.UTC).date
                        )
                    }
                }
            ) { Text("Choose") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    ) {
        DatePicker(state = pickerState)
    }
}

@Preview
@Composable
private fun SealPreview() {
    val seoul = Place("seoul", "Seoul", "South Korea", 37.57, 126.98)
    PidginTheme {
        SealScreen(
            state = SealUiState(
                loading = false,
                fromName = "Lacia",
                home = Place("waterloo", "Waterloo", "Canada", 43.46, -80.52),
                recipientName = "Min-ji Park",
                recipientPlace = seoul,
                pigeonSpeedLabel = "Waterloo to Seoul, 5 days"
            ),
            onBack = {},
            onSendToSelfChange = {},
            onRecipientNameChange = {},
            onRecipientPlaceChange = {},
            onRecipientHandleChange = {},
            onTimingChange = {},
            onDateChosen = {},
            onSeal = {}
        )
    }
}
