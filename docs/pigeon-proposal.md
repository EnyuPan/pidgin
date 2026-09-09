# Pigeon: Project Proposal (Demo 1)

**Team:** [names] · **GitLab:** [url] · **CS 346 F26**

## Users

**Sender (primary user):** Someone in a long-distance or busy relationship who wants to show attentiveness but keeps missing the small moments. Gen Z / millennial, comfortable with delivery apps and shared calendars.

**Recipient (paired partner):** Their partner, who opts in and controls exactly what is shared (cycle, mood, location) and what kinds of gestures they'd welcome.

## Problem

Distance turns small acts of care into logistics. The sender knows their partner had a rough day, or is on day two of their period, or is stuck home in the rain, but by the time they notice, the moment has passed. Existing apps (Selin, VibeCheck, Flo for Partners) send a reminder and stop there. The sender still has to open three other apps to act on it.

**Pigeon closes the loop:** consented partner signals (cycle phase, mood, location, calendar) trigger a scheduled, real-world gesture, such as a food delivery, a mailed letter, or a small gift, without the sender tapping anything.

## Core user stories (top 10, each to be a GitLab issue)

1. As a sender, I can invite my partner by phone number so we pair two accounts.
2. As a recipient, I can choose what I share (cycle, mood, location, calendar), each toggle independently, and revoke at any time.
3. As a recipient, I can log period start/end and mood so the app predicts my cycle phase.
4. As a recipient, I can link my own tracker (Flo, Apple Health) instead of logging manually. *(stretch)*
5. As a sender, I can see my partner's current phase and mood in a simple daily view with a suggested gesture.
6. As a sender, I can create "rules": *when* [phase = period day 1-2 AND mood = low] *then* [order comfort food to home address].
7. As a sender, I get a push notification before a rule fires and can cancel within a grace window.
8. As a sender, the app writes a short personalized note (LLM) to attach to any gesture, which I can edit.
9. As a sender, I can view a history of every gesture sent, its trigger, and its cost.
10. As a recipient, I get a notification when something is on its way, with who sent it and why.

## Features by sprint

| Sprint | Demo | Scope |
|---|---|---|
| 1 | Demo 2 (Wk 7) | Pairing, consent toggles, cycle logging + prediction, desktop dashboard shell |
| 2 | Demo 3 (Wk 10) | Rule engine (background scheduler), notifications, LLM note generation |
| 3 | Demo 4 (Wk 13) | One real delivery integration, gesture history, mood/location triggers |

## Architecture

Kotlin Multiplatform, Compose Multiplatform UI (Android + Desktop JVM). MVVM with a shared domain layer; platform code only for location and push.

```mermaid
flowchart LR
  subgraph Clients
    A[Android app: recipient + sender]
    D[Desktop app: sender dashboard]
  end
  subgraph Shared KMP module
    UI[Compose UI] --> VM[ViewModels]
    VM --> UC[Use cases / rule engine]
    UC --> R[Repositories]
  end
  R -->|Ktor| S[(Supabase: auth, users, pairs, cycle logs, rules, gestures)]
  UC -->|Koog| L[LLM: gesture picker + note writer]
  UC -->|Ktor| X[Delivery API: DoorDash Drive / Lob]
  A --> UI
  D --> UI
```

**Course requirements met:** Android + Desktop (1, 2) · Supabase (3) · LLM via Koog and delivery web API (4) · Kotlin, Gradle, Compose Multiplatform, coroutines/Flows for the scheduler, Ktor, kotlin-test/JUnit.

## Design concerns

- **Consent and privacy.** Cycle and location data are sensitive. Two-account pairing with per-signal toggles, revocation, and row-level security in Supabase. Sender never sees raw location, only coarse state ("home", "out"). No tracking of third parties.
- **Real fulfillment is risky in a term.** Delivery calls sit behind a `GestureProvider` interface. Sprint 1-2 use a mock provider; Sprint 3 wires one real API. Demo works even if the vendor sandbox is down.
- **Scheduler correctness.** Rules must fire once, not on every poll. Idempotency keys on gestures; unit tests around the rule evaluator.
- **Cycle prediction accuracy.** Simple average-cycle model first. Treat predictions as suggestions, never as fact, in the UI.
