package ca.uwaterloo.cs346.pidgin.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import ca.uwaterloo.cs346.pidgin.domain.friend.FriendRequestResponse
import ca.uwaterloo.cs346.pidgin.domain.letter.Letter
import ca.uwaterloo.cs346.pidgin.shareText
import ca.uwaterloo.cs346.pidgin.ui.components.Tab
import ca.uwaterloo.cs346.pidgin.ui.format.LetterShareFormats
import ca.uwaterloo.cs346.pidgin.ui.friend.FriendViewModel
import ca.uwaterloo.cs346.pidgin.ui.letter.LetterDeskScreen
import ca.uwaterloo.cs346.pidgin.ui.letter.LetterDetailScreen
import ca.uwaterloo.cs346.pidgin.ui.letter.LetterViewModel
import ca.uwaterloo.cs346.pidgin.ui.letter.TemplatePickerScreen
import ca.uwaterloo.cs346.pidgin.ui.letter.WriteLetterScreen
import ca.uwaterloo.cs346.pidgin.ui.notification.FriendRequestNotificationScreen
import ca.uwaterloo.cs346.pidgin.ui.notification.InAppNotification
import ca.uwaterloo.cs346.pidgin.ui.notification.LetterArrivedNotificationScreen
import ca.uwaterloo.cs346.pidgin.ui.notification.nextInAppNotification
import ca.uwaterloo.cs346.pidgin.ui.profile.AddFriendScreen
import ca.uwaterloo.cs346.pidgin.ui.profile.DovecoteScreen
import ca.uwaterloo.cs346.pidgin.ui.profile.ProfileSetupScreen
import ca.uwaterloo.cs346.pidgin.ui.profile.ProfileViewModel
import ca.uwaterloo.cs346.pidgin.ui.sky.SkyScreen
import ca.uwaterloo.cs346.pidgin.ui.sky.SkyViewModel
import kotlin.time.Clock
import kotlinx.coroutines.delay
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.koin.compose.viewmodel.koinViewModel

/** Every screen reachable once signed in. */
enum class HomeScreen { Desk, Sky, Dovecote, ChooseTemplate, Write, AddFriend, LetterDetail }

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
    val sky: SkyViewModel = koinViewModel(key = "sky:${signedInProfile.id}")
    val skyState by sky.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(signedInProfile.id, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(NOTIFICATION_REFRESH_INTERVAL_MILLIS)
                letters.refresh()
                friends.load()
            }
        }
    }
    var screen by rememberSaveable { mutableStateOf(HomeScreen.Desk) }
    // A skywriting posted while writing lands you on the Sky to see it up.
    LaunchedEffect(skyState.postedLetterId) {
        if (skyState.postedLetterId != null && screen == HomeScreen.Write) {
            screen = HomeScreen.Sky
        }
    }
    var selectedLetterId by rememberSaveable { mutableStateOf<String?>(null) }
    // What the chosen template put on the paper; blank when starting from a blank page.
    var writePrefill by rememberSaveable { mutableStateOf("") }
    var dismissedNotificationIds by remember { mutableStateOf(emptySet<String>()) }
    val notification = if (screen == HomeScreen.Desk &&
        !letterState.loading &&
        !friendState.loading
    ) {
        nextInAppNotification(
            letters = if (letterState.message == null) letterState.received else emptyList(),
            friendRequests = if (friendState.requestListMessage == null) {
                friendState.pendingRequests
            } else {
                emptyList()
            },
            dismissedIds = dismissedNotificationIds
        )
    } else {
        null
    }
    val openTab: (Tab) -> Unit = { screen = it.toHomeScreen() }

    when {
        notification is InAppNotification.LetterArrived -> {
            LetterArrivedNotificationScreen(
                letter = notification.letter,
                onOpenLetter = {
                    dismissedNotificationIds += notification.id
                    selectedLetterId = notification.letter.id
                    screen = HomeScreen.LetterDetail
                    letters.markRead(notification.letter.id)
                },
                onLater = {
                    dismissedNotificationIds += notification.id
                }
            )
        }

        notification is InAppNotification.FriendRequestReceived -> {
            FriendRequestNotificationScreen(
                request = notification.request,
                onViewRequest = {
                    dismissedNotificationIds += notification.id
                    screen = HomeScreen.Dovecote
                },
                onLater = {
                    dismissedNotificationIds += notification.id
                }
            )
        }

        else -> when (screen) {
            HomeScreen.Desk -> {
                LetterDeskScreen(
                    state = letterState,
                    onWriteLetter = { screen = HomeScreen.ChooseTemplate },
                    onRefresh = letters::refresh,
                    onOpenLetter = { letter ->
                        selectedLetterId = letter.id
                        screen = HomeScreen.LetterDetail
                        letters.markRead(letter.id)
                    },
                    onTabSelected = openTab
                )
            }

            HomeScreen.Sky -> SkyScreen(
                state = skyState,
                inFlight = letterState.inFlight,
                onRefresh = sky::refresh,
                onDismissPosted = sky::clearPostedResult,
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

            HomeScreen.ChooseTemplate -> TemplatePickerScreen(
                onBack = { screen = HomeScreen.Desk },
                onChooseTemplate = { template ->
                    writePrefill = template.prefill(
                        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
                    )
                    screen = HomeScreen.Write
                },
                onStartBlank = {
                    writePrefill = ""
                    screen = HomeScreen.Write
                }
            )

            HomeScreen.Write -> WriteLetterScreen(
                initialBody = writePrefill,
                state = letterState,
                friends = friendState,
                onRefreshFriends = friends::load,
                onBack = {
                    letters.clearSentResult()
                    letters.clearMessage()
                    letters.clearRecipientMatches()
                    screen = HomeScreen.Desk
                },
                onSend = letters::send,
                onSearchRecipients = letters::searchRecipients,
                onClearRecipientMatches = letters::clearRecipientMatches,
                onExport = { body -> shareText("A letter", body) },
                onSendToSky = sky::post,
                sendingToSky = skyState.posting,
                skyMessage = skyState.message
            )

            HomeScreen.AddFriend -> AddFriendScreen(
                state = friendState,
                onBack = { screen = HomeScreen.Dovecote },
                onSendRequest = friends::sendRequest
            )

            HomeScreen.LetterDetail -> LetterDetailScreen(
                letter = letterState.received.firstOrNull { it.id == selectedLetterId },
                state = letterState,
                onBack = {
                    selectedLetterId = null
                    letters.clearMessage()
                    screen = HomeScreen.Desk
                },
                onMarkRead = letters::markRead,
                onExport = { letter ->
                    shareText(
                        LetterShareFormats.shareTitle(letter),
                        LetterShareFormats.shareText(letter, TimeZone.currentSystemDefault())
                    )
                }
            )
        }
    }
}

private fun Tab.toHomeScreen(): HomeScreen = when (this) {
    Tab.Desk -> HomeScreen.Desk
    Tab.Sky -> HomeScreen.Sky
    Tab.Dovecote -> HomeScreen.Dovecote
}

private const val NOTIFICATION_REFRESH_INTERVAL_MILLIS = 10_000L
