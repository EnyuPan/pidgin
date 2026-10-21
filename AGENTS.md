## Project

This is a school project for cs346 at uwaterloo. The project is called Pidgin and it's purpose
is to be a messaging app that recreates the sentimentality of hand sending a letter since it does
not send instantly, but rather is sent via a virtual "pigeon" that takes time to
arrive at its recipient

## Tech Stack

You must adhere to this tech stack. This is a course requirement

- Kotlin for a programming language.
- Kotlin Toolchain for build configuration.
- kotlin-test and JUnit for test coverage.
- Jetpack Compose and Compose Multiplatform for user interfaces.
- Coroutines for concurrency.
- Ktor for network connectivity (database, agent or other).
- Koog for LLM agent integration.
- SQLite and Room API for local data storage.
- Supabase for online data storage.

## Build and Test

Use the project Kotlin Toolchain wrapper: `./kotlin` on macOS/Linux or
`kotlin.bat` on Windows. It downloads the pinned toolchain automatically.

- Build: `./kotlin build`
- JVM tests: `./kotlin test -p jvm`
- Run Android: `./kotlin run -m androidApp`
- Run Desktop: `./kotlin run -m desktopApp`

## Kotlin formatting

Follow `.editorconfig`. After Kotlin changes, run `bash ci/ktlint.sh`.
Fix failures with `bash ci/ktlint.sh --format`, review edits, and recheck.
The script requires Java 17+ and curl. See [docs/ci-cd.md](docs/ci-cd.md).

## Architecture

Follow the architecture documented in ARCHITECTURE.md
This architecture is new to most of us. Explain the architecure so that we me learn it throughout
the course and do not assume a deep understanding of it.

The ARCHITECTURE.md document may be incomplete or have bad wording, but it
was written using the course slides as reference, so be very carful when suggesting or implementing
new architecture patterns or suggesting architectural changes.

## AI Usage Documentation

It is a requirement that all AI used for generating code be documented.
Document in docs/ai-usage.md under the corresponding users subheading.
