package ca.uwaterloo.cs346.pidgin.ui.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ca.uwaterloo.cs346.pidgin.domain.letter.Place
import ca.uwaterloo.cs346.pidgin.domain.letter.letterPlaces
import ca.uwaterloo.cs346.pidgin.domain.profile.Profile
import ca.uwaterloo.cs346.pidgin.domain.profile.ProfileInterests
import ca.uwaterloo.cs346.pidgin.domain.profile.ProfileUseCases
import ca.uwaterloo.cs346.pidgin.ui.components.PaperScreen
import ca.uwaterloo.cs346.pidgin.ui.components.PidginBottomBar
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButton
import ca.uwaterloo.cs346.pidgin.ui.components.PidginTextField
import ca.uwaterloo.cs346.pidgin.ui.components.Rule
import ca.uwaterloo.cs346.pidgin.ui.components.Tab
import ca.uwaterloo.cs346.pidgin.ui.components.TextAction
import ca.uwaterloo.cs346.pidgin.ui.components.TextActionEmphasis
import ca.uwaterloo.cs346.pidgin.ui.components.ThemeChips
import ca.uwaterloo.cs346.pidgin.ui.friend.FriendUiState
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme

/**
 * Shown after sign-in until the user has a profile: loads it, and if there is none,
 * asks for a username, name, and bio.
 */
@Composable
fun ProfileSetupScreen(viewModel: ProfileViewModel, onSignOut: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val locateHomeCity = viewModel::locateHomeCity.takeIf { viewModel.canLocateHomeCity }
    val colors = PidginTheme.colors

    PaperScreen {
        ScrollingColumn {
            if (!state.loaded) {
                Text(
                    if (state.busy) "Loading your profile…" else "Could not load your profile.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.ink
                )
                if (!state.busy) PidginButton("Try again", onClick = viewModel::load)
            } else {
                Text(
                    "Create your profile",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.ink
                )
                Text(
                    "Choose how other people will find you and see your letters.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.ink2
                )
                ProfileForm(
                    null,
                    state.busy,
                    "Create profile",
                    viewModel::create,
                    locatedHomeCity = state.locatedHomeCity,
                    onLocateHomeCity = locateHomeCity
                )
            }
            StatusMessage(state.message)
            TextAction("Sign out", onClick = onSignOut)
        }
    }
}

/**
 * The Dovecote tab: the signed-in user's profile, a summary of their friends that opens the
 * friends page, and sign out.
 */
@Composable
fun DovecoteScreen(
    viewModel: ProfileViewModel,
    email: String,
    friends: FriendUiState,
    onOpenFriends: () -> Unit,
    onSignOut: () -> Unit,
    onTabSelected: (Tab) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val locateHomeCity = viewModel::locateHomeCity.takeIf { viewModel.canLocateHomeCity }
    val colors = PidginTheme.colors
    val profile = state.profile ?: return

    PaperScreen(bottomBar = { PidginBottomBar(Tab.Dovecote, onTabSelected) }) {
        ScrollingColumn {
            if (state.editing) {
                Text(
                    "Edit profile",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.ink
                )
                ProfileForm(
                    profile,
                    state.busy,
                    "Save",
                    viewModel::update,
                    locatedHomeCity = state.locatedHomeCity,
                    onLocateHomeCity = locateHomeCity
                ) {
                    TextAction("Cancel", onClick = viewModel::cancelEditing)
                }
                StatusMessage(state.message)
            } else {
                ProfileHeader(profile, editEnabled = !state.busy, onEdit = viewModel::startEditing)
                Rule()
                FriendsSummary(friends, onOpen = onOpenFriends)
                StatusMessage(state.message)
                Rule()
                DovecoteFooter(email, onSignOut)
            }
        }
    }
}

@Composable
fun AddFriendScreen(state: FriendUiState, onBack: () -> Unit, onSendRequest: (String) -> Unit) {
    var handle by remember { mutableStateOf("") }
    val colors = PidginTheme.colors
    PaperScreen {
        TextAction("Back to friends", onClick = onBack)
        Text("Add a friend", style = MaterialTheme.typography.headlineMedium, color = colors.ink)
        PidginTextField(
            value = handle,
            onValueChange = { handle = it },
            label = "Username",
            prefix = "@",
            singleLine = true,
            enabled = !state.requestSending,
            modifier = Modifier.fillMaxWidth()
        )
        PidginButton(
            text = if (state.requestSending) "Sending request..." else "Send friend request",
            onClick = { onSendRequest(handle) },
            enabled = !state.requestSending && handle.isNotBlank()
        )
        state.requestMessage?.let { message ->
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = if (message.startsWith("Friend request sent")) {
                    colors.ink2
                } else {
                    colors.sealInk
                }
            )
        }
    }
}

/** A section heading with an optional action on the right. */
@Composable
internal fun SectionHeading(title: String, action: @Composable () -> Unit = {}) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = PidginTheme.colors.ink)
        action()
    }
}

/** The Dovecote's line about friends: how many, any requests waiting, and the way in. */
@Composable
private fun FriendsSummary(friends: FriendUiState, onOpen: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(PidginTheme.spacing.xs)) {
        SectionHeading("Friends") {
            TextAction("See friends", onClick = onOpen, emphasis = TextActionEmphasis.Strong)
        }
        Text(
            when {
                friends.loading && friends.friends.isEmpty() -> "Loading your friends..."
                friends.message != null -> "Could not load your friends."
                else -> friendsSummary(
                    friendCount = friends.friends.size,
                    requestCount = friends.pendingRequests.count { !it.sentByMe }
                )
            },
            style = PidginTheme.meta
        )
    }
}

/** The profile header: avatar, name, @handle and bio, with Edit in the top-right corner. */
@Composable
private fun ProfileHeader(profile: Profile, editEnabled: Boolean, onEdit: () -> Unit) {
    val colors = PidginTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(PidginTheme.spacing.xs)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            ProfileAvatar(profile.displayName, size = 72.dp)
            TextAction("Edit", onClick = onEdit, enabled = editEnabled)
        }
        Spacer(Modifier.height(PidginTheme.spacing.s))
        Text(
            profile.displayName,
            style = MaterialTheme.typography.headlineMedium,
            color = colors.ink
        )
        Text("@${profile.handle}", style = PidginTheme.meta)
        profile.homeCity?.let { Text("${it.name}, ${it.country}", style = PidginTheme.meta) }
        if (profile.bio.isNotEmpty()) {
            Spacer(Modifier.height(PidginTheme.spacing.xs))
            Text(
                profile.bio,
                style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                color = colors.ink
            )
        }
        if (profile.interests.isNotEmpty()) {
            Text(
                "Interests: ${profile.interests.joinToString(" · ")}",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.ink
            )
        }
    }
}

/** The paper choice, and who is signed in with the way out. */
@Composable
private fun DovecoteFooter(email: String, onSignOut: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(PidginTheme.spacing.itemGap)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(PidginTheme.spacing.m),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Paper",
                style = MaterialTheme.typography.titleMedium,
                color = PidginTheme.colors.ink
            )
            ThemeChips()
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Signed in as $email",
                style = PidginTheme.meta,
                modifier = Modifier.weight(1f)
            )
            TextAction("Sign out", onClick = onSignOut)
        }
    }
}

@Composable
private fun ProfileForm(
    profile: Profile?,
    busy: Boolean,
    buttonText: String,
    onSubmit: (String, String, String, List<String>, String?) -> Unit,
    locatedHomeCity: Place? = null,
    // Null where the device can't say where it is, which hides "Use my location".
    onLocateHomeCity: (() -> Unit)? = null,
    secondary: @Composable () -> Unit = {}
) {
    var handle by remember { mutableStateOf(profile?.handle.orEmpty()) }
    var displayName by remember { mutableStateOf(profile?.displayName.orEmpty()) }
    var bio by remember { mutableStateOf(profile?.bio.orEmpty()) }
    var interests by remember { mutableStateOf(profile?.interests.orEmpty()) }
    var homeCity by remember { mutableStateOf(profile?.homeCity) }
    LaunchedEffect(locatedHomeCity) {
        if (locatedHomeCity != null) homeCity = locatedHomeCity
    }
    val maxBio = ProfileUseCases.MAX_BIO_LENGTH

    // Live preview so users see their initials circle while typing their name.
    ProfileAvatar(displayName)
    PidginTextField(
        value = handle,
        onValueChange = { handle = it },
        label = "Username",
        prefix = "@",
        supportingText = "3-30 letters, numbers, or underscores",
        singleLine = true,
        enabled = !busy,
        modifier = Modifier.fillMaxWidth()
    )
    PidginTextField(
        value = displayName,
        onValueChange = { displayName = it },
        label = "Name",
        supportingText = "First and last name",
        singleLine = true,
        enabled = !busy,
        modifier = Modifier.fillMaxWidth()
    )
    PidginTextField(
        value = bio,
        onValueChange = { if (it.length <= maxBio) bio = it },
        label = "Bio (optional)",
        supportingText = "${bio.length} / $maxBio",
        minLines = 2,
        maxLines = 4,
        enabled = !busy,
        modifier = Modifier.fillMaxWidth()
    )
    Text("Select your top 3 interests (optional)", style = MaterialTheme.typography.titleMedium)
    Text(
        "${interests.size} / ${ProfileInterests.MAX_INTERESTS}",
        style = MaterialTheme.typography.bodyMedium
    )
    Column(
        modifier = Modifier.fillMaxWidth()
            .heightIn(max = 220.dp)
            .verticalScroll(rememberScrollState())
    ) {
        ProfileInterests.categories.forEach { (category, options) ->
            Text(category, style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { interest ->
                    val selected = interest in interests
                    FilterChip(
                        selected = selected,
                        onClick = {
                            interests = if (selected) interests - interest else interests + interest
                        },
                        label = { Text(interest) },
                        enabled = !busy &&
                            (selected || interests.size < ProfileInterests.MAX_INTERESTS)
                    )
                }
            }
        }
    }
    HomeCityField(
        homeCity,
        enabled = !busy,
        onSelect = { homeCity = it },
        onLocate = onLocateHomeCity
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(PidginTheme.spacing.m),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PidginButton(
            buttonText,
            onClick = { onSubmit(handle, displayName, bio, interests, homeCity?.id) },
            enabled = !busy
        )
        secondary()
    }
}

/**
 * The home city, laid out like the text fields above it: label, value, rule, hint. Tapping
 * the value opens the list of cities. Only the city is ever stored or shown.
 */
@Composable
private fun HomeCityField(
    selected: Place?,
    enabled: Boolean,
    onSelect: (Place?) -> Unit,
    onLocate: (() -> Unit)?
) {
    val colors = PidginTheme.colors
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(PidginTheme.spacing.s)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Home city (optional)",
                style = MaterialTheme.typography.labelMedium,
                color = colors.ink2,
                modifier = Modifier.weight(1f)
            )
            if (onLocate != null) {
                TextAction("Use my location", onClick = onLocate, enabled = enabled)
            }
        }
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = enabled, role = Role.Button) { expanded = true },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    selected?.let { "${it.name}, ${it.country}" } ?: "Choose a city",
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (selected == null) colors.ink2 else colors.ink,
                    modifier = Modifier.weight(1f)
                )
                Text("Change", style = MaterialTheme.typography.labelMedium, color = colors.ink2)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                if (selected != null) {
                    DropdownMenuItem(
                        text = { Text("No city") },
                        onClick = {
                            onSelect(null)
                            expanded = false
                        }
                    )
                }
                letterPlaces.forEach { place ->
                    DropdownMenuItem(
                        text = { Text("${place.name}, ${place.country}") },
                        onClick = {
                            onSelect(place)
                            expanded = false
                        }
                    )
                }
            }
        }
        Rule()
        Text(
            "Pigeons fly to and from here. Only the city is shown.",
            style = MaterialTheme.typography.labelSmall,
            color = colors.ink2
        )
    }
}

@Composable
private fun StatusMessage(message: String?) {
    message?.let {
        Text(it, style = MaterialTheme.typography.bodyMedium, color = PidginTheme.colors.sealInk)
    }
}

// The form can be taller than a phone screen, especially with the keyboard open.
@Composable
private fun ScrollingColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(PidginTheme.spacing.xl),
        content = content
    )
}
