-- Lets skywritings carry a voice memo too. Run it after sql-add-voice-memos.sql (and
-- sql-add-sky-letters.sql). Like that script, it only adds columns and replaces access
-- rules; no data is removed, and it is safe to run again.
begin;

-- 1. Where a skywriting's memo is kept and how long it runs.
alter table public.sky_letters
  add column if not exists voice_memo_path text,
  add column if not exists voice_memo_millis integer check (voice_memo_millis >= 0);

-- A skywriting may only point at a memo in its own author's folder.
drop policy if exists "Post to the sky" on public.sky_letters;
create policy "Post to the sky"
on public.sky_letters for insert
to authenticated
with check (
  author_id = (select auth.uid())
  and (
    voice_memo_path is null
    or split_part(voice_memo_path, '/', 1) = (select auth.uid())::text
  )
);

-- 2. Who may hear a memo: its sender; a letter's recipient once the letter has landed;
-- and, since skywritings are public, anyone signed in when it hangs in the sky.
drop policy if exists "Hear voice memos" on storage.objects;
create policy "Hear voice memos"
on storage.objects for select
to authenticated
using (
  bucket_id = 'voice-memos'
  and (
    (storage.foldername(name))[1] = (select auth.uid())::text
    or exists (
      select 1
      from public.letters l
      where l.voice_memo_path = storage.objects.name
        and l.recipient_id = (select auth.uid())
        and l.arrives_at <= now()
    )
    or exists (
      select 1
      from public.sky_letters s
      where s.voice_memo_path = storage.objects.name
    )
  )
);

commit;
