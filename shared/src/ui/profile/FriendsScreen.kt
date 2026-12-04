package ca.uwaterloo.cs346.pidgin.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.unit.dp
import ca.uwaterloo.cs346.pidgin.domain.friend.FriendRequest
import ca.uwaterloo.cs346.pidgin.domain.friend.FriendRequestResponse
import ca.uwaterloo.cs346.pidgin.domain.profile.Profile
import ca.uwaterloo.cs346.pidgin.ui.components.PaperScreen
import ca.uwaterloo.cs346.pidgin.ui.components.Rule
import ca.uwaterloo.cs346.pidgin.ui.components.TextAction
import ca.uwaterloo.cs346.pidgin.ui.components.TextActionEmphasis
import ca.uwaterloo.cs346.pidgin.ui.friend.FriendUiState
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme

/**
 * The friends page, opened from the Dovecote: everyone you write to, requests waiting on an
 * answer, and the way to add someone new.
 */
@Composable
fun FriendsScreen(
    state: FriendUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onAddFriend: () -> Unit,
    onRespondToRequest: (FriendRequest, FriendRequestResponse) -> Unit,
    onRemoveFriend: (Profile) -> Unit,
    onWithdrawRequest: (FriendRequest) -> Unit
) {
    val hasRequests = state.pendingRequests.isNotEmpty() || state.requestListMessage != null
    PaperScreen {
        TextAction("Back to the Dovecote", onClick = onBack)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Friends",
                style = MaterialTheme.typography.headlineMedium,
                color = PidginTheme.colors.ink
            )
            TextAction("Add a friend", onClick = onAddFriend, emphasis = TextActionEmphasis.Strong)
        }
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(PidginTheme.spacing.xl)
        ) {
            FriendList(state, onRefresh, onRemoveFriend)
            if (hasRequests) {
                Rule()
                PendingFriendRequests(state, onRefresh, onRespondToRequest, onWithdrawRequest)
            }
            state.relationshipMessage?.let { Text(it, color = PidginTheme.colors.sealInk) }
        }
    }
}

/** The Dovecote's summary line: "4 friends, 1 request waiting". */
internal fun friendsSummary(friendCount: Int, requestCount: Int): String {
    val friends = when (friendCount) {
        0 -> "No friends yet"
        1 -> "1 friend"
        else -> "$friendCount friends"
    }
    return when (requestCount) {
        0 -> "$friends."
        1 -> "$friends, 1 request waiting."
        else -> "$friends, $requestCount requests waiting."
    }
}

/** A person in a list: a small avatar, their name and handle, and an optional note. */
@Composable
private fun PersonRow(
    name: String,
    handle: String?,
    modifier: Modifier = Modifier,
    title: String = name,
    note: String? = null,
    details: @Composable () -> Unit = {},
    trailing: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(PidginTheme.spacing.m),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProfileAvatar(name, size = 36.dp)
        Column(Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(PidginTheme.spacing.m)) {
                Text(
                    title,
                    modifier = Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.titleMedium,
                    color = PidginTheme.colors.ink
                )
                if (handle != null) Text("@$handle", style = PidginTheme.meta)
            }
            if (note != null) Text(note, style = PidginTheme.meta)
            details()
        }
        trailing()
    }
}

@Composable
private fun FriendList(state: FriendUiState, onRefresh: () -> Unit, onRemove: (Profile) -> Unit) {
    val colors = PidginTheme.colors
    var confirmingId by remember { mutableStateOf<String?>(null) }
    val idle = state.removingFriendId == null && state.respondingRequestId == null && !state.loading
    Column(verticalArrangement = Arrangement.spacedBy(PidginTheme.spacing.itemGap)) {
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
                    handle = if (confirming) null else friend.handle,
                    title = if (confirming) {
                        "Remove ${friend.displayName.substringBefore(' ')}?"
                    } else {
                        friend.displayName
                    },
                    note = friend.homeCity?.takeUnless { confirming }?.let {
                        "${it.name}, ${it.country}"
                    },
                    details = {
                        if (!confirming) {
                            if (friend.bio.isNotBlank()) {
                                Text(
                                    friend.bio,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.ink
                                )
                            }
                            if (friend.interests.isNotEmpty()) {
                                Text(
                                    friend.interests.joinToString(" · "),
                                    style = PidginTheme.meta,
                                    color = colors.ink2
                                )
                            }
                        }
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
                PersonRow(other.displayName, handle = other.handle, note = "Waiting on a reply") {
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
                PersonRow(
                    other.displayName,
                    handle = other.handle,
                    note = "Wants to write to you"
                ) {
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
