import org.jetbrains.compose.desktop.application.dsl.TargetFormat

// The desktop app (Windows, macOS, Linux): a window with a menu bar around the shared UI.
plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(projects.shared)
    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutines.swing)
    implementation(libs.compose.material3)
}

compose.desktop {
    application {
        mainClass = "ca.uwaterloo.cs346.pidgin.desktop.MainKt"

        nativeDistributions {
            // Installers for the final release: ./gradlew :desktopApp:packageDistributionForCurrentOS
            targetFormats(TargetFormat.Msi, TargetFormat.Dmg, TargetFormat.Deb)
            packageName = "Pidgin"
            packageVersion = "1.0.0"
            description = "Letters sent at pigeon speed."
        }
    }
}
