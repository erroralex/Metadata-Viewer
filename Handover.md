# Handover

_Last updated: 2026-12-22. Tests: 40 (1 skipped without local images) (verified 2026-12-22)._

**Contents:** [Goal](#1-goal) · [Where we are](#2-where-we-are) · [Next steps](#3-next-steps-in-order) · [Open problems](#4-open-problems) · [Decisions in force](#5-decisions-in-force)

This file is the current state and what to do next; rewrite it, don't append to
it. History lives in `git log` (the *why* in commit bodies); plans, reviews, and
research live in `docs/` (local only). Keep it under ~150 lines.

---

## 1. Goal

MetaDataViewer is a single-screen JavaFX app that extracts and displays AI image-generation metadata
(ComfyUI, SwarmUI, A1111, Forge, InvokeAI, NovelAI, SD-Matrix). Favorites, the Metadata Scrubber and Speed
Sorter moved to Latent Library in the Latent rework. Design: `docs/latent-rework-2026-08-16.md` (local only).

---

## 2. Where we are

- Branch `development` (fast-forwarded to `main`), released as **v1.2.5**. `ci.yml` runs `mvn test` on
  development/main and PRs. `build.yml` runs on a push to `release` (tests, tag from `pom.xml`, draft, build,
  publish) or manually as a dry run; it attaches `MetadataViewer-windows-<version>.exe`, `MetadataViewer-macos-<version>.zip` and
  `MetadataViewer-linux-<version>.zip` to the release.
- Windows ships as a single NSIS-wrapped exe (`packaging/windows-portable.nsi`) that extracts to a
  per-version cache under `%LOCALAPPDATA%\MetadataViewerPortable\<version>\`.
- UI: `ExtractorView` (image + metadata panel, responsive below 720px, prompt areas auto-grow to 320px,
  Browse button plus clickable drop-zone), `CustomTitleBar` (brand mark rendered from `icon.png`),
  `DevCredit` footer logo, `latent-theme.css` built from the Latent Design System tokens.
- **History was rewritten on 2026-12-22** to purge committed build output and personal data (`data/`, `staging/`,
  the jpackage app images, portable zips, the 1.0.0 exe). `.git` went from 810 MB to about 4 MB locally (291 MB to
  about 4 MB on GitHub). All branch and tag SHAs changed; anyone with an older clone must re-clone. Old commits stay
  fetchable through GitHub's `refs/pull/*` until GitHub Support purges them. The backup bundle lives in the session
  scratchpad only.
- Agent setup follows the drop-in-brain kit: `AGENTS.md` has Contents, Key utilities and Key architecture
  facts; the `ai-setup-doctor` skill is v1.2.

---

## 3. Next steps (in order)

0. **Port Library fixes** (`docs/plans/plan-2026-12-22-port-library-fixes.md`). Phase 1 (parser correctness)
   is done: 1.1 to 1.7, each with a test that failed first (1.6 and 1.7 were already correct, now pinned).
   2.2 done: `LocalImagesTest` (81 images from `D:\AI\Output` recorded locally; run with
   `-Dimages.dir=D:\AI\Output`). 3 done: the `build.yml` dry run passed on all three OSes (2026-12-22).
   4 done: scanned with the Maven scanner (AGENTS.md, Testing) and fixed with Library's backend fix (`793c56e`)
   plus UI and test cleanups: 95 open issues down to 1 (deliberate, see `docs/sonarqube/`, local; rescanned after the UI pass). Not yet
   done: re-run the scan after the next parser change; JaCoCo is not wired in, so coverage reads 0%.
   5 done: cold start to first window is a median 0.97 s for both the jpackage app-image and the extracted
   portable cache (5 runs each, 2026-12-22), so 5.2 (zip instead of NSIS) and 5.3 (`-Xshare`) are not worth it. The
   one-time first-launch extraction and the NSIS stub itself were not timed. When a fix changes parser output, update
   the affected lines of `golden/metadata.jsonl` (`-Dgolden.record=true`) and check the diff.
1. **Human check of the UI pass (2026-12-22, unverified by a person):** stat cards size to their text; File size card;
   Denoise, Hires. fix, Model hash and ControlNet cards appear only when the image has a value; hover copy button
   on every card; file name under the preview; Raw and Clear (x) buttons beside Browse; whole window accepts drops;
   prompt boxes grow to 45% of window height; footer is a bar; the gear is now an About dialog (`AboutDialog`)
   with GitHub, issues, Latent Library and sponsor links, and shows "dev build" when run from the IDE. Clear was clicked once in the built jar and reset the view.
2. **Human check of the running app** (not yet done by a person): titlebar/taskbar icon is the MV monogram,
   empty drop-zone opens the file picker, dev-credit logo fades in on hover and links to
   `github.com/erroralex`, About shows no big logo, footer blends with the panel above it.
3. **Download and run the v1.2.5 Windows exe twice** (and close it with the X button, it should exit cleanly): no console window, per-version cache extracts,
   shortcut icon and About version are current, and a long prompt exercises the responsive/auto-grow layout.
4. Optional: add `src/main/resources/icon.icns` for a real macOS icon.
5. Optional: reintroduce `ComfyUIStrategy`'s dropped custom-node-name feature via a small local settings
   file, only if users ask.

---

## 4. Open problems

- **ComfyUI prompt joins are only partly modelled.** `ComfyUIStrategy` honours the per-input switches and delimiter
  of `JPS_DynamicPromptConcatenate`, the delimiter of `Text Concatenate (JPS)`, rgthree `Any Switch` (first input) and
  `StringReplace`. Other custom join, switch or replace nodes are still read by widget text or input order. Library
  has the same gap and has not had this fix.
- **One SonarQube issue left on purpose:** `java:S6916` in `NovelAIStrategy` (a string pattern guard reads worse
  than the `if`). `java:S1450` on `ExtractorView.lastFile` no longer fires (rescan 2026-12-22).
- **UI changes of the Sonar pass are untested by a person:** title-bar drag/snap (moved into
  `installWindowDragging`), window resize, and error logging now go through slf4j instead of `printStackTrace`.
  The jar was only started and left running 8 seconds.
- **Golden outputs cover raw metadata strings only** (`processRawMetadata`), not image decoding; image-level
  behaviour is covered by the synthetic JPEG and PNG tests in `MetadataServiceTest`.
- **Stale cache folders:** old `MetadataViewerPortable\<version>\` folders are never deleted. Low priority.
- **Model Hash and ControlNet** are only extracted for A1111/Forge; other sources show them only in the Raw
  Metadata inspector.
- **No SVG asset pipeline:** brand-mark updates need a 1024x1024 PNG plus a multi-res ICO
  (16/24/32/48/64/72/96/128/256), not an SVG.
- **No automated UI tests;** UI is verified by clean builds and manual runs. The 11 JUnit 5 tests cover
  `MetadataService`, `TextParamsParser` and the five strategies only.

---

## 5. Decisions in force

- **2026-12-22 One-off exception to "never rewrite history":** the owner approved a history rewrite and force-push of
  `development`, `main`, `release` and the 17 tags to remove binaries and personal data. Protection on `main` and
  `release` was lifted only for the push and restored identical; the release workflow was disabled meanwhile. The
  rule in AGENTS.md stands for everything else.
- **2026-12 Handover is a current-state file**, not a change log (drop-in-brain kit convention).
- **2026-08 `/docs` is gitignored.** Release notes (`docs/release-notes.vX.Y.Z.md`) are never committed;
  publish them with `gh release edit vX.Y.Z --notes-file ...`. Older `docs/...` references are dead links
  on a fresh clone.
- **Release notes house style:** one-paragraph narrative intro after the title, then `###` subsections with
  full root-cause prose, as in v1.2.1 to v1.2.5. No em dashes, no AI-attribution wording.
- **Versioning:** tags are `vX.Y.Z` on `main` (an old `metadata-v.1.1.0` tag from January uses a different
  scheme). Bump `pom.xml` and the jar filename in `AGENTS.md` and `CONTRIBUTING.md` together.
- **Release asset filenames include the version** (`MetadataViewer-<os>-<version>.<ext>`) so Windows' path-keyed
  icon cache doesn't serve a stale icon.
- **Version string comes from the jar manifest** (`Implementation-Version` via maven-shade, read in
  `AboutDialog`); never hardcode it.
- **2026-12 Lint-driven fixes to parsing code are verified, not trusted:** `mvn test` (269 recorded outputs) and
  `LocalImagesTest` on real images must match before and after, because Library once lost a parser fallback to a
  "mechanical" cleanup. Viewer's `CommonStrategy.stripBlocks` and parameter loop deliberately differ from Library's
  regex version; do not re-merge Library's file over it.
- **2026-12 A saved ComfyUI workflow is the state at queue time:** its toggles and links are trustworthy, but
  display nodes such as ShowText hold the previous run's output. Use them as a hint, not as proof of what ran.
- **2026-12 No `System.exit` on close:** the X button calls `primaryStage.close()` and JavaFX's implicit exit ends the
  app; the extraction thread is a daemon so it cannot keep the JVM alive. Checked by closing the built jar's window
  (exit code 0); nobody has clicked the X button itself yet.
- **2026-12 Branches follow Latent Library:** `development` -> `main` -> `release`; a push to `release` publishes
  (replaces the old `v*` tag trigger). See AGENTS.md.
- **Git flow:** work on `development`, merge into `main`. Anything committed directly to `main` silently drifts
  from `development` until backported (this happened with `icon.png`/`icon.ico`).
- **Modal dialogs use `StageStyle.TRANSPARENT`**, not `UNDECORATED`, to avoid a rounded-corner artifact.
- **Windows packaging uses NSIS, not Warp:** Warp's console-subsystem stub leaves an empty cmd window open.
  Pass absolute paths to `makensis` via `/D` defines; the working-directory bug was never root-caused.
- **Never discard or revert files or staged changes without asking**, even if they look unrelated.
- **When automating the desktop, confirm the target window has focus before clicking.** A blind click once
  hit IntelliJ's "Delete directory 'docs'?" dialog (cancelled in time).
