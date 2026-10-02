# Pidgin

Pidgin brings back the letter. Write or speak something that deserves more than a text, seal it as a dated PDF, and send it at pigeon speed to someone you know, to a stranger across the world, or to yourself years from now. Letters reach people through the channels they already use (email, in-app inbox), so the recipient never needs the app. A live flight map shows every pigeon in transit.

## Product vision

Messaging made saying things free, so nothing said means anything. Pidgin is the one place for correspondence that matters: letters to people you love, to strangers, and to your future self, in a form that looks like paper and arrives as an event. The digital pigeon is this term's product. The long-term vision is physical: the same letter, a handwritten card, or a gift delivered anywhere in the world, with Pidgin holding the recipient's address so the sender never needs to know it. See `docs/pigeon-physical-proposal.md`.

## Team
- David Hu-Liu, dhuliu@uwaterloo.ca — Dev.
- Enyu Pan, e7pan@uwaterloo.ca — Dev.
- Francesco Culmone, fculmone@uwaterloo.ca — Dev.
- Priyanshi Ramani, pramani@uwaterloo.ca — Dev.

## Documentation links
- [Running Pidgin locally (desktop, Android emulator, iOS)](docs/running-locally.md)
- [How the app is put together](docs/app-structure.md)
- [Supabase setup](docs/supabase.md)
- [Kotlin formatting commands](docs/ci-cd.md#kotlin-formatting)
- [CI checks and manual AI review setup](docs/ci-cd.md)
- [Project proposal](https://git.uwaterloo.ca/dhuliu/pigeon/-/wikis/Project-Proposal)
- [Meeting minutes](https://git.uwaterloo.ca/dhuliu/pigeon/-/wikis/Meeting-Minutes)

## Tech stack
Kotlin Multiplatform (Android, iOS, desktop) · Compose Multiplatform · Coroutines · Ktor client · Room 3 + SQLite · Supabase · Koin · Koog. See [ARCHITECTURE.md](ARCHITECTURE.md).

## Team contract

- **Work.** Every task is a GitLab issue with one assignee and a milestone. Work happens on a branch named `<issue>-<slug>`, merged to `main` by merge request with one teammate's review. No direct commits to `main` except e.g. quick edits of the README.
- **Definition of done.** Code compiles on Android and Desktop, tests pass in CI, the issue is closed with `Closes #n` in the MR, and any doc affected is updated.
- **Communication.** [Discord/Slack] for daily coordination. Reply within 24 hours on weekdays. Flag blockers as soon as they appear, not at the next meeting.
- **Availability.** Each member lists exam dates and known absences in `docs/availability.md` by Week 3.
- **Conflict.** Disagreements are raised in the team channel first, then at the next sync. If unresolved after one meeting, the team asks the TA. Decisions are recorded in minutes.
- **Contribution.** Each member owns one module but contributes across the codebase. Contribution is visible through issues, MRs, and reviews, and is reviewed at each demo.

## Milestones

| Demo | Week | Features |
|---|---|---|
| Demo 1 | 2 | Proposal, wireframes, GitLab setup |
| Demo 2 | 7 | Auth, compose with templates, date stamp, seal to PDF, schedule by duration or date, in-app inbox, email delivery end to end |
| Demo 3 | 10 | Durable scheduler, pigeon-speed timing from geocoded distance, flight map, letters to future self, profiles and dovecote, contacts by phone, voice pigeon v1, desktop parity |
| Demo 4 | 13 | Voice by email, dictation to draft (LLM), anonymous letters with safety controls, stationery, Lob print proof, release with installers |

## Timeline

```mermaid
gantt
    title Pidgin: CS 346 Fall 2026
    dateFormat  YYYY-MM-DD
    axisFormat  %b %d
    section Milestones
    Demo 1 Proposal        :milestone, 2026-09-25, 0d
    Demo 2                 :milestone, 2026-10-23, 0d
    Demo 3                 :milestone, 2026-11-13, 0d
    Demo 4                 :milestone, 2026-12-04, 0d
    section Disruptions
        Reading week           :crit, 2026-10-10, 2026-10-18
    section Sprint 1
        Scaffold, server (Francesco) :2026-09-21, 2026-09-27
        Rudimentary UI (David)   :2026-09-21, 2026-10-11
        Storage with SQLite, Supabase (Francesco):2026-09-21, 2026-10-11
        Composition and templates (Enyu)      :2026-09-27, 2026-10-18
        Profiles and authentications (Priyanshi)   :2026-10-04, 2026-10-25
        Inbox, desk (Enyu)   :2026-10-18, 2026-10-25
    section Sprint 2
        Set up geocoding/map (David)   :2026-10-18, 2026-11-01
        Letter sending, scheduler (Enyu) :2026-11-01, 2026-11-15
        Integrate map with scheduler/contacts (David) :2026-11-01, 2026-11-15
        Contacts, friend requests (Priyanshi) :2026-10-25, 2026-11-15
    section Sprint 3
        Voice memos (David)       :2026-11-15, 2026-11-22
        Anonymous letters/strange pen pals (Enyu)   :2026-11-15, 2026-11-29
        Contacts from external sources - loading from phone, etc. :2026-11-15, 2026-11-29
        Stationery, polish, release (Priyanshi)    :2026-11-29, 2026-12-03
```


## Getting started

To make it easy for you to get started with GitLab, here's a list of recommended next steps.

Already a pro? Just edit this README.md and make it your own. Want to make it easy? [Use the template at the bottom](#editing-this-readme)!

## Add your files

* [Create](https://docs.gitlab.com/user/project/repository/web_editor/#create-a-file) or [upload](https://docs.gitlab.com/user/project/repository/web_editor/#upload-a-file) files
* [Add files using the command line](https://docs.gitlab.com/topics/git/add_files/#add-files-to-a-git-repository) or push an existing Git repository with the following command:

```
cd existing_repo
git remote add origin https://git.uwaterloo.ca/dhuliu/pigeon.git
git branch -M main
git push -uf origin main
```

## Integrate with your tools

* [Set up project integrations](https://git.uwaterloo.ca/dhuliu/pigeon/-/settings/integrations)

## Collaborate with your team

* [Invite team members and collaborators](https://docs.gitlab.com/user/project/members/)
* [Create a new merge request](https://docs.gitlab.com/user/project/merge_requests/creating_merge_requests/)
* [Automatically close issues from merge requests](https://docs.gitlab.com/user/project/issues/managing_issues/#closing-issues-automatically)
* [Enable merge request approvals](https://docs.gitlab.com/user/project/merge_requests/approvals/)
* [Set auto-merge](https://docs.gitlab.com/user/project/merge_requests/auto_merge/)

## Test and Deploy

Use the built-in continuous integration in GitLab.

* [Get started with GitLab CI/CD](https://docs.gitlab.com/ci/quick_start/)
* [Analyze your code for known vulnerabilities with Static Application Security Testing (SAST)](https://docs.gitlab.com/user/application_security/sast/)
* [Deploy to Kubernetes, Amazon EC2, or Amazon ECS using Auto Deploy](https://docs.gitlab.com/topics/autodevops/requirements/)
* [Use pull-based deployments for improved Kubernetes management](https://docs.gitlab.com/user/clusters/agent/)
* [Set up protected environments](https://docs.gitlab.com/ci/environments/protected_environments/)

***
