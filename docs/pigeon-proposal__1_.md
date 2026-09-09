# Pigeon: Project Proposal (Demo 1)

**Team:** [names] · **GitLab:** [url] · **CS 346 F26**

> In the dramas, a white pigeon carries a letter across any distance and lands it in someone's hands. Pigeon is that bird, living in your phone. You tell it what to send. It decides when, and it flies through whatever channel your partner is on.

## Users

**Sender (primary user):** Someone in a long-distance or busy relationship who wants to show attentiveness but keeps missing the small moments. Gen Z / millennial, lives in SMS, email, and chat apps, not in one more app.

**Recipient (paired partner):** Their partner, who opts in and controls exactly what is shared (cycle, mood, calendar) and which channel pigeons land on.

## Problem

Distance turns small acts of care into logistics. The sender knows their partner had a rough day, or is on day two of their period, or has an exam tomorrow, but by the time they think of it, the moment has passed. Existing partner apps (Selin, VibeCheck, Flo for Partners) send the sender a reminder and stop. Every gesture still requires opening another app and doing it yourself.

**Pigeon is an agent, not a screen.** The sender texts or emails the pigeon in plain language. The pigeon drafts, asks a clarifying question if needed, schedules, and delivers on the recipient's preferred channel when a consented signal fires. The app is the dovecote: where you pair, set consent, and watch each pigeon go from roosting to in flight to landed.

## Scope

**Phase 1 (this term):** the pigeon carries messages: text notes, photos, and voice memos. Channels: in-app inbox, SMS/MMS, email, and one chat platform (Telegram). iMessage is excluded; Apple provides no third-party API, so iPhone recipients receive via SMS.

**Product vision (post-course):** the same agent triggers real-world deliveries (food, flowers, printed letters) through a `GestureProvider` for each vendor. This term proves the agent loop; fulfillment partners come later.

## Core user stories (top 10, each a GitLab issue)

Firm:

1. As a sender, I can invite my partner by phone number so we pair two accounts.
2. As a recipient, I can choose what I share (cycle, mood, calendar), each toggle independent, and revoke at any time.
3. As a recipient, I can choose which channel pigeons land on (in-app, SMS, email, Telegram).
4. As a recipient, I can log period start/end and mood so the app predicts my cycle phase.
5. As a sender, I can text or email the pigeon in plain language ("send her something sweet the morning of her exam") and it schedules a gesture, replying in character to confirm.
6. As a sender, I can create a rule in the app: *when* [phase = period day 1-2 AND mood = low] *then* [release pigeon X].
7. As a sender, I get a heads-up before a pigeon flies and can cancel within a grace window, by reply or in-app.
8. As a recipient, a pigeon lands on my chosen channel, and in the app I can see who sent it and why it fired.
9. As a sender, I can see each pigeon's status (roosting, in flight, landed, read) and a full history in the app.

Flexible:

10. As a sender, the pigeon drafts the message for me from the trigger and my past notes, and I can edit or discard before it flies.

Spike (research, not a feature): evaluate real-world delivery integrations (DoorDash Drive, Uber Direct, Lob, flower APIs) and document what a `GestureProvider` for each would need. Decision deferred past this term.

## Features by sprint

| Sprint | Demo | Scope |
|---|---|---|
| 1 | Demo 2 (Wk 7) | Pairing, consent + channel toggles, cycle logging + prediction, in-app compose, **SMS outbound end to end** |
| 2 | Demo 3 (Wk 10) | Inbound SMS webhook, Koog agent parses and schedules, rule engine, heads-up + cancel, pigeon status view |
| 3 | Demo 4 (Wk 13) | Email + Telegram channels, photo + voice pigeons, agent drafting and personality, history |

## Architecture

Kotlin end to end. Compose Multiplatform clients (Android + Desktop JVM) stay thin: dovecote, consent, cycle logging. A Ktor backend hosts the agent, rule engine, and channel webhooks, since inbound SMS and email need a public endpoint.

```mermaid
flowchart LR
  subgraph Clients
    A[Android app: dovecote + recipient inbox]
    D[Desktop app: sender dashboard]
  end
  subgraph Backend [Ktor server]
    W[Webhooks: Twilio, Resend, Telegram] --> AG[Pigeon agent: Koog]
    AG --> RE[Rule engine + scheduler]
    RE --> CH[Channel interface]
    CH --> SMS[SmsChannel: Twilio]
    CH --> EM[EmailChannel: Resend]
    CH --> TG[TelegramChannel]
    CH --> IN[InAppChannel]
    RE --> GP[GestureProvider]
    GP --> MSG[MessageProvider: note, photo, voice]
    GP -.-> PD[PhysicalDeliveryProvider: future]
  end
  A -->|Ktor client| Backend
  D -->|Ktor client| Backend
  Backend --> S[(Supabase: auth, pairs, consent, cycle logs, rules, pigeons, media)]
  AG -->|LLM| L[Model API]
```

**Course requirements met:** Android + Desktop (1, 2) · Supabase for data and media (3) · External sources: LLM via Koog, Twilio, Resend, Telegram APIs (4) · Kotlin, Gradle, Compose Multiplatform, coroutines/Flows for the scheduler, Ktor client and server, kotlin-test/JUnit.

## Design concerns

- **Consent is enforced in the agent, not the UI.** The pigeon must refuse to act on any signal the recipient hasn't shared, even when the sender asks directly. Consent checks live in the rule engine with row-level security in Supabase. No location tracking in Phase 1; no tracking of third parties, ever.
- **Scope.** App + backend + agent + telephony is a lot for four people in twelve weeks. Mitigation: the app is deliberately thin, SMS outbound is the Sprint 1 proof point, and each additional channel is one class behind `Channel`. If Sprint 2 slips, email and Telegram drop before anything else.
- **Telephony lead time and cost.** Canadian SMS through Twilio requires 10DLC registration, which can take days. Start in Week 3. Trial credits cover a term of demo traffic.
- **Hosting.** Webhooks need a public URL. Ktor server on Fly.io or Railway free tier; ngrok for local dev.
- **Scheduler correctness.** Rules fire once, not on every poll. Idempotency keys on pigeons, unit tests around the evaluator, and every fired pigeon logged with its trigger.
- **Agent reliability.** Natural-language scheduling will misparse. The pigeon always echoes back what it understood ("Roosting until Thu 7am, then flying to her by SMS. Reply CANCEL to stop.") before anything sends.
- **Media across channels.** Voice memos don't land on SMS cleanly. Photos via MMS, voice via link or in-app only. Text first; media in Sprint 3.
- **Cycle prediction.** Simple average-cycle model. Shown as an estimate, never as fact.
