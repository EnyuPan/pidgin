# Supabase setup

The app runs without Supabase. Letters are then kept only on the device: you can write,
seal, and receive letters to yourself, but nothing reaches anyone else. Connect Supabase
to send letters between devices.

## 1. Create the table

In the Supabase dashboard, open **SQL Editor** and run:

```sql
create table public.letters (
  id uuid primary key,
  sender_handle text not null,
  sender_name text not null,
  recipient_handle text not null,
  recipient_name text not null,
  origin_id text not null,
  origin_name text not null,
  origin_country text not null,
  origin_latitude double precision not null,
  origin_longitude double precision not null,
  destination_id text not null,
  destination_name text not null,
  destination_country text not null,
  destination_latitude double precision not null,
  destination_longitude double precision not null,
  body text not null,
  written_at timestamptz not null,
  sent_at timestamptz not null,
  arrives_at timestamptz not null,
  distance_km double precision not null,
  created_at timestamptz not null default now()
);

-- The app's only read is "letters for this person that have landed".
create index letters_recipient_arrival on public.letters (recipient_handle, arrives_at);

alter table public.letters enable row level security;

-- DEVELOPMENT ONLY, until accounts exist.
-- Anyone with the anon key can send a letter...
create policy "dev: anyone can send" on public.letters
  for insert to anon with check (true);
-- ...but nobody can read a letter before it lands. This is enforced by the database,
-- not just by the app (ARCHITECTURE.md section 3).
create policy "dev: read landed letters" on public.letters
  for select to anon using (arrives_at <= now());
```

> **Not safe for real users yet.** Without accounts, anyone who knows a Pigeon ID can
> read that person's landed letters. When authentication is added, replace the two
> `dev:` policies with ones that check `auth.uid()` against the sender and recipient.

## 2. Add your keys locally

In **Project Settings → API**, copy the project URL and the `anon` public key into
`local.properties` at the repository root:

```properties
supabase.url=https://your-project-ref.supabase.co
supabase.anonKey=your-anon-key
```

`local.properties` is gitignored, so keys never reach GitLab. Rebuild the app after
changing these values; they are read at build time into `BuildConfig`.

## How the app uses it

| When | What happens |
|---|---|
| A letter with a Pigeon ID is sealed | Saved to Room, then uploaded with a `POST` to `/rest/v1/letters`. |
| The upload fails (offline) | The letter stays in Room marked as not uploaded, and is retried on the next sync. |
| The app is open | Every 5 minutes, and on pull-to-refresh on the Desk, it downloads letters where `recipient_handle` is your Pigeon ID and `arrives_at` has passed. |

The code is in `data/remote/LetterRemoteDataSource.kt` (the Ktor calls) and
`data/repository/LetterRepositoryImpl.kt` (deciding when to call them).
