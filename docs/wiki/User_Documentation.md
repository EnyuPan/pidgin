# Pidgin user documentation

Pidgin is a letter-writing app. A letter is not delivered instantly: a pigeon carries it from your home city to your friend's, and the letter opens only when the pigeon lands. The further away your friend lives, the longer the flight.

## Supported platforms

| Platform | Installer | Requirements |
|----------|-----------|--------------|
| Android | `Pidgin-0.40.0-android.apk` | Android 7.0 (API 24) or later, phone or emulator |
| macOS desktop | `Pidgin-0.40.0-macos-arm64.dmg` | Apple Silicon Mac (M1 or later). Java is bundled |

Windows, Linux and Intel Macs have no installer. You can still run the desktop app on them from source (see below). Both platforms need an internet connection, because letters, profiles and friends are stored in Supabase.

## Installing

Download the installers from the latest release page: [Version 0.40.0 Release](https://github.com/EnyuPan/pidgin/releases/tag/v0.40.0).

**Android**

1. Download the APK on the device and open it.
2. Allow installation from your browser or file manager when Android asks.
3. Alternatively, run `adb install Pidgin-0.40.0-android.apk`.

If an older Pidgin build signed with another key is installed, uninstall it first.

**macOS**

1. Open the DMG and drag **Pidgin** into **Applications**.
2. Launch Pidgin from Applications.
3. The app is not notarized. If macOS blocks the first launch, go to **System Settings \> Privacy & Security** and choose **Open Anyway**.

**From source (any OS with Java 17+)**

```sh
./kotlin run -m desktopApp     # desktop
./kotlin run -m androidApp     # Android emulator or device
```

On Windows use `kotlin.bat`. The wrapper downloads the toolchain on first use.

## Features

### Account

Open Pidgin and choose **Begin** to create an account with an email and password, or **Welcome back** to sign in. Your session is remembered between launches. **Sign out** is on the Dovecote tab.

### Navigation

After signing in, a bottom bar holds three tabs:

- **Desk**: your letters, and where you write new ones.
- **Sky**: a live map of pigeons in flight and public skywritings.
- **Dovecote**: your profile, your pigeons and your friends.

### Profile (Dovecote)

Set your display name, username, bio, up to three interests (profile tags) and **home city**. Type a city, or use **Use my location** / **Near me** to fill it in from your device. Letters fly between home cities, so set this before you send letters.

### Friends

Open the friends page from the Dovecote. Add a friend by **username**. They receive a friend request they can **accept** or **decline**, and you can **withdraw** a pending request. Friends show their bio, interests and home city. You can also remove a friend.

### Writing a letter

1. On the **Desk**, start a new letter and choose a friend as the recipient.
2. Optionally pick a **template** to start from, and a **stationery** (paper style).
3. Write your letter. You can also **record a voice memo** while writing:
   - **Enclose** the recording, and the recipient can play it once the letter lands.
   - **Write it out** to have an LLM (Koog) turn your recording into a tidied transcript in the letter.

### Sealing and sending

Choose **Seal this letter**. Pidgin stamps it with the date and seals it as a PDF. Then choose when it goes:

- **Pigeon speed**: the flight time is computed from the distance between your home city and the recipient's.
- **Hold it** for a week, a month or a year, for example as a letter to your future self or for a special date.

Each user has a **flock of three pigeons**. A pigeon is away until its letter lands, so at most three letters are in flight at once. Progress bars show how far each pigeon has flown. Arrival countdowns are rounded to the nearest day.

### Receiving letters

Letters still in flight appear as journey lines, and letters waiting to land are listed separately. When a pigeon lands, you get an in-app notice ("A pigeon has landed") and the letter shows up on your Desk as an envelope. Open it to read it, play any enclosed voice memo, share the PDF, or **write back**.

### The Sky

The **Sky** tab shows a map (OpenStreetMap / MapLibre) of every pigeon currently in flight, with its position ("Over ..."). It also shows **skywritings**: short public messages you can post when sealing a letter, optionally with a voice memo, for anyone using Pidgin to see.
