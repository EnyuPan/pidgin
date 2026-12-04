# Voice memos

While writing, tap **Dictate** (next to Stationery and Template) and speak your letter.
When you stop, there are three choices:

- **Write it out**: Pidgin listens to the recording and writes the words onto the paper, tidied up
  (no "um"s), for you to refine. This is the Koog part of the app.
- **Enclose with the letter**: the recording goes in the envelope. When the letter lands,
  the reader sees "*Name*'s voice" above the letter and can play it as often as they like.
- **Discard**.

You can do both: write it out *and* enclose it, so they get your words and your voice.

An enclosed memo also goes up with a **skywriting** ("Or send it to the sky"). Anyone who
opens that seal on the Sky map sees "*Name*'s voice" under the skywriting and can play it.

Recordings stop at two minutes.

## Setting it up

1. **Database.** Run [`sql-add-voice-memos.sql`](sql-add-voice-memos.sql), then
   [`sql-add-sky-voice-memos.sql`](sql-add-sky-voice-memos.sql), in the Supabase SQL
   editor. Supabase warns that they are "destructive" because they replace two access
   rules (`drop policy` then `create policy` in the same transaction); no data is removed.
   Together they add memo columns to `letters` and `sky_letters`, a private
   `voice-memos` storage bucket, and the rules for who may hear a memo: its sender, a
   letter's recipient once the letter has landed (the same rule as reading the letter),
   and anyone signed in for a memo on a skywriting, since skywritings are public.
2. **Dictation key.** Put an [OpenRouter](https://openrouter.ai/keys) API key, alone on
   one line, in `shared/composeResources/files/openrouter.key`. Git ignores that file, so
   never commit it under any other name. Without it, recording and enclosing still work,
   and **Write it out** says dictation isn't set up.

   The key is packed into the app you build. That's fine for a course demo, but don't
   publish a build that has your key in it.

## How it fits the architecture

The same layers as the rest of the app (see [ARCHITECTURE.md](../ARCHITECTURE.md)):

```text
Write / Seal / Reading screens          ui/letter/LetterScreens.kt, SealLetterScreen.kt
  DictatePanel, VoiceMemoLine           ui/voice/VoiceMemoViews.kt
  VoiceViewModel (recording state)      ui/voice/VoiceViewModel.kt
        |
VoiceUseCases, LetterUseCases.send      domain/voice, domain/letter
  interfaces: VoiceRecorder, VoicePlayer, VoiceMemoRepository, Dictation
        |
platform microphone and speaker         data/voice/PlatformVoice.kt (expect)
  Android: AudioRecord + MediaPlayer    src@android/data/voice
  Desktop: Java Sound                   src@jvm/data/voice
SupabaseVoiceMemoRepository             Supabase Storage over Ktor
KoogDictation                           Koog -> OpenRouter -> Gemini 2.5 Flash
```

Some details:

- **Why the domain has interfaces for a microphone.** The use cases and ViewModel never
  know which platform they run on. Android and desktop each supply an implementation
  using Kotlin's `expect`/`actual`, the same pattern as device location
  (`data/location`). The tests swap in fakes the same way.
- **Why WAV.** Both platforms can record and play it with no extra libraries, and the
  model accepts it directly. It is about 1.9 MB a minute at 16 kHz mono, which is plenty
  for speech.
- **Sending.** `LetterUseCases.send` uploads the recording first, then saves the letter
  pointing at it. If the upload fails, no letter is sent, so a letter never points at
  missing audio.
- **Coroutines.** Recording reads the microphone on `Dispatchers.IO`. `VoicePlayer.play`
  suspends until the memo ends, so stopping playback just cancels that coroutine.
- **Koog.** `KoogDictation` builds a prompt with Koog's DSL: a system instruction plus the
  user's audio as an attachment. It runs that prompt on Koog's `OpenRouterLLMClient`.
  Koog's built-in Gemini model doesn't list the audio capability, so we add it with
  `copy(...)`. Without it, Koog refuses audio attachments.
