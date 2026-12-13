# Version 0.40.0 Release

Release date: 04-Dec-2026 (installers generated on this date)\
Version: 0.40.0 (Demo 4 / wrapup)\
Tag: `v0.40.0`

## Major changes

- Pigeons
  * Each user has a flock of 3 pigeons; a pigeon is away until its letter lands
  * Pigeon artwork, with progress bars for letters in flight
- Home cities and letter scheduling
  * Set a home city on your profile, or fill it in from your device location
  * Letters fly between home cities by default, and friends' home cities are shown
  * When sealing a letter, send it at pigeon speed or hold it for a week, a month or a year
  * Arrival countdowns are rounded to the nearest day
- Voice memos
  * Record while writing, and Koog writes a tidied transcript into the letter
  * Enclose the recording with a letter or skywriting; recipients can play it once the letter lands
- Profiles
  * Profile tags (interests), shown with bios in the friend list
- Stationery
  * Choose stationery for letters and skywritings
- UI redesign
  * Shared design system for spacing, shapes and paper-styled fields
  * Reworked Dovecote, with friends moved to their own page
  * Letters in flight are drawn as journey lines, and received letters as envelopes; letters waiting to land are listed separately
  * Sky map no longer shows a blank strip past the date line in wide windows

[GitLab issues](https://git.uwaterloo.ca/dhuliu/pigeon/-/issues) · [Demo 4 issue board](https://git.uwaterloo.ca/dhuliu/pigeon/-/boards?milestone_title=Demo+4+%28Wrapup%29)

## Installers

| Platform | Download | Requirements |
|----------|----------|--------------|
| Android | [Pidgin-0.40.0-android.apk](https://github.com/EnyuPan/pidgin/releases/download/v0.40.0/Pidgin-0.40.0-android.apk) | Android 7.0 / API 24 or later; debug-signed course build |
| Desktop | [Pidgin-0.40.0-macos-arm64.dmg](https://github.com/EnyuPan/pidgin/releases/download/v0.40.0/Pidgin-0.40.0-macos-arm64.dmg) | Apple Silicon Mac; Java included |

[SHA256SUMS](https://github.com/EnyuPan/pidgin/releases/download/v0.40.0/SHA256SUMS)

The installers and checksum file must be attached to the [GitHub release](https://github.com/EnyuPan/pidgin/releases/tag/v0.40.0) before these download links work. Availability follows the repository's visibility.

**Android:** download and open the APK, then allow installation from your download source when prompted. Alternatively, run `adb install Pidgin-0.40.0-android.apk`. This is a sideloadable debug build, not a Google Play release. An existing installation signed with another key must be removed first; removing it clears its local data.

**macOS:** open the DMG and drag Pidgin into Applications. Launch Pidgin from Applications. The app is ad hoc signed and not notarized; if macOS blocks the first launch, use System Settings \> Privacy & Security \> Open Anyway. The displayed version is 0.40.0; the internal macOS build number is 1.40.0 to satisfy packaging requirements. This installer supports Apple Silicon, not Intel Macs or Windows/Linux desktops.

To verify downloads, place both installers and SHA256SUMS in the same directory and run `shasum -a 256 -c SHA256SUMS`.

[Packaging instructions](../releases/packaging.md) · [GitHub release and source archives](https://github.com/EnyuPan/pidgin/releases/tag/v0.40.0)
