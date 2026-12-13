# Proposed vs. final features

## Final product vs. original vision

We had to drop certain ideas that we had at the beginning of the terms. Dropped features for which we created work items can be found in the under **Shelved** on the [Issue Board](https://git.uwaterloo.ca/dhuliu/pigeon/-/boards).

The biggest change since our project proposal is that we planned to have letters delivered outside the app, through email, Instagram, iMessage, etc., so that recipients would not need to download Pidgin. But we thought this was too risky since each external app would have its own API to be managed.

Other notable features that did not make it include:

- Voice dictation (voice-to-text in letters)
  * We considered using a Gemini 2.5 Flash API to achieve this, but there were difficulties with API keys, and we decided that most keyboards already came with voice-to-text and our app didn't need to implement one.
- Contacts from external sources such as your phone's contact list, other social media platforms, etc.
- Temporary profile statuses.
- Push notifications
  * We considered sending notifications from Supabase when the app was not open, but it turned out too difficult to implement.
- Loading contacts from external sources
  * Shelved since there wasn't enough time.
- Targeting a specific profile tag for skywriting
  * We thought it would create difficulties with database policies to select arbitrary users by profile tag; it was mentioned in the check-in that we could give letters this access instead, but we did not have time to finish this.
- Skywriting extras: replies (#42), moderation (#43), North America base map and city search (#25).

## Whether we kept the right features

We did manage to deliver most of our core features (time-delayed letter writing and Sky map), though we dropped the idea of integrating with external apps, which was also part of our original discussions, and pivoted away from it during the term to focus on the app itself.

# Use of GenAI

See [docs/ai-usage.md](https://git.uwaterloo.ca/dhuliu/pigeon/-/blob/main/docs/ai-usage.md) for details. We did use AI extensively to implement the features and write tests, though we wrote [`ARCHITECTURE.md`](https://git.uwaterloo.ca/dhuliu/pigeon/-/blob/main/ARCHITECTURE.md) ourselves and ensured that the AI adhered to the project architecture. We used mostly Claude Code, sometimes Codex, GitHub Copilot or Junie.

**Why.** Most of us were new to Kotlin Multiplatform, Compose, Ktor and Koog. AI let us build in an unfamiliar stack at the pace a one-term project needs. Details per person are in [docs/ai-usage.md](https://git.uwaterloo.ca/dhuliu/pigeon/-/blob/main/docs/ai-usage.md).

We found AI valuable for implementing our ideas in Kotlin, Compose, and Ktor, etc. with which we may not have been familiar before. We also found it very useful for writing unit tests. Each of us did ensure to describe our ideas (e.g. how a feature is supposed to interact with UI or the data layer, at least on an overview level) in detail in our prompts. We also found it valuable for design decisions, such as how friendship relationships would usually be stored in a database table. We were assisted by AI for some difficult tasks such as the specific calculation of distance across the globe given the start and end coordinates, though the idea came from ourselves.

We used AI less in setting up the CI/CD, maintaining the Supabase store, and merge request reviews.

# Teamwork

## Best practices

- Each task should be a GitLab issue with an assigned demo milestone, and marked as a _Risky feature_ if applicable.
- We made sure to tell each other about any new tasks we were adding.
- Work on these tasks should be done in feature branches and merged with MRs.
- We used shared formatting and CI checks.
- Our followed our written architecture document for all built features.

## Adapting

We met in person more frequently near the start of the term (especially before Demo 2) and less towards the end of the term, possibly because we had gotten accustomed to communicating asynchronously on Discord and working on our features separately.

We made sure to notify each other when our MRs were ready and merge when approved. When multiple members worked on the same files and there were likely to be merge conflicts, we made sure to coordinate who would merge first and who would rebase and resolve conflicts. We had a good idea by the end of the term of the roles of each member, such as Francesco handling the release packaging and David handling the risky features.

For our next project, we might want to indicate our availability times more clearly and alert each other earlier in advance about unexpected circumstances. We would also prepare what to ask during check-ins and take more detailed notes about next steps for each week.

# Technical/design challenges

The technically difficult features include:
- Skywriting and the route calculation for the pigeons: drawing a live world map for both Android and desktop and placing each pigeon at the right point on its route were difficult.
- In-app notification using a lifecycle
* We dropped out-of-app push notifications but managed to have fairly reliable in-app notifications for letters and friend requests.
- Storing audio for voice memos in the database

We are happy for making the delay feel real. The flight time comes from the actual distance between home cities at 80 km/h.

One design challenge we had was how to handle long-term scheduled letters: one of our user stories was "writing a letter to your future self", which involves scheduling a letter to arrive in e.g. a month or a year. But such a letter would also need to be displayed as a pigeon flying on the sky map, and it might seem strange for a pigeon to take a year to finish a short route. At one point we considered having separate "flight time" and "landing time", so that the pigeon would always fly at 80 km/h, but a letter scheduled for a year in the future would sit at the destination until the "landing time" to be ready. We discussed this during the review of !34. But we thought it was potentially confusing for the user, so we chose the more straightforward approach and made the pigeon reflect the actual delay.
