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

Use the project Gradle wrapper for all Gradle commands: `./gradlew` on macOS/Linux or
`gradlew.bat` on Windows. Do not use a system-installed `gradle`.

## Kotlin formatting

Follow `.editorconfig`. After Kotlin or Gradle Kotlin script changes, run
`./gradlew ktlintCheck`; fix failures with `./gradlew ktlintFormat`, review edits,
and recheck. For changes in `tools/ai-review`, add `-p tools/ai-review` to these
commands. See [docs/ci-cd.md](docs/ci-cd.md#kotlin-formatting) for editor setup.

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
