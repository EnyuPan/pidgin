package ca.uwaterloo.cs346.pidgin.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import ca.uwaterloo.cs346.pidgin.ui.components.LocalShowMessage
import ca.uwaterloo.cs346.pidgin.ui.components.Tab
import ca.uwaterloo.cs346.pidgin.ui.screens.DeskRoute
import ca.uwaterloo.cs346.pidgin.ui.screens.DovecoteRoute
import ca.uwaterloo.cs346.pidgin.ui.screens.LandedRoute
import ca.uwaterloo.cs346.pidgin.ui.screens.ProfileSetupRoute
import ca.uwaterloo.cs346.pidgin.ui.screens.ReadingRoute
import ca.uwaterloo.cs346.pidgin.ui.screens.SealRoute
import ca.uwaterloo.cs346.pidgin.ui.screens.SkyRoute
import ca.uwaterloo.cs346.pidgin.ui.screens.TemplatesRoute
import ca.uwaterloo.cs346.pidgin.ui.screens.WelcomeScreen
import ca.uwaterloo.cs346.pidgin.ui.screens.WriteRoute
import ca.uwaterloo.cs346.pidgin.ui.theme.PidginTheme
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.AppViewModel
import ca.uwaterloo.cs346.pidgin.ui.viewmodel.StartDestination
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

/** Things a platform can ask the app to do, such as the desktop menu bar's shortcuts. */
enum class AppCommand { NewLetter, ShowDesk, ShowSky, ShowDovecote }

/**
 * The whole app, the same on Android, iOS and desktop. Each platform's entry point
 * (MainActivity, MainViewController, desktop main) just shows this.
 *
 * It picks the first screen and wires every screen's navigation callbacks to the
 * [NavController]. Screens never navigate themselves; they report what happened
 * ("draft started", "letter sealed") and this file decides where to go.
 */
@Composable
fun PidginApp(commands: Flow<AppCommand> = emptyFlow()) {
    PidginTheme {
        val snackbarHostState = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()
        val showMessage: (String) -> Unit = { message ->
            scope.launch { snackbarHostState.showSnackbar(message) }
        }
        CompositionLocalProvider(LocalShowMessage provides showMessage) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(PidginTheme.colors.paper)
            ) {
                // On a wide desktop window or tablet, keep the page letter-width and centred.
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = 640.dp)
                        .fillMaxWidth()
                        .fillMaxHeight()
                ) {
                    PidginRoot(commands)
                }
                SnackbarHost(
                    snackbarHostState,
                    Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 64.dp)
                )
            }
        }
    }
}

@Composable
private fun PidginRoot(commands: Flow<AppCommand>, appViewModel: AppViewModel = koinViewModel()) {
    val start by appViewModel.startDestination.collectAsStateWithLifecycle()
    when (start) {
        // Still checking for a profile: show blank paper rather than flashing a screen.
        null -> Box(Modifier.fillMaxSize())
        StartDestination.Welcome -> PidginNavHost(Destination.Welcome, commands)
        StartDestination.Desk -> PidginNavHost(Destination.Desk, commands)
    }
}

@Composable
private fun PidginNavHost(startDestination: Destination, commands: Flow<AppCommand>) {
    val navController = rememberNavController()
    val showMessage = LocalShowMessage.current
    val onTabSelected: (Tab) -> Unit = { navController.navigateToTab(it) }

    LaunchedEffect(navController) {
        commands.collect { command ->
            // Shortcuts only make sense once the dovecote is set up and the Desk exists.
            val hasDesk = runCatching {
                navController.getBackStackEntry(Destination.Desk)
            }.isSuccess
            if (!hasDesk) return@collect
            when (command) {
                AppCommand.NewLetter -> navController.navigate(Destination.Templates)
                AppCommand.ShowDesk -> navController.navigateToTab(Tab.Desk)
                AppCommand.ShowSky -> navController.navigateToTab(Tab.Sky)
                AppCommand.ShowDovecote -> navController.navigateToTab(Tab.Dovecote)
            }
        }
    }

    NavHost(navController = navController, startDestination = startDestination) {
        // Every callback is wrapped in `entry.ifResumed { }`: see the note on ifResumed.
        composable<Destination.Welcome> { entry ->
            WelcomeScreen(
                onBegin = { entry.ifResumed { navController.navigate(Destination.ProfileSetup) } },
                onSignIn = {
                    showMessage(
                        "Accounts are coming soon. For now your dovecote lives on this device."
                    )
                }
            )
        }
        composable<Destination.ProfileSetup> { entry ->
            ProfileSetupRoute(
                onSaved = {
                    entry.ifResumed {
                        // Editing from the Dovecote goes back there; first-time setup opens the Desk.
                        if (!navController.popBackStack(Destination.Dovecote, inclusive = false)) {
                            navController.navigate(Destination.Desk) {
                                popUpTo(Destination.Welcome) { inclusive = true }
                            }
                        }
                    }
                },
                onBack = { entry.ifResumed { navController.back() } }
            )
        }
        composable<Destination.Desk> { entry ->
            DeskRoute(
                onWriteLetter = {
                    entry.ifResumed { navController.navigate(Destination.Templates) }
                },
                onOpenLetter = { row ->
                    entry.ifResumed {
                        val sealed = row.sealInitial != null
                        navController.navigate(
                            if (sealed) Destination.Landed(row.id) else Destination.Reading(row.id)
                        )
                    }
                },
                onTabSelected = { tab -> entry.ifResumed { onTabSelected(tab) } }
            )
        }
        composable<Destination.Sky> { entry ->
            SkyRoute(onTabSelected = { tab -> entry.ifResumed { onTabSelected(tab) } })
        }
        composable<Destination.Dovecote> { entry ->
            DovecoteRoute(
                onEdit = { entry.ifResumed { navController.navigate(Destination.ProfileSetup) } },
                onTabSelected = { tab -> entry.ifResumed { onTabSelected(tab) } }
            )
        }
        composable<Destination.Templates> { entry ->
            TemplatesRoute(
                onDraftStarted = { draftId ->
                    entry.ifResumed {
                        // Replace the template picker, so Close on the letter returns to the Desk.
                        navController.navigate(Destination.Write(draftId)) {
                            popUpTo(Destination.Templates) { inclusive = true }
                        }
                    }
                },
                onBack = { entry.ifResumed { navController.back() } }
            )
        }
        composable<Destination.Write> { entry ->
            val route = entry.toRoute<Destination.Write>()
            WriteRoute(
                draftId = route.draftId,
                onSeal = { entry.ifResumed { navController.navigate(Destination.Seal(it)) } },
                onClose = { entry.ifResumed { navController.back() } }
            )
        }
        composable<Destination.Seal> { entry ->
            val route = entry.toRoute<Destination.Seal>()
            SealRoute(
                draftId = route.draftId,
                onSealed = {
                    entry.ifResumed {
                        navController.navigate(Destination.Desk) {
                            popUpTo(Destination.Desk) { inclusive = true }
                        }
                    }
                },
                onBack = { entry.ifResumed { navController.back() } }
            )
        }
        composable<Destination.Landed> { entry ->
            val route = entry.toRoute<Destination.Landed>()
            LandedRoute(
                letterId = route.letterId,
                onOpened = { id ->
                    entry.ifResumed {
                        navController.navigate(Destination.Reading(id)) {
                            popUpTo<Destination.Landed> { inclusive = true }
                        }
                    }
                },
                onLeave = { entry.ifResumed { navController.back() } }
            )
        }
        composable<Destination.Reading> { entry ->
            val route = entry.toRoute<Destination.Reading>()
            ReadingRoute(
                letterId = route.letterId,
                onBack = { entry.ifResumed { navController.back() } },
                onDraftStarted = {
                    entry.ifResumed { navController.navigate(Destination.Write(it)) }
                }
            )
        }
    }
}

/**
 * Runs [action] only while this screen is the one on top. A screen that is already
 * leaving (for example after a fast double tap on Back, or two quick events from a
 * ViewModel) is ignored. Without this, two "back" requests in a row pop past the Desk
 * and leave a blank page.
 */
private inline fun NavBackStackEntry.ifResumed(action: () -> Unit) {
    if (lifecycle.currentState == Lifecycle.State.RESUMED) action()
}

/** Goes back one screen, but never pops the last one (which would leave nothing to show). */
private fun NavController.back() {
    if (previousBackStackEntry != null) popBackStack()
}

/**
 * Switches between Desk, Sky and Dovecote the standard Android way: one copy of each
 * tab, its scroll position remembered, and Back from any tab returns to the Desk.
 */
private fun NavController.navigateToTab(tab: Tab) {
    val destination = when (tab) {
        Tab.Desk -> Destination.Desk
        Tab.Sky -> Destination.Sky
        Tab.Dovecote -> Destination.Dovecote
    }
    navigate(destination) {
        popUpTo(Destination.Desk) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
