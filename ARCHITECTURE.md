# Architecture

## 1. Overview

Pidgin is an application for composing messages that are delivered at a later scheduled time
instead of being delivered like an instant message service. This essentially mimics a pigeon
carrying a message.

Pidgin runs on **Android, iOS and desktop (Windows, macOS, Linux)** from one Kotlin
Multiplatform codebase. This meets the CS 346 advanced requirement "Multi-Platform Codebase:
target multiple platforms using Kotlin Multiplatform with a shared codebase", using only the
course's mandatory technologies, all of which are multiplatform: Compose Multiplatform, Ktor,
Room, Koog, coroutines and Supabase (through Ktor).

The application follows a layered architecture consisting of UI, domain, and data layers.
These layers separate presentation, business logic, and data access responsibilities. The call
flow must be unidirectional from the ui down. The domain layer must be utilized and the ui should
never directly call the data layer

## 2. Architectural Goals and Scope

The architecture of Pidgin is indented to keep the application simple, maintainable and testable
while enforcing a clear separation between presentation, business logic, and data access.

There should be support for the applications current requirements without making abstractions for
features that have not been committed to. Current scope includes scheduled messaging, a map to show
where the message would be if a pigeon were delivering it, and the AI functionality with koog as
required by the course. External delivery integration such as whats app, email, or other third
parties are considered possible future extensions rather than part of the core architecture.

As much code as possible is shared between platforms. Platform-specific code is limited to what
genuinely differs: app entry points, where files are stored, and platform conventions such as the
desktop menu bar.

## 3. High-Level System Architecture

Pidgin consists of client apps for Android, iOS and desktop and a Supabase backend. The clients
communicate with Supabase using the Ktor client for network requests.

```mermaid
flowchart LR
    subgraph Clients
        A[Android app]
        I[iOS app]
        D[Desktop app]
    end
    S[shared module<br/>UI, domain, data]
    A --> S
    I --> S
    D --> S
    S -->|Ktor| SB[(Supabase)]
    S --> R[(Room / SQLite<br/>on each device)]
```

Supabase is responsible primarily for remote data storage. Scheduled messages are stored with
their intended delivery time, and the apps request only messages whose scheduled delivery time has
passed. This allows messages to become available independently of whether the sender's device
remains online, without requiring a continuously running backend server.

The initial implementation filters for arrived messages when the app queries Supabase, and a
development Row Level Security policy also stops anyone reading a message before its scheduled
delivery time (see [docs/supabase.md](docs/supabase.md)). When authenticated message access is
implemented, Row Level Security should additionally restrict each message to its sender and
recipient.

For the current implementation, Pidgin will not use scheduled cron jobs or push notifications.
If push notifications are introduced later, a notification service such as Firebase Cloud Messaging
may be added. Until then, the architecture remains intentionally simple, with Supabase providing
remote persistence and application business logic remaining primarily within the shared domain
layer.

## 4. Application Architecture

The client is organized into three layers: UI, domain, and data. Each layer has a distinct
responsibility and should contain only code relevant to that responsibility. All three layers live
in the shared module's common code, so they are written once for every platform.

### 4.1 UI Layer

- Compose Multiplatform screens
- ViewModels
- UI state
- User events
- Depends on the domain layer
- Must not access repositories implementations, Room, Ktor, or Supabase directly

### 4.2 Domain Layer

- Business logic
- Use cases
- Domain models
- Repository interfaces
- Independent of UI, infrastructure and platform: plain Kotlin only
- Defines what operations the application supports

### 4.3 Data Layer

- Repository implementations
- Local and remote data access
- Room / SQLite
- Ktor networking
- Supabase communication
- Maps external data into domain models

## 5. Dependency and Data Flow

The application follows a one-directional dependency structure. The UI layer depends on the domain
layer, while the data layer implements interfaces defined by the domain layer. The domain layer
does not depend on either the UI or data layers.

```mermaid
flowchart BT
    UI[UI Layer] --> Domain[Domain Layer]
    Data[Data Layer] --> Domain
```

Application operations flow through the layers using domain abstractions:

```mermaid
flowchart TD
    Screen[Compose Screen]
    VM[ViewModel]
    UseCase[Use Case]
    Repo[Repository Interface]
    Impl[Repository Implementation]
    Source[Room / Ktor / Supabase]

    Screen -->|User event| VM
    VM --> UseCase
    UseCase --> Repo
    Repo --> Impl
    Impl --> Source
```

Results flow back through the architecture and are converted into UI state by the ViewModel before
being displayed by Compose.

UI components must not directly access repository implementations, Room, Ktor, Supabase, or other
data sources. Business operations should pass through the domain layer, while purely presentational
state changes may remain within the UI layer.

## 6. Project Structure

The project has one shared module and a thin app module per platform:

```text
pigeon/
├── shared/                     Kotlin Multiplatform library: almost all of Pidgin
│   └── src/
│       ├── commonMain/         Code for every platform
│       │   ├── kotlin/.../pidgin/
│       │   │   ├── ui/
│       │   │   │   ├── screens/
│       │   │   │   └── viewmodel/
│       │   │   ├── domain/
│       │   │   │   ├── model/
│       │   │   │   ├── repository/
│       │   │   │   └── usecase/
│       │   │   ├── data/
│       │   │   │   ├── repository/
│       │   │   │   ├── local/
│       │   │   │   └── remote/
│       │   │   └── di/
│       │   └── composeResources/   Fonts and other shared resources
│       ├── commonTest/         Tests, run on every platform
│       ├── androidMain/        Android-only pieces (database location, HTTP engine)
│       ├── iosMain/            iOS-only pieces and the iOS entry point
│       └── jvmMain/            Desktop-only pieces
├── androidApp/                 Android app: Application + MainActivity
├── desktopApp/                 Desktop app: window, menu bar, keyboard shortcuts
└── iosApp/                     Xcode project that hosts the shared UI
```

- `ui/` contains Compose screens, ViewModels, and other presentation-related code.
- `domain/model/` contains application-level models used by business logic.
- `domain/repository/` contains repository interfaces.
- `domain/usecase/` contains application use cases.
- `data/repository/` contains repository implementations.
- `data/local/` contains Room, SQLite, DAOs, and other local persistence code.
- `data/remote/` contains Ktor networking and Supabase-related data access.
- `di/` contains Koin modules that connect interfaces to their implementations and construct
  application dependencies.

The structure may grow as features are added, but new code should remain within the layer
responsible for its behaviour.

### 6.1 Platform-Specific Code

Kotlin Multiplatform's `expect`/`actual` mechanism lets common code declare something that each
platform provides. Pidgin uses it only for:

- **Where the database file lives** and **which Ktor engine to use**: `di/PlatformModule.kt`
  declares an `expect` Koin module; `androidMain`, `iosMain` and `jvmMain` each provide the
  `actual` one.
- **Room's generated database constructor**, which Room creates for each platform.

App entry points are platform code by nature: `MainActivity` on Android, `MainViewController` on
iOS, and `main()` on desktop. Each one starts Koin and shows the shared `PidginApp()` composable.

Platform conventions required by the course are handled at this edge. The desktop app adds a menu
bar, keyboard shortcuts and a resizable window, and sends menu actions into the shared UI as
`AppCommand`s. On mobile, system back navigation is handled by Compose Navigation.

## 7. State Management

Screen-level application state is owned by the ViewModel and exposed to Compose as observable UI
state, typically using StateFlow. Compose screens render this state and forward user events back
to the ViewModel.

The ViewModel is responsible for updating UI state and invoking domain-layer use cases when
application operations are required. Important screen state should not be stored directly in
composables.

Small, temporary presentation state that is local to a composable, such as whether a menu is
expanded, may remain within the UI component.

ViewModels use JetBrains' multiplatform builds of the AndroidX Lifecycle and Navigation libraries,
so the same ViewModel code runs on every platform.

## 8. Dependency Injection

Pidgin uses Koin for dependency injection. Dependencies are provided to classes through their
constructors rather than being created directly inside ViewModels, use cases, or repositories.

Koin is responsible for constructing and connecting application components such as repository
implementations, use cases, ViewModels, networking clients, and local persistence dependencies.
The modules are shared; each platform adds only its `platformModule` (section 6.1).

Custom Koin scopes will not be used unless a clear need arises. The project should prefer simple
dependency lifetimes such as singletons, factories, and ViewModels.

## 9. Data Sources and Infrastructure

Pidgin uses Supabase as its remote database and Ktor for network communication from the data layer.
Room with SQLite is used for local persistence and caching. Room 3 is multiplatform; the app uses
the bundled SQLite driver so the database behaves the same on every platform.

Supabase remains the source of truth for shared application data, while SQLite may be used to
provide faster local reads and reduce unnecessary network requests.

Time is read through an injected `AppClock` rather than the system clock, so business rules that
depend on "now" (such as when a letter lands) can be tested.

## 10. Testing Strategy

Pidgin should test each architectural layer independently where practical.

Tests live in `shared/src/commonTest`, so the same tests check every platform. Use cases and other
domain logic should be covered with unit tests using kotlin-test. ViewModels should be tested by
providing fake or test implementations of their dependencies and verifying expected state changes.
Repository implementations should be tested separately from the UI, using fake DAOs and Ktor's
mock engine.

CI runs the tests on the JVM (`./gradlew :shared:jvmTest`). iOS tests need macOS and are run
locally by teammates with Macs.

UI tests may be added for important Compose interactions and user flows where appropriate.

## 11. Architectural Rules

When adding or modifying features, developers should follow these rules:

- UI components must not directly access Room, Ktor, Supabase, or repository implementations.
- Business operations should pass through the domain layer using use cases.
- Purely presentational state changes may remain within the UI layer.
- Repository interfaces belong in the domain layer, while repository implementations belong in the
  data layer.
- ViewModels own screen-level application state and expose it to Compose.
- Infrastructure-specific code should remain within the data layer.
- Dependencies should be provided through Koin rather than manually constructed throughout the
  application.
- New abstractions should only be introduced when they solve a current architectural need.
- Code goes in `commonMain` unless it truly cannot; platform source sets hold only what differs.
- Common code must not use Java- or Android-only APIs (such as `java.time` or `android.*`); use
  multiplatform libraries such as kotlinx-datetime instead.

## 12. Future Extensions

Potential future extensions include push notifications and external delivery channels such as
email or third-party messaging services.

These features are not part of the current core architecture and should only be incorporated when
their requirements are defined.
