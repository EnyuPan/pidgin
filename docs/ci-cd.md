# GitLab checks and manual AI review

## Optional checks

Pushes and merge requests run `build-and-test` and `formatting`.
The first builds JVM code and runs JVM tests, without building Android. The
second checks Kotlin formatting with ktlint 1.7.1. After these checks,
`android-build` runs automatically when Android code, shared Android/common
code or resources, module configuration, dependencies, wrappers, or CI files
change. Otherwise it appears as an optional manual job: press Play before
merging when an Android build is useful. Android emulator tests are not part of CI.
MacBook jobs have the same names with a `-macbook` suffix.
For MR pipelines, change detection covers the full diff against the target
branch; Android checks continue to run while that diff includes matching files.
JUnit reports appear in the pipeline Tests tab and job artifacts.
All CI jobs are advisory: build, test, and formatting failures remain visible
but do not block merging. The manual `ai-review` job is also optional.

The runner needs internet access and a Linux AMD64 Docker executor (or AMD64
emulation on ARM). CI uses JDK 25; the Kotlin wrapper downloads its pinned
Toolchain and provisions the Android SDK. No deployment job is configured.

**Settings → Merge requests → Merge checks → Pipelines must succeed** is
disabled so failed, pending, or missing pipelines do not prevent merging.
Branch protections and review requirements are managed separately.

Run the same checks locally:

```sh
./kotlin build -p jvm
./kotlin test -p jvm
bash ci/ktlint.sh
# Android check when needed:
./kotlin build -m androidApp
```

## MacBook runner routing

Pipelines triggered by `fculmone` use the dedicated `macbook` runner through
job rules in `ci/macbook.yml`. Other users keep the existing untagged
runner selection. This uses the user who triggers the pipeline, not the commit
author. The MacBook must be awake with Docker and GitLab Runner running; jobs
wait if it is offline, with no automatic fallback to the Windows runners.

MacBook build and formatting jobs use the local image
`pidgin-ci-macbook:0.13.0-ktlint1.7.1-v1` with `pull_policy: never`. It contains
curl, unzip, Kotlin CLI 0.13.0 and its runtime, and ktlint 1.7.1, so jobs do not
install these again. To rebuild it after changing the wrapper or tooling:

```sh
docker build --platform linux/amd64 -f ci/Dockerfile.macbook \
  -t pidgin-ci-macbook:0.13.0-ktlint1.7.1-v1 .
```

The MacBook runner's local `config.toml` mounts named Docker volumes
`pidgin-macbook-kotlin-cache:/root/.cache`,
`pidgin-macbook-maven-cache:/root/.m2`, and
`pidgin-macbook-gradle-cache:/root/.gradle`, alongside `/cache`.
Docker initializes the first cache volume with the image's preloaded toolchain.
Android SDK and project dependencies download once as needed and persist even
when a job fails. New versions still require downloads; deleting these volumes
clears the caches. The optional Python review job retains its own image.
Its `[runners.docker]` settings use `pull_policy = "if-not-present"` and
`allowed_pull_policies = ["always", "if-not-present", "never"]` so jobs can
use the local image and reuse already downloaded helper images.

Android build jobs run `ci/accept-android-license.sh` before the Kotlin build to record
the authorized Android SDK license acceptance. `ANDROID_HOME` points to
`.android-sdk` for ordinary runners and `/root/.cache/pidgin/android-sdk` on the
MacBook, so its installed SDK and licenses persist in the existing cache volume.

## Kotlin formatting

The small `ci/ktlint.sh` script downloads a pinned ktlint JAR into `.tools/` and
runs it against the three app modules. It needs Java 17+ and curl. This replaces
the old Gradle formatting tasks and uses the same `.editorconfig` rules.

```sh
bash ci/ktlint.sh --format
bash ci/ktlint.sh
```

Review the formatting edits before committing. JetBrains IDEs read
`.editorconfig`; their built-in formatter may differ from ktlint, so the script
is the shared formatting check. Windows contributors can run it in Git Bash
with Java and curl available.

## One-time review setup

In **Settings → CI/CD → Variables**, add these variables with environment scope
**ai-review** (type that scope explicitly). Disable variable reference expansion.
This keeps the credentials out of the ordinary test/lint jobs.

| Variable              | Value                                                              | Visibility        |
| --------------------- | ------------------------------------------------------------------ | ----------------- |
| `OPENROUTER_API_KEY`  | Your team's OpenRouter key                                         | Masked and hidden |
| `OPENROUTER_MODEL`    | An OpenRouter text/chat model ID, for example `openai/gpt-4o`      | Visible           |
| `GITLAB_REVIEW_TOKEN` | GitLab token with `api` scope and Developer access to this project | Masked and hidden |

Use a project access token where your GitLab instance permits it, or a dedicated
bot user's personal access token. A personal token posts as its owner. The regular
`CI_JOB_TOKEN` cannot create these review comments. Set an expiration and rotate
tokens when teammates leave. Teammates press Play without needing the raw keys.

For ordinary feature branches, the variables need **Protect variable** unchecked;
protected variables are usually unavailable in unprotected MR pipelines. Only give
trusted teammates permission to push branches/run pipelines in this project:
masked variables are not a security boundary against someone editing CI or build
code. Fork MR reviews are disabled. Review changes to CI/reviewer code before
pressing Play. Keep keys out of repository files and manual-job variable forms.

## Run a review

1. Open a merge request in this project and open its latest pipeline.
2. Press **Play** on `ai-review`. It can run independently of the checks.
3. Read the bot's summary in the MR and inline comments in Changes.

The job never runs automatically, and does not exist in branch, scheduled, or
standalone web pipelines. Leaving it unplayed, a model finding issues, or an API
failure does not block a successful pipeline. Inline discussions stay open for teammates
to address and resolve. If **All discussions must be resolved** is enabled, these
threads must be resolved before merging.

Each click sends the MR's diff and the root `AGENTS.md` and `ARCHITECTURE.md` at the
reviewed source commit to OpenRouter and its selected provider. The prompt lives in
`tools/ai-review/review.py`. It focuses on correctness, security,
meaningful tests, and existing architecture boundaries. It prefers zero to three
findings, with a hard maximum of five. Summaries and finding bodies are each limited
to 600 characters; architecture explanations appear only for actual boundary mistakes. The reviewer uses Python’s standard library to call OpenRouter and
GitLab directly. It makes one model request with no agent loop or shell/file tools.

The reviewer is a standalone Python script under `tools/`, running in a Python CI
container with no installed packages. Course technology requirements apply to the
application, not CI tooling. It does not become part of the Android app. The app's UI → domain → data operation flow is unchanged. Review
criteria explain that UI calls domain use cases and data implements domain repository
interfaces, so students can understand why a boundary violation matters.

## Limits and failures

- Choose a model with enough context for up to 120,000 characters of review input
  and support for following JSON instructions. The model ID is configurable without
  a code change. Invalid JSON fails the optional job before any comments are posted.
- Oversized or uncollected GitLab diffs are rejected rather than silently reviewed
  in part. Binary contents and unchanged source files are not supplied.
- The pipeline must match the latest open MR source commit. If the MR changes while
  inference runs, no comments are posted; use its new pipeline.
- The MR summary contains only a short assessment and the number of inline comments
  successfully posted. Finding details appear only inline, on verified added/deleted
  lines, including renamed files. Invalid locations fail before posting any comments.
  Inline comments are posted before the summary so its count reflects successful posts.
  If posting fails, the optional job fails and any comments already posted remain open.
- Jobs for the same MR are serialized. Clicking Retry intentionally produces a fresh
  review and additional comments; there is no automatic paid retry.
- Logs omit model output and API response details to avoid exposing secrets. For a
  failed job, check variable scope, token permissions/expiry, model access/credit,
  MR freshness and diff limits. No credentials are needed by reviewer unit tests.

## References

- [GitLab manual jobs and optional failures](https://docs.gitlab.com/ci/jobs/job_control/)
- [GitLab merge checks](https://docs.gitlab.com/user/project/merge_requests/auto_merge/)
- [GitLab discussions API and diff positions](https://docs.gitlab.com/api/discussions/)
- [GitLab merge request diff versions](https://docs.gitlab.com/api/merge_requests/)
- [OpenRouter API](https://openrouter.ai/docs/quickstart)
