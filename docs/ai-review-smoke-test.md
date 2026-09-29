# AI reviewer smoke test — do not merge

This branch intentionally adds incorrect, unused domain code to exercise the
manual GitLab AI reviewer. Close this merge request after testing; do not merge it.
The sample is not wired into the application.

Open the merge request's latest pipeline and press **Play** on `ai-review`.
The credentials described in [ci-cd.md](ci-cd.md#one-time-review-setup) must already
be configured. Expect a summary and an inline finding in the Kotlin diff.

## Expected finding

`GetArrivedMessagesUseCase` claims to return messages whose delivery time has
passed, but its comparison includes future messages and excludes past messages.
For `nowMillis = 1000`, a message scheduled for `900` should be included and one
scheduled for `1100` should be excluded. The fixture does the opposite.
The reviewer may also flag missing tests for past, present, and future times.

The correct inclusive arrival check would be `deliveryTimeMillis <= nowMillis`.
Leave the defect in place while testing the reviewer.

The sample belongs to the domain layer because deciding whether a letter has
arrived is business logic. It takes values as input and has no dependency on UI,
Room, Ktor, or Supabase. Production message models would live in `domain/model`;
the self-contained sample keeps this temporary review diff small.

Verify that the job posts a summary, attaches its finding to the comparison line,
and resolves the inline discussion automatically. The optional job should not
block the required pipeline checks. Model output can vary between runs.
