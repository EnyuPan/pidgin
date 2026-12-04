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
import ca.uwaterloo.cs346.pidgin.domain.letter.LetterFont
import ca.uwaterloo.cs346.pidgin.domain.letter.LetterPaper
import ca.uwaterloo.cs346.pidgin.domain.letter.Stationery
import ca.uwaterloo.cs346.pidgin.shareText
import ca.uwaterloo.cs346.pidgin.ui.components.Tab
import ca.uwaterloo.cs346.pidgin.ui.format.LetterShareFormats
import ca.uwaterloo.cs346.pidgin.ui.friend.FriendViewModel
import ca.uwaterloo.cs346.pidgin.ui.letter.LetterDeskScreen
import ca.uwaterloo.cs346.pidgin.ui.letter.LetterDetailScreen
import ca.uwaterloo.cs346.pidgin.ui.letter.LetterViewModel
import ca.uwaterloo.cs346.pidgin.ui.letter.SealLetterScreen
import ca.uwaterloo.cs346.pidgin.ui.letter.TemplatePickerScreen
import ca.uwaterloo.cs346.pidgin.ui.letter.WriteLetterScreen
import ca.uwaterloo.cs346.pidgin.ui.notification.FriendRequestNotificationScreen
import ca.uwaterloo.cs346.pidgin.ui.notification.InAppNotification
import ca.uwaterloo.cs346.pidgin.ui.notification.LetterArrivedNotificationScreen
import ca.uwaterloo.cs346.pidgin.ui.notification.nextInAppNotification
import ca.uwaterloo.cs346.pidgin.ui.profile.AddFriendScreen
import ca.uwaterloo.cs346.pidgin.ui.profile.DovecoteScreen
import ca.uwaterloo.cs346.pidgin.ui.profile.FriendsScreen
import ca.uwaterloo.cs346.pidgin.ui.profile.ProfileSetupScreen
import ca.uwaterloo.cs346.pidgin.ui.profile.ProfileViewModel
import ca.uwaterloo.cs346.pidgin.ui.sky.SkyScreen
import ca.uwaterloo.cs346.pidgin.ui.sky.SkyViewModel
import ca.uwaterloo.cs346.pidgin.ui.voice.VoiceViewModel
import kotlinx.coroutines.delay
import kotlinx.datetime.TimeZone
import org.koin.compose.viewmodel.koinViewModel

/** Every screen reachable once signed in. */
enum class HomeScreen {
    Desk,
    Sky,
    Dovecote,
    Friends,
    ChooseTemplate,
    Write,
    Seal,
    AddFriend,
    LetterDetail
}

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
    val voice: VoiceViewModel = koinViewModel(key = "voice:${signedInProfile.id}")
    val voiceState by voice.state.collectAsStateWithLifecycle()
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
    var selectedLetterId by rememberSaveable { mutableStateOf<String?>(null) }
    // The letter being written, carried from the template picker to the paper to the seal.
    var writeBody by rememberSaveable { mutableStateOf("") }
    var writePaper by rememberSaveable { mutableStateOf(LetterPaper.Plain) }
    var writeFont by rememberSaveable { mutableStateOf(LetterFont.Garamond) }
    fun startWriting(body: String, stationery: Stationery) {
        writeBody = body
        writePaper = stationery.paper
        writeFont = stationery.font
    }
    // Pre-addressed when replying to a letter from the reading screen.
    var sealRecipient by rememberSaveable { mutableStateOf("") }
    // The skywriting being answered, when writing from the Sky. Kept as an id so it
    // survives rotation; the skywriting itself comes from the Sky's list.
    var replyToSkyId by rememberSaveable { mutableStateOf<String?>(null) }
    val replyToSky = replyToSkyId?.let { id -> skyState.letters.firstOrNull { it.id == id } }
    fun stopWriting() {
        startWriting("", Stationery.Default)
        voice.reset()
        sealRecipient = ""
        replyToSkyId = null
    }
    // A skywriting posted while sealing lands you on the Sky to see it up.
    LaunchedEffect(skyState.postedLetterId) {
        if (skyState.postedLetterId != null && screen == HomeScreen.Seal) {
            stopWriting()
            screen = HomeScreen.Sky
        }
    }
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
                    screen = HomeScreen.Friends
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
                    greetingName = signedInProfile.displayName,
                    onWriteLetter = {
                        stopWriting()
                        screen = HomeScreen.ChooseTemplate
                    },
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
                onLocate = sky::locate,
                loadTile = { style, layer, key -> sky.tile(style, layer, key.zoom, key.x, key.y) },
                onTabSelected = { tab ->
                    voice.stopPlaying()
                    openTab(tab)
                },
                voice = voiceState,
                onPlayVoice = voice::playReceived,
                onStopVoice = voice::stopPlaying,
                myProfileId = signedInProfile.id,
                canWriteLetter = letterState.canWriteLetter,
                onWriteTo = { skyLetter ->
                    stopWriting()
                    sealRecipient = skyLetter.authorHandle
                    replyToSkyId = skyLetter.id
                    screen = HomeScreen.Write
                }
            )

            HomeScreen.Dovecote -> DovecoteScreen(
                viewModel = profile,
                email = email,
                friends = friendState,
                onOpenFriends = { screen = HomeScreen.Friends },
                onSignOut = onSignOut,
                onTabSelected = openTab
            )

            HomeScreen.Friends -> FriendsScreen(
                state = friendState,
                onBack = { screen = HomeScreen.Dovecote },
                onRefresh = friends::load,
                onAddFriend = {
                    friends.clearRequestMessage()
                    screen = HomeScreen.AddFriend
                },
                onRespondToRequest = friends::respondToRequest,
                onRemoveFriend = friends::removeFriend,
                onWithdrawRequest = friends::withdrawRequest
            )

            HomeScreen.ChooseTemplate -> TemplatePickerScreen(
                onBack = { screen = HomeScreen.Desk },
                onChooseTemplate = { template ->
                    startWriting(template.prefill(), template.stationery)
                    screen = HomeScreen.Write
                },
                onStartBlank = {
                    startWriting("", Stationery.Default)
                    screen = HomeScreen.Write
                }
            )

            HomeScreen.Write -> WriteLetterScreen(
                initialBody = writeBody,
                initialStationery = Stationery(writePaper, writeFont),
                onClose = {
                    // Back to where the letter was started from.
                    val from = if (replyToSkyId != null) HomeScreen.Sky else HomeScreen.Desk
                    stopWriting()
                    letters.clearMessage()
                    screen = from
                },
                onChooseTemplate = { screen = HomeScreen.ChooseTemplate },
                onExport = { body -> shareText("A letter", body) },
                onSeal = { body, stationery ->
                    startWriting(body, stationery)
                    screen = HomeScreen.Seal
                },
                voice = voice,
                replyingTo = replyToSky?.let {
                    "${it.authorName}'s skywriting over ${it.place.name}"
                }
            )

            HomeScreen.Seal -> SealLetterScreen(
                state = letterState,
                friends = friendState,
                senderName = signedInProfile.displayName,
                senderHome = signedInProfile.homeCity,
                initialRecipient = sealRecipient,
                onBack = { screen = HomeScreen.Write },
                onRefreshFriends = friends::load,
                onSearchRecipients = letters::searchRecipients,
                onClearRecipientMatches = letters::clearRecipientMatches,
                onSend = { recipient, origin, destination, landing ->
                    letters.send(
                        recipient,
                        writeBody,
                        origin,
                        destination,
                        Stationery(writePaper, writeFont),
                        landing,
                        voiceState.enclosed,
                        replyToSky
                    )
                },
                onSendToSky = { place ->
                    sky.postFromHere(
                        writeBody,
                        fallback = place,
                        stationery = Stationery(writePaper, writeFont),
                        voiceMemo = voiceState.enclosed
                    )
                },
                onDone = {
                    stopWriting()
                    letters.clearSentResult()
                    letters.clearMessage()
                    letters.clearRecipientMatches()
                    screen = HomeScreen.Desk
                },
                sendingToSky = skyState.posting,
                skyMessage = skyState.message,
                enclosedVoiceMillis = voiceState.enclosed?.durationMillis
            )

            HomeScreen.AddFriend -> AddFriendScreen(
                state = friendState,
                onBack = { screen = HomeScreen.Friends },
                onSendRequest = friends::sendRequest
            )

            HomeScreen.LetterDetail -> LetterDetailScreen(
                letter = letterState.received.firstOrNull { it.id == selectedLetterId },
                state = letterState,
                onBack = {
                    selectedLetterId = null
                    letters.clearMessage()
                    voice.stopPlaying()
                    voice.clearMessage()
                    screen = HomeScreen.Desk
                },
                onMarkRead = letters::markRead,
                onWriteBack = { letter ->
                    selectedLetterId = null
                    stopWriting()
                    sealRecipient = letter.senderHandle
                    screen = HomeScreen.Write
                },
                onExport = { letter ->
                    shareText(
                        LetterShareFormats.shareTitle(letter),
                        LetterShareFormats.shareText(letter, TimeZone.currentSystemDefault())
                    )
                },
                voice = voiceState,
                onPlayVoice = voice::playReceived,
                onStopVoice = voice::stopPlaying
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
