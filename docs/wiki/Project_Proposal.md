# Project Proposal: Pidgin

## Vision Statement

Pidgin is a messaging app for people who long for slow-paced, genuine **connection** in a world of brainrot and reduced attention spans, which integrates with email, messages, etc. Unlike other social media platforms, it recreates that **sentimentality** of carefully crafting a letter and waiting for it to arrive.

> The name comes from "pigeon," as in the carrier pigeons used to deliver letters. In the app, the user should be able to set letters to arrive at real pigeon speed. The name is spelled differently because there is already a messaging app called Pigeon. (In reality, _pidgin_ is a word that refers to languages formed by the connection and mixing of different cultures. There's probably a vague enough connection there to what we are doing!)

## Users

- Close friends, family members, or partners who want to keep up with each other's detailed statuses
- People who want to share notes of little things they intellectually/creatively come across
- Strange pen pals (people who address letters to others, like sending a message in a bottle into the unknown)
- People who want to write letters to themselves in the future (for encouragement, reminders, etc.)

User Persona:

**Priya, 24, the close connection.** Nurse in Halifax, boyfriend doing his master's in Seoul. They text all day and it feels like nothing. She wants to send him something that took effort and that he'll keep, and she wants to know the moment it lands. She'll never learn a complicated app; she has ten minutes on a break.

**Marcus, 31, the collector.** Architecture grad in Toronto. Reads constantly, screenshots things, and forwards them to two friends who never open them because they arrive as links in a group chat. He wants a way to send one idea at a time, with a few sentences on why it mattered, so it gets read like a note, not scrolled past. He'd rather speak it than type it.

**Ines, 19, the pen pal.** First-year at Waterloo, far from home in Lisbon, lonely in a way that's hard to admit. She wants to write to someone she's never met, about real things, without giving out her number or address, and to reply on her own time. She needs to feel safe enough to be honest.

**Jordan, 27, the future self.** Just started a job they're not sure about. Wants to write down what they hope will be true in a year and have it show up, unprompted, on the anniversary. Doesn't want a journal they'll never reopen; wants a letter that comes back.

User Stories:

**Priya (close connections)**

1. As Priya, I can sign up with my phone number and see which of my contacts already use Pidgin, so I know who I can write to. → Auth (#4), contacts sync (new, Sprint 2)
2. As Priya, I can write a letter on paper that looks like paper, and the date is stamped on it for me. → Compose screen (#6), date stamp in renderer (#11)
3. As Priya, I can seal a letter so it becomes a PDF that can't be changed, with a short window to change my mind. → Seal endpoint (#12)
4. As Priya, I can choose when it lands: real pigeon speed based on distance, a specific date, or right away. → Schedule model (#15), geocoding + pigeon speed (Sprint 2)
5. As Priya, I can send to someone who doesn't have Pidgin and it arrives in their email as a proper letter. → EmailChannel (#14)
6. As Priya, I can watch my letter fly on a map and get told when it lands. → Flight map (Sprint 2), delivery notifications (#16)

**Marcus (notes on little things)**\
7. As Marcus, I can record a voice memo and send it as a letter that lands at pigeon speed. → Voice pigeon (Sprint 2/3)\
8. As Marcus, I can have my voice memo turned into a written draft I can edit before sealing. → Dictation to draft via LLM (Sprint 3)\
9. As Marcus, I can start from a template that gives me a first line so I'm not staring at a blank page. → Template seed data (#7)\
10. As Marcus, I can keep every letter I've sent and received in one place and reread them. → Inbox + history (#8)

**Ines (pen pals)**\
11. As Ines, I have a profile with my region, what I'm feeling this week, and what kinds of letters I'd like, and my address and phone are never shown. → Profiles with split contact table (Sprint 2)\
12. As Ines, I can browse a map of people who accept letters from strangers and send one anonymously. → Dovecote map, anonymous send (Sprint 3)\
13. As Ines, when I receive an anonymous letter I can reply, block, or report, and nobody can send me more than three unanswered letters. → Safety controls (Sprint 3)\
14. As Ines, if we both agree, we can exchange details so we could mail each other for real one day. → Authentication pigeon + mutual reveal (Sprint 3)

**Jordan (future self)**\
15. As Jordan, I can write a letter to myself and set it to arrive months or years from now. → Schedule model (#15), future-self flow (Sprint 2)\
16. As Jordan, I can make it repeat, so a letter to next-year me arrives every year on the same day. → Repeat option on scheduler (Sprint 2)\
17. As Jordan, when the old letter lands, I read it before I'm asked to write the next one. → Landed screen + write-back flow (Sprint 2)

**Everyone**\
18. As any user, the app works the same on my phone and my laptop. → Desktop parity (Sprint 2)

## Features / Requirements

### The map (consumes data from an external source such as Google Maps API)

The user can open a map interface that shows:

- Other Pidgin users and their statuses (only generic statuses for strangers; more detailed statuses for friends who have agreed to share). They show up as "dovecotes" on the map.
- Pigeons currently travelling (including your own pigeons); origin, destination, and duration are shown
- Pigeons can have different appearances; we might add the option for users to collect different pigeons, or limit the number of pigeons that can be sent at a time.

### Friend system & statuses

This is for people who want to keep up with each other closely.

Friends can view each other's status page, on which they share their mood, health, how their work/studies are going, upcoming engagements (e.g. important interviews), etc. You can control which statuses are shared.

Statuses are set to expire after a certain amount of time to ensure that outdated statuses don't stay around too long if the user forgets to update them.

You can discover other users on the map and send friend requests. Friend requests are sent as "authentication pigeons." Both users need to send one, and then they are added as friends.

### Message composition

There are two kinds of messages you can send: letters and voice memos. (More will be introduced later)

- Letters come with formatting templates (boilerplate). This ensures that the letters actually exchanged in the app are actually serious, as we claim them to be.
  - We might add hand-drawn cards as a variant of letters.
- Voice memos are recorded and can only be played back once after being received.

You can schedule messages to be sent and to arrive at specific speeds:

- Send now, at a scheduled time, or triggered by the other user's statuses (e.g., when their mood is down; only for friends)
- Send at pigeon speed, mail speed, speed of sound (like a shout), etc.
- Send to email, messages, etc (see below). This integrates with other apps. Emails sent through Pidgin will come with preset backgrounds and design to distinguish themselves.

You can send messages to either friends or strangers, or even to yourself.

- For sending to strangers, you are given a map showing users in the vicinity (represented by dovecotes). You can filter them by attributes like age, gender, occupation, interests, preferences for messages, etc.

Messages cannot be edited once "sealed." This is to uphold the "finality" of sealing a letter in an envelope or bottle. This should be evident on the UI.

## External Integration

You can send your messages through;

- Gmail
- Discord
- If time permits: Instagram, iMessage, etc.

Users who are added as friends have these contacts displayed.

## Low-fidelity sketches

https://drive.google.com/file/d/1zA1Y5_OmXtiUwelzPjnYRa-P1CuEpWnL/view?usp=sharing
