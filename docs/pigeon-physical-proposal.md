# Pigeon: Physical Pigeon Product Proposal

**Status:** Draft v1 · **Owner:** [name] · **Date:** September 11, 2026

> A pigeon that carries real letters and gifts across the world to people whose addresses you don't need to know.

This document sets aside the digital-only MVP (see `pigeon-proposal.md`, the CS 346 build) and describes the full product: every component that has to exist for a physical pigeon to fly, the vendors behind each, the phasing to get there, and the trade-offs made along the way. The digital app remains the front door; this is what the front door opens onto.

---

## 1. The product in one flow

1. Sender opens Pigeon and writes a letter (typed, templated, or dictated), or picks a gesture (handwritten card, flowers, gift).
2. Sender chooses a recipient by name, email, or phone. **Sender never enters or sees an address.**
3. If Pigeon already holds the recipient's address (app user or previously captured), it proceeds. If not, Pigeon sends the recipient a one-tap address request: "Someone wants to mail you a letter. Where should it land?"
4. Sender picks timing: as soon as possible, a date, or pigeon speed.
5. Sender pays. Pigeon routes the order to a vendor in the recipient's country.
6. The flight map tracks the real shipment. A digital copy of the letter can land in the recipient's inbox the day the physical one arrives.
7. The physical letter carries a QR code. Scanning it opens a reply flow, which onboards the recipient.

Four taps for the sender. Zero address handling. Real object at the door.

---

## 2. Users and jobs to be done

| User | Job | Today's workaround | Why it fails |
|---|---|---|---|
| Long-distance partner | Make a moment feel physical | International florist websites, Amazon gifting | Needs the address, foreign checkout, no scheduling, no letter |
| Friend abroad | Send a real card for a birthday | Buy card, find post office, international stamp | Nobody does it; a text is sent instead |
| Adult child | Regular letters to a grandparent who doesn't use apps | Phone calls | Nothing tangible; grandparent has no inbox |
| Event host | Send 60 physical invitations | Paperless Post (digital) or print shop plus hand addressing | Hours of work; addresses scattered across chats |
| Pen pal (stranger) | Exchange real letters safely | Slowly (digital only), Postcrossing (addresses exposed) | Either not physical or not private |
| Future self | A letter that arrives in ten years | FutureMe (email) | Not a real object; no guarantee it arrives |

The common thread: people want to send something real and the address, the logistics, and the foreign checkout stop them. Pigeon removes all three.

---

## 3. Components that must exist

### 3.1 Blind address vault

The single most important component. Recipients' addresses are stored by Pigeon and used for fulfillment, never displayed to senders.

- **Capture:** in-app profile field, or an address-request link sent by email/SMS to non-users. The link is single-purpose, expires in 7 days, and explains exactly who is sending and what.
- **Verification:** every address passes through an address-verification API (Lob, Google Address Validation, or Canada Post AddressComplete) before it is accepted. Bad addresses are the number one cause of failed mail.
- **Consent scopes:** a recipient sets per-sender or global permissions: letters only, letters and gifts, nothing. A recipient can revoke at any time, which cancels any unshipped pigeons.
- **Storage:** separate table from profiles, row-level security, encrypted at rest, accessed only by the fulfillment service. Senders receive only country and city.
- **Sender-known addresses:** if the sender already knows the address (their mother's house), they may enter it directly. This is stored under the sender's account as a contact, not surfaced to anyone else.

**Trade-off:** the address request adds a step for first-time recipients and removes surprise for that first letter. Accepted, because the alternative (sender enters a stranger's address) is the thing that makes stranger mail dangerous. After the first capture, every later pigeon is a surprise.

### 3.2 Letter rendering and print pipeline

- Server-side PDF rendering only, with embedded fonts covering Latin, CJK, Arabic, Cyrillic, and emoji.
- Letter formats: single-sheet letter (folded, windowed envelope), postcard, greeting card, and handwritten card (text sent to a handwriting robot).
- Every letter carries: the date written, the sender's chosen name, an optional return region, and a QR reply code.
- Proof preview: the sender sees a rendered proof before paying. Sealed letters cannot be edited after payment, with a 30-minute cooling window.

### 3.3 Fulfillment orchestration

A `GestureProvider` layer that turns "send X to recipient Y" into a vendor order in the recipient's country.

| Gesture | Primary vendor | Backup | Coverage | Unit cost (est.) |
|---|---|---|---|---|
| Postcard | Lob | Click2Mail | 190+ countries | $1.50 to $3 |
| Printed letter | Lob | PostGrid (CA) | 190+ countries | $2 to $5 |
| Handwritten card | Handwrytten | Simply Noted | US/CA origin, ships worldwide | $4 to $8 plus postage |
| Flowers | Bloomex (CA), FTD/Interflora network | Floom (UK) | Country by country | $40 to $90 |
| Gift card | Tremendous or Runa API | Giftbit | 200+ countries, local brands | Face value plus 3 to 5 percent |
| Curated gifts | Own catalogue, fulfilled via Printful or a 3PL | Shopify partner store | Cross-border shipping | Varies |
| Food | Uber Direct / DoorDash Drive (local only, requires a merchant contract) | Gift card fallback | Metro areas only | $15 to $40 |

Orchestration rules:
- Route by recipient country. Every vendor declares a coverage map; the router picks the cheapest vendor that covers the destination.
- Idempotency keys on every order. Retries never duplicate a shipment.
- Vendor failure falls back to the backup vendor, then to a digital copy plus refund.
- Every order records a tracking ID when the vendor provides one. Lob and most couriers do; florists often don't, so flowers show "delivered" on confirmation only.

**Trade-off:** vendor sprawl. Each integration is weeks of work and a contract. Launch with Lob only (letters and postcards). Add one vendor per quarter, always the one with the clearest API and the highest demand.

### 3.4 Payments

- Stripe for card payments, Apple Pay and Google Pay in-app.
- Price shown before sealing: vendor cost plus Pigeon margin plus tax. No surprises after the letter is locked.
- Refund policy: full refund if the vendor fails, none after the vendor accepts the order (the object is being made).
- Payment doubles as the age gate for stranger and gift features.

### 3.5 Scheduling and pigeon speed

- Durable scheduler: every pigeon is a row with a `due_at`. A worker polls due rows and submits vendor orders. Survives deploys and restarts.
- Pigeon speed for physical mail is real transit time, so the map tracks actual shipments. For digital copies, the sender can choose to land the copy on the same day the physical letter is estimated to arrive.
- Future letters (years out) are stored as sealed PDFs with the fulfillment pre-paid into a held balance, so delivery is a funded obligation.

### 3.6 Flight map

- Shows every pigeon in transit as a great-circle arc from origin region to destination region. Position interpolates between vendor scan events (dispatched, in transit, delivered) where tracking exists, and along estimated transit time where it doesn't.
- Public view shows anonymized arcs (city to city) so the map feels alive even for users with no letters in flight.
- Private view shows the sender's own pigeons with real status.

### 3.7 Reply loop and onboarding

- Every physical piece carries a QR code linking to a reply page.
- Non-users can reply with a digital letter for free without installing anything. Replying physically requires an account.
- This is the growth engine: every letter sent is an invitation to the recipient.

### 3.8 Social and stranger layer

- Dovecote map at city or neighbourhood granularity, chosen by the user.
- Profiles: display name, region, mood, interests, languages, "accepting letters from strangers," "accepting gifts from strangers."
- Anonymous physical mail to strangers who accept it: sender pays, recipient sees only a region. Three unanswered letters per sender per recipient, then blocked automatically.
- Block and report on every letter, with the ability to purge any stored address from all senders' contact lists.
- Letter circles: one shared physical letter passed member to member, each adding a page. Pigeon prints the accumulated pages for each hop.

### 3.9 Trust, safety, and moderation

- 18+ enforced by payment method for anything physical or stranger-bound.
- LLM screening on stranger-bound letters for threats and harassment. Letters between known contacts are not screened.
- Vendors already refuse illegal content; Pigeon's screening is the first line, not the only one.
- Abuse response: a small ops process for reports, address purge requests, and vendor disputes. Budget for this as a real cost.

### 3.10 Privacy and compliance

- PIPEDA (Canada), GDPR (EU users), CCPA (California). Data map: letters, addresses, phone numbers, payment tokens, mood.
- Right to deletion vs. sealed letters: deletion removes the letter from the sender's account and any unshipped orders; shipped letters are physical objects and cannot be recalled. This is stated at sealing.
- Address vault access is logged. No employee views addresses outside a support ticket.
- Data residency: Supabase region in Canada to start.

---

## 4. Architecture

```mermaid
flowchart LR
  subgraph Clients
    A[Android app]
    D[Desktop app]
    W[Web reply page via QR]
  end
  subgraph Backend [Ktor services]
    API[REST API]
    LET[Letter service + PDF renderer]
    VAULT[Address vault: capture, verify, consent]
    SCH[Scheduler]
    ORCH[Fulfillment orchestrator]
    ORCH --> GP[GestureProvider interface]
    GP --> LOB[Lob: letters, postcards]
    GP --> HW[Handwrytten: cards]
    GP --> FL[Florist network]
    GP --> GC[Tremendous: gift cards]
    GP --> CAT[Catalogue + 3PL]
    PAY[Payments: Stripe]
    TRACK[Tracking ingest: vendor webhooks]
    SAFE[Screening + reports]
  end
  Clients --> API
  API --> LET & VAULT & SCH & PAY & SAFE
  SCH --> ORCH
  TRACK --> MAP[Flight map events]
  Backend --> S[(Supabase: users, profiles, address_vault RLS, letters, pigeons, orders, tracking, reports)]
  VAULT --> AV[Address verification API]
```

---

## 5. Phasing

| Phase | Timeframe | Ships | Proves |
|---|---|---|---|
| 1. Digital pigeon | CS 346, Fall 2026 | Compose, seal, schedule, email + in-app delivery, flight map, Lob in test mode rendering real mailpiece proofs | The loop works; letters can become print-ready objects |
| 2. First real pigeon | Winter 2027 | Lob live (letters, postcards), blind address vault, Stripe, QR reply, physical-by-default for non-users | People will pay to send a real letter without knowing the address |
| 3. Gestures | Spring 2027 | Handwrytten cards, gift cards via Tremendous, scheduled date-based sends, bulk invitations | Repeat use around dates; higher basket size |
| 4. Gifts and strangers | Summer 2027 | One flower network (Canada first), curated catalogue, dovecote map, anonymous mail, circles | Social layer drives new senders; gifts drive margin |
| 5. Local and food | Later | Uber Direct / DoorDash Drive in select metros, letter circles at scale | Same-day physical pigeon in dense cities |

Each phase is gated on the previous one's metric: Phase 2 needs 100 paid letters; Phase 3 needs 30 percent of senders sending a second pigeon within 60 days; Phase 4 needs abuse reports under 1 percent of stranger letters.

---

## 6. Business model

- Margin on every physical gesture: 20 to 40 percent on letters and cards, 10 to 20 percent on flowers and gifts, 3 to 5 percent on gift cards.
- Digital letters stay free. They are the acquisition funnel and the reply loop.
- Optional subscription later: a monthly letter credit plus premium templates and stationery.
- No ads, ever. Ads in a letter app destroy the reason it exists.

Rough unit economics at Phase 2: a $6 printed international letter costs about $3.50 through Lob, leaving roughly $2 after Stripe fees. Ten thousand letters a month is $20k gross margin, which covers hosting, one part-time ops person, and vendor minimums.

---

## 7. Trade-offs made on purpose

| Decision | Alternative rejected | Why |
|---|---|---|
| Blind addresses always | Sender enters recipient address | Safety for strangers; convenience for everyone; addresses become a network asset |
| Lob first, vendors one at a time | Launch with five gesture types | Each vendor is weeks of integration and a contract; letters alone prove the thesis |
| Physical by default for non-users, digital copy secondary | Email PDF as primary | Email PDFs from unknown senders land in spam; physical avoids the whole problem |
| No WhatsApp or SMS delivery of letters | Multi-channel digital delivery | Opt-in rules kill surprise and MMS can't carry a letter; use those channels only for address requests |
| Letter circles instead of group chats | In-app group chat | Chat is the thing the product replaces |
| Real transit time as pigeon speed | Artificial delay on digital | Physical delay is honest; the map tracks a real object |
| Payment as age gate | ID verification | ID verification is expensive and high-friction; payment is a strong-enough gate for a letter app |
| Screen stranger letters only | Screen everything | Screening private letters between known people violates the sealed-letter promise |
| Sealed means sealed, 30-minute window | Editable until dispatch | Permanence is the point; the window catches typos |
| Own a small catalogue | Amazon integration | No public Amazon gifting API; a small catalogue is controllable and higher margin |

---

## 8. Risks that remain

- **Vendor dependence.** If Lob changes pricing or coverage, letters break. Mitigation: `GestureProvider` abstraction and a backup vendor from Phase 2.
- **Cross-border customs on gifts.** Anything beyond paper triggers duties and delays in many countries. Mitigation: gift cards and local florist networks fulfil in-country; avoid shipping physical goods across borders until Phase 4.
- **Unit economics at low volume.** Vendor minimums and Stripe fees eat margin below a few thousand letters a month. Mitigation: keep fixed costs near zero until Phase 3.
- **A bad actor gets through.** Blind addresses reduce but don't eliminate harm (a threatening letter still arrives). Mitigation: screening, caps, a fast report path, and the willingness to ban and refund.
- **Low frequency.** Even a great letter app is used monthly. Mitigation: date-based scheduling, bulk sends, and the reply loop, which turns one letter into two users.
- **Font and language coverage in print.** A letter in Tamil that renders as boxes is a failed product moment. Mitigation: server-side rendering with a full Noto font set, tested per script before that language is offered.
- **Ten-year promises.** Mitigation: pre-funded delivery, exportable sealed PDFs, and honest language at sealing time.

---

## 9. Open questions

1. Handwritten cards: Handwrytten ships from North America, so a card to Korea takes weeks. Is that acceptable as "pigeon speed," or do we need a regional handwriting partner?
2. Do we let senders attach a photo to a printed letter (Lob supports it) in Phase 2, or hold for Phase 3?
3. What is the first non-Canada country for flowers? Likely wherever early users' partners are, which we'll know from Phase 2 data.
4. Should the digital copy be default-on, or does it undercut the physical arrival moment?
5. Name spelling: still "Pigeon" throughout this document pending the final choice.
