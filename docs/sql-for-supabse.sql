begin;

--TABLES
create table public.profiles (
  id uuid primary key references auth.users(id),
  handle text not null unique
    check (handle ~ '^[a-z0-9_]{3,30}$'),
  display_name text not null
    check (length(trim(display_name)) > 0),
  bio text not null default ''
    check (length(bio) <= 160),
  interests text[] not null default '{}' check (cardinality(interests) <= 3),
  home_city text,
  created_at timestamptz not null default now()
);

create table public.letters (
  id uuid primary key default gen_random_uuid(),
  sender_id uuid not null references public.profiles(id),
  recipient_id uuid not null references public.profiles(id),

  body text not null,
  paper text not null default 'plain',
  font text not null default 'garamond',
  written_at timestamptz not null,
  sent_at timestamptz not null default now(),
  arrives_at timestamptz not null,
  read_at timestamptz,
  created_at timestamptz not null default now(),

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

  distance_km double precision not null check (distance_km >= 0),
  check (arrives_at >= sent_at)
);

--INDICIES

create index letters_recipient_arrival
  on public.letters (recipient_id, arrives_at);

create index letters_sender
  on public.letters (sender_id);
  


-- Enable Row Level Security
alter table public.profiles enable row level security;
alter table public.letters enable row level security;

-- Allow authenticated users to perform these operations
grant select, insert on public.profiles to authenticated;
grant update (handle, display_name, bio, interests, home_city)
  on public.profiles to authenticated;

grant select, insert on public.letters to authenticated;
grant update (read_at) on public.letters to authenticated;


-- PROFILES

-- All signed-in users can find other users
create policy "Read profiles"
on public.profiles for select
to authenticated
using (true);

-- Users can only create their own profile
create policy "Create profile"
on public.profiles for insert
to authenticated
with check (id = (select auth.uid()));

-- Users can only update their own profile
create policy "Update profile"
on public.profiles for update
to authenticated
using (id = (select auth.uid()))
with check (id = (select auth.uid()));


-- LETTERS

-- Users can only send letters as themselves
create policy "Send letter"
on public.letters for insert
to authenticated
with check (sender_id = (select auth.uid()));

-- Senders can read their sent letters.
-- Recipients can read letters after arrival.
create policy "Read letters"
on public.letters for select
to authenticated
using (
  sender_id = (select auth.uid())
  or (
    recipient_id = (select auth.uid())
    and arrives_at <= now()
  )
);

-- Recipients can mark an arrived letter as read, but cannot change other letter fields.
create policy "Mark arrived letters read"
on public.letters for update
to authenticated
using (
  recipient_id = (select auth.uid())
  and arrives_at <= now()
)
with check (
  recipient_id = (select auth.uid())
  and arrives_at <= now()
  and read_at is not null
  and read_at <= now()
);

commit;
