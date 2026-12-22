# Agent Instructions

**Contents:** [Project](#project) · [Key utilities](#key-utilities-do-not-re-implement) · [Key architecture facts](#key-architecture-facts) · [Workflow](#workflow) · [Engineering rules](#engineering-rules) · [Testing](#testing) · [Git](#git) · [Branches & releases](#branches--releases) · [Security](#security)

<!-- ===== PROJECT (fill in, delete unused lines) ===== -->
## Project

- **Name:** MetaDataViewer (AI Metadata Viewer & Extractor)
- **Purpose:** JavaFX desktop app that extracts, views, and scrubs AI image-generation metadata (ComfyUI, SwarmUI, A1111, Forge, InvokeAI, NovelAI, SD-Matrix) for artists and developers.
- **Stack:** Java 21 / JavaFX 21 (programmatic UI, no FXML) / Jackson (JSON persistence) / metadata-extractor / Ikonli-FontAwesome / Maven (no wrapper)
- **Build:** `mvn clean package`
- **Test:** `mvn test` (JUnit 5, 33 tests (one skipped without local images) covering `MetadataService`, `TextParamsParser`, the strategies, regex backtracking, ComfyUI link loops, big-endian EXIF comments, PNG chunk names and 269 recorded outputs (`RecordedMetadataTest`, `golden/metadata.jsonl`); no UI tests)
- **Run locally:** `java -jar target/MetadataViewer-1.2.5.jar` (built by `mvn package`, shaded jar, main class `com.nilsson.metadataviewer.Launcher`)
- **Status:** `Handover.md` (current state, next steps, decisions in force).

## Key utilities (do not re-implement)

Shared helpers in `src/main/java/com/nilsson/metadataviewer/service/`; check here before writing similar code. One bullet
each: **`Name`**: what it does, when to use it.

- **`TextParamsParser`**: parses A1111/NovelAI-style text metadata and routes it to a strategy.
- **`MetadataStrategy`** (`service/strategy/`): the interface to implement for each new AI tool.
- **`ResizeHelper.addResizeListener`** (`ui/`): resizing for the custom undecorated window.

## Key architecture facts

Non-obvious facts about how this codebase works (transports, transaction
boundaries, runtime model swaps, migration range); read before changing the
parts they name.

- **Strategy order matters:** `MetadataService` holds an ordered list of JSON strategies, with
  `CommonStrategy` last as the fallback.
- **ComfyUI is special-cased:** its metadata is only handled by `ComfyUIStrategy`; the service skips
  the other strategies when the software string contains "ComfyUI".
- **No FXML:** the UI is built programmatically in JavaFX.

## Workflow

- At the start of each session, read `Handover.md` at the project root if it
  exists; it holds the current state, next steps, and decisions in force.
- Before non-trivial changes (3+ steps), write the plan as a task list using your
  tool's built-in todo/task list; if it has none, post a Markdown checklist in
  chat. Keep it current: one item in progress at a time, tick items off once
  verified, add newly discovered work as items. Skip it for one-step tasks.
  If requirements are ambiguous, ask; don't guess.
- Work in small, verifiable steps. One logical change at a time.
- Write or update the test for a behavior change **before or with** the code,
  never "later".
- Before claiming anything works: run the test/build command and show the result.
  "Should work" is not done — verified is done.
- When a task touches unfamiliar code, read the surrounding files first and follow
  the patterns already there.
- Check `.agents/skills/` for an applicable skill before starting specialized work
  (framework setup, UI design, reviews); use it if its description matches the task.
- Scratch documents (plans, code-review reports, SonarQube findings, design notes)
  go under `docs/<type>/` (e.g. `docs/plans/`, `docs/reviews/`, `docs/sonarqube/`,
  `docs/design/`); gitignored, never committed. Name each file
  `<type>-<date>-<slug>.md` with a YYYY-MM-DD date (e.g.
  `docs/plans/plan-2026-08-24-auth-rewrite.md`).

## Engineering rules

- **YAGNI:** build what the task needs, nothing speculative. No extra config options,
  abstraction layers, or "flexibility" that wasn't asked for.
- **DRY, but not premature:** extract shared code on the third occurrence, not the
  second. Duplication is cheaper than the wrong abstraction.
- **Single responsibility:** one reason to change per class/module/function. If a file
  needs "and" to describe what it does, split it.
- **Depend on interfaces at boundaries** (service ↔ persistence, domain ↔ external
  APIs); don't interface-ify everything else.
- Keep functions short and files focused. A file approaching ~300 lines is a signal
  to split.
- Prefer boring, idiomatic solutions over clever ones. Optimize only with a
  measurement in hand.
- Fail fast: validate inputs at system boundaries, throw early with specific messages,
  never swallow exceptions silently.

## Testing

- Real-image check (local only): `mvn test -Dtest=LocalImagesTest -Dimages.dir=<folder>`; re-record with
  `-Dimages.record=true` after an intended output change. Recording lives in gitignored `test-images/recorded.json`.
- SonarQube scan (local Docker server at `http://localhost:9000`, project key `metadata-viewer`; token in the
  `SONAR_TOKEN` environment variable, never put it on the command line or in files). The Maven plugin does not read
  `sonar-project.properties`, so pass the settings as `-D` flags:
  `mvn -B test-compile dependency:copy-dependencies`, then
  `mvn -B org.sonarsource.scanner.maven:sonar-maven-plugin:sonar -Dsonar.host.url=http://localhost:9000 -Dsonar.projectKey=metadata-viewer -Dsonar.projectName=MetaDataViewer -Dsonar.sourceEncoding=UTF-8 -Dsonar.java.source=21 "-Dsonar.exclusions=src/main/resources/screenshots/**,target/**" "-Dsonar.java.libraries=target/dependency/*.jar" "-Dsonar.java.test.libraries=target/dependency/*.jar,target/classes"`.
  Results: `http://localhost:9000/dashboard?id=metadata-viewer`. Write triage notes to `docs/sonarqube/`.
- Every bugfix gets a regression test that fails before the fix and passes after.
- Test behavior through public interfaces, not implementation details.
- Never delete, skip, or weaken a test to make a change pass. If a test seems wrong,
  say so and ask.
- Tests must be deterministic: no sleeps for synchronization, no order dependence,
  no shared mutable state between tests.

## Git

- Small commits, one logical change each. Imperative subject line ≤ 72 chars;
  body explains *why* when it isn't obvious.
- Before committing: update `Handover.md` at the project root to the new state.
  Rewrite "Where we are" and "Next steps", add any new decision with its reason,
  delete finished or superseded items, refresh the date and test counts. It is
  not a change log (history goes in commit bodies); keep it under ~150 lines. If
  it's missing, create it with sections Goal, Where we are, Next steps (in
  order), Open problems, Decisions in force.
  If the change adds a shared utility or a non-obvious architecture fact, add it to
  the matching section above; a new `##` section also gets a **Contents** link.
- **No AI attribution anywhere in git:** no `Co-Authored-By` trailers naming an AI,
  no "Generated with ..." lines in commit messages, PR descriptions, or code
  comments. Commits carry the human author's identity only.
- Never commit secrets, credentials, or generated artifacts.
- Never force-push or rewrite history on shared branches.

## Branches & releases

| Branch | Role | Changes only by |
|---|---|---|
| `development` | Day-to-day work | Direct push |
| `main` | Reviewed, release-ready code | PR from `development` |
| `release` | Every push publishes a public GitHub release | PR from `main` |

- Commit to `development` only; promote with a PR into `main`.
- Never open or merge a PR into `release` unless the user asks for a release in this
  conversation: the merge publishes a public release.
- Never create or push `v*` tags by hand; `build.yml` creates them.
- Releasing: bump the version in `pom.xml` (and the jar name in the docs) on `development`,
  PR into `main`, then PR `main` into `release`. `build.yml` runs the tests (`ci.yml`),
  fails if tag `v<version>` exists, tags and drafts the release, builds Windows/Linux/macOS,
  and publishes only if all three pass. A manual run of `build.yml` is a dry run (no tag, no release).

## Security

- No secrets in code or config files — use environment variables or a secret manager.
- All user input is untrusted: validate at the boundary, use parameterized
  queries/bound parameters, escape output in templates.
- Don't add dependencies for trivial tasks; when adding one, prefer well-maintained,
  widely-used libraries.

<!-- ===== ADDONS: append per-tech sections from starter-kit/addons/ below ===== -->
