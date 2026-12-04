-- Lets a letter answer a skywriting (issue #42). Run it after sql-add-sky-letters.sql and
-- sql-add-voice-memos.sql. Run it BEFORE using an app build with this change: the app
-- reads each letter's skywriting through the column added here.
begin;

-- 1. Which skywriting a letter replies to. If the skywriting is ever deleted, the letter
--    stays and simply stops quoting it.
alter table public.letters
  add column if not exists reply_to_sky_letter_id uuid
    references public.sky_letters(id) on delete set null;

-- 2. Users still send only as themselves and enclose only their own memos (from
--    sql-add-voice-memos.sql). Now, too, a letter may only answer a skywriting written by
--    the letter's recipient, so nobody can make a letter look like a reply to someone else.
drop policy if exists "Send letter" on public.letters;
create policy "Send letter"
on public.letters for insert
to authenticated
with check (
  sender_id = (select auth.uid())
  and (
    voice_memo_path is null
    or split_part(voice_memo_path, '/', 1) = (select auth.uid())::text
  )
  and (
    reply_to_sky_letter_id is null
    or exists (
      select 1 from public.sky_letters s
      where s.id = reply_to_sky_letter_id
        and s.author_id = recipient_id
    )
  )
);

commit;
