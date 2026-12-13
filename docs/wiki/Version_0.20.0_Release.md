# Version 0.20.0 Release

Release date: 23-Oct-2026 (installers generated on this date)  
Version: 0.20.0 (Demo 2 / iteration 0.20)  
Tag: `v0.20.0`

## Major changes

- Shared Compose Multiplatform application for Android and desktop.
- Supabase account registration, sign-in, and sign-out.
- Profile creation and editing with usernames, display names, biographies, and initials avatars.
- Letter composition and delivery to a registered username, including letters to yourself.
- Pigeon flight duration calculated from origin and destination distance, with a minimum one-hour flight.
- Desk views for sent letters and letters whose scheduled arrival time has passed.
- Installable Android APK and Apple Silicon macOS DMG with a bundled Java runtime.

[GitLab issues](https://git.uwaterloo.ca/dhuliu/pigeon/-/issues) · [Demo 2 issue board](https://git.uwaterloo.ca/dhuliu/pigeon/-/boards?milestone_title=Demo+2+%28Iteration%29)

## Installers

| Platform | Download | Requirements |
| --- | --- | --- |
| Android | [Pidgin-0.20.0-android.apk](https://git.uwaterloo.ca/api/v4/projects/121439/packages/generic/pidgin/0.20.0/Pidgin-0.20.0-android.apk) | Android 7.0 / API 24 or later; debug-signed course build |
| Desktop | [Pidgin-0.20.0-macos-arm64.dmg](https://git.uwaterloo.ca/api/v4/projects/121439/packages/generic/pidgin/0.20.0/Pidgin-0.20.0-macos-arm64.dmg) | Apple Silicon Mac; Java included |

[SHA256SUMS](https://git.uwaterloo.ca/api/v4/projects/121439/packages/generic/pidgin/0.20.0/SHA256SUMS)

**Android:** download and open the APK, then allow installation from your download source when prompted. Alternatively, run `adb install Pidgin-0.20.0-android.apk`. This is a sideloadable debug build, not a Google Play release. An existing installation signed with another key must be removed first; removing it clears its local data.

**macOS:** open the DMG and drag Pidgin into Applications. Launch Pidgin from Applications. The app is ad hoc signed and not notarized; if macOS blocks the first launch, use System Settings > Privacy & Security > Open Anyway. The displayed version is 0.20.0; the internal macOS build number is 1.20.0 to satisfy packaging requirements. This installer supports Apple Silicon, not Intel Macs or Windows/Linux desktops.

To verify downloads, place both installers and SHA256SUMS in the same directory and run `shasum -a 256 -c SHA256SUMS`.


[Packaging instructions](../releases/packaging.md) · [GitLab release and source archives](https://git.uwaterloo.ca/dhuliu/pigeon/-/releases/v0.20.0)
