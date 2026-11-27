-- Run once on databases created before letters and skywritings had stationery (paper and font).
-- New databases get these columns from sql-for-supabse.sql and sql-add-sky-letters.sql.
begin;

alter table public.letters
  add column paper text not null default 'plain',
  add column font text not null default 'garamond';

alter table public.sky_letters
  add column paper text not null default 'plain',
  add column font text not null default 'garamond';

-- No new grants needed: "grant select, insert" on both tables is table-level,
-- so it already covers the new columns. Unknown ids are not rejected here; the app
-- falls back to plain paper and the book font, so new papers need no migration.

commit;
