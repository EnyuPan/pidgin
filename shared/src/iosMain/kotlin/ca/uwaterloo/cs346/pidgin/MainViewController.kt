package ca.uwaterloo.cs346.pidgin

import androidx.compose.ui.window.ComposeUIViewController
import ca.uwaterloo.cs346.pidgin.di.initKoin
import ca.uwaterloo.cs346.pidgin.ui.navigation.PidginApp

/** Called once from iOSApp.swift when the app launches. */
fun initKoinIos() {
    initKoin()
}

/**
 * The iOS entry point: SwiftUI hosts this view controller (see iosApp/ContentView.swift).
 * The capitalised name is what the Swift side calls, so it is kept as is.
 */
@Suppress("ktlint:standard:function-naming")
fun MainViewController() = ComposeUIViewController { PidginApp() }
