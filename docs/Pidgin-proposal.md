# Pigeon: Project Proposal (Demo 1)

**Team:** [names] · **GitLab:** [url] · **CS 346 F26**

> A letter used to take days to arrive, and that was the point. You chose your words because you couldn't take them back. Pigeon brings that back: write a real letter, seal it, and send it at pigeon speed to someone you know, to a stranger across the world, or to yourself years from now.

## Users

**Letter writers:** Anyone who wants to say something that deserves more than a text. Gen Z and millennials who feel the shallowness of instant messaging and want a slower, more deliberate format for birthdays, apologies, thank-yous, love letters, invitations, and notes to their future self.

**Recipients:** Anyone with an email, WhatsApp, or phone number. Recipients never need the app; a letter arrives as a finished PDF on the channel the sender chose.

**Stranger pen pals:** Users who opt in to receive letters from people they've never met, filtered by region or shared interests.

## Problem

Messaging optimizes for speed, and speed produces noise: fragments, reactions, brainrot, and relationships that feel thin. There is no modern tool that makes it easy to write a proper letter, format it beautifully, and deliver it with intention. Existing "slow" options (Slowly, FutureMe) are either strangers-only or self-only, and neither integrates with the channels people already use.

**Pigeon** is a letter-writing platform that handles the infrastructure (templates, formatting, PDF generation, scheduling, multi-channel delivery) so the writer only has to bring the words. Delivery is deliberately delayed, at pigeon speed by default, so every letter carries the weight of having waited.

## Scope

**Phase 1 (this term):** compose letters in-app (typed, from a template, or dictated by voice), render to PDF with the date written, schedule delivery by duration or date, and deliver via in-app inbox, email, and WhatsApp. Send to a known recipient, to yourself in the future, or to an opted-in stranger. A live flight map shows every pigeon in transit.

**Product vision (post-course):** physical delivery of printed letters and packages to a street address, and bulk sends (invitations, holiday cards) from one draft to many recipients.

## Core user stories (top 10, each a GitLab issue)

Firm:

1. As a writer, I can compose a letter in-app with a formal letter layout, and the date written is stamped on it automatically.
2. As a writer, I can start from a boilerplate template (birthday, thank-you, apology, invitation, love letter) and edit it.
3. As a writer, I can dictate a voice memo and the app produces a clean letter draft from it for me to refine.
4. As a writer, I can seal a letter and it becomes a PDF that cannot be edited afterward.
5. As a writer, I can set delivery timing: pigeon speed (computed from distance), a custom duration, or a specific date, and see the expected arrival.
6. As a writer, I can send a letter to a specific person by email or WhatsApp number, or to another Pigeon user by ID.
7. As a writer, I can send a letter to myself to arrive X years in the future.
8. As a writer, I can send a letter to a random stranger who has opted in, filtered by region, and the first exchange goes through an authentication pigeon before either side sees the other's details.
9. As anyone, I can watch a global flight map of pigeons currently in transit, with origin, destination, and progress.

Flexible:

10. As a writer, I can send one draft to many recipients (invitations, holiday cards) with each letter personalized by name.

Spike: evaluate physical delivery (Lob for printed letters, courier APIs for packages) and document what a `DeliveryChannel` for each would need. Deferred past this term.

## Features by sprint

| Sprint | Demo | Scope |
|---|---|---|
| 1 | Demo 2 (Wk 7) | Auth, compose with templates, date stamping, PDF render + seal, schedule by duration/date, in-app inbox, **email delivery end to end** |
| 2 | Demo 3 (Wk 10) | Scheduler + delivery worker (coroutines), pigeon-speed timing from geocoded distance, flight map with live progress, letter to future self |
| 3 | Demo 4 (Wk 13) | WhatsApp channel, voice dictation to draft (LLM), stranger matching + authentication pigeon, bulk personalized send |

## Architecture

Kotlin end to end. Compose Multiplatform clients (Android + Desktop JVM) for composing, inbox, and the flight map. A Ktor backend runs the scheduler and delivery workers, since scheduled sends must fire whether or not the app is open.

```mermaid
flowchart LR
  subgraph Clients
    A[Android app: compose, inbox, map]
    D[Desktop app: compose, inbox, map]
  end
  subgraph Backend [Ktor server]
    API[REST API] --> SVC[Letter service]
    SVC --> PDF[PDF renderer]
    SVC --> SCH[Scheduler: coroutines + Flows]
    SCH --> DC[DeliveryChannel interface]
    DC --> EM[EmailChannel: Resend]
    DC --> WA[WhatsAppChannel: Twilio]
    DC --> IN[InAppChannel]
    DC -.-> PH[PhysicalChannel: future]
    SVC --> MATCH[Stranger matcher]
    SVC --> DRAFT[Draft agent: Koog]
    SVC --> GEO[Geocoding + distance]
  end
  A -->|Ktor client| Backend
  D -->|Ktor client| Backend
  Backend --> S[(Supabase: users, letters, schedules, deliveries, pen-pal pool)]
  DRAFT -->|LLM| L[Model API]
  GEO --> MB[Geocoding API]
  A --> MAP[Map tiles: MapLibre / OSM]
  D --> MAP
```

**Course requirements met:** Android + Desktop (1, 2) · Supabase for data and PDF storage (3) · External sources: LLM via Koog for dictation-to-draft, geocoding API, Resend, Twilio WhatsApp, OSM map tiles (4) · Kotlin, Gradle, Compose Multiplatform, coroutines/Flows for the scheduler, Ktor client and server, kotlin-test/JUnit.

### How the flight map works

Every letter has an origin and destination geocoded to lat/long (from the sender's location and the recipient's region or address). Pigeon speed is a real-world constant (racing pigeons average about 80 km/h), so `travelTime = greatCircleDistance / 80`. The map draws each in-transit letter as a great-circle arc and interpolates its position from `elapsed / travelTime`. Progress is computed client-side from timestamps, so the map animates smoothly without polling; the backend only streams letter created and delivered events over a Flow. Stranger letters show region-level origin only, never a precise location.

## Design concerns

- **Strangers and safety.** Random matching is the highest-risk feature. Mitigations: opt-in pool only, 18+ verification on signup, region-level location only, an authentication pigeon before contact details are revealed, block and report on every letter, and LLM content screening on stranger-bound letters. Cut this feature before anything else if it can't be done safely by Sprint 3.
- **Scheduler correctness.** Letters must send exactly once, on time, across server restarts. Persisted schedule rows, idempotency keys on deliveries, a worker that polls due letters, and unit tests around due-time logic.
- **Letters to the future.** A ten-year delivery depends on the service still existing. Store letters as immutable PDFs in Supabase storage; document an export path so users can retrieve sealed letters themselves.
- **Channel constraints.** iMessage has no API, so those recipients get email or WhatsApp. WhatsApp business templates need Meta approval; start in Week 3. Email is the Sprint 1 proof point because it has no gating.
- **Sealing is permanent.** Once sealed, no edits and no recall. The UI must make this unmistakable before the user commits.
- **Scope.** Two clients, a backend, PDF rendering, three channels, a map, and an agent is a lot. The app stays focused on compose and inbox; every channel is one class behind `DeliveryChannel`; WhatsApp and stranger matching are the first cuts if Sprint 2 slips.
