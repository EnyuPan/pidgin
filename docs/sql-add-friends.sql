begin;

create table public.friendships (
  id uuid primary key default gen_random_uuid(),
  requester_id uuid not null references public.profiles(id) on delete cascade,
  recipient_id uuid not null references public.profiles(id) on delete cascade,
  status text not null default 'pending'
    check (status in ('pending', 'accepted', 'declined')),
  created_at timestamptz not null default now(),
  check (requester_id <> recipient_id)
);

-- A pair can have only one active request or friendship, regardless of direction.
-- Declined requests can be sent again.
create unique index friendships_unique_active_pair
  on public.friendships (
    least(requester_id, recipient_id),
    greatest(requester_id, recipient_id)
  )
  where status in ('pending', 'accepted');

create index friendships_requester_status
  on public.friendships (requester_id, status);

create index friendships_recipient_status
  on public.friendships (recipient_id, status);

alter table public.friendships enable row level security;

grant select, insert, update (status), delete on public.friendships to authenticated;

create policy "Read own friendships"
on public.friendships for select
to authenticated
using (
  requester_id = (select auth.uid())
  or recipient_id = (select auth.uid())
);

create policy "Send friend requests"
on public.friendships for insert
to authenticated
with check (
  requester_id = (select auth.uid())
  and recipient_id <> (select auth.uid())
  and status = 'pending'
);

create policy "Respond to friend requests"
on public.friendships for update
to authenticated
using (
  recipient_id = (select auth.uid())
  and status = 'pending'
)
with check (
  recipient_id = (select auth.uid())
  and status in ('accepted', 'declined')
);

create policy "Remove own friendships"
on public.friendships for delete
to authenticated
using (
  (
    status = 'accepted'
    and (
      requester_id = (select auth.uid())
      or recipient_id = (select auth.uid())
    )
  )
  or (
    status = 'pending'
    and requester_id = (select auth.uid())
  )
);

commit;
