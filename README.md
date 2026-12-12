# Pidgin

Pidgin is a letter-writing app where messages are not instant. Each letter is sealed as a dated PDF and carried by a virtual pigeon, and it arrives only after a flight whose length depends on the real distance between sender and recipient.

![Pidgin main screen](docs/images/main-screen.png)

**Video introduction:** [Pidgin video introduction (YouTube)](https://youtu.be/nBa1GoQDEnk)

## Product vision

Messaging made saying things free, so nothing said means anything. Pidgin is the one place for correspondence that matters: letters to people you love, to strangers, and to your future self, in a form that looks like paper and arrives as an event. The digital pigeon is this term's product. The long-term vision is physical: the same letter, a handwritten card, or a gift delivered anywhere in the world, with Pidgin holding the recipient's address so the sender never needs to know it. See [docs/pigeon-physical-proposal.md](docs/pigeon-physical-proposal.md).

## Team information

| Name | Email | Role |
|---|---|---|
| David Hu-Liu | dhuliu@uwaterloo.ca | Developer: UI, Sky map, skywriting, voice memos |
| Enyu Pan | e7pan@uwaterloo.ca | Developer: letter sending, inbox, friends, notifications, home cities |
| Francesco Culmone | fculmone@uwaterloo.ca | Developer: scaffolding, CI/CD, Supabase storage, letter aesthetics, UI polish |
| Priyanshi Ramani | pramani@uwaterloo.ca | Developer: profiles, authentication, templates, stationery, release |

**How to contact us:** email any team member at the addresses above. Day-to-day team coordination happens on our team Discord server.

- [Meeting minutes](https://git.uwaterloo.ca/dhuliu/pigeon/-/wikis/Meeting-Minutes)
- [Team reflections](https://git.uwaterloo.ca/dhuliu/pigeon/-/wikis/Team-Reflections)
- [Team contract](#team-contract)

## User documentation

Full guide: **[User Documentation (wiki)](https://git.uwaterloo.ca/dhuliu/pigeon/-/wikis/User-Documentation)**. It covers installation, every feature and known limitations.

**Supported platforms**
- **Android** 7.0 (API 24) or later: sideloadable APK.
- **macOS** on Apple Silicon: DMG installer with Java bundled.
- Windows, Linux and Intel Macs can run the desktop app from source (see [Building from source](#building-from-source)).
- An internet connection is required (data is stored in Supabase).

**Install:** download the APK or DMG from the [latest release](https://git.uwaterloo.ca/dhuliu/pigeon/-/wikis/Version-0.40.0-Release). That page has step-by-step installation instructions.

**Main features**
- **Write and seal letters.** Compose with templates and stationery, optionally enclose a voice memo or have it written out into the letter by an LLM (Koog), then seal it as a dated PDF.
- **Pigeon-speed delivery.** A letter flies between the sender's and recipient's home cities at 80 km/h along the great-circle route, so delivery time reflects real distance. You can also hold a letter for a week, a month or a year (letters to your future self).
- **A flock of three pigeons.** Each user has three pigeons, and a pigeon is away until its letter lands. Progress bars and countdowns show each flight.
- **The Sky.** A live map of every pigeon in flight, plus public skywritings for messages to strangers.
- **Dovecote.** Your profile (name, username, bio, interests, home city from text or device location), and friends with friend requests.
- **Desk and notifications.** Received letters appear as envelopes when they land, with an in-app "A pigeon has landed" notice. You can read a letter, play its voice memo, share the PDF and write back.

**Screenshots**

![Login page](docs/login-page.png)

![Sky screenshot](docs/sky-page.png)

**Additional setup:** none for the installers. Create an account in the app with any email and password.

## Design documents

- [Project proposal (wiki)](https://git.uwaterloo.ca/dhuliu/pigeon/-/wikis/Project-Proposal) · [Proposal PDF](docs/pigeon-proposal.pdf) · [Wireframes](docs/pigeon-wireframes.html)
- [Class diagram](docs/diagrams/class-diagram.md)
- [ER diagram](docs/diagrams/er-diagram.md)
- [Architecture](ARCHITECTURE.md)

## Software releases

- [Version 0.40.0 (Demo 4 / Wrapup)](https://git.uwaterloo.ca/dhuliu/pigeon/-/wikis/Version-0.40.0-Release): **latest**, Android APK and macOS installer
- [Version 0.30.0 (Demo 3)](https://git.uwaterloo.ca/dhuliu/pigeon/-/wikis/Version-0.30.0-Release)
- [Version 0.20.0 (Demo 2)](https://git.uwaterloo.ca/dhuliu/pigeon/-/wikis/Version-0.20.0-Release)
- [Build and packaging instructions](docs/releases/packaging.md)

## Team reflections

See [Team Reflections (wiki)](https://git.uwaterloo.ca/dhuliu/pigeon/-/wikis/Team-Reflections).

## Grading instructions

See the user documentation above. No API keys or extra configuration are needed to run the installers: the Supabase backend is built into the app. To try the app:

1. Install the APK or DMG from the [0.40.0 release](https://git.uwaterloo.ca/dhuliu/pigeon/-/wikis/Version-0.40.0-Release). The downloads require signing in to GitLab.
2. Create **two accounts** (for example, one on Android and one on desktop) with any email and password.
3. On each account, set a home city in the Dovecote, then add the other account as a friend by username and accept the request.
4. Send a letter from one account to the other. Choose two nearby cities if you want it to land quickly. Watch it on the Sky map.

Tests: `./kotlin test -p jvm` runs 173 JVM unit tests in `shared/test`.

Voice-to-text ("Write it out") needs an OpenRouter key bundled at build time (`shared/composeResources/files/openrouter.key`, gitignored). Recording and enclosing voice memos work without it. See [docs/voice-memos.md](docs/voice-memos.md).

---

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

## Team contract

- **Work.** Every task is a GitLab issue with one assignee and a milestone. Work happens on a branch named `<issue>-<slug>`, merged to `main` by merge request with one teammate's review. No direct commits to `main`, except quick edits such as README changes.
- **Definition of done.** Code compiles on Android and Desktop, tests pass in CI, the issue is closed with `Closes #n` in the MR, and any affected doc is updated.
- **Communication.** Discord for daily coordination. Reply within 24 hours on weekdays. Flag blockers as soon as they appear, not at the next meeting.
- **Availability.** Each member lists exam dates and known absences by Week 3.
- **Conflict.** Disagreements are raised in the team channel first, then at the next sync. If unresolved after one meeting, the team asks the TA. Decisions are recorded in minutes.
- **Contribution.** Each member works on assigned work items but contributes across the codebase. Contribution is visible through issues, MRs and reviews, and is reviewed at each demo.

## Milestones

| Demo | Week | Planned features |
|---|---|---|
| Demo 1 | 2 | Proposal, wireframes, GitLab setup |
| Demo 2 | 7 | Auth, compose with templates, date stamp, seal to PDF, schedule by duration or date, in-app inbox, email delivery end to end |
| Demo 3 | 10 | Durable scheduler, pigeon-speed timing from geocoded distance, flight map, letters to future self, profiles and dovecote, contacts by phone, voice pigeon v1, desktop parity |
| Demo 4 | 13 | Voice by email, dictation to draft (LLM), anonymous letters with safety controls, stationery, Lob print proof, release with installers |
| Final submission | — | Documentation, diagrams, team reflections |

What shipped compared with this plan is discussed in [Team Reflections](https://git.uwaterloo.ca/dhuliu/pigeon/-/wikis/Team-Reflections).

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
