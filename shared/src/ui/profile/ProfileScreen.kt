package ca.uwaterloo.cs346.pidgin.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ca.uwaterloo.cs346.pidgin.domain.friend.FriendRequest
import ca.uwaterloo.cs346.pidgin.domain.friend.FriendRequestResponse
import ca.uwaterloo.cs346.pidgin.domain.profile.Profile
import ca.uwaterloo.cs346.pidgin.domain.profile.ProfileUseCases
import ca.uwaterloo.cs346.pidgin.ui.components.PaperScreen
import ca.uwaterloo.cs346.pidgin.ui.components.PidginBottomBar
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButton
import ca.uwaterloo.cs346.pidgin.ui.components.PidginButtonStyle
import ca.uwaterloo.cs346.pidgin.ui.components.Tab
import ca.uwaterloo.cs346.pidgin.ui.components.TextAction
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

/** The Dovecote tab: the signed-in user's profile, with editing and sign out. */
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

    PaperScreen(bottomBar = { PidginBottomBar(Tab.Dovecote, onTabSelected) }) {
        ScrollingColumn {
            ThemeChips(modifier = Modifier.align(Alignment.End))
            if (state.editing) {
                Text(
                    "Edit profile",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.ink
                )
                ProfileForm(profile, state.busy, "Save", viewModel::update)
                TextAction("Cancel", onClick = viewModel::cancelEditing)
            } else {
                ProfileDetails(profile, email)
                PidginButton(
                    "Edit profile",
                    onClick = viewModel::startEditing,
                    enabled = !state.busy
                )
                PidginButton("Sign out", onClick = onSignOut, style = PidginButtonStyle.Outlined)
            }
            FriendList(friends, onRefreshFriends, onRemoveFriend)
            PidginButton("Add friend by handle", onClick = onAddFriend)
            PendingFriendRequests(
                friends,
                onRefreshFriends,
                onRespondToRequest,
                onWithdrawRequest
            )
            friends.relationshipMessage?.let { message ->
                Text(message, color = MaterialTheme.colorScheme.error)
            }
            StatusMessage(state.message)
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
        OutlinedTextField(
            value = handle,
            onValueChange = { handle = it },
            label = { Text("Username") },
            prefix = { Text("@") },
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
                    MaterialTheme.colorScheme.error
                }
            )
        }
    }
}

@Composable
private fun FriendList(state: FriendUiState, onRefresh: () -> Unit, onRemove: (Profile) -> Unit) {
    val colors = PidginTheme.colors
    Text("Friends", style = MaterialTheme.typography.titleLarge, color = colors.ink)
    when {
        state.loading && state.friends.isEmpty() -> {
            Text("Loading your friends...", color = colors.ink2)
        }
        state.message != null -> {
            Text(state.message, color = MaterialTheme.colorScheme.error)
            PidginButton(
                "Retry loading friends",
                onClick = onRefresh,
                enabled = !state.loading
            )
        }
        state.friends.isEmpty() -> {
            Text("No accepted friends yet.", color = colors.ink2)
        }
        else -> {
            state.friends.forEach { friend ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${friend.displayName} (@${friend.handle})",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.ink,
                        modifier = Modifier.weight(1f)
                    )
                    PidginButton(
                        text = if (state.removingFriendId == friend.id) {
                            "Removing..."
                        } else {
                            "Remove friend"
                        },
                        onClick = { onRemove(friend) },
                        style = PidginButtonStyle.Outlined,
                        enabled = state.removingFriendId == null &&
                            state.respondingRequestId == null &&
                            !state.loading
                    )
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
    val colors = PidginTheme.colors
    Text("Pending friend requests", style = MaterialTheme.typography.titleLarge, color = colors.ink)
    OutlinedButton(onClick = onRefresh, enabled = !state.loading) {
        Text(if (state.loading) "Refreshing requests..." else "Refresh requests")
    }
    if (state.loading && state.pendingRequests.isEmpty()) {
        Text("Loading requests...", color = colors.ink2)
    } else if (state.pendingRequests.isEmpty() && state.requestListMessage == null) {
        Text("No pending requests.", color = colors.ink2)
    }

    state.requestListMessage?.let { message ->
        Text(message, color = MaterialTheme.colorScheme.error)
    }

    state.pendingRequests.forEach { request ->
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                if (request.sentByMe) {
                    "${request.otherProfile.displayName} (@${request.otherProfile.handle}) · Pending"
                } else {
                    "${request.otherProfile.displayName} (@${request.otherProfile.handle})"
                },
                style = MaterialTheme.typography.bodyLarge,
                color = colors.ink
            )
            if (request.sentByMe) {
                PidginButton(
                    text = if (state.respondingRequestId == request.id) {
                        "Withdrawing..."
                    } else {
                        "Withdraw request"
                    },
                    onClick = { onWithdraw(request) },
                    style = PidginButtonStyle.Outlined,
                    enabled = state.respondingRequestId == null &&
                        state.removingFriendId == null &&
                        !state.loading
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PidginButton(
                        text = "Accept",
                        onClick = {
                            onRespond(request, FriendRequestResponse.Accept)
                        },
                        enabled = state.respondingRequestId == null && !state.loading
                    )
                    PidginButton(
                        text = "Decline",
                        onClick = {
                            onRespond(request, FriendRequestResponse.Decline)
                        },
                        enabled = state.respondingRequestId == null && !state.loading
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileDetails(profile: Profile, email: String) {
    val colors = PidginTheme.colors
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProfileAvatar(profile.displayName)
        Column {
            Text(
                profile.displayName,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.ink
            )
            Text(
                "@${profile.handle}",
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink2
            )
        }
    }
    if (profile.bio.isNotEmpty()) {
        Text(profile.bio, style = MaterialTheme.typography.bodyLarge, color = colors.ink)
    }
    Text(
        "Signed in as $email",
        style = MaterialTheme.typography.bodyMedium,
        color = colors.ink2
    )
}

@Composable
private fun ProfileForm(
    profile: Profile?,
    busy: Boolean,
    buttonText: String,
    onSubmit: (String, String, String) -> Unit
) {
    var handle by remember { mutableStateOf(profile?.handle.orEmpty()) }
    var displayName by remember { mutableStateOf(profile?.displayName.orEmpty()) }
    var bio by remember { mutableStateOf(profile?.bio.orEmpty()) }
    val maxBio = ProfileUseCases.MAX_BIO_LENGTH

    // Live preview so users see their initials circle while typing their name.
    ProfileAvatar(displayName)
    OutlinedTextField(
        value = handle,
        onValueChange = { handle = it },
        label = { Text("Username") },
        prefix = { Text("@") },
        supportingText = { Text("3-30 letters, numbers, or underscores") },
        singleLine = true,
        enabled = !busy,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = displayName,
        onValueChange = { displayName = it },
        label = { Text("Name") },
        supportingText = { Text("First and last name") },
        singleLine = true,
        enabled = !busy,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = bio,
        onValueChange = { if (it.length <= maxBio) bio = it },
        label = { Text("Bio (optional)") },
        supportingText = { Text("${bio.length} / $maxBio") },
        minLines = 2,
        maxLines = 4,
        enabled = !busy,
        modifier = Modifier.fillMaxWidth()
    )
    PidginButton(buttonText, onClick = { onSubmit(handle, displayName, bio) }, enabled = !busy)
}

@Composable
private fun StatusMessage(message: String?) {
    message?.let {
        Text(it, style = MaterialTheme.typography.bodyMedium, color = PidginTheme.colors.ink2)
    }
}

// The form can be taller than a phone screen, especially with the keyboard open.
@Composable
private fun ScrollingColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content
    )
}
