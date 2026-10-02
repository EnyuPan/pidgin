import SwiftUI
import Shared

@main
struct iOSApp: App {
    init() {
        // Starts Koin (dependency injection) before the first screen appears.
        MainViewControllerKt.doInitKoinIos()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
