# Reader — Native Android Rebuild Plan

**Status:** approved by owner 2026-07-12 ("go for it"). This file is the single source of truth for the rebuild. Hand it back to Claude to resume work — it is written to be self-sufficient even in a fresh session.

---

## 1. Vision

A Kotlin-native Android reading app that can genuinely compete with **Moon+ Reader**, differentiated by **deep-focus reading** (distraction-free surface, focus sessions, reading stats). Not a demo, not an MVP that stays an MVP — a product built in vertical slices, each one an installable APK.

**Benchmark reality check:** Moon+ is ~15 years of accumulated features and is Android-only. We match it on platform (Android-only for now), beat it first on focus/clean UX, then close the feature gap milestone by milestone.

## 2. History / how we got here (context for a fresh session)

- Project started 2026-07-12 as an **Expo/React Native prototype** (repo root: `src/`, `package.json`, Expo SDK 56). It works in Expo Go: library, txt/md/EPUB/PDF import, scrolling reader, themes, focus sessions, stats, SQLite persistence.
- The prototype hit its ceiling (no real text selection, no true pagination, PDF garbage) and the owner rejected incremental fixes: _"I don't want just another running application, I want a fully functional one that can compete with Moon Reader"_ → approved full pivot to Kotlin.
- **The RN code at the repo root is retired reference code. Do not extend it.** Its domain design (schema, EPUB parsing rules, focus-session logic) carries over conceptually.
- The new Kotlin project lives in **`native/`** (not created yet as of this writing).

## 3. Locked decisions (do not relitigate)

| Decision                                                       | Reason                                                                                                                                                                                                         |
| -------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Kotlin + Jetpack Compose, Android-only                         | Owner chose native for product depth; Moon+ is Android-only too. iOS later via KMP **only if triggered** (real user demand).                                                                                   |
| Rendering on the platform text stack                           | `StaticLayout`/`PrecomputedText` → Minikin → HarfBuzz/FreeType/Skia. This _is_ the "C++ engine" from the owner's architecture diagram — sourced from the OS like every real competitor does, not hand-written. |
| Custom pagination engine in Kotlin                             | Measure text with StaticLayout, cut real pages. This is the FBReader/Lithium/Moon+ recipe.                                                                                                                     |
| Highlights/notes anchored to **character offsets** per chapter | Robust across reflows; simpler and stronger than DOM/quote anchoring. Keep quote+prefix+suffix as fallback re-anchor data for edited books.                                                                    |
| PDF via platform `android.graphics.pdf.PdfRenderer`            | Real page bitmaps, zero third-party native code. (Trigger to revisit: needs text selection in PDFs → pdfium.)                                                                                                  |
| Persistence: **Room** with versioned migrations                | Boring, proven, first-party. Schema ports from the prototype.                                                                                                                                                  |
| No Play Services dependency, offline-first, no accounts        | Deep-focus product; sync is a named future trigger.                                                                                                                                                            |
| Min SDK 26, target/compile SDK 35                              | Covers ~95%+ devices; 26 gives modern text APIs (`PrecomputedText` via androidx compat).                                                                                                                       |
| Dev environment: **two supported** — WSL2 headless _and_ macOS | Same Gradle project builds on both; only the toolchain paths, JDK source, and deploy transport differ. Detect the host first, then follow the matching column in §6. Neither requires Android Studio (it's optional convenience on Mac).                                        |

## 4. Architecture

Owner's diagram, mapped to what we build vs. what the platform provides:

```
                    Kotlin (ours)
 ┌────────────────────────────────────────────────┐
 │  :app        Compose UI — library, reader       │
 │              surface, selection UI, settings,   │
 │              focus timer, stats, notes          │
 ├────────────────────────────────────────────────┤
 │  :engine     Pagination (StaticLayout measure), │
 │              content model, CSS-subset → spans, │
 │              highlights (char offsets), search, │
 │              page cache, PDF pages              │
 ├────────────────────────────────────────────────┤
 │  :import     EPUB parser (zip+OPF+spine),       │
 │              sanitizer, txt/md, SAF picking     │
 ├────────────────────────────────────────────────┤
 │  :data       Room: books, positions, notes,     │
 │              sessions; repositories; book files │
 └────────────────────────────────────────────────┘
                    Android platform (theirs, C++)
 ┌────────────────────────────────────────────────┐
 │  Minikin · HarfBuzz (shaping) · FreeType (fonts)│
 │  Skia (raster) · PdfRenderer · TextToSpeech     │
 └────────────────────────────────────────────────┘
```

Start as a **single Gradle module** (`:app`) with those layers as packages (`ui/`, `engine/`, `import/`, `data/`); split into real modules only when build times or boundaries demand it (recorded trigger). Layered rule from the standing doctrine adapted to mobile: **Compose UI → ViewModel → service/engine → repository → Room.** No SQL in ViewModels, no business logic in composables.

### Content model (the engine's heart)

```
Book → chapters: List<Chapter>
Chapter → blocks: List<Block>
Block = Paragraph(AnnotatedString + style) | Image(file) | Heading(level, text) | Divider
```

- EPUB chapters parse to blocks; a **CSS subset** (bold/italic/alignment/headings/blockquote/pre; ignore the rest) maps to Compose `AnnotatedString` spans.
- Every block knows its **character-offset range within the chapter** — the universal address for positions, highlights, and search hits.
- **Pagination:** given viewport size + typography settings, measure blocks with StaticLayout and produce `Page(chapterIndex, startOffset, endOffset)`. Cache per (book, settings-hash, viewport). Re-paginate on settings change; restore position by char offset, never by page number.
- **Scroll mode** renders the same blocks in a LazyColumn; position = first visible block's offset. Both modes share one addressing scheme.

### Data schema (ports from prototype, Room entities)

- `books(id, title, author, format[text|epub|pdf], source[bundled|imported], word_count, created_at)` — content lives on disk under `filesDir/books/{id}/`, not in the DB.
- `positions(book_id PK, chapter_index, char_offset, progress, updated_at)`
- `notes(id, book_id FK cascade, chapter_index, start_offset, end_offset, quote, prefix, suffix, note, color, created_at)`
- `sessions(id, book_id, started_at, duration_target, duration_actual)` + stats derived by query.

## 5. Milestones (vertical slices — each ends with an installable APK)

**M0 — Toolchain + walking skeleton.**
Gradle project in `native/`, Compose "empty library" screen, debug APK builds headlessly in WSL2.
_Accept:_ `./gradlew assembleDebug` succeeds; APK installs and opens on the phone.

**M1 — Library + txt reading, end to end.**
Room DB + migrations, bundled starter books (Gutenberg via script — see §7 warning), library screen, scrolling reader with typography/theme settings, position persistence.
_Accept:_ open app → pick book → read → kill app → reopens at same spot.

**M2 — Pagination engine + paged mode.**
StaticLayout measurement, page cache, horizontal page-turn with gesture + tap zones, page N/M + progress %, re-paginate on settings change with position preserved. This is the hardest milestone; it's early on purpose.
_Accept:_ smooth page turns on the phone at large font sizes; rotation/settings changes keep the reading position.

**M3 — EPUB import + rendering.**
SAF picker (content:// direct read), EPUB → content model (port the prototype's container/OPF/spine logic to Kotlin), images inline, chapters + TOC drawer.
_Accept:_ owner's real EPUBs render with images in both modes.

**M4 — Selection, highlights, notes.**
Compose selection on reader text → highlight/note actions, colored highlight rendering as span backgrounds, notes list with jump-to, note editor.
_Accept:_ highlight survives font-size change and app restart (offset anchoring proven).

**M5 — Focus + stats (the differentiator).**
Port focus sessions (15/25/45/open, keep-screen-on), streaks, minutes/day, per-book time. Session UX integrated into the reader chrome.

**M6 — PDF.**
`PdfRenderer` page bitmaps, zoom/pan, lazy page loading, position memory.

**M7 — Search + polish.**
Full-text search within book (offset-addressed hits → jump), library search, app icon, splash, release-signed APK.

**Post-M7 backlog (each behind a named trigger, recorded in Decision Log):** TTS (platform `TextToSpeech`) · dictionaries (Intent to installed dict apps first) · opds/cloud import · sync backend · KMP/iOS · pdfium for PDF selection.

## 6. Dev environment — two supported hosts (WSL2 + macOS)

The same Gradle project in `native/` builds on both hosts. **Before any build, detect which host you're on** (`uname -a`: `*microsoft*`/`*WSL*` → WSL2; `Darwin` → macOS) and follow that column. What differs is only the JDK source, SDK path, and deploy transport — never the app code.

### Shared invariants (both hosts)

- **Build with the Gradle wrapper** (`./gradlew`), not a system Gradle. Pin a current Gradle 8.x + AGP 8.x pair when scaffolding.
- `native/local.properties` carries `sdk.dir=<abs path to the Android SDK>` (git-ignored, host-specific) — **or** export `ANDROID_HOME`. Do not commit `local.properties`.
- Set `org.gradle.jvmargs=-Xmx2g` in `native/gradle.properties` (safe on the 4-core WSL2 box; fine on Mac too — raise on a bigger Mac if builds are slow).
- Android Studio is **not required** on either host; it's optional convenience on macOS. Everything works from the CLI.
- Primary build check on both: `./gradlew assembleDebug` (plus `./gradlew lint` and unit tests per §7 quality gates).

### Host A — WSL2 headless (owner's original box, state as of 2026-07-12 night)

- `scripts/setup-android-toolchain.sh` (in repo) installs everything userland, no sudo: Temurin JDK 21 → `~/tools/jdk`, Android cmdline-tools + platform-tools + platform 35 + build-tools 35.0.0 → `~/android-sdk`.
- It was **launched in the background that night**; log: `~/.claude/jobs/6c3eeec5/tmp/toolchain.log`, success marker: `TOOLCHAIN_SETUP_DONE` on the last line. **On resume in WSL2: check that log; if incomplete or the job dir is gone, just re-run the script — it is idempotent.**
- Machine: WSL2, x86_64, 4 cores, ~920 GB free. `curl`/`unzip` present, no system Java (script provides its own).
- Env for builds: `JAVA_HOME=~/tools/jdk`, `ANDROID_HOME=~/android-sdk`.
- **Phone deploy:** adb over WiFi — phone: Developer options → Wireless debugging → pair; WSL2 outbound to the phone's LAN IP works (no portproxy needed; that was only for inbound Metro). Fallback: copy the APK to the phone and sideload. (No USB passthrough by default in WSL2 → prefer WiFi.)

### Host B — macOS (this session, `darwin`)

- **JDK:** **JDK 21 (LTS) is the ceiling** for the current Gradle 8.9 / AGP 8.6 chain — JDK 22+ (incl. the JDK 25 that ships as this box's default `java`) **cannot run Gradle 8.9** and the build dies at launch. Install Temurin 21 userland (no sudo) via `scripts/setup-android-toolchain-mac.sh`'s sibling step, or `brew install --cask temurin@21`, or use Android Studio's bundled JBR. **Every Gradle invocation must** `export JAVA_HOME="$(/usr/libexec/java_home -v 21)"` first, because the default `java` on PATH is too new. (On this box: Temurin 21 lives at `~/Library/Java/JavaVirtualMachines/temurin-21.jdk`.) To move to a newer JDK later, bump Gradle→9.x + AGP accordingly first (recorded trigger).
- **Android SDK:** default location is `~/Library/Android/sdk` (Android Studio installs there). Headless alternative: `brew install --cask android-commandlinetools`, then `sdkmanager "platform-tools" "platforms;android-35" "build-tools;35.0.0"`. Point `local.properties`/`ANDROID_HOME` at whichever you used.
- **Do not run** `scripts/setup-android-toolchain.sh` on macOS — it targets Linux userland paths (`~/tools/jdk`, `~/android-sdk`). If a Mac-native setup script is wanted, write a separate `scripts/setup-android-toolchain-mac.sh` (Homebrew-based) rather than editing the WSL2 one.
- **Device deploy:** adb over **USB** works natively on macOS (plug in phone → authorize) — simplest path. adb over WiFi also works (same pairing flow). Or run the app on an **emulator** (`avdmanager`/Android Studio AVD) since macOS isn't headless. Fallback: sideload the APK.
- `curl`/`unzip` present by default; `brew` is the package manager for anything missing.

## 7. Standing constraints & gotchas (learned the hard way)

1. **Never generate long literary text in responses** — it trips the content filter. Fetch Gutenberg texts with `curl` and convert with a script (see `scripts/convert-book.mjs` for the prototype's approach; write a Kotlin/asset variant for M1).
2. The truncated original prompt: confirmed lost features so far are selection+notes and vertical/horizontal reading modes. Treat other scope as owner-provisional.
3. Quality gates every milestone: JVM unit tests for engine/import/data logic (pagination math, EPUB parsing, offset anchoring), `./gradlew lint`, and a clean `assembleDebug`. Nothing merges failing. Repo layout keeps `/docs`, ARCHITECTURE.md current, Decision Log appended (one line per choice).
4. The prototype's EPUB knowledge to port: container.xml → OPF path → manifest/spine → resolve relative hrefs (handle `..`), sanitize chapters (strip scripts/styles/head, SVG-wrapped covers → img), dedupe extracted images by zip path.
5. Room migrations are forward-only and versioned from v1 — same discipline as the prototype's PRAGMA user_version runner.

## 8. Decision Log entries to append to ARCHITECTURE.md when work resumes

- `2026-07-12 — Pivot to Kotlin-native Android app in native/; Expo prototype retired as reference — owner wants a Moon+ Reader-class product; Expo Go cannot host a real reading engine.`
- `2026-07-12 — Rendering via platform text stack + custom Kotlin pagination engine — proven native-reader recipe; the platform ships the C++ shaping/font/raster engine.`
- `2026-07-12 — Room for persistence; PdfRenderer for PDF; char-offset anchoring for highlights — boring first-party choices, triggers recorded for pdfium/sync/KMP.`

## 9. Resuming tomorrow — exact steps

1. Give Claude this file (`PLAN.md`).
2. **Detect the host** (`uname -a`) and get the toolchain ready per §6:
   - **WSL2:** check `~/.claude/jobs/6c3eeec5/tmp/toolchain.log` for `TOOLCHAIN_SETUP_DONE`; re-run `scripts/setup-android-toolchain.sh` if needed (idempotent).
   - **macOS:** confirm JDK 21 (`java -version`) and an Android SDK at `~/Library/Android/sdk` (or cmdline-tools); do **not** run the WSL2 script. Write `native/local.properties` with the right `sdk.dir`.
3. Execute **M0** (scaffold `native/`, build APK), then **M1**. Get the M0 APK onto a device early — WSL2 needs adb-over-WiFi pairing with the owner present; macOS can use USB or an emulator. Route the work through the agent roster in §10 — `kotlin-specialist` leads the build.
4. Keep ARCHITECTURE.md + Decision Log current as part of each milestone, not after.

## 10. Agent roster — who builds what (and on which model)

We drive this rebuild with specialized subagents in `.claude/agents/`. **Match the model to the work: heavy engine reasoning gets Opus, judgment/coordination gets Sonnet, and pure lookup gets Haiku — never run everything on Opus.** Each agent's model is pinned in its frontmatter (`model:`).

| Agent               | Model  | Role in this project                                                                                                                             |
| ------------------- | ------ | ----------------------------------------------------------------------------------------------------------------------------------------------- |
| `kotlin-specialist` | opus   | **Primary builder.** All `:app`/engine/import/data Kotlin: pagination (StaticLayout measure), EPUB→content-model port, offset anchoring, Room migrations, Compose UI + ViewModels. The hard reasoning lives here → Opus. |
| `mobile-developer`  | sonnet | **Build, release & performance.** Gradle/AGP wiring, WSL2 headless build issues, adb-over-WiFi deploy, APK signing, cold-start/memory/battery profiling, offline-first architecture review. (RN/Flutter framing in its card is legacy — apply its native-Android and delivery expertise; the RN prototype is retired.) |
| `ui-ux-designer`    | sonnet | **Design critic.** Reviews the reader surface, typography, focus-session chrome, theme/contrast, accessibility. Judgment work, not throughput → Sonnet. Advisory only — it does not write app code. |
| `project-manager`   | sonnet | **Milestone tracking.** Keeps the M0→M7 plan, Decision Log, and risk/acceptance state honest; sequences dependencies. Coordination reasoning → Sonnet. |
| `code-searcher`     | haiku  | **Fast search/lookup.** "Where is X / does Y exist / which prototype file to port" across `native/` and the retired `src/`. Read-only, cheap by design → Haiku. Use it before a heavier agent starts, to avoid burning Opus tokens on `grep`. |

**Built-ins still apply:** `Explore` (broad read-only fan-out searches too large for `code-searcher`) and `Plan` (architecture planning) are available and cost nothing extra to prefer over hand-rolled searches.

**Routing by milestone:**

- **M0–M2** (toolchain, library+txt, pagination engine): `kotlin-specialist` builds; `mobile-developer` unblocks the WSL2 build + first phone deploy; `code-searcher` finds prototype logic to port.
- **M3** (EPUB import): `kotlin-specialist` ports the OPF/spine/sanitizer logic — `code-searcher` locates it in the old `src/` first.
- **M4–M5** (selection/notes, focus+stats): `kotlin-specialist` builds; `ui-ux-designer` reviews the reader surface and focus-session chrome.
- **M6–M7** (PDF, search+polish, release): `kotlin-specialist` builds; `mobile-developer` owns signing/release + performance passes; `ui-ux-designer` does the final polish review.
- **Throughout:** `project-manager` keeps §5 milestones, §8 Decision Log, and acceptance criteria current.

**Rule:** default to the cheapest agent that can do the job — `code-searcher` (haiku) for locating, then hand the result to `kotlin-specialist` (opus) for the change. Reserve Opus for engine reasoning, not for search or coordination.
