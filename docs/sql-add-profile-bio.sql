-- Run once on databases created before profiles had a bio.
-- New databases get this column from sql-for-supabse.sql.
begin;

alter table public.profiles
  add column bio text not null default ''
    check (length(bio) <= 160);

-- Existing RLS policy "Update profile" already limits updates to the user's own row.
grant update (bio) on public.profiles to authenticated;

commit;
