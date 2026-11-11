-- Add read state to databases created before letters tracked whether they were opened.
begin;

alter table public.letters
  add column read_at timestamptz;

grant update (read_at) on public.letters to authenticated;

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
