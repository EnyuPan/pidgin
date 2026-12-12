# Class Diagram

Main classes of Pidgin, following `ARCHITECTURE.md`. Code in `shared/src` has three layers:
the **UI** layer (ViewModels) only calls **use cases**; the **domain** layer holds models, use
cases and repository interfaces; the **data** layer implements those interfaces with Ktor and
Supabase. Dependencies point one way: UI to domain, and data to domain (by implementing its
interfaces). Koin modules in `di/` wire implementations to interfaces. `-->` means uses and
`..|>` means implements.

```mermaid
classDiagram
    direction LR
    class LetterViewModel
    class ProfileViewModel
    class FriendViewModel
    class SkyViewModel
    class VoiceViewModel
    class AuthViewModel

    class LetterUseCases {
        +send()
        +sent()
        +received()
        +markRead()
    }
    class ProfileUseCases {
        +myProfile()
        +searchByHandle()
    }
    class FriendUseCases {
        +sendRequestByHandle()
        +respondToRequest()
    }
    class SkyUseCases {
        +post()
        +browse()
    }
    class VoiceUseCases {
        +startRecording()
        +dictate()
    }
    class AuthUseCases {
        +signIn()
        +signUp()
    }

    class Letter {
        +String id
        +Instant sentAt
        +Instant arrivesAt
    }
    class Profile {
        +String handle
        +String displayName
    }

    class LetterRepository {
        <<interface>>
    }
    class ProfileRepository {
        <<interface>>
    }
    class FriendRepository {
        <<interface>>
    }
    class SkyRepository {
        <<interface>>
    }
    class VoiceMemoRepository {
        <<interface>>
    }
    class AuthRepository {
        <<interface>>
    }

    class SupabaseLetterRepository
    class SupabaseProfileRepository
    class SupabaseFriendRepository
    class SupabaseSkyRepository
    class SupabaseVoiceMemoRepository
    class SupabaseAuthRepository

    LetterViewModel --> LetterUseCases
    ProfileViewModel --> ProfileUseCases
    FriendViewModel --> FriendUseCases
    SkyViewModel --> SkyUseCases
    VoiceViewModel --> VoiceUseCases
    AuthViewModel --> AuthUseCases

    LetterUseCases --> LetterRepository
    LetterUseCases --> ProfileUseCases
    LetterUseCases --> VoiceMemoRepository
    FriendUseCases --> FriendRepository
    FriendUseCases --> ProfileUseCases
    ProfileUseCases --> ProfileRepository
    ProfileUseCases --> AuthRepository
    SkyUseCases --> SkyRepository
    SkyUseCases --> ProfileUseCases
    VoiceUseCases --> VoiceMemoRepository
    AuthUseCases --> AuthRepository
    LetterRepository ..> Letter
    ProfileRepository ..> Profile

    SupabaseLetterRepository ..|> LetterRepository
    SupabaseProfileRepository ..|> ProfileRepository
    SupabaseFriendRepository ..|> FriendRepository
    SupabaseSkyRepository ..|> SkyRepository
    SupabaseVoiceMemoRepository ..|> VoiceMemoRepository
    SupabaseAuthRepository ..|> AuthRepository
```

Not drawn: other domain models (`Place`, `Stationery`, `SkyLetter`, `FriendRequest`,
`EnclosedVoiceMemo`), voice recorder/player/dictation interfaces, map tiles and location sources,
and the shared Ktor `HttpClient` and `SupabaseSession` that every Supabase repository uses.
