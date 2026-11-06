package ca.uwaterloo.cs346.pidgin.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ca.uwaterloo.cs346.pidgin.domain.friend.FriendRequestResponse
import ca.uwaterloo.cs346.pidgin.ui.components.Tab
import ca.uwaterloo.cs346.pidgin.ui.friend.FriendViewModel
import ca.uwaterloo.cs346.pidgin.ui.letter.LetterDeskScreen
import ca.uwaterloo.cs346.pidgin.ui.letter.LetterViewModel
import ca.uwaterloo.cs346.pidgin.ui.letter.WriteLetterScreen
import ca.uwaterloo.cs346.pidgin.ui.profile.AddFriendScreen
import ca.uwaterloo.cs346.pidgin.ui.profile.DovecoteScreen
import ca.uwaterloo.cs346.pidgin.ui.profile.ProfileSetupScreen
import ca.uwaterloo.cs346.pidgin.ui.profile.ProfileViewModel
import org.koin.compose.viewmodel.koinViewModel

/** Every screen reachable once signed in. */
enum class HomeScreen { Desk, Sky, Dovecote, Write, AddFriend }

/**
 * The signed-in app: the three main screens behind the bottom bar, plus writing a letter.
 * Which screen is showing is purely presentational state (ARCHITECTURE.md, section 7), so
 * it lives here rather than in a ViewModel.
 */
@Composable
fun PidginHome(email: String, profile: ProfileViewModel, onSignOut: () -> Unit) {
    val profileState by profile.state.collectAsStateWithLifecycle()
    val signedInProfile = profileState.profile
    // Letters are sent from a profile (letters.sender_id), so set one up before the Desk.
    if (signedInProfile == null) {
        ProfileSetupScreen(profile, onSignOut)
        return
    }

    val letters: LetterViewModel = koinViewModel(key = "letters:${signedInProfile.id}")
    val letterState by letters.state.collectAsStateWithLifecycle()
    val friends: FriendViewModel = koinViewModel(key = "friends:${signedInProfile.id}")
    val friendState by friends.state.collectAsStateWithLifecycle()
    var screen by rememberSaveable { mutableStateOf(HomeScreen.Desk) }
    val openTab: (Tab) -> Unit = { screen = it.toHomeScreen() }

    when (screen) {
        HomeScreen.Desk -> {
            LetterDeskScreen(
                state = letterState,
                onWriteLetter = { screen = HomeScreen.Write },
                onRefresh = letters::refresh,
                onTabSelected = openTab
            )
        }

        HomeScreen.Sky -> PlaceholderScreen(
            title = "The sky",
            description = "Your pigeons in flight, and everyone else's, on an ink-line map.",
            tab = Tab.Sky,
            onTabSelected = openTab
        )

        HomeScreen.Dovecote -> DovecoteScreen(
            viewModel = profile,
            email = email,
            friends = friendState,
            onRefreshFriends = friends::load,
            onAddFriend = {
                friends.clearRequestMessage()
                screen = HomeScreen.AddFriend
            },
            onRespondToRequest = friends::respondToRequest,
            onRemoveFriend = friends::removeFriend,
            onWithdrawRequest = friends::withdrawRequest,
            onSignOut = onSignOut,
            onTabSelected = openTab
        )

        HomeScreen.Write -> WriteLetterScreen(
            state = letterState,
            friends = friendState,
            onRefreshFriends = friends::load,
            onBack = {
                letters.clearSentResult()
                letters.clearMessage()
                screen = HomeScreen.Desk
            },
            onSend = letters::send
        )

        HomeScreen.AddFriend -> AddFriendScreen(
            state = friendState,
            onBack = { screen = HomeScreen.Dovecote },
            onSendRequest = friends::sendRequest
        )
    }
}

private fun Tab.toHomeScreen(): HomeScreen = when (this) {
    Tab.Desk -> HomeScreen.Desk
    Tab.Sky -> HomeScreen.Sky
    Tab.Dovecote -> HomeScreen.Dovecote
}
