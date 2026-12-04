-- Run once on databases created before profiles had a home city.
-- New databases get this column from sql-for-supabse.sql.
-- Stores a city id from the app's built-in list (for example 'waterloo').
-- City level only, never an exact location.
begin;

alter table public.profiles add column if not exists home_city text;

-- Existing RLS policy "Update profile" already limits updates to the user's own row.
grant update (home_city) on public.profiles to authenticated;

commit;
