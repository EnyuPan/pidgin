# Running Pidgin locally

Pidgin is one Kotlin Multiplatform codebase with three apps. Use the Gradle wrapper
(`gradlew.bat` on Windows, `./gradlew` on macOS/Linux) for everything.

| Platform | Runs on | How |
|---|---|---|
| Desktop | Windows, macOS, Linux | `gradlew :desktopApp:run` |
| Android | Android Emulator or a phone | `gradlew :androidApp:installDebug` |
| iOS | iOS Simulator, **macOS only** | Open `iosApp/iosApp.xcodeproj` in Xcode |

## What you need

The course's [Install Tools](https://student.cs.uwaterloo.ca/~cs346/site/howto/install-tools/)
page covers this: **JDK 21** and **IntelliJ IDEA** with the Android, Jetpack Compose, Kotlin
Multiplatform and Compose Multiplatform plugins. Gradle downloads the JDK 25 it runs on by itself.

For Android you also need the **Android SDK** with an emulator. In IntelliJ:
**Tools → Android → SDK Manager** (or Android Studio's Device Manager). Then create a virtual
device such as a Pixel with an Android 36 x86_64 image (arm64 on Apple Silicon).

The first time you open the project, IntelliJ writes `local.properties` with your SDK path
(`sdk.dir=...`). That file is per-machine and gitignored.

## Desktop

```sh
./gradlew :desktopApp:run
```

A window opens with a menu bar: **File → New letter** (Ctrl+N), **View → Desk / Sky /
Dovecote** (Ctrl+1/2/3). The local database is stored in `~/.pidgin/`.

To build an installer for your OS (MSI, DMG or DEB): `./gradlew :desktopApp:packageDistributionForCurrentOS`.

## Android

Start the emulator from IntelliJ's device manager (or `emulator -avd <name>`), then:

```sh
./gradlew :androidApp:installDebug
```

and open **Pidgin** on the emulator. Or press Run in IntelliJ with the `androidApp`
configuration selected.

On Windows the emulator needs **Windows Hypervisor Platform** for hardware acceleration. Check
with `emulator -accel-check`.

## iOS (Mac only)

Apple only allows iOS apps to be built on macOS with Xcode installed.

1. Open `iosApp/iosApp.xcodeproj` in Xcode (or use IntelliJ's iOS run configuration).
2. Pick an iPhone simulator and press Run.

Xcode runs `./gradlew :shared:embedAndSignAppleFrameworkForXcode` to build the shared Kotlin
code into a framework called `Shared`. To run on a real iPhone, set your Apple team ID in
`iosApp/Configuration/Config.xcconfig`.

## Tests and checks

```sh
./gradlew :shared:jvmTest            # shared tests (what CI runs)
./gradlew :shared:iosSimulatorArm64Test   # the same tests on iOS (Mac only)
./gradlew ktlintCheck :androidApp:lintDebug
```
