# Packaging Pidgin 0.20.0

Use the pinned wrapper from the repository root. The release uses Android
`versionName: 0.20.0`, `versionCode: 200`, and desktop
`settings.publishing.version: 0.20.0`. Compose `resources.packageName` is a
Kotlin package namespace, not a product version.

```sh
./kotlin build
./kotlin test -p jvm
./kotlin package -m desktopApp -f executable-jar
```

The APK is `build/tasks/_androidApp_buildAndroidDebug/gradle-project-debug.apk`.
It is debug signed and intended for course demonstration by sideloading, not
Google Play distribution. Android 7.0 (API 24) or later is required. Future
updates must use the same signing key to install over this version.

The executable desktop JAR is
`build/tasks/_desktopApp_executableJarJvm/desktopApp-jvm-executable.jar`.
Toolchain 0.13 does not provide native desktop installers directly. On an Apple
Silicon Mac, use the provisioned JDK 25 `jpackage` executable (set `JPACKAGE`
to its absolute path, and `MAVEN_CACHE` to the toolchain `.m2.cache`
directory) to bundle it with Java:

```sh
mkdir -p build/release/desktop-input
python3 scripts/release/repair-desktop-jar.py \
  build/tasks/_desktopApp_executableJarJvm/desktopApp-jvm-executable.jar \
  build/release/desktop-input/Pidgin.jar "$MAVEN_CACHE"
"$JPACKAGE" --type app-image --name Pidgin --app-version 1.20.0 \
  --vendor Pidgin --input build/release/desktop-input --main-jar Pidgin.jar \
  --main-class org.springframework.boot.loader.launch.JarLauncher \
  --dest build/release/app-image \
  --mac-package-identifier ca.uwaterloo.cs346.pidgin \
  --add-modules java.base,java.desktop,java.logging,java.management,java.naming,java.net.http,java.security.jgss,java.sql,java.xml,jdk.crypto.ec,jdk.unsupported,jdk.zipfs
/usr/libexec/PlistBuddy -c 'Set :CFBundleShortVersionString 0.20.0' build/release/app-image/Pidgin.app/Contents/Info.plist
codesign --force --deep --sign - build/release/app-image/Pidgin.app
"$JPACKAGE" --type dmg --name Pidgin --app-version 1.20.0 \
  --app-image build/release/app-image/Pidgin.app --dest build/release
mv build/release/Pidgin-1.20.0.dmg build/release/Pidgin-0.20.0-macos-arm64.dmg
cp build/tasks/_androidApp_buildAndroidDebug/gradle-project-debug.apk build/release/Pidgin-0.20.0-android.apk
(cd build/release && shasum -a 256 Pidgin-0.20.0-android.apk Pidgin-0.20.0-macos-arm64.dmg > SHA256SUMS)
```

The repair helper preserves libraries whose filenames collide across Maven groups.
Toolchain 0.13 otherwise drops some Compose implementations from its executable
JAR. Its bootstrap launcher is `JarLauncher`; the application entry point remains
`ca.uwaterloo.cs346.pidgin.MainKt` in the manifest.

Use a fresh output directory if repeating `jpackage`. Its macOS build version
must begin with a positive integer, so the bundle uses internal build 1.20.0
and displays product version 0.20.0. The DMG includes a runtime; users do not
need to install Java. It supports Apple Silicon macOS only. It is ad hoc signed,
not Developer ID signed or notarized. macOS may require approval in System
Settings > Privacy & Security after the first attempted launch.

Install Android by opening the APK and allowing installs from its download
source, or using `adb install Pidgin-0.20.0-android.apk`. Install macOS by
opening the DMG and dragging Pidgin into Applications.

Supabase is hosted remotely and clients use the configured project. Internet
access and a Pidgin account are required for authentication and letters. There
is no separately deployed application service to package as a Docker image.

Before publishing, verify APK metadata and signature with Android SDK `aapt`
and `apksigner`, launch the bundled macOS executable, and verify the DMG with
`hdiutil verify`. Publish both installers and SHA256SUMS as GitLab release
assets and link them from the release wiki page. Tag the tested main commit
as `v0.20.0`; GitLab supplies source archives for that tag.

References: [Kotlin Toolchain Android packaging](https://kotlin-toolchain.org/0.13/user-guide/product-types/android-app/)
and [JVM packaging](https://kotlin-toolchain.org/0.13/user-guide/product-types/jvm-app/).
