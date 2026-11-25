package ca.uwaterloo.cs346.pidgin.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ca.uwaterloo.cs346.pidgin.domain.friend.FriendRequest
import ca.uwaterloo.cs346.pidgin.domain.friend.FriendRequestResponse
import ca.uwaterloo.cs346.pidgin.domain.profile.Profile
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
                ProfileForm(null, state.busy, "Create profile", viewModel::create)
            }
            StatusMessage(state.message)
            TextAction("Sign out", onClick = onSignOut)
        }
    }
}

/** The Dovecote tab: the signed-in user's profile, friends and requests, and sign out. */
@Composable
fun DovecoteScreen(
    viewModel: ProfileViewModel,
    email: String,
    friends: FriendUiState,
    onRefreshFriends: () -> Unit,
    onAddFriend: () -> Unit,
    onRespondToRequest: (FriendRequest, FriendRequestResponse) -> Unit,
    onRemoveFriend: (Profile) -> Unit,
    onWithdrawRequest: (FriendRequest) -> Unit,
    onSignOut: () -> Unit,
    onTabSelected: (Tab) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = PidginTheme.colors
    val profile = state.profile ?: return
    val hasRequests = friends.pendingRequests.isNotEmpty() || friends.requestListMessage != null

    PaperScreen(bottomBar = { PidginBottomBar(Tab.Dovecote, onTabSelected) }) {
        ScrollingColumn {
            if (state.editing) {
                Text(
                    "Edit profile",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.ink
                )
                ProfileForm(profile, state.busy, "Save", viewModel::update) {
                    TextAction("Cancel", onClick = viewModel::cancelEditing)
                }
                StatusMessage(state.message)
            } else {
                ProfileHeader(profile, editEnabled = !state.busy, onEdit = viewModel::startEditing)
                Rule()
                FriendList(friends, onRefreshFriends, onAddFriend, onRemoveFriend)
                if (hasRequests) {
                    Rule()
                    PendingFriendRequests(
                        friends,
                        onRefreshFriends,
                        onRespondToRequest,
                        onWithdrawRequest
                    )
                }
                friends.relationshipMessage?.let { message ->
                    Text(message, color = colors.sealInk)
                }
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
        TextAction("Back to the Dovecote", onClick = onBack)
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

/** A person in a list: a small avatar, their name, and an italic @handle or note. */
@Composable
private fun PersonRow(
    name: String,
    meta: String?,
    modifier: Modifier = Modifier,
    title: String = name,
    trailing: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(PidginTheme.spacing.m),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProfileAvatar(name, size = 36.dp)
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = PidginTheme.colors.ink
            )
            if (meta != null) Text(meta, style = PidginTheme.meta)
        }
        trailing()
    }
}

/** A section heading with an optional action on the right. */
@Composable
private fun SectionHeading(title: String, action: @Composable () -> Unit = {}) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = PidginTheme.colors.ink)
        action()
    }
}

@Composable
private fun FriendList(
    state: FriendUiState,
    onRefresh: () -> Unit,
    onAddFriend: () -> Unit,
    onRemove: (Profile) -> Unit
) {
    val colors = PidginTheme.colors
    var confirmingId by remember { mutableStateOf<String?>(null) }
    val idle = state.removingFriendId == null && state.respondingRequestId == null && !state.loading
    Column(verticalArrangement = Arrangement.spacedBy(PidginTheme.spacing.itemGap)) {
        SectionHeading("Friends") {
            TextAction("Add a friend", onClick = onAddFriend, emphasis = TextActionEmphasis.Strong)
        }
        when {
            state.loading && state.friends.isEmpty() -> {
                Text("Loading your friends...", style = PidginTheme.meta)
            }
            state.message != null -> {
                Text(state.message, color = colors.sealInk)
                TextAction("Retry loading friends", onClick = onRefresh, enabled = !state.loading)
            }
            state.friends.isEmpty() -> {
                Text(
                    "No friends yet. Add someone by their username to start writing.",
                    style = PidginTheme.meta
                )
            }
            else -> state.friends.forEach { friend ->
                val confirming = confirmingId == friend.id
                PersonRow(
                    name = friend.displayName,
                    meta = if (confirming) null else "@${friend.handle}",
                    title = if (confirming) {
                        "Remove ${friend.displayName.substringBefore(' ')}?"
                    } else {
                        friend.displayName
                    }
                ) {
                    when {
                        state.removingFriendId == friend.id -> {
                            TextAction("Removing...", onClick = {}, enabled = false)
                        }
                        confirming -> {
                            TextAction(
                                "Remove",
                                onClick = {
                                    confirmingId = null
                                    onRemove(friend)
                                },
                                emphasis = TextActionEmphasis.Destructive,
                                enabled = idle
                            )
                            TextAction("Keep", onClick = { confirmingId = null })
                        }
                        else -> TextAction(
                            "Remove",
                            onClick = { confirmingId = friend.id },
                            enabled = idle
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingFriendRequests(
    state: FriendUiState,
    onRefresh: () -> Unit,
    onRespond: (FriendRequest, FriendRequestResponse) -> Unit,
    onWithdraw: (FriendRequest) -> Unit
) {
    val idle = state.respondingRequestId == null && !state.loading
    Column(verticalArrangement = Arrangement.spacedBy(PidginTheme.spacing.itemGap)) {
        SectionHeading("Requests") {
            TextAction(
                if (state.loading) "Refreshing..." else "Refresh",
                onClick = onRefresh,
                enabled = !state.loading
            )
        }
        state.requestListMessage?.let { message ->
            Text(message, color = PidginTheme.colors.sealInk)
        }
        state.pendingRequests.forEach { request ->
            val other = request.otherProfile
            if (request.sentByMe) {
                PersonRow(other.displayName, meta = "Waiting on a reply") {
                    TextAction(
                        if (state.respondingRequestId == request.id) {
                            "Withdrawing..."
                        } else {
                            "Withdraw"
                        },
                        onClick = { onWithdraw(request) },
                        enabled = idle && state.removingFriendId == null
                    )
                }
            } else {
                PersonRow(other.displayName, meta = "Wants to write to you") {
                    TextAction(
                        "Accept",
                        onClick = { onRespond(request, FriendRequestResponse.Accept) },
                        emphasis = TextActionEmphasis.Strong,
                        enabled = idle
                    )
                    TextAction(
                        "Decline",
                        onClick = { onRespond(request, FriendRequestResponse.Decline) },
                        enabled = idle
                    )
                }
            }
        }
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
        if (profile.bio.isNotEmpty()) {
            Spacer(Modifier.height(PidginTheme.spacing.xs))
            Text(
                profile.bio,
                style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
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
    onSubmit: (String, String, String) -> Unit,
    secondary: @Composable () -> Unit = {}
) {
    var handle by remember { mutableStateOf(profile?.handle.orEmpty()) }
    var displayName by remember { mutableStateOf(profile?.displayName.orEmpty()) }
    var bio by remember { mutableStateOf(profile?.bio.orEmpty()) }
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
    Row(
        horizontalArrangement = Arrangement.spacedBy(PidginTheme.spacing.m),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PidginButton(buttonText, onClick = { onSubmit(handle, displayName, bio) }, enabled = !busy)
        secondary()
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
