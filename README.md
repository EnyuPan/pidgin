# Pigeon

Pigeon brings back the letter. Write or speak something that deserves more than a text, seal it as a dated PDF, and send it at pigeon speed to someone you know, to a stranger across the world, or to yourself years from now. Letters reach people through the channels they already use (email, in-app inbox), so the recipient never needs the app. A live flight map shows every pigeon in transit.

## Product vision

Messaging made saying things free, so nothing said means anything. Pigeon is the one place for correspondence that matters: letters to people you love, to strangers, and to your future self, in a form that looks like paper and arrives as an event. The digital pigeon is this term's product. The long-term vision is physical: the same letter, a handwritten card, or a gift delivered anywhere in the world, with Pigeon holding the recipient's address so the sender never needs to know it. See `docs/pigeon-physical-proposal.md`.


## Team
- David Hu-Liu, dhuliu@uwaterloo.ca — Dev.
- Enyu Pan, e7pan@uwaterloo.ca — Dev.
- Francesco Culmone, fculmone@uwaterloo.ca — role
- [Name], [email] — role

## Team contract
[Link or paste from the Form a Team step]

## Docs
- [Project proposal](https://git.uwaterloo.ca/dhuliu/pigeon/-/wikis/Project-Proposal)
- [Project proposal](docs/Pidgin-proposal-v2.md)
- Meeting minutes: `docs/minutes/`

## Tech stack
Kotlin Multiplatform · Compose Multiplatform (Android + Desktop) · Ktor client and server · Supabase · Koog · MapLibre / OpenStreetMap

## Team contract

- **Meetings.** Team sync twice a week: [day/time] and [day/time], plus the Friday check-in. Minutes go in `docs/minutes/` the same day.
- **Work.** Every task is a GitLab issue with one assignee and a milestone. Work happens on a branch named `<issue>-<slug>`, merged to `main` by merge request with one teammate's review. No direct commits to `main`.
- **Definition of done.** Code compiles on Android and Desktop, tests pass in CI, the issue is closed with `Closes #n` in the MR, and any doc affected is updated.
- **Communication.** [Discord/Slack] for daily coordination. Reply within 24 hours on weekdays. Flag blockers as soon as they appear, not at the next meeting.
- **Availability.** Each member lists exam dates and known absences in `docs/availability.md` by Week 3.
- **Conflict.** Disagreements are raised in the team channel first, then at the next sync. If unresolved after one meeting, the team asks the TA. Decisions are recorded in minutes.
- **Contribution.** Each member owns one module but contributes across the codebase. Contribution is visible through issues, MRs, and reviews, and is reviewed at each demo.

## Documentation

- [Project proposal (Markdown)](docs/pigeon-proposal.pdf) · [PDF](docs/pigeon-proposal.pdf)
- [Wireframes](docs/pigeon-wireframes.html) (download and open locally) · [Screenshots](docs/wireframes/)
- [Physical Pigeon vision](docs/pigeon-physical-proposal.md)
- Meeting minutes: `docs/minutes/`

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
    title Pigeon: CS 346 Fall 2026
    dateFormat  YYYY-MM-DD
    axisFormat  %b %d
    section Milestones
    Demo 1 Proposal        :milestone, 2026-09-18, 0d
    Demo 2                 :milestone, 2026-10-23, 0d
    Demo 3                 :milestone, 2026-11-13, 0d
    Demo 4                 :milestone, 2026-12-04, 0d
    section Disruptions
    Reading week (verify)  :crit, 2026-10-10, 2026-10-18
    section Sprint 1
    Scaffold, CI, Supabase, server :2026-09-21, 2026-09-27
    Auth, compose, templates       :2026-09-28, 2026-10-04
    PDF render, seal, channels     :2026-10-05, 2026-10-09
    Scheduler, inbox, desk, bugs   :2026-10-19, 2026-10-22
    section Sprint 2
    Geocoding, pigeon speed, map   :2026-10-26, 2026-11-01
    Future self, profiles, contacts:2026-11-02, 2026-11-08
    Voice v1, desktop parity       :2026-11-09, 2026-11-12
    section Sprint 3
    Voice by email, dictation      :2026-11-16, 2026-11-22
    Anonymous letters, Lob proof   :2026-11-23, 2026-11-29
    Stationery, polish, release    :2026-11-30, 2026-12-03
```

Reading week dates are marked to be verified against the registrar.

## Tech stack

Kotlin Multiplatform · Compose Multiplatform (Android + Desktop) · Ktor client and server · Supabase · Koog · MapLibre / OpenStreetMap

## Releases

Releases are tagged and linked here from Demo 2 onward.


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

# Editing this README

When you're ready to make this README your own, just edit this file and use the handy template below (or feel free to structure it however you want - this is just a starting point!). Thanks to [makeareadme.com](https://www.makeareadme.com/) for this template.

## Suggestions for a good README

Every project is different, so consider which of these sections apply to yours. The sections used in the template are suggestions for most open source projects. Also keep in mind that while a README can be too long and detailed, too long is better than too short. If you think your README is too long, consider utilizing another form of documentation rather than cutting out information.

## Name
Choose a self-explaining name for your project.

## Description
Let people know what your project can do specifically. Provide context and add a link to any reference visitors might be unfamiliar with. A list of Features or a Background subsection can also be added here. If there are alternatives to your project, this is a good place to list differentiating factors.

## Badges
On some READMEs, you may see small images that convey metadata, such as whether or not all the tests are passing for the project. You can use Shields to add some to your README. Many services also have instructions for adding a badge.

## Visuals
Depending on what you are making, it can be a good idea to include screenshots or even a video (you'll frequently see GIFs rather than actual videos). Tools like ttygif can help, but check out Asciinema for a more sophisticated method.

## Installation
Within a particular ecosystem, there may be a common way of installing things, such as using Yarn, NuGet, or Homebrew. However, consider the possibility that whoever is reading your README is a novice and would like more guidance. Listing specific steps helps remove ambiguity and gets people to using your project as quickly as possible. If it only runs in a specific context like a particular programming language version or operating system or has dependencies that have to be installed manually, also add a Requirements subsection.

## Usage
Use examples liberally, and show the expected output if you can. It's helpful to have inline the smallest example of usage that you can demonstrate, while providing links to more sophisticated examples if they are too long to reasonably include in the README.

## Support
Tell people where they can go to for help. It can be any combination of an issue tracker, a chat room, an email address, etc.

## Roadmap
If you have ideas for releases in the future, it is a good idea to list them in the README.

## Contributing
State if you are open to contributions and what your requirements are for accepting them.

For people who want to make changes to your project, it's helpful to have some documentation on how to get started. Perhaps there is a script that they should run or some environment variables that they need to set. Make these steps explicit. These instructions could also be useful to your future self.

You can also document commands to lint the code or run tests. These steps help to ensure high code quality and reduce the likelihood that the changes inadvertently break something. Having instructions for running tests is especially helpful if it requires external setup, such as starting a Selenium server for testing in a browser.

## Authors and acknowledgment
Show your appreciation to those who have contributed to the project.

## License
For open source projects, say how it is licensed.

## Project status
If you have run out of energy or time for your project, put a note at the top of the README saying that development has slowed down or stopped completely. Someone may choose to fork your project or volunteer to step in as a maintainer or owner, allowing your project to keep going. You can also make an explicit request for maintainers.
