# Version 0.30.0 Release

Release date: 13-Nov-2026 (installers generated on this date)\
Version: 0.30.0 (Demo 3 / iteration 0.30)\
Tag: `v0.30.0`

## Major changes

- Friends and friend requests
  * Send and approve friend requests to other users by handle
  * Choose from friend list when writing a letter
- In-app notifications
  * For newly received letters and friend requests
  * Notifications appear upon launching the app and refresh automatically every 10 seconds
- Letter templates
  * Choose from one of six templates when drafting a letter
- Sky
  * Map of North America (generated locally)
  * Skywriting: post letters over the sky of a location; the letters can be discovered on the Sky page
  * Display pigeon route for letters in transit
- UI changes
  * Light (vellum) and dark (midnight) modes
  * Ruled paper screen for letter writing

[GitLab issues](https://git.uwaterloo.ca/dhuliu/pigeon/-/issues) · [Demo 3 issue board](https://git.uwaterloo.ca/dhuliu/pigeon/-/boards?milestone_title=Demo+3+%28Iteration%29)

## Installers

| Platform | Download | Requirements |
|----------|----------|--------------|
| Android | [Pidgin-0.30.0-android.apk](https://git.uwaterloo.ca/api/v4/projects/121439/packages/generic/pidgin/0.30.0/Pidgin-0.30.0-android.apk) | Android 7.0 / API 24 or later; debug-signed course build |
| Desktop | [Pidgin-0.30.0-macos-arm64.dmg](https://git.uwaterloo.ca/api/v4/projects/121439/packages/generic/pidgin/0.30.0/Pidgin-0.30.0-macos-arm64.dmg) | Apple Silicon Mac; Java included |

[SHA256SUMS](https://git.uwaterloo.ca/api/v4/projects/121439/packages/generic/pidgin/0.30.0/SHA256SUMS)

Downloads are hosted in the project's GitLab package registry. Sign in to GitLab with access to this private project to download them.

**Android:** download and open the APK, then allow installation from your download source when prompted. Alternatively, run `adb install Pidgin-0.30.0-android.apk`. This is a sideloadable debug build, not a Google Play release. An existing installation signed with another key must be removed first; removing it clears its local data.

**macOS:** open the DMG and drag Pidgin into Applications. Launch Pidgin from Applications. The app is ad hoc signed and not notarized; if macOS blocks the first launch, use System Settings \> Privacy & Security \> Open Anyway. The displayed version is 0.30.0; the internal macOS build number is 1.30.0 to satisfy packaging requirements. This installer supports Apple Silicon, not Intel Macs or Windows/Linux desktops.

To verify downloads, place both installers and SHA256SUMS in the same directory and run `shasum -a 256 -c SHA256SUMS`.

[Packaging instructions](../releases/packaging.md) · [GitLab release and source archives](https://git.uwaterloo.ca/dhuliu/pigeon/-/releases/v0.30.0)
