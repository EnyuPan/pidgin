# GitLab checks and manual AI review

## Required checks

Pushes run `unit-tests`, `lint`, and `formatting`. `reviewer-tests` runs only when
files under `tools/ai-review/` or `gradle/wrapper/`, `gradlew`, `gradlew.bat`, or
`.gitlab-ci.yml` change. Once a branch has an open merge request, its MR pipeline
replaces the duplicate branch pipeline. All included check jobs must succeed.
GitLab compares MR changes against the target branch and branch pushes against
the previous commit; the first push to a new branch runs reviewer tests as well.
See [GitLab's change rules](https://docs.gitlab.com/ci/yaml/#ruleschanges).
Android Lint checks the app for Android correctness issues;
it is not a Kotlin formatting checker. Tests currently run on the JVM; the
`androidTest` emulator/device tests are not part of this pipeline.

A Maintainer must enable **Settings → Merge requests → Merge checks → Pipelines
must succeed**. Leave **Skipped pipelines are considered successful** disabled.
Protect the default branch and disallow direct pushes if every change must pass
through an MR. YAML marks jobs as required, but cannot enable these project settings.

The runner needs a Linux Docker executor (or compatible container executor),
internet access to Google, Maven Central, Gradle, GitLab, and OpenRouter, and enough
memory for Gradle (at least 4 GB recommended). No runner tags are assumed; add your
school runner's tags to `default` if it does not accept untagged jobs.
The JDK 25 image matches the app's Gradle daemon toolchain. Android SDK 37 and
build tools 36.0.0 are installed for app checks. The independent reviewer uses JDK 17.
Android jobs explicitly request a `linux/amd64` container because Google's Linux
SDK tools include x86-64 binaries. This requires GitLab and GitLab Runner 16.7+
with the Docker executor. An ARM64 Docker host must support AMD64 emulation;
a native AMD64 runner is preferable for speed. Using an ARM64 container can make
AAPT2 fail with `failed to open elf at /lib64/ld-linux-x86-64.so.2`, before unit
tests or Android Lint can run. See [GitLab's image platform configuration](https://docs.gitlab.com/ci/yaml/#imagedocker).
There is no deployment job because no deployment destination is configured.

Reports appear in the pipeline's Tests tab and job artifacts. Run checks locally:

```sh
./gradlew :app:testDebugUnitTest :app:lintDebug
./gradlew -p tools/ai-review test
./gradlew ktlintCheck
./gradlew -p tools/ai-review ktlintCheck
```

## Kotlin formatting

ktlint checks Kotlin source and Gradle Kotlin scripts using the shared root
`.editorconfig`. We use the Android Studio code style, four spaces, and allow
uppercase names for `@Composable` functions. The standard EditorConfig settings
(such as indentation and line endings) are understood by JetBrains IDEs and
Neovim 0.9+ (which has built-in EditorConfig support). The `ktlint_*` settings are read by ktlint;
they do not make an editor's built-in formatter identical to ktlint. CI's ktlint check
is the final style check.

To fix formatting before committing:

```sh
./gradlew ktlintFormat
./gradlew -p tools/ai-review ktlintFormat
```

The reviewer is a separate Gradle build, so it needs the second command.
Review and commit the resulting formatting changes. CI runs `ktlintCheck`, which
fails on violations without rewriting files. The plugin also attaches formatting
checks to each project's Gradle `check` task. These are development tools and do
not change the app's UI, domain, or data layers.

### Editor setup

JetBrains IDEs, including Android Studio, read the standard settings in
`.editorconfig` when EditorConfig support is enabled (it is normally enabled by
default). Their built-in reformat action may still differ from ktlint on Kotlin
specific rules. For ktlint formatting and diagnostics inside the IDE, install
the `ktlint` plugin from the JetBrains Marketplace if it is compatible with your
IDE version. You can configure a compatible plugin or IDE's Actions on Save to
format on save; otherwise run `./gradlew ktlintFormat` when needed.

Neovim 0.9+ reads the standard EditorConfig settings without an extra plugin.
It still needs a formatter integration for formatting on save. For example, with
`stevearc/conform.nvim` and the ktlint CLI available on `PATH`, add this to your
Conform setup:

```lua
require("conform").setup({
  formatters_by_ft = {
    kotlin = { "ktlint" },
  },
  format_on_save = {
    timeout_ms = 1000,
  },
})
```

Conform invokes ktlint with formatting enabled, and ktlint reads the root
`.editorconfig`. Use your existing Neovim plugin manager to install Conform and
this example is optional and does not require a shared Neovim setup for the team.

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
masked variables are not a security boundary against someone editing CI or Gradle
code. Fork MR reviews are disabled. Review changes to CI/reviewer code before
pressing Play. Keep keys out of repository files and manual-job variable forms.

## Run a review

1. Open a merge request in this project and open its latest pipeline.
2. Press **Play** on `ai-review`. It can run independently of the checks.
3. Read the bot's summary in the MR and inline comments in Changes.

The job never runs automatically, and does not exist in branch, scheduled, or
standalone web pipelines. Leaving it unplayed, a model finding issues, or an API
failure does not block a successful pipeline. Inline discussions are automatically
resolved to keep AI feedback optional even with **All discussions must be resolved**
enabled. A teammate can reopen one to deliberately require follow-up.

Each click sends the MR's diff and the root `AGENTS.md` and `ARCHITECTURE.md` at the
reviewed source commit to OpenRouter and its selected provider. The prompt lives in
`tools/ai-review/src/main/kotlin/Review.kt`. It focuses on correctness, security,
tests, course requirements, and architecture, and asks for a summary plus at most
ten findings. The reviewer uses Koog for inference, Ktor for GitLab, and coroutines
for asynchronous work. It has no shell/file tools available to the model.

The reviewer is a separate Gradle build under `tools/`; it does not become part of
the Android app. The app's UI → domain → data operation flow is unchanged. Review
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
- The summary includes all findings. Inline comments are attached only to verified
  added/deleted lines, including renamed files. Invalid locations remain in the
  summary. If inline posting fails, the summary is preserved and the optional job
  fails. A failed resolve attempts to delete that inline note; if GitLab is unavailable
  during cleanup, manually resolve any remaining thread.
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
- [Koog prompt executors](https://docs.koog.ai/prompts/prompt-executors/)
