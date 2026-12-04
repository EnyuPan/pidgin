-- Lets letters carry a voice memo (issue #29). Run it after sql-for-supabse.sql, on new and
-- existing databases alike. Safe to run before or after the app update: letters without a
-- memo never send the new columns.
begin;

-- 1. Where a letter's memo is kept (a path in the voice-memos bucket) and how long it runs.
alter table public.letters
  add column if not exists voice_memo_path text,
  add column if not exists voice_memo_millis integer check (voice_memo_millis >= 0);

-- A letter may only point at a memo in its own sender's folder, so nobody can send
-- themselves a letter that "encloses" someone else's recording to get to hear it.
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
);

-- 2. A private bucket for the recordings. Memos are WAV, at most two minutes (~3.9 MB).
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('voice-memos', 'voice-memos', false, 5242880, array['audio/wav'])
on conflict (id) do nothing;

-- Writers file memos under their own id: voice-memos/<their user id>/<random>.wav
drop policy if exists "Upload own voice memos" on storage.objects;
create policy "Upload own voice memos"
on storage.objects for insert
to authenticated
with check (
  bucket_id = 'voice-memos'
  and (storage.foldername(name))[1] = (select auth.uid())::text
);

-- The sender can always hear their memo. The recipient can hear it once the letter has
-- landed, the same rule as reading the letter itself ("Read letters").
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
  )
);

commit;
