begin;

-- Skywritings: short public letters posted over a place for anyone to read on the Sky map.
create table public.sky_letters (
  id uuid primary key default gen_random_uuid(),
  author_id uuid not null references public.profiles(id) on delete cascade,

  body text not null
    check (length(trim(body)) > 0 and length(body) <= 500),
  posted_at timestamptz not null default now(),
  created_at timestamptz not null default now(),

  place_id text not null,
  place_name text not null,
  place_country text not null,
  place_latitude double precision not null,
  place_longitude double precision not null,

  paper text not null default 'plain',
  font text not null default 'garamond'
);

create index sky_letters_posted_at
  on public.sky_letters (posted_at desc);

alter table public.sky_letters enable row level security;

grant select, insert on public.sky_letters to authenticated;

-- Skywritings are public: any signed-in user can read them.
create policy "Read the sky"
on public.sky_letters for select
to authenticated
using (true);

-- Users can only post skywritings as themselves.
create policy "Post to the sky"
on public.sky_letters for insert
to authenticated
with check (author_id = (select auth.uid()));

commit;
