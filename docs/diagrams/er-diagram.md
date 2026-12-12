# Entity-Relationship Diagram

Supabase (PostgreSQL) schema after applying `docs/sql-for-supabse.sql` and all `docs/sql-add-*.sql`
migrations. Only key columns are shown. There is no Room/SQLite schema yet (no `@Entity` or
`@Database` in `shared/src`), so there is no local-cache diagram.

```mermaid
erDiagram
    AUTH_USER ||--o| PROFILE : "owns"
    PROFILE ||--o{ LETTER : "sends"
    PROFILE ||--o{ LETTER : "receives"
    PROFILE ||--o{ FRIENDSHIP : "requests"
    PROFILE ||--o{ FRIENDSHIP : "answers"
    PROFILE ||--o{ SKY_LETTER : "posts"

    AUTH_USER {
        uuid id PK
    }
    PROFILE {
        uuid id PK, FK
        text handle UK
        text display_name
        text bio
        text home_city
    }
    LETTER {
        uuid id PK
        uuid sender_id FK
        uuid recipient_id FK
        text body
        timestamptz sent_at
        timestamptz arrives_at
        timestamptz read_at
        text origin_name
        text destination_name
        text voice_memo_path
        text paper
    }
    FRIENDSHIP {
        uuid id PK
        uuid requester_id FK
        uuid recipient_id FK
        text status
    }
    SKY_LETTER {
        uuid id PK
        uuid author_id FK
        text body
        text place_name
        text voice_memo_path
        text paper
    }
```

- **AUTH_USER**: Supabase's built-in `auth.users` account; each profile shares its id.
- **PROFILE**: A user's public identity (unique handle, display name, bio, interests, home city).
- **LETTER**: A private letter between two profiles that the recipient can only read after `arrives_at`.
- **FRIENDSHIP**: A friend request between two profiles, with status pending, accepted or declined.
- **SKY_LETTER**: A short public "skywriting" posted over a place, readable by every signed-in user.

Voice memo audio is stored in the private `voice-memos` Storage bucket, not in a table.
