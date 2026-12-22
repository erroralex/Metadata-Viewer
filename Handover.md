# Handover

_Last updated: 2026-12-22. Tests: not verified this session (JUnit 5 tests exist under `src/test/java`; run `mvn test` to get the count)._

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

- Branch `main`, released as **v1.2.5**. CI (`.github/workflows/build.yml`) builds on `v*` tags and
  attaches `MetadataViewer-windows-<version>.exe`, `MetadataViewer-macos-<version>.zip` and
  `MetadataViewer-linux-<version>.zip` to the release.
- Windows ships as a single NSIS-wrapped exe (`packaging/windows-portable.nsi`) that extracts to a
  per-version cache under `%LOCALAPPDATA%\MetadataViewerPortable\<version>\`.
- UI: `ExtractorView` (image + metadata panel, responsive below 720px, prompt areas auto-grow to 320px,
  Browse button plus clickable drop-zone), `CustomTitleBar` (brand mark rendered from `icon.png`),
  `DevCredit` footer logo, `latent-theme.css` built from the Latent Design System tokens.
- Agent setup follows the drop-in-brain kit: `AGENTS.md` has Contents, Key utilities and Key architecture
  facts; the `ai-setup-doctor` skill is v1.2.

---

## 3. Next steps (in order)

1. **Human check of the running app** (not yet done by a person): titlebar/taskbar icon is the MV monogram,
   empty drop-zone opens the file picker, dev-credit logo fades in on hover and links to
   `github.com/erroralex`, Settings shows no big logo, footer blends with the panel above it.
2. **Download and run the v1.2.5 Windows exe twice**: no console window, per-version cache extracts,
   shortcut icon and About version are current, and a long prompt exercises the responsive/auto-grow layout.
3. **Fix `System.exit(0)` on close** (`MetadataApp` close callback passed into `CustomTitleBar`): drop it and
   rely on `primaryStage.close()`; check close-then-reopen under the IntelliJ run configuration.
4. Optional: add `src/main/resources/icon.icns` for a real macOS icon.
5. Optional: reintroduce `ComfyUIStrategy`'s dropped custom-node-name feature via a small local settings
   file, only if users ask.

---

## 4. Open problems

- **Close crash risk:** `System.exit(0)` skips JavaFX's normal shutdown and plausibly causes native JVM
  crashes on close, worse with undecorated/transparent stages. The `primaryStage.close()` after it is dead code.
- **Stale cache folders:** old `MetadataViewerPortable\<version>\` folders are never deleted. Low priority.
- **`data/` directory** (`data/favorites/`, `data/settings.json`) is still tracked in git but nothing reads it.
  Needs a decision on removing it.
- **Model Hash and ControlNet** are only extracted for A1111/Forge; other sources show them only in the Raw
  Metadata inspector.
- **No SVG asset pipeline:** brand-mark updates need a 1024x1024 PNG plus a multi-res ICO
  (16/24/32/48/64/72/96/128/256), not an SVG.
- **No automated UI tests;** UI is verified by clean builds and manual runs.
- `AGENTS.md` says "no automated tests yet" but `src/test/java` exists; reconcile once `mvn test` is run.

---

## 5. Decisions in force

- **2026-12 Handover is a current-state file**, not a change log (drop-in-brain kit convention).
- **2026-08 `/docs` is gitignored.** Release notes (`docs/release-notes.vX.Y.Z.md`) are never committed;
  publish them with `gh release edit vX.Y.Z --notes-file ...`. Older `docs/...` references are dead links
  on a fresh clone.
- **Release notes house style:** one-paragraph narrative intro after the title, then `###` subsections with
  full root-cause prose, as in v1.2.1 to v1.2.5. No em dashes, no AI-attribution wording.
- **Versioning:** tags are `vX.Y.Z` on `main` (an old `metadata-v.1.1.0` tag from January uses a different
  scheme). Bump `pom.xml` and the jar filename in `AGENTS.md`, `CONTRIBUTING.md` and `Package CMD.md` together.
- **Release asset filenames include the version** (`MetadataViewer-<os>-<version>.<ext>`) so Windows' path-keyed
  icon cache doesn't serve a stale icon.
- **Version string comes from the jar manifest** (`Implementation-Version` via maven-shade, read in
  `SettingsDialog`); never hardcode it.
- **Git flow:** work on `development`, merge into `main`. Anything committed directly to `main` silently drifts
  from `development` until backported (this happened with `icon.png`/`icon.ico`).
- **Modal dialogs use `StageStyle.TRANSPARENT`**, not `UNDECORATED`, to avoid a rounded-corner artifact.
- **Windows packaging uses NSIS, not Warp:** Warp's console-subsystem stub leaves an empty cmd window open.
  Pass absolute paths to `makensis` via `/D` defines; the working-directory bug was never root-caused.
- **Never discard or revert files or staged changes without asking**, even if they look unrelated.
- **When automating the desktop, confirm the target window has focus before clicking.** A blind click once
  hit IntelliJ's "Delete directory 'docs'?" dialog (cancelled in time).
