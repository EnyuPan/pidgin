# Pidgin

Pidgin brings back the letter. Write or speak something that deserves more than a text, seal it as a dated PDF, and send it at pigeon speed to someone you know, to a stranger across the world, or to yourself years from now.  A live flight map shows every pigeon in transit.

Messaging made saying things free, so nothing said means anything. Pidgin is the one place for correspondence that matters: letters to people you love, to strangers, and to your future self, in a form that looks like paper and arrives as an event.

![Login page](docs/login-page.png)

![Desk screenshot](docs/desk-page.png)

![Sky screenshot](docs/sky-page.png)

## Releases

- [Version 0.40.0 Release — Android APK and macOS installer](https://git.uwaterloo.ca/dhuliu/pigeon/-/wikis/Version-0.40.0-Release)
- [Build and packaging instructions](docs/releases/packaging.md)

## Team
- David Hu-Liu, dhuliu@uwaterloo.ca — Dev.
- Enyu Pan, e7pan@uwaterloo.ca — Dev.
- Francesco Culmone, fculmone@uwaterloo.ca — Dev.
- Priyanshi Ramani, pramani@uwaterloo.ca — Dev.

## Documentation links
- [Kotlin formatting commands](docs/ci-cd.md#kotlin-formatting)
- [CI checks and manual AI review setup](docs/ci-cd.md)
- [Project proposal](https://git.uwaterloo.ca/dhuliu/pigeon/-/wikis/Project-Proposal)
- [Meeting minutes](https://git.uwaterloo.ca/dhuliu/pigeon/-/wikis/Meeting-Minutes)
- [Team reflection](https://git.uwaterloo.ca/dhuliu/pigeon/-/wikis/Team-Reflections)

## Tech stack
Kotlin Multiplatform · Compose Multiplatform (Android + Desktop) · Ktor client and server · Supabase · Koog · MapLibre / OpenStreetMap

## Team contract

- **Work.** Every task is a GitLab issue with one assignee and a milestone. Work happens on a branch named `<issue>-<slug>`, merged to `main` by merge request with one teammate's review. No direct commits to `main` except e.g. quick edits of the README.
- **Definition of done.** Code compiles on Android and Desktop, tests pass in CI, the issue is closed with `Closes #n` in the MR, and any doc affected is updated.
- **Communication.** Discord for daily coordination. Reply within 24 hours on weekdays. Flag blockers as soon as they appear, not at the next meeting.
- **Availability.** Each member lists exam dates and known absences in `docs/availability.md` by Week 3.
- **Conflict.** Disagreements are raised in the team channel first, then at the next sync. If unresolved after one meeting, the team asks the TA. Decisions are recorded in minutes.
- **Contribution.** Each member works on assigned work items but contributes across the codebase. Contribution is visible through issues, MRs, and reviews, and is reviewed at each demo.

## Milestones

| Demo | Week | Features |
|---|---|---|
| Demo 1 | 2 | Proposal, wireframes, GitLab setup |
| Demo 2 | 7 | Auth, compose with templates, date stamp, seal to PDF, schedule by duration or date, in-app inbox, email delivery end to end |
| Demo 3 | 10 | Durable scheduler, pigeon-speed timing from geocoded distance, flight map, letters to future self, profiles and dovecote, contacts by phone, voice pigeon v1, desktop parity |
| Demo 4 | 13 | Voice by email, dictation to draft (LLM), anonymous letters with safety controls, stationery, Lob print proof, release with installers |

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


## Getting started

Pidgin uses Kotlin Toolchain with Compose Multiplatform for Android and Desktop.
The wrapper downloads the pinned toolchain on first use; a global installation is
not required. Internet access is needed to download the toolchain and dependencies.

```sh
./kotlin build
./kotlin test -p jvm
./kotlin run -m desktopApp
./kotlin run -m androidApp
```

On Windows, use `kotlin.bat` instead of `./kotlin`. Running the Android app requires
an emulator or connected device. Kotlin Toolchain provisions the Android SDK.
For IDE support, install the Kotlin Toolchain and Kotlin Multiplatform plugins
in a compatible IntelliJ IDEA or Android Studio version.

- `androidApp/` contains the Android entry point and resources.
- `desktopApp/` contains the Desktop entry point.
- `shared/` contains shared Compose UI and platform code.
- `project.yaml` lists modules; each module has a `module.yaml` configuration.
- `libs.versions.toml` lists dependency versions.

Product features and the required Ktor, Koog, Room,
and Supabase integrations will be added as course work progresses. Follow
[ARCHITECTURE.md](ARCHITECTURE.md) when adding them: screens and ViewModels call
domain use cases, and data implementations provide storage and networking through
domain repository interfaces.

See [CI and formatting instructions](docs/ci-cd.md) for shared checks.
