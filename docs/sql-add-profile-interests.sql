-- Run once on databases created before profiles had interests.
-- New databases get this column from sql-for-supabse.sql.
begin;

alter table public.profiles
  add column interests text[] not null default '{}'
    check (cardinality(interests) <= 3);

grant update (interests) on public.profiles to authenticated;

commit;