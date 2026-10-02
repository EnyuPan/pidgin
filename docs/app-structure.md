# How the app is put together

This is a walkthrough of the code using [ARCHITECTURE.md](../ARCHITECTURE.md). Read that
first for the rules; this page shows how they look in practice.

Almost everything below lives in `shared/src/commonMain/kotlin/ca/uwaterloo/cs346/pidgin/`
and runs unchanged on Android, iOS and desktop. The `androidApp`, `desktopApp` and `iosApp`
folders only start the app.

## The three layers, in one picture

```mermaid
flowchart TD
    subgraph UI["ui/ (what you see)"]
        Screen["SealScreen<br/>draws state, reports taps"]
        VM["SealViewModel<br/>holds SealUiState"]
    end
    subgraph Domain["domain/ (what the app does)"]
        UC["SealLetterUseCase<br/>the rules of sealing"]
        Repo["LetterRepository<br/>interface only"]
    end
    subgraph Data["data/ (where things are stored)"]
        Impl["LetterRepositoryImpl"]
        Room[("Room / SQLite")]
        Ktor["LetterRemoteDataSource<br/>Ktor → Supabase"]
    end
    Screen -->|onSeal| VM --> UC --> Repo
    Impl -.implements.-> Repo
    Impl --> Room
    Impl --> Ktor
```

The arrows only point downwards. The UI never imports anything from `data/`, and
`domain/` imports nothing from Android, Room, or Ktor. That is what lets us test the
rules without a phone or a network.

## Follow one letter

What happens when someone taps **Seal with wax**:

1. **`ui/screens/SealScreen.kt`**: the button calls `onSeal`. The screen has no logic;
   it only draws a `SealUiState` and passes taps up.
2. **`ui/viewmodel/SealViewModel.kt`**: `onSeal()` turns the form state into domain
   objects (`Recipient`, `DeliveryTiming`) and calls the use case inside
   `viewModelScope.launch`, a coroutine, so the UI never freezes while saving.
3. **`domain/usecase/SealLetterUseCase.kt`**: checks the rules (the letter has words,
   you have a profile), asks `PlanFlightUseCase` when it lands, builds the `Letter`,
   sends it, and deletes the draft.
4. **`domain/repository/LetterRepository.kt`**: just an interface. The use case doesn't
   know or care what's behind it.
5. **`data/repository/LetterRepositoryImpl.kt`**: the real implementation. It saves to
   Room, then tries to upload to Supabase.
6. **Back up again, automatically.** Room's `observeAll()` returns a `Flow`, so the
   moment the letter is inserted, `ObserveDeskUseCase` emits a new `Desk`,
   `DeskViewModel` maps it to `DeskUiState`, and `DeskScreen` redraws with the letter
   under "In flight". Nobody had to tell the Desk to refresh.

## Patterns you'll see everywhere

**Route + Screen.** Each screen file has two composables:
`SealRoute` gets the ViewModel from Koin and collects its state; `SealScreen` takes plain
state and lambdas. Previews and tests use the `Screen` version with made-up state.

**UI state is one data class.** Each ViewModel exposes `StateFlow<XUiState>`. The screen
reads it with `collectAsStateWithLifecycle()`. To change what's shown, change the state.
Never keep important state in the composable (ARCHITECTURE.md section 7).

**One-time events use a Channel.** Things that should happen once, like "navigate to the
Desk after sealing", are sent through a `Channel` (e.g. `SealViewModel.sealed`), not
stored in state, so rotating the phone doesn't navigate twice.

**Screens don't navigate themselves.** They report what happened (`onSealed`,
`onDraftStarted`), and `ui/navigation/PidginApp.kt` decides where to go. All routes are in
`Destination.kt`.

**Koin wires it together.** `di/AppModules.kt` has one module per layer. If a class needs
something, add it to its constructor and Koin will pass it in. Nothing calls
`LetterRepositoryImpl(...)` by hand.

**Time comes from `AppClock`.** Use cases never read the system clock; they ask the injected
`AppClock`. Tests pass `AppClock.fixed(...)`, so "lands in 3 days" is testable.

**Only multiplatform APIs in common code.** `java.time`, `java.util.UUID` and `android.*` don't
exist on iOS. Use kotlinx-datetime, `kotlin.uuid.Uuid` and `LocalShowMessage` (instead of
`Toast`). If something truly differs per platform, see `di/PlatformModule.kt`.

## Where coroutines are used

Coroutines are a course requirement. In this app:

- **Autosave** while writing (`WriteViewModel`): saving waits for a 600 ms pause in typing
  using `debounce`, so the database isn't hit on every keystroke. When the screen closes, a
  final save runs on an app-lifetime scope so nothing is lost.
- **Background sync** (`AppViewModel`): checks Supabase for landed letters every 5 minutes
  without blocking the UI.
- **Live screens**: `Clock.ticks()` re-emits the time every minute, so the Desk moves
  letters from "In flight" to "Received" when they land, and the Sky moves pigeons along
  their routes.
- **All database and network calls** are `suspend` functions (Room 3 requires it).

## Adding a feature: a checklist

1. **Model.** Does the domain need a new type? Add it to `domain/model/`.
2. **Repository interface.** Need new data? Add a function to the interface in
   `domain/repository/`.
3. **Implement it** in `data/repository/` (and a DAO query in `data/local/Daos.kt`, or a
   Ktor call in `data/remote/`). Changing an `@Entity` means bumping the database
   `version` and adding a migration.
4. **Use case.** Put the rule in `domain/usecase/`, one class with `operator fun invoke`.
   Register it in `domainModule`.
5. **ViewModel + UiState** in `ui/viewmodel/`. Register it in `uiModule`.
6. **Route + Screen** in `ui/screens/`, plus a `Destination` and a `composable<>` entry in
   `PidginApp.kt`.
7. **Tests.** Use cases and ViewModels are tested with the fakes in
   `shared/src/commonTest/.../fakes/Fakes.kt`. No emulator needed. Name tests in camelCase;
   names with spaces don't compile for iOS.
8. Run `./gradlew ktlintCheck :shared:jvmTest :androidApp:lintDebug` before pushing.

## Not built yet

These are on the roadmap and have a clear home in this structure:

| Feature | Where it goes |
|---|---|
| Accounts / sign in (Supabase Auth via Ktor) | `data/remote/`, a `SessionRepository` in `domain/`, then tighten the RLS policies in [supabase.md](supabase.md) |
| Dictation to draft (Koog) | A `DraftAgent` interface in `domain/`, Koog implementation in `data/remote/`, called from a `DictateDraftUseCase`. Recording audio is platform-specific, so it needs an `expect`/`actual` recorder |
| Geocoding (any city, not just the built-in list) | Replace `PlaceRepositoryImpl` with one that calls a geocoding API through Ktor |
| Seal to PDF, email delivery | Not in ARCHITECTURE.md's current scope; agree as a team before adding |
