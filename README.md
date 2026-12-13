# Pidgin

Pidgin is a letter-writing app where messages are not instant. Each letter is sealed as a dated PDF and carried by a virtual pigeon, and it arrives only after a flight whose length depends on the real distance between sender and recipient.

![Pidgin main screen](docs/images/main-screen.png)

**Video introduction:** [Pidgin video introduction (YouTube)](https://youtu.be/nBa1GoQDEnk)

## Team information

| Name | Email | Role |
|---|---|---|
| David Hu-Liu | dhuliu@uwaterloo.ca | Developer: UI, Sky map, skywriting, voice memos |
| Enyu Pan | e7pan@uwaterloo.ca | Developer: letter sending, inbox, friends, notifications, home cities |
| Francesco Culmone | fculmone@uwaterloo.ca | Developer: scaffolding, CI/CD, Supabase storage, letter aesthetics, UI polish |
| Priyanshi Ramani | pramani@uwaterloo.ca | Developer: profiles, authentication, templates, stationery, release |

- [Meeting minutes](docs/wiki/Meeting_Minutes.md)
- [Team reflections](docs/wiki/Team_Reflections.md)

## User documentation

Full guide: **[User Documentation](docs/wiki/User_Documentation.md)**.

**Supported platforms**
- **Android** 7.0 (API 24) or later: sideloadable APK.
- **macOS** on Apple Silicon: DMG installer with Java bundled.
- Windows, Linux and Intel Macs can run the desktop app from source (see [Building from source](#building-from-source)).
- An internet connection is required (data is stored in Supabase).

**Install:** download the APK or DMG from the [latest release](docs/wiki/Version_0.40.0_Release.md). That page has step-by-step installation instructions.

**Main features**
- **Write and seal letters.** Compose with templates and stationery, optionally enclose a voice memo, then seal it as a dated letter.
- **Pigeon-speed delivery.** A letter flies between the sender's and recipient's home cities at 80 km/h along the great-circle route, so delivery time reflects real distance. You can also hold a letter for a week, a month or a year (letters to your future self).
- **A flock of three pigeons.** Each user has three pigeons, and a pigeon is away until its letter lands. Progress bars and countdowns show each flight.
- **The Sky.** A live map of every pigeon in flight, plus public skywritings for messages to strangers.
- **Dovecote.** Your profile (name, username, bio, interests, home city from text or device location), and friends with friend requests.
- **Desk and notifications.** Received letters appear as envelopes when they land, with an in-app "A pigeon has landed" notice. You can read a letter, play its voice memo, share the PDF and write back.

**Screenshots**

![Login page](docs/login-page.png)

![Sky screenshot](docs/sky-page.png)

## Design documents

- [Project proposal](docs/wiki/Project_Proposal.md) · [Proposal PDF](docs/pigeon-proposal.pdf) · [Wireframes](docs/pigeon-wireframes.html)
- [Class diagram](docs/diagrams/class-diagram.md)
- [ER diagram](docs/diagrams/er-diagram.md)
- [Architecture](ARCHITECTURE.md)

## Software releases

Versions 0.20–0.30 were hosted on GitLab and are accessible only to users with access to that project. Version 0.40.0 is the latest release and is hosted on [GitHub Releases](https://github.com/EnyuPan/pidgin/releases/tag/v0.40.0).

- [Version 0.40.0 (Demo 4 / Wrapup)](docs/wiki/Version_0.40.0_Release.md): **latest**, Android APK and macOS installer
- [Version 0.30.0 (Demo 3)](https://git.uwaterloo.ca/dhuliu/pigeon/-/wikis/Version-0.30.0-Release)
- [Version 0.20.0 (Demo 2)](https://git.uwaterloo.ca/dhuliu/pigeon/-/wikis/Version-0.20.0-Release)
- [Build and packaging instructions](docs/releases/packaging.md)

## Building from source

Pidgin uses the Kotlin Toolchain with Compose Multiplatform for Android and desktop. The wrapper downloads the pinned toolchain on first use, so no global installation is needed.

```sh
./kotlin build
./kotlin test -p jvm
./kotlin run -m desktopApp
./kotlin run -m androidApp
```

On Windows, use `kotlin.bat` instead of `./kotlin`. Running the Android app requires an emulator or connected device.

- `androidApp/`: the Android entry point and resources.
- `desktopApp/`: the desktop entry point.
- `shared/`: shared Compose UI, domain and data code (see [ARCHITECTURE.md](ARCHITECTURE.md)).
- `docs/`: proposal, diagrams, Supabase SQL migrations, release packaging and [AI usage](docs/ai-usage.md).

See [CI and formatting instructions](docs/ci-cd.md) for shared checks.

## Tech stack

Kotlin Multiplatform · Compose Multiplatform (Android + Desktop) · Ktor · Supabase · Koog · Kotlin Toolchain · kotlin-test/JUnit · MapLibre / OpenStreetMap

## Milestones

| Demo | Week | Planned features |
|---|---|---|
| Demo 1 | 2 | Proposal, wireframes, GitLab setup |
| Demo 2 | 7 | Auth, compose with templates, date stamp, seal to PDF, schedule by duration or date, in-app inbox, email delivery end to end |
| Demo 3 | 10 | Durable scheduler, pigeon-speed timing from geocoded distance, flight map, letters to future self, profiles and dovecote, contacts by phone, voice pigeon v1, desktop parity |
| Demo 4 | 13 | Voice by email, dictation to draft (LLM), anonymous letters with safety controls, stationery, Lob print proof, release with installers |
| Final submission | — | Documentation, diagrams, team reflections |

## Timeline

```mermaid
gantt
    title Pidgin: CS 346 Fall 2026
    dateFormat  YYYY-MM-DD
    axisFormat  %b %d
    section Milestones
    Demo 1 Proposal        :milestone, 2026-09-25, 0d
    Demo 2                 :milestone, 2026-10-23, 0d
    Demo 3                 :milestone, 2026-11-13, 0d
    Demo 4                 :milestone, 2026-12-04, 0d
    section Disruptions
        Reading week           :crit, 2026-10-10, 2026-10-18
    section Sprint 1
        Scaffold; set up CI/CD (Francesco) :2026-09-21, 2026-09-27
        Rudimentary UI (David)   :2026-09-21, 2026-10-11
        Remote Storage with Supabase (Francesco):2026-09-21, 2026-10-11
        Letter sending (Enyu)      :2026-09-27, 2026-10-18
        Profiles and authentications (Priyanshi)   :2026-10-04, 2026-10-25
        Inbox, desk (Enyu)   :2026-10-18, 2026-10-25
    section Sprint 2
        Contacts and friend requests (Enyu) :2026-11-01, 2026-11-15
        In-app notifications (Enyu) :2026-11-01, 2026-11-15
        Letter templates (Priyanshi) :2026-11-01, 2026-11-15
        Sky screen (map/geocoding) (David) :2026-10-25, 2026-11-15
        Skywriting (David) :2026-10-25, 2026-11-15
    section Sprint 3
        Profile interest tags (Enyu)   :2026-11-15, 2026-11-29
        Aesthetics for letters (Francesco)   :2026-11-15, 2026-11-29
        UI polish (Francesco)   :2026-11-15, 2026-11-29
        Home cities & letter speeds (Enyu) :2026-11-15, 2026-11-29
        Voice memos (David)       :2026-11-15, 2026-11-29
        Stationery, polish, release (Priyanshi)    :2026-11-29, 2026-12-03
```
