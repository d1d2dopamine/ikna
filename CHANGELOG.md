# Changelog

## Unreleased · mobile work branch

These changes are on `work/ikna-mobile-audit-20261212`, not in a published
build. The public catalogue is still v1.

- **Importing a text deck.** Different decks with the same filename or names
  that used to collapse to the same identifier no longer replace each other.
  Reimporting unchanged text leaves existing cards and progress alone.
- **Seven-day review forecast.** Cards stay in the correct study day when
  the clocks change. The graph uses the local study-day cutoff, not fixed
  24-hour intervals. This does not change any card's review time.
- **Statistics after sync.** Answers with shared event IDs now use the same
  order on both devices when their timestamps match. A recovered card no longer
  disappears from one device's statistics just because answers arrived in a
  different order.
- **Undo during an Android lesson.** Undo puts a repeated card back on screen,
  even when its first answer still counts toward the daily plan. You can correct
  the second answer without adding any required work.
- **Adding JSONL and text cards to a deck.** Adding a JSONL file no longer
  reduces the saved deck size to that batch. The next text import cannot reuse
  an existing card ID and attach its study history to a different word.
- **Large Android deck files.** Import stops at the four MiB limit even if the
  file picker gives no size. The app shows the existing size message instead
  of reading the entire file into memory.
- **Text deck imports.** In `İstanbul: YOL.`, a card for `yol` could
  highlight `OL.` and give no credit to the word. Android and desktop now
  use the original sentence for both ends of the highlight. Existing decks
  and review history are not rewritten.
  [Import checks](docs/contracts/DECKS.md#the-format)
- **Adding text to an existing deck.** If the deck already has `Hang on`,
  importing `hang on` no longer creates a second card with its own progress.
  Retrying a file with nothing new leaves the deck unchanged.
  [Import rules](docs/contracts/DECKS.md#the-deck-screen)
- **Study day after a clock change.** The daily plan now rolls over at the
  configured local hour even when the clocks change overnight. Answers near
  that hour count toward the correct day's plan. Saved history is not rewritten.
  [Study-day rules](docs/contracts/GOVERNOR.md#day-boundary)
- **Profile deck progress.** Opening a lesson no longer makes unanswered cards
  look studied. A first answer adds to progress, and undoing it removes that
  credit without removing the card from the deck or rewriting the journal.
- **Starting a lesson on Android.** Ikna now reads the study queue once
  and draws deck marks without recounting every installed card. When you
  switch back to an unchanged lesson, it checks your place without reloading
  all the phrases. A sync still triggers a full check.
  [What we measured](docs/ANDROID-MOBILE-CHECKS.md#opening-and-resuming-a-lesson)
- **Three-collection preview.** Ikna can now build test decks from the exact
  list chosen for review. The previous packer chose words a second time.
  The new check preserves examples and credits, and refuses to publish
  this preview. [What passed](docs/planned/CATALOGUE-V2-COLLECTIONS.md#packing-the-reviewed-selection).
- **World preview.** The builder now keeps credits for authors and
  translators on the actual examples, including alternatives. The check
  rejects missing credits and unrelated article links. [Trial and limits](docs/planned/CATALOGUE-V2-COLLECTIONS.md#world-bounded-englishspanish-check).
- **Knowledge preview.** The experiment can now stop after the requested
  rows without retrying a successful sample. It sets aside repeated text
  masquerading as a translation and two mismatched English–Russian pairs.
  [What was tested and what still needs review](docs/planned/CATALOGUE-V2-COLLECTIONS.md).
- **Opening the catalogue.** Android and desktop now check the list of
  installed decks without counting the cards in each one. Disabled or empty
  decks still show as installed.
- **Android Settings.** The active tab icon and text now change colour with
  the palette, instead of catching up after the background. Selecting a
  category still uses its own animation. Desktop keeps its original behaviour.
  [`d160368`](https://github.com/d1d2dopamine/ikna/commit/d160368ef93c87d00604f9cf990dba3b6fbea087) · [Test run](https://github.com/d1d2dopamine/ikna/actions/runs/48959608112)
- **Palette changes.** The patterned background and its preview reuse their
  image buffers as colours change. Contrast checks reuse exact sRGB channel
  values. See [Android checks](docs/ANDROID-MOBILE-CHECKS.md) for what was
  measured on the host and what still needs a phone.
  [`b12f4c4`](https://github.com/d1d2dopamine/ikna/commit/b12f4c4ec607f23463de788816dfd3826c480203) · [Quick checks](https://github.com/d1d2dopamine/ikna/actions/runs/48959214937)
- **Home and decks.** Android reads today's queue and the counts beside each
  deck together. The count excludes missing cards without loading their text.
  In a desktop Room fixture with 801 cards, opening Home read 801 card rows
  instead of 1,602. This is a query count, not a phone speed measurement.
  [`be28ac0`](https://github.com/d1d2dopamine/ikna/commit/be28ac04c22e4ab7a0db6e2813b9da38d3645c8f), [`622640f`](https://github.com/d1d2dopamine/ikna/commit/622640fd250a493e8d4655f94d3446dea01fb48a)
- **Profile.** Android keeps the old avatar or cover if a replacement fails.
  Statistics no longer restart their database watches when an unrelated
  control updates. Recall and calendar totals use fewer temporary objects.
  [`4945b23`](https://github.com/d1d2dopamine/ikna/commit/4945b236b16b1c81437f62d37dc91ccbf8c29cd0), [`309fe7a`](https://github.com/d1d2dopamine/ikna/commit/309fe7af47a1897ca72b77b881d5fe743701baf0), [`1f742ce`](https://github.com/d1d2dopamine/ikna/commit/1f742cea710176939b81586a45893956b56c245d), [`febfa25`](https://github.com/d1d2dopamine/ikna/commit/febfa25142aa7da772eecde96b11bba99e913164)
- **Touch and scrolling.** Press animations read their current value while
  drawing. Touch-only scrolling skips mouse hit tests, and hidden borders
  skip position tracking.
  [`82e8b08`](https://github.com/d1d2dopamine/ikna/commit/82e8b0843bebfea38482fbc18abb43ad2909f610), [`89e659d`](https://github.com/d1d2dopamine/ikna/commit/89e659d9ea48283053270f6384907bfddd80dfc1), [`f70dc57`](https://github.com/d1d2dopamine/ikna/commit/f70dc57a52618ce9dcfbe0ea5abb3f7d671bcba1), [`e19d78e`](https://github.com/d1d2dopamine/ikna/commit/e19d78ed22b1e80d94f5e93ad0504003208cb358)
- **Catalogue.** Only the downloading row follows byte progress. The v2
  builder records a file fingerprint. The reader rejects damaged or partial
  downloads, conflicting identifiers and missing credits. A failed replacement
  keeps the installed deck. One-card decks remain valid.
  [`67ea620`](https://github.com/d1d2dopamine/ikna/commit/67ea6201da1a37efb55fcf6024a5b5418a16b4c0), [`f6d1f8b`](https://github.com/d1d2dopamine/ikna/commit/f6d1f8ba4bd1208c16a03cfd2c1d0d03a44cfe7b), [`2cf407d`](https://github.com/d1d2dopamine/ikna/commit/2cf407df94db721f37315dd90f75af125f91c641)
- **First cards in a v2 deck.** Two people can start with different cards.
  Ikna picks up to six from the first twelve of the same difficulty in
  that deck. Reopening the app keeps today's plan. Reviews and decks you
  already started stay in order. [How we checked](docs/PLAN-0.12.md#different-first-cards-in-a-new-v2-deck-work-branch-2026-12-12)
  [`64e1cb5`](https://github.com/d1d2dopamine/ikna/commit/64e1cb5ffd1487c66f8b9b317b2dd1504ca74ca9) · [Quick checks](https://github.com/d1d2dopamine/ikna/actions/runs/48958940218)
- **Release downloads.** Before uploading, each platform checks its built
  filenames against the [website list](docs/VERSIONS.md#website-download-names).
  A mismatch stops that platform only. No release was triggered.
- **Checks.** A work-branch push runs fast checks. A commit marked
  `[test-apk]` additionally runs the Android build and selected JVM tests.
  Only an APK signed by that job's temporary debug key may be uploaded.
  It cannot update a production installation. No release is published.
  [`199b82b`](https://github.com/d1d2dopamine/ikna/commit/199b82b3a4f6f1013dfbb8db9fe63a99032cc165), [`9a56c26`](https://github.com/d1d2dopamine/ikna/commit/9a56c26667f0fe780dccdd028aee8e6d8f604267)

[Catalogue checks](docs/PLAN-0.12.md#catalogue-v2-lane--50) ·
[Builder check](https://github.com/d1d2dopamine/ikna/actions/runs/48956237433) ·
[Index change checks](https://github.com/d1d2dopamine/ikna/actions/runs/48956885897) ·
[Download row checks](https://github.com/d1d2dopamine/ikna/actions/runs/48957368739)

## 0.16.0 press

See [docs/RELEASE-NOTES-0.16.0.md](docs/RELEASE-NOTES-0.16.0.md) for the full release summary.

- Switch the default palette to Coffee, refresh app icons, banners, and Windows installer art, add selectable Android/Desktop app icon colors, and add card appearance customization with live deck preview and a real-next-card stack.
- Rework desktop navigation dock, deck sidebar, tooltips, keyboard shortcuts, and fullscreen title bar clearance; fix deck row hover flashes, prompt jump on reveal, and memory maturity donut layout; add scroll-to-top button and earned-only profile badges.
- Follow the Windows user locale automatically, add an onboarding language picker, and simplify Developer Mode to a single Showcase toggle with realistic sample decks.
- Fix desktop phantom click loops and Android `AudioTrack` idle underruns, stop double stats loads, debounce deck renames, memoize session/catalog/stats UI, and batch `SessionReader` SQL `IN` queries.

## 0.15.0 press

See [docs/RELEASE-NOTES-0.15.0.md](docs/RELEASE-NOTES-0.15.0.md) for the full release summary.

- Add silent in-app updates on Windows (NSIS `/S /RELAUNCH=1` and Portable) and Linux (AppImage) with live download progress and automatic restart, plus an opt-in **Test builds (`main`)** channel on Android and Desktop backed by a rolling `main-stable` CI prerelease.
- Upgrade device sync with zero-storage E2EE internet sync, unpair confirmation, decoupled manual/auto sync, compact QR v2, inviter-driven LAN sync with stage progress and live diagnostic log, clock-skew and VPN hardening, safety snapshots, SHA-256 verification, gzip LAN payloads, and a 48 MiB profile cap.
- Refine the local Profile across Desktop and Android with an open editorial layout matching Analytics, typographic monogram avatars, even badge rows, live refresh, factual badges, and cleaned-up built-in cover banners (removing `obsidian` and accent-line tick artifacts in `horizon` and `prism`).
- Extract `JournalReplayEngine` and decompose `LearningRepository` into focused transactional services alongside 20+ SQLite projection and single-query performance optimizations, 999-bind SQLite batching, TTS timing guards, and expanded integration tests.

## 0.14.0 press

See [docs/RELEASE-NOTES-0.14.0.md](docs/RELEASE-NOTES-0.14.0.md) for the full release summary.

- Fix critical learning-engine bugs: stop `AGAIN` lapses from earning new cards, fix the 00:00 to 03:59 30-minute interval rollover in `Scheduler.dueAt()`, enforce `historyBoundary` across live governor/session/optimizer queries after a reset, wrap plan and suppression updates in Room transactions, filter suppressed chunks before SQL `LIMIT` and in `remainingByDeck()`, and exclude the candidate day from its own overheating baseline.
- Apply scientific scheduling upgrades: deterministic monotonic FSRS-6 interval fuzzing, warm-up + interleaved new/review session ordering, spacing-aware multilingual component memory, whole-card `FsrsOptimizer` history slicing with frozen unscored `w[17..19]` and coupled-pair probes, Catalogue v2 `ContextPolicy` for mature cards, and honest late-night fatigue policy documentation.
- Redesign the local Profile with a Profile icon, cover banner hero, `Profile` / `Analytics` tabs, and live learner insights (languages, recently practiced phrases, study rhythm, milestones).
- Rewrite `README.md` for everyday users and add `README.ru.md`.

## 0.13.0 press

See [docs/RELEASE-NOTES-0.13.0.md](docs/RELEASE-NOTES-0.13.0.md) for the full release summary.

- Redesign **Profile** and **1200×720 PNG snapshot cards** on Desktop and Android with an open editorial canvas, circular avatars, side-by-side 12-week heatmap & maturity/forecast layout, calm deck status without `0/3000` totals, and a collapsible detailed 7d/30d journal.
- Remove the full-width empty top bar and horizontal divider line on Windows so app content fills the full window height with compact overlaid top-right window controls.
- Fix LAN QR and `.ikna-sync` device synchronization across versions, differing local decks, and pack versions (v3/v4 protocol negotiation, 30s exchange timeout, conflict-safe adoption, `skipMissingTargets`, in-app Android QR camera, real device names, Wi-Fi `192.168.*` priority, and `16 MiB / 200,000 rows` transfer limit).
- Add Catalogue v2 **Everyday / Knowledge / World** collection tabs across Android, Desktop, and all 7 locales.
- Replace Cobalt with **Moss/Olive**, add smooth palette color crossfades, boost deck-background contrast on pure-black Zero dark palette, fix Android UI sound playback, smooth mobile swipe exit, and redesign Desktop/Android update dialogs.

## 0.12.0 press

See [docs/RELEASE-NOTES-0.12.0.md](docs/RELEASE-NOTES-0.12.0.md) for the full release summary.

### 0.12 pre-release polish — Local Profile, serverless QR/.ikna-sync, Moss palette & Zero contrast

- Rename the Statistics screen to **Profile** and replace the stub card with an open local profile: custom photo avatar (`+`), editable display name and study focus, memory maturity breakdown, 12-week square activity grid, 7-day due forecast, active deck progress, and 1200×720 PNG snapshot export.
- Upgrade serverless device sync: custom in-app Android QR camera (no browser redirect), ISO Level-H branded QR with center Ikna emblem, real device names, modal merge/choose-device dialog, Wi-Fi subnet (`192.168.*`) address priority, raised `16 MiB / 200,000 rows` initial profile limit, clear DEV-mode sync notice, and offline `.ikna-sync` delta file export/merge.
- Replace Cobalt with **Moss/Olive**, add smooth palette color crossfade, boost deck background visibility on pure-black Zero dark palette, fix Android tactile sound streaming (`MODE_STREAM`), smooth mobile card swipe exit with clipped bounds, and redesign the desktop update prompt.
- Document deferred tracks in `docs/planned/PLANNED-ROADMAP.md` and organize `docs/` into `completed/`, `planned/`, and `contracts/`.

### 0.12 application round 62 — Windows private sync storage

- Replace unsupported Windows owner-only File permission toggles with verified
  NIO ACL handling; retain exact POSIX modes on supported systems.
- Protect private directories and existing state before reads, create restricted
  temporary files before writing, and retain atomic replacement and fail-closed
  checks. Reject symbolic links and Windows reparse-point leaves.
- Add isolated permission regressions and a native Windows CI gate before the
  existing packaged selftest. See [Round62](docs/ROUND-0.12-62-ru.md) for evidence
  and the remaining hosted Windows acceptance requirement.

### 0.12 application round 61 — desktop release dependency warnings

- Bound optional OkHttp platform and unused Tink provider/downloader warnings to
  twenty exact referring classes; retain shrinking and rejection of unexpected
  missing dependencies. Installer artifact failure remains strict.
- Add a CI warning-boundary check and an optional real ProGuard dependency smoke
  harness. See [Round61](docs/ROUND-0.12-61-ru.md) for executed evidence and the
  distinction from a Windows installer or complete project build.

### 0.12 application round 60 — CI checker compatibility

- Repair stale tracker-key, current-query-schema and migration-range assertions
  in three Python checkers; preserve application source and historical invariants.
- Run the exact twelve-command Python validation step successfully, without
  claiming a new complete GitHub/Gradle/device run.

### 0.12 application round 59 — open-session synchronization safety

- Invalidate stale Android/Desktop presentation after committed sync and inspect
  existing plans on foreground return without automatically admitting work.
- Missing or replaced plans require explicit Continue. Preserve accepted writes,
  suppress obsolete asynchronous publications and retain unchanged optional batches.
- Notify only after meaningful committed changes, including donor content changes;
  duplicate receipts do not interrupt unchanged sessions. See
  [Round59](docs/ROUND-0.12-59.md) for verification scope and physical-device limits.

### 0.12 application round 58 — local main-lesson completion boundary

- After an ordinary Android answer commits, read global required-plan completion
  and remove locally tracked answered repeat copies while retaining unanswered
  planned/explicit extra cards. Preserve grading, FSRS and required credit.
- Serialize advancement after durable writes and prevent superseded answer
  callbacks from replacing a newer reload. Undo/restart keep persisted meaning.
- Concurrent sync refresh of an already-open session remains a separate known
  gap. See [Round58](docs/ROUND-0.12-58.md) for scope and actual verification.

### 0.12 application round 57 — review duration integrity

- Measure new answer durations with a monotonic clock and normalize ordinary and
  optional records to the existing Android 0..120000ms bound on both platforms.
- Reject negative JSONL durations before restore preparation; preserve valid
  historical long records and reject daily active-time overflow atomically.
- Existing immutable events are not repaired or rewritten. See
  [Round57](docs/ROUND-0.12-57.md) for actual verification status and limitations.

### 0.12 application round 56 — optional hard-card review

- Add explicit finite hard-card batches after the global required lesson, using
  normal grading and FSRS while preserving required completion/new-card credit.
- Persist optional purpose through Undo, replay, backup and sync; migrate schema14
  without changing old event bytes, and require purpose-aware wire envelope4.
- Separate factual and goal-eligible display counts; isolate desktop deck-session
  async state and optional Undo. See [Round56](docs/ROUND-0.12-56.md) for actual
  verification status and [compatibility](docs/OPTIONAL-HARD-REVIEW-0.12.md).

### 0.12 application round 55 — process interruption evidence

- Add independent JVM peer tests that force termination before page commit and
  after commit/before acknowledgement, then verify restart, exact Undo/history,
  checkpoints, reference replay and no-op convergence.
- Production behavior and schema remain unchanged from Round54. See
  [Round55](docs/ROUND-0.12-55.md); process termination is not power-loss or
  physical-device acceptance.

### 0.12 application round 54 — incremental journal exchange

- After explicit version-3 profile approval, exchange bounded event inventories
  and missing payloads with transactional durable checkpoints and schema13.
- Preserve portable identity, Undo dependencies, current history/content guards
  and restart safety; migrate known schema12 adopted/recovery slots explicitly.
- Distinguish current journal catch-up from profile consent and historical
  transport success; retain actionable page errors across control-only traffic.
- Align canonical page/wire byte accounting without increasing transfer caps.
  Initial profile limits and whole-history replay costs remain. See
  [incremental scope](docs/SYNC-INCREMENTAL-0.12.md) and
  [Round54 evidence](docs/ROUND-0.12-54.md).

### 0.12 application round 53 — sync resource preflight

- Reject row/text-byte overflow before profile entity materialization without
  changing the existing transfer limits or truncating learning history.
- Read only active-history rows in SQL and apply the same bounded snapshot path
  to automatic journal exchange; retain originating cancellation.
- Surface a localized size error while retaining pairing, with real SQLite/TLS
  regressions and finite before/after capacity evidence. See
  [Round53](docs/ROUND-0.12-53.md); this does not implement paged transfer.

### 0.12 application round 52 — profile consent and recovery

- Add revision-bound mutual preview/approval before initial content/history merge,
  with explicit content conflicts and paired-device status/revocation in Settings.
- Add recoverable adoption into a separately verified database, a SQLite startup
  selector, schema12 operation/origin metadata and explicit restart/recovery.
- Add separately tested remote-storage encryption foundations; no real internet
  backend is connected. See [profile scope](docs/SYNC-PROFILES-0.12.md).

### 0.12 application round 51 — paired local journal sync

- Add opt-in automatic foreground LAN exchange with pinned TLS and explicit
  trusted-device pairing; keep settings and deck content local.
- Add immutable review/undo identities, transactional deterministic merging,
  and schema11 migration with database-resident reset boundaries.
- Preserve reset/restore recovery and reject old-generation resurrection;
  document limits, privacy and real-platform acceptance separately in
  [ROUND-0.12-51.md](docs/ROUND-0.12-51.md) and [SYNC-0.12.md](docs/SYNC-0.12.md).

### 0.12 application round 11 fix 1 — CI test corrections

- Correct DEV Browse blocker comparison and classic undo journal/count assertions.
  Add actual-SQL raw/valid count regression and missing-deck refusal assertion.
- Supplied CI confirms compilation/debug APK; corrected desktop rerun remains
  open. Application behavior, Catalogue workflows and build versions are unchanged.

### 0.12 application round 11 — classic cards and DEV tools

- Remove active cloze/reverse exercises and promotion. Keep classic full context,
  tap-to-reveal and existing rating/scheduling behavior. Retain historical data;
  exclude retired modes from live queues/plans without awarding new allowances.
- Add shared DEV feature launchers, read-only/copyable diagnostics, and a switch
  for ordinary product restrictions in the isolated developer profile.
- Preserve existing seeds, window fixes, Catalogue tools and dependency/build
  versions. Local checks and open runtime acceptance:
  [ROUND-0.12-11.md](docs/ROUND-0.12-11.md).

### 0.12 Catalogue round 08 — admitted Everyday selection review

- Bind non-publishing selection to the full Tatoeba-only pool and Part 7 report:
  hashes/counts, exact scope and every origin are checked. Report zero-source
  pairs/levels and retain bounded selected-material samples with provenance.
- Reject selection input/output aliases, including hard links; fail on damaged
  UTF-8; write identical gzip preview bytes across filenames/timestamps.
- Retain the full pool before optional selection in the existing admitted-pool
  workflow, enabling reuse after a selection failure. No admission/census rerun
  or publication is implied. Full corpus and human content review remain open.
- Record the owner's successful round-07 window check; preserve window source.
  Evidence and exact next-run instructions: [ROUND-0.12-08.md](docs/ROUND-0.12-08.md).

### 0.12 desktop window round 07 — first resized picture

- Prepare the existing child Canvas and Compose scene layout before a changed
  Direct3D picture draws, including scale/native-state changes; stable frames
  do not force layout. Preserve the renderer, title bar and prior bounds fixes.
- Add a bounded DEV-only geometry/picture trace with asynchronous disk writes.
  The owner confirmed the previous startup changes ran but artifacts persisted;
  this correction still needs real Windows acceptance. Seven Java headless
  groups pass; Kotlin/Gradle compilation is not available locally.
- Record source/input hashes and synchronize the open desktop status in
  [ROUND-0.12-07.md](docs/ROUND-0.12-07.md). Catalogue work remains unchanged.

### 0.12 desktop window round 06 — reviewed GLM/Catalogue integration

- Windows edge/corner drags now apply position and size in one native bounds
  write, preserving opposite edges and minimum size. Native frame style stays
  stable; the existing title bar, edge zones and cursors are retained.
- Restore waits for a native resize with matching requested/native Floating
  placement, ignores minimized peers and cancels stale requests. Corrections
  are atomic and skip matching bounds.
- Enable the pinned Skiko immediate Direct3D VSync path on Windows, preserving
  explicit overrides and renderer selection. Artifact-free motion still needs
  a fresh-process Windows visual check; this is not the newer live-resize fix.
- Review GLM's documentation-only output against the common round-04 base,
  remove unsupported Windows/atomic-frame conclusions and retain the reviewed
  observations. All round-05 Catalogue changes are included.

### 0.12 Catalogue evidence round 05

- Existing World run review pinpoints the failing final completeness gate after
  successful merge/attribution/normalization. The checkpoint preserves actual
  API evidence and keeps missing full-scan counters explicit.
- Full provenance artifacts retain native inputs, all shards and stable caches
  for 90 days. New shard reports pin alignment bytes; merged evidence contains
  input hashes and uncapped recovery lists with affected shard indexes.
- Offline merge review reuses a pinned retained artifact without fetching OPUS
  or article pages. Invalid/mixed evidence and output aliases fail closed; the
  full-scan gate remains strict. World freeze/publication is still open.
- At Catalogue-lane delivery application source remained the round-04 baseline.
  GLM review and the subsequent window implementation are recorded in round 06.

### 0.12 Hot Reload round 04

- Fixed the missing Windows recompiler entry point: Hot Reload 1.1.1 calls
  `gradlew.bat`, which now bridges to the supervisor's existing pinned Gradle.
  Continuous builds explicitly enable the daemon/file watcher.
- Expose child compiler/reload diagnostics in session logs and merge native
  stderr before Windows PowerShell's stop policy. Added Windows native-launch
  fixtures; actual Windows reload/visual acceptance remains open.
- Record minimal per-change documentation and Catalogue evidence requirements
  in CONTRIBUTING. No application UI, toolchain pins or Catalogue data changed.

### 0.12 visual/UX round 03 — reviewed Codex/GLM integration

- Desktop Browse header/cards now apply the existing 640dp width limit before
  filling available space; Settings jump strip, rule and list apply the same
  effective 1040dp cap instead of stretching beyond their reading measure.
- The shared Settings jump strip recalculates centring after measured label
  positions or horizontal scroll bounds change, including language/font changes.
  It still waits for vertical scrolling to settle and respects reduced motion.
- Search now rejects repeated Enter/NumPadEnter while a request is busy, matching
  its button; editing the query still invalidates older results. Its input/result
  columns also respect the existing 840dp cap on wide panes.
- Reviewed the GLM busy-guard and remaining Hot Reload path repair, removed an
  accidental source BOM and corrected audit evidence attribution. Plans retain
  pending integrated compilation/Hot Reload/platform acceptance.

### 0.12 admitted Everyday pool round 02

- A separate Tatoeba-only Part 7 tool validates all source/version pins, preserves
  merged provenance and retains a deterministic complete scoped candidate pool,
  coverage/rejection evidence, review samples and input/pipeline hashes.
- The manual admitted-pool workflow defaults to exact artifact reuse. Missing
  saved inputs fail explicitly; fresh detailed Tatoeba acquisition is a separate
  choice. The full pool is retained for later selection without another corpus
  download. No Catalogue assets are published.
- Existing workflow evidence and partial Android validation are recorded in
  `docs/ROUND-0.12-02.md`; completed source-admission experiments are not rerun.
- Reviewed GLM documentation repairs align desktop release names, translation
  counts and Hot Reload paths with source. The documentation map separates
  current owners from historical evidence; Linux locale checks and audit
  limitations are stated explicitly.

### 0.12 small-defect round 01

- Signal Frame hover arbitration now follows attached pointer-node lifetime and
  clipped hit bounds. A stale small hovered target cannot suppress an unrelated
  button; pointer movement restores hover after cancellation. Real Windows
  lighting-switch confirmation remains open in `docs/ROUND-0.12-01.md`.
- Palette previews follow DARK/GREY/SYSTEM lighting instead of classifying grey
  as a light background. Android uses the existing shared grid, including
  appearance/focus treatment; tile and caption expose selected radio semantics.
- The Android CI shell self-test reports a reasoned skip when Bash is absent.
  Other checks continue to run.
- Catalogue census byte accounting preserves LF/CRLF/CR for plain and gzip
  UTF-8 input and verifies exact totals against BUILD metadata.
- Active 0.12 plans separate implemented work, historical evidence and open
  platform checks; design facts and local memory guidance are synchronized.

### The grey lighting and a centred desktop

- **"Светлая" is gone: the second lighting is grey.** Every palette ships as dark and grey — the grey room carries a whisper of the palette's hue, the accent is a desaturated pass of its own colour, and white appears no more often than in the dark lighting. A stored light choice resolves to grey, and "as the system" maps a light phone to grey.
- **Panes separate by surface tone.** The desktop deck column wears the panel tone; the 1dp divider line is gone.
- **A centred reading measure on desktop.** Session, statistics, search, add-deck, catalogue and backup compose around a centred column instead of hugging the deck list; the session's chrome, hint and card share one measure.
- **The session header is grouped.** The counter, its row and the keyboard hint (built from the user's actual bindings) sit together, and the duplicated word "today" is gone. The settings jump strip aligns with the sections again after a drift regression, and its edge labels sit where the content sits.
- **The today block reads as one line.** "Today · 5 cards · →" is set in one size and weight -- the oversized figure is gone, and the digits keep their mono face.
- **Statistics speaks in deltas and capabilities.** "Targets with history" becomes "phrases in study", the answers counter shows the 30-day delta, the retention corridor names the schedule as well chosen, "requires attention" becomes "worth strengthening", and the 14-day forecast folds behind a tap leaving tomorrow's count in the open. Research map: docs/rele.md У11-У13 (pending owner review).
- **Every desktop pane title reads in one style** (headlineSmall) -- the mixed display/title sizes are gone, pinned by a source-contract test.
- **The Browse top bar joins the feed measure** (640dp) instead of stretching edge to edge.
- **Statistics disclosures carry the Signal Frame**, and the deck-import phase states honestly that large decks build slowly instead of promising a duration.
### 0.11.0 runtime correctness checkpoint

- Reworked Statistics around evidence rather than obligations: the invented daily norm and duplicate Today counters are gone; History now reports unique targets with review history, total answers and active days in the last 30 days. Low-sample retention and time-of-day analysis use the app's lattice waiting state, troublesome targets are labelled as requiring attention, and the 14-day chart is explicitly a scheduler forecast rather than a quota.
- Fixed cold-start rollover: an unanswered first batch is reused after the 04:00 study-day boundary instead of issuing another six cards.
- Fixed Catalogue v2 shared-target counting: the global Today counter and Android widget now count unique scheduled card keys, not the sum of overlapping deck memberships. Per-deck counters remain membership views.
- Added a governor regression test for the unanswered first-batch rollover.


Every release is built by GitHub Actions from the tag it is attached to. Android,
Windows and Linux artefacts on a release page come from that exact commit. Versions
are `MAJOR.MINOR.PATCH` plus an epoch word; Android also carries a monotonically
increasing `versionCode` for safe in-place updates.

This project keeps one rule above all others: **the review log is never rewritten
and never dropped.** Any change that would touch it is listed here explicitly.

From `0.1.0 proof` onward a version is a number **and an epoch word**, and tags
replace the space with a dash: `0.1.1 press` is tagged `v0.1.1-press`. What the
words mean and what a number promises inside an epoch is written down once, in
[`docs/VERSIONS.md`](docs/VERSIONS.md).

## 0.11.0 press

### Interface correctness, developer-mode switching and the research base

- Fixed the desktop compilation blocker: three `IknaChip` calls in `SettingsPane.kt` passed the click handler as a trailing lambda that landed in the `modifier` parameter; named `onClick` arguments restore the build. The snapshot's own contract test for the deck row was stale in the same way and now asserts the current modifier chain (`MobileDeckUiContractTest`, recorded as IKNA-T-004).
- Closed the platform-font gaps in the shared typography: `headlineLarge`, `titleLarge` and `titleSmall` now exist in the base typography and follow the selected main face, so Browse prompts, deck/voice subtitles and the Anki import header stop falling back to the system font. The system-font appearance mode (`FontMode.SYSTEM`) is retired — its chips are gone from Settings on both platforms, and stored settings and backups that named it migrate to Geologica.
- Settled the Browse reading measure: the feed column is capped at 640dp on desktop and Android, long prompts read at a 26sp leading that matches the app's prose rhythm, and the provenance block is separated by its own gap.
- The memory lattice now breathes in the window chrome: `IknaMemoryAmbientStrip` repaints the deck-header ladder on the title bar and the bottom bar, where a few marks dissolve while others appear on one deterministic 36-second cycle. With animations off the strips are exactly the static field. The signal frame keeps its tuned motion — a bordered control now shows keyboard focus through its own boundary instead of the root overlay.
- Signal frame scrolling defects are fixed: bordered (Outer) controls answer the overlay only with pointer presence, and an outer frame that loses the pointer cuts to zero alpha instead of running its fade at a position the control has already scrolled away from. A ring can no longer trail a selected control over unrelated text; hex and text fields, palette tiles and the Browse source link carry focus in their own boundary, and the deck rows stay free of added outlines.
- Developer Mode is now actually switchable: the hot-reload launcher stamped `DEVELOPER` into the isolated profile on every start, overwriting the in-app "return to normal mode" choice; the stamp happens on the first run only. While the developer profile is active, Settings → Rare opens the advanced block with the way back already visible.
- Documentation: added `docs/rele.md` (a verified research base mapped to improvement opportunities — spacing ridgeline, successive relearning, pretesting, computer-based feedback, hypercorrection, overlearning dosage, morphology, implementation intentions) and `docs/ai-audits.md` (usability, corner-geometry, accessibility, duplication and deferred-debt audits; the deck-row TERMINAL suspicion is a false alarm, while `AnkiText`/`AnkiProto`/`DeckLanguage` are real per-module copies). `docs/DESIGN.md` records the signal-frame focus split, and `docs/modern_PLAN-0.11.md` closes the Track C rhythm item, the Track J lattice items and the Signal Frame tuning (owner decision), and records the two-appearance decision: variant 1 is the shipped angular system, variant 2 will try rounded corners from one component tree.

### Usability: explanations, scope wording and settings grouping

- Catalogue rows explain a disabled download: while another deck is downloading, the greyed-out button now says so ("Waiting for another download to finish") instead of leaving a dead control.
- Erase-everything wording now includes the installed decks on both platforms. The desktop erase text is its own honest wording — deck texts are saved to the export folder first, the answer log is not and must be exported beforehand — instead of repeating the Android-only Documents/ikna promise.
- Settings → Rare groups the advanced block with a "Diagnostics and maintenance" subheading between Developer mode and Erase everything, and the desktop erase heading now matches the app's title style.
- Portuguese is registered in `locales_config.xml`, so the Android 13+ per-app language picker lists all seven interface languages.
- Screen-reader labels for the interactions that had none: the session card's tap, the source links in a session and in Browse, the deck rows and both Today blocks now announce their action (`onClickLabel`), with the four new names translated in all seven languages.
- Housekeeping: the palette checker's stale `IknaToggle` assertion was updated to the shipped variant-aware knob travel.

### Parts 6/8/9 corpus decision gates

- Froze the conservative 0.11 admission decisions from the completed evidence runs: MASSIVE is not admitted to production and Tatoeba remains the Everyday source; the all-direct-pair WikiMatrix expansion is not admitted and remains behind explicit `review` rules rather than score-only promotion.
- Tightened the experimental MASSIVE adapter for future re-evaluation: localized rows now require positive slot judgments, consistent `annot_utt`/`slot_method` metadata, and reject upstream slot values marked `localization`, preventing locally substituted people/places/artists from being treated as literal bilingual equivalents.
- Added a fail-closed Global Voices live article-manifest builder. OPUS document date/slug identity may propose one page, but a manifest row is written only after the page is fetched, the resolved/canonical URL remains on `globalvoices.org`, and credited contributor metadata is present.
- Recorded the decisions and evidence in `docs/PARTS-6-9-DECISION-RECORD.md`; the World workflow now builds bounded live attribution evidence automatically when no pre-audited manifest override is supplied.
- Confirmed the World gate on live data: the bounded en-es run verified 300/400 selected Global Voices documents and retained 20,881 fully attributed aligned rows. Added a separate full-provenance workflow that partitions all referenced documents into stable SHA-256 shards, restores per-shard caches across reruns, retries transport failures, merges manifests deterministically, and fails the completeness gate until every document has a final provenance outcome.

### Parts 8-10 direct Knowledge, World provenance and deterministic selection

- Added an all-direct-pair WikiMatrix Knowledge experiment with an explicit per-pair `review / accept / reject` score policy; missing pairs are never pivoted through English and no reviewed threshold is inferred from file existence alone.
- Added OPUS XCES document mapping plus a fail-closed Global Voices attribution resolver. World rows require a real `globalvoices.org` article URL and credited contributors; unresolved documents are reported and excluded instead of receiving guessed metadata.
- Added a disk-backed, non-publishing catalogue selection engine. It measures eligible exact targets before choosing them, ranks deterministically by frequency/evidence/source diversity, can use confident lemma evidence only for diversity, rejects near-duplicate alternate contexts, and never pads thin decks.
- Wired Part 10 selection reports into the Everyday and Knowledge experiment workflows so the next real-data run exposes selection/budget/thin-deck behaviour before Part 11 content freeze.

### Parts 6-7 Everyday source experiment

- Added MASSIVE 1.1 as a source-registry `candidate`, not a production-ready source. Candidate corpora can be normalized and audited, while the normal Catalogue v2 builder fails closed if asked to publish them.
- Added a direct multiway MASSIVE adapter for the eleven supported ikna languages. Shared MASSIVE ids align locale utterances without an English or machine-translation pivot; stable locale/id source references are kept in candidate provenance.
- Added a conservative human-judgment pre-filter for localized MASSIVE rows using naturalness, spelling, target-language and intent judgments before the ordinary ikna target sieve. The original `en-US` SLURP seed has no localization judgments by upstream design, so it skips only this source-specific vote gate and still goes through the ordinary sieve and manual samples.
- Added the non-publishing `catalogue v2 everyday experiment` workflow and `everyday_rebuild.py`. It measures MASSIVE-only eligible targets and potential extra contexts relative to Tatoeba in one combined frequency space, produces deterministic samples for every directed pair, and writes an exact-deduplicated Everyday preview pool that preserves both source origins on cross-source duplicates.
- The workflow records the MASSIVE 1.1 archive SHA-256 and embeds its prefix in `sourceVersion`; no source is promoted automatically from counts alone.

### Part 5 supply census

- Added a non-publishing `catalogue v2 supply census` workflow and `tools/catalog/supply_census.py`. The census measures all eligible exact targets before `max_deck` separately from what the current capped first pass selects, so a thin source can be distinguished from an artificially truncated deck.
- WikiMatrix planning can now enumerate every direct pair among the supported languages. The Part 5 workflow probes those files and streams only the measured high-score prefix into ingestion, recording missing pairs and acquisition-capped lower bounds instead of silently treating either as corpus scarcity.
- Hardened bounded WikiMatrix streaming for GNU gzip broken-pipe behavior: a `curl=23` / `gzip=1|141` early stop is accepted only when the downstream reader exited cleanly and a complete valid `max_rows` prefix was written. Supply and Knowledge workflows share the same tested validator.
- Normalized candidate staging now keeps per-pair input/unique/duplicate counts for diagnostics without changing deck output. WikiMatrix TSV ingestion accepts stdin for bounded streaming in CI.
- Removed the repository-wide GitHub download-count badge from both README language headers because the counter is not reliable enough to present as product evidence.

### Documentation checkpoint

- Reworked the remaining 0.11 roadmap into smaller integer parts (5-17) so supply census, corpus admission, collection rebuilds, selection policy, final census/storage, target relations, context history/policy, transfer experiment and release validation each have one owner. Added `docs/CORPORA-0.11.md`: Tatoeba remains the Everyday baseline, MASSIVE 1.1 is the only new 0.11 production candidate and must pass a measured quality gate, WikiMatrix moves toward measured direct-pair coverage, Global Voices keeps its record-attribution gate, and FLORES-200 is reference/QA material rather than deck supply.
- Finished the Part 4.5 Catalogue readiness gate: meta-info now reports human card counts, the last index deck, full per-deck inventory, collection/level/language/pair/source breakdowns and per-language morphology; deterministic manual samples and a separate `CATALOGUE-V2-READINESS` report distinguish blockers from review warnings.
- The standalone meta-info workflow now defaults to the latest successful Catalogue v2 Actions artifact (or can inspect the public release), so an experimental build can be audited without rebuilding corpora. Catalogue v2 publication now keeps `BUILD.json`/`BUILD.md` beside the deck assets before uploading `index.json` last, allowing later release census runs to verify the exact build.
- Added Part 4.3 as a bounded, lossless storage experiment: a standalone repacker plus manual workflow now downloads an existing Catalogue v2 Actions artifact, measures pair-local and learning-language pooling without rebuilding corpora, verifies row/census integrity, and reports cold-install cost before any client-format decision.
- Recorded the measured Catalogue v2 storage baseline: 3,108.4 MiB raw, 387.1 MiB gzip (12.5%), and clarified that compression alone does not remove cross-deck duplication.
- Added `docs/UNSCHEDULED.md` for ideas with no release/date commitment; those ideas may be changed or rejected freely and do not block 0.11.

Android release unit tests can now exercise the shared Catalogue v2 gzip decoder across the `:app`/`:shared` module boundary; the decoder remains a pure bounded helper and the catalogue format itself is unchanged.

Catalogue v2 deck storage is now losslessly compacted as deterministic gzip
JSONL. The importer still receives the exact same logical rows after
decompression, while `index.json` records compressed and uncompressed sizes
separately and carries three preview rows per deck. The pre-publication census
now reads compressed assets directly and cross-checks its totals against the
same build's `BUILD.json`, so an old public-catalogue report cannot be confused
with the current v2 build.

Catalogue v2 CI corpus downloads are atomic, resumable and retried on transport failures (including connection resets); downloaded archives are validated before ingestion, and UD clones retry over HTTP/1.1.

The 0.11 checkpoint also fixes the compact Android home-screen widget: the count and its localized noun now share one baseline inside the declared 2 x 1 cell, and the provider no longer advertises an unrealistically short 40dp minimum height that allowed launchers to clip the number. Major README sections regain their emoji navigation markers, and `CONTRIBUTING.md` plus `docs/PLAN-0.11.md` now document how to work on the repository and what still blocks the release.

The 0.11 cycle starts with an architecture contract rather than a UI feature. The
learning engine is being split conceptually into scheduling, workload, target,
context, transfer and grading responsibilities, and learning claims now carry an
explicit evidence status in `docs/SCIENCE.md`.

The first data decision is **Catalogue v2**. A full census of the published
catalogue showed that the existing assets already contain large amounts of
exact-target reuse across distinct source contexts, so v2 extends that data model
with collections, structured provenance, target/context identity and morphology
metadata. No runtime context-rotation policy or FSRS weighting changes in this
foundation step.

Catalogue v2 keeps the fixed GitHub release tag `catalog`; the release title becomes
`Catalogue v2` only when v2 assets are published. The specification preserves the
old index/card fields so older builds can ignore the new metadata safely.

The second foundation step adds the source-ingestion boundary without rebuilding
the published catalogue. Tatoeba, WikiMatrix and Global Voices now have explicit
source policies, offline adapters and one normalized candidate format. Licence and
provenance are gated before a candidate can move toward publication: Tatoeba can
retain contributor metadata from its detailed export and real runs must pin the
weekly export version; WikiMatrix keeps its alignment score and handles physical
TSV direction explicitly; Global Voices candidates require article URL and
contributor metadata instead of accepting an attribution-poor parallel-text dump.
Exact duplicates can merge inside a collection without losing their source origins.

The third foundation step adds pinned offline morphology enrichment. UniMorph is used
only when a written form has one unambiguous lemma; Universal Dependencies can add
lemma, UPOS and canonical CoNLL-U FEATS when an exact context or form-level evidence
is unambiguous. Conflicting or syncretic forms stay at identity instead of being
guessed. Every morphology input is source/version/hash pinned and passes a per-dataset
licence gate; rule v1 does not change target identity or runtime scheduling.

The fourth step adds the first full Catalogue v2 rebuild path without publishing it
by default. Tatoeba is ingested in one matrix pass for `Everyday`; bounded WikiMatrix
hub pairs add both directions for `Knowledge`; Global Voices remains blocked from
automatic publication until record-level article/contributor attribution is present.

Part 4.1 corrects the target/context model before that rebuild is accepted. One deck
row is now one learning-target membership; additional natural source contexts are
nested under that target instead of masquerading as independent cards. `targetId`
is catalogue-global for the same exact target across collection, level and meaning
language decks. Local database schema 10 adds explicit many-to-many deck membership
and stored source contexts, so installing the same exact v2 target from Beginner,
Middle or another collection reuses one FSRS history instead of creating parallel
cards. Existing v1/hand-made chunks keep their old ids and migration 9 -> 10 only
backfills membership/context rows; review rows are untouched. The builder reports
unique targets, deck memberships and contexts separately. The workflow keeps a
conservative 3,000-target default, while full census runs can explicitly request
8,000 unique targets per collection/level deck. Mature v1 segmentation, sieve,
level and UTF-16 rules are
frozen in a source-independent core and parity tested; the existing phonetics
pipeline remains available for the final v2 rebuild. The public `catalog` release
is still changed only by an explicit reviewed publish.

See [`docs/CATALOGUE-V2.md`](docs/CATALOGUE-V2.md),
[`docs/MORPHOLOGY.md`](docs/MORPHOLOGY.md),
[`docs/ROADMAP-0.11.md`](docs/ROADMAP-0.11.md),
[`docs/PLAN-0.11.md`](docs/PLAN-0.11.md) and
[`docs/LEARNING-ENGINE.md`](docs/LEARNING-ENGINE.md).

## 0.10.0 press

One study system, three platforms. The same scheduler, governor, decks and review
history now run on Android, Windows and Linux, while the study loop learns a few
new ways to stay out of the learner's way: pronunciation can be printed instead of
spoken, familiar cards can be browsed without pretending that reading was recall,
and optional local evidence can tune both grading and FSRS without rewriting the
past.

**The append-only review log is preserved.** Database schema moves from 4 to 9.
Existing review rows are never rewritten or deleted: migrations only add nullable
observation/decision fields to `reviews`, two pronunciation columns to `chunks`,
one immutable FSRS snapshot field, and a separate `browse_exposures` table.

### Windows and Linux are release targets

- The shared Kotlin/JVM study core now powers Android and desktop from the same
  repository. Windows ships as both a per-user NSIS installer and a portable zip;
  Linux ships as a single x86_64 AppImage. No separate Java install is required.
- Desktop keeps the same decks, catalogue, sessions, search, statistics, settings,
  Anki import, backups and restore logic. Space reveals, A/D answer after reveal,
  and Z undoes. Wide windows use a two-pane layout instead of stretching a phone
  column across the screen.
- Windows gets an ikna-drawn title bar; Linux keeps native window decorations.
  Desktop update checks open the release page rather than self-installing.
- Voice, the Android home-screen widget and Android reminders remain Android-only.
  The Windows executable is unsigned; the Linux AppImage may require FUSE 2 or
  `--appimage-extract-and-run`. Details and build constraints are in
  [`docs/DESKTOP.md`](docs/DESKTOP.md).

### Pronunciation can live on the card

- Catalogue cards can carry IPA for the learned phrase and context. The deck can
  show IPA, an English-readable respelling, or nothing, with the choice made per
  deck rather than globally.
- Production prompts never print the pronunciation of the missing answer. The
  exact IPA stays in the deck file; respelling is computed locally so a later app
  can improve it without rebuilding old decks.
- The catalogue build pipeline can generate transcriptions for supported languages.
  A deck downloaded before phonetics existed continues to work; it simply has no
  pronunciation data until replaced by a newer catalogue build. See
  [`docs/PHONETICS.md`](docs/PHONETICS.md).

### Two intentions, automatic derived grades

- The visible contract is binary: reveal, then answer **do not know** or **know**.
  Swipe remains the pointer gesture; desktop adds A/D. There is still no four-button
  confidence choice.
- After enough clean, same-input personal timing history exists, a successful
  answer can be refined automatically to HARD or EASY. Required
  reveal is verification, not a peek. Interrupted, mixed or insufficient evidence
  falls back to GOOD.
- Derived schedules are bounded to 70–130% of the GOOD result; HARD cannot lengthen
  and EASY cannot shorten. Original binary input still drives governor accuracy,
  daily statistics and component learning. See [`docs/GRADING.md`](docs/GRADING.md).

### Local FSRS fitting is wired in

- Local fitting runs only after a quiet period and only when enough scored history
  exists. It trains on older answers, validates against held-out recent answers and
  accepts only a result that beats the default FSRS-6 weights by the configured
  margin.
- Accepted current-history candidates can activate automatically; rejected, stale,
  cancelled or invalid fits never do. Full accepted/rejected fits are limited to
  once per 30 days, while too-few-data eligibility can be rechecked daily.
- A fit affects future answers only. Existing due dates and history are not
  bulk-rewritten. Each review records the FSRS parameter snapshot used for replay,
  so restore does not silently reinterpret history with today's settings. See
  [`docs/FSRS-OPTIMIZER.md`](docs/FSRS-OPTIMIZER.md).

### Browse is reading, not review

- Familiar cards gain a limited Browse mode after the required daily plan is done.
  The card is already revealed, advances only forward and carries **NO RATING**.
- Browse has its own exposure log and safety gates. Every three required cards from
  completed plans earn one Browse card, subject to daily, backlog, return-mode and
  accuracy limits. Reading a card never becomes a recall outcome and never advances
  its FSRS schedule.

### The catalogue pipeline understands CJK boundaries

- Chinese and Japanese now use ICU dictionary word segmentation at catalogue-build
  time; Korean uses written-word boundaries. The original eight space-delimited
  languages keep their existing Unicode word logic.
- Offsets are stored in UTF-16 units to match Kotlin/Java strings, so supplementary
  characters cannot move a cloze target. ICU and its dictionary data are build-time
  dependencies only; no segmenter or language model was added to the app.

### Backups and portability

- Desktop can save and restore one portable ikna bundle containing the material
  needed to move an installation between machines; it can also emit phone-compatible
  export files. Restore continues to replay timestamped answers rather than trusting
  copied schedule state.
- Windows data lives under `%APPDATA%\Ikna`; Linux data lives under `~/.ikna`.
  Removing the program preserves that data unless an explicit purge is requested.

### Release and build hardening

- Kotlin moves to 2.2.20, Compose Multiplatform to 1.8.2 and Room to 2.7.2 so the
  shared desktop target can compile beside Android. Android remains `minSdk 29`,
  `targetSdk 35`, scheduler version 6 and FSRS-6.
- CI now exercises Android, Windows and Linux packaging, Windows installer
  install/uninstall paths, Linux AppImage self-tests, grading fixtures, migration
  paths, localization parity and optimizer contracts before release artefacts are
  published.

## 0.9.0 press

Bring your history, keep your rhythm. The Anki bridge is this release: an `.apkg`
from any version of Anki reads, nothing is asked at import but which file, and
Anki's own decoy card is refused instead of imported as a flashcard. Nothing here
was compiled on the machine it was written on — the release workflow builds it and
runs the tests from the tag.

**The review log is untouched.** No row is rewritten, dropped or re-typed by
anything below. The one migration adds columns to a derived table only.

### An export from a current Anki reads

- Anki 2.1.50 and later write schema 18: `col.models` and `col.decks` are left
  empty, and notetypes, fields, templates and decks live in their own tables with
  the parts that are not columns encoded as protobuf blobs. The bridge read the
  JSON only, found no notetype, and reported a perfectly good file as unsupported.
  Exporting with “Support older Anki versions” was the only way in.
- Added `AnkiCollection`, which tries the JSON and then the tables, and
  `AnkiProto`, which reads two things out of those blobs: whether a notetype is
  cloze, and the two sides of a template. `AnkiProto` is not a protobuf library —
  it walks tag/value pairs, skips what it was not asked for, and returns null on
  anything that does not add up, which every caller already handled.
- Deck names in the table form nest with `U+001F`; that is turned back into `::`.
- Neither shape changes anything after the notetypes are known, so cloze
  boundaries, the shape ladder and every refusal behave exactly as before.

### Any file Anki wrote is opened the long way round if it has to be

- Every member of the package that could be a collection is now tried in turn
  instead of only the first one found. One awkward member -- a decoy left for
  older readers, a name a later Anki adds -- used to end the import while the
  real collection sat in the same file, untouched.
- When neither shape gives up its notetypes, the notes are read on their own
  instead of the file being called unsupported: first field to the front, the
  rest to the back, cloze recognised from the text itself. Those cards are
  counted as recovered from fields in the report, so the long way round is
  visible rather than silent. Only a file with no notes and no cards at all is
  refused now.
- A missing or unreadably wide legacy `col` row costs a creation date, not the
  import.

### Anki's “please update” card is refused, not imported

- A modern export ships a decoy `collection.anki2` holding a single card that asks
  the reader to update Anki and import again. Preferring `collection.anki21b` by
  name already avoided it; a package that yields nothing else now fails with a
  message that says to export again, instead of installing a deck whose only card
  is that notice.

### The language of an imported deck is worked out, not asked

- The import screen asked for one language and applied it to every deck in the
  file. A collection can hold German, Japanese and a chemistry deck at once, so
  one answer was wrong for at least two of them.
- `DeckLanguage` decides per deck: a language named in the deck title wins, exam
  names included; then the script of the cards; then accented letters and the
  short function words a language cannot write around. Cards and meanings in the
  same language, when that is the language the app is read in, is a subject deck
  rather than a language deck.
- When nothing can be told apart the deck gets no language, which withholds one
  step of the ladder. A wrong language would put a voice and the wrong alphabet
  behind every card in the deck, so the blank is the smaller mistake.
- The report lists what each deck was decided to be, and the deck's own page still
  has the language chips, so correcting a guess is one tap where the deck already
  is.
- The import screen has nothing left to answer but which file.

### An imported deck arrives at nothing, like every other new deck

- A deck from Anki used to land showing 100% done and switched on. It arrived
  with a card for every note, and the deck list counted card rows -- so a deck
  nobody had opened yet looked finished, and ten decks at once started rewriting
  today's plan.
- Progress through a deck now means what has been answered here since the deck
  arrived, which is nothing on the day it arrives and the same measure for a deck
  that came from the catalogue. The imported schedule is untouched: those cards
  still come back when their own history says they should.
- An imported deck arrives switched off. Switching it on is one tap, and the
  choice is remembered when the same deck is imported again.
- A deck keeps the date it first arrived when a newer version of it is installed,
  so an update no longer resets its progress.

### The way out of a screen is always at the bottom

- Statistics and the deck list had it at the bottom; the catalogue, add a deck,
  move from Anki, a deck, deck search, settings and voices had it at the top left
  -- a reach across the whole phone for the most-used control in the app. All of
  them now put it in the same bar at the bottom, where a thumb already is.

### Progress under one percent draws nothing

- One answered card in a deck of six hundred used to put a hair of colour in the
  bar beside the figure “0%”. The figure is in whole percents, so the bar now
  agrees with it and stays empty until there is a percent to show.
- How far through a deck you are now sits beside today's figure on the deck
  row instead of under the bar. Under the bar it gave a switched-on row a
  fourth line and a shape none of the other rows in the list had; beside
  today's figure it costs no height at all.

### Fewer words on the way in

- Twelve explanations across the catalogue, statistics, settings, onboarding and
  the deck screens said in three sentences what one says. Cut to one, in all six
  languages.
- Two of them had also become false: both told the reader that a deck's language
  is asked at import.
- The explanations on the add-deck screen now sit in the same bordered panel the
  import screen uses.

### Release builds warn about nothing

- commons-compress carries optional XZ and Brotli branches that ikna never calls,
  and R8 warned about both on every release build. Two `-dontwarn` rules, each
  with the reason next to it.

### What is checked

- `AnkiProtoTest`: 11 cases over the blob reader — both template sides, every wire
  type skipped, an absent field, the wrong wire type, an over-long length, an
  unterminated varint, a group refused.
- `DeckLanguageTest`: 13 decks — name hints, scripts, Ukrainian told apart from
  Russian, Polish from English, a subject deck, a translated deck, bare words,
  digits only, an empty deck, and a regional app language.

### Search finds phrases in the middle of a sentence again

- Deck search was a `LIKE '%term%'` scan over the loaded packs. That is fine at a
  few thousand chunks and it is the wrong shape at the catalogue's size.
- Added an FTS4 index over `chunks` (`text`, `contextSentence`, `translation`),
  kept in step by triggers, plus a `MATCH` query with the same prefix boost and
  the same ordering as before.
- The scan stays as the fallback and is now documented as one: if the index is
  missing or a query cannot be parsed, search still works, only slower. Nothing
  fails because the fast path failed.
- The index is a plain SQL table rather than a Room `@Fts4` entity, deliberately.
  Room would validate DDL it did not generate and crash on open; the price of
  hand-rolling it is one `@SkipQueryVerification` and a best-effort read path,
  which is the cheaper of the two failure modes. See `data/db/ChunkFtsIndex.kt`.

### The governor log now records what it decided with

- `docs/GOVERNOR.md` promised that every decision is logged with its inputs. Nine
  of the thirteen signals were not stored, which made the log unable to answer
  the one question it exists for: why was today capped.
- `governor_log` gains `activityRatio`, `daysSinceStart`, `cleanDays`,
  `newIntroducedLastWeek`, `totalReviews`, `daysSinceReturn`, `overheated`,
  `newCeiling` and `gate` (database version 4, migration 3 → 4). Additive, with
  defaults, on a derived table; existing rows keep their meaning and the reason
  string is unchanged.

### Release builds are shrunk

- `isMinifyEnabled` was false and `proguard-rules.pro` had therefore never run.
  Both are on now, with keep rules that each name the thing they protect: the
  serializers the pack format needs, the JNI surface of the speech runtime and
  the Zstandard decoder, and the reflective construction of the three workers.
- Line numbers are kept in release builds so a pasted stack trace stays readable
  without a mapping file uploaded to anybody.
- `resourceConfigurations` is pinned to the six languages the app actually
  translates, which drops the rest of the AndroidX strings from the APK.
- **This is the riskiest change in the batch.** A wrong keep rule shows up as a
  release-only crash, so `assembleRelease` plus a run on a phone is required
  before this ships — particularly voice and deck download.

### Local FSRS optimiser (estimator only, nothing wired in)

- `domain/fsrs/FsrsOptimizer.kt` fits the twenty-one FSRS-6 weights from this
  phone's own review log. It predicts through the shipping `Fsrs` code rather
  than a copy of the formulas, scores binary log loss on answers a day or more
  apart, pulls towards the published defaults, and is deterministic.
- It replaces the defaults only if the fit beats them on the last 30% of the
  timeline, which it never trained on. On short logs it refuses outright.
- Prototyped on synthetic logs before being written: the gate rejected two of
  three fits, and the fits that won on prediction sat *further* from the
  generating weights than the defaults did. Both results are in
  `docs/FSRS-OPTIMIZER.md`, along with the exact wiring steps left, which are
  deliberately not taken in this batch.

### Smaller things

- Predictive back is opted into (`enableOnBackInvokedCallback`). Nothing in the
  app intercepts back, so this is the system animation and nothing else.
- `res/xml/backup_rules.xml` is deleted along with `fullBackupContent`. With
  `allowBackup="false"` the platform never read either, and a second file
  describing a backup that cannot happen is a good way to get the privacy story
  wrong later.
- `docs/ARCHITECTURE.md` no longer claims the app has no user settings, and
  `docs/GRADING.md` no longer dates its own status to `0.1.0 proof`.
- New: `docs/FSRS-OPTIMIZER.md`, `docs/REFACTOR.md` (the plan for splitting
  `LearningRepository` and `SettingsScreen`, including which invariants a split
  may not break).
- Tests: `FsrsOptimizerTest` (refusal, determinism, bounds, the gate's promise,
  the direction of the loss) and a 3 → 4 migration test.
- Still to do on a machine with the toolchain: `./gradlew testReleaseUnitTest`,
  `assembleRelease`, `connectedDebugAndroidTest`, and committing the generated
  `app/schemas/dev.ikna.data.db.IknaDatabase/4.json`, which carries an identity
  hash and cannot be written by hand.

### Anki bridge

- **+** → **Add a deck** → **Move from Anki** reads an `.apkg` on the phone and
  commits it as ordinary ikna data. The package is opened read-only and never
  modified, the import makes no network request, and nothing is uploaded.
- Accepted collection members are `collection.anki2`, `collection.anki21` and
  `collection.anki21b`, raw or Zstandard-compressed, exposing the classic
  `col / notes / cards / revlog` schema with JSON model and deck metadata. An
  unsupported schema is refused before the first write.
- Basic, reversed, cloze and ordinary custom-text templates are rendered. Card
  HTML is converted to text with scripts, styles and comments removed. No WebView
  is created and no imported script ever runs.
- Up to the newest 100,000 usable review events are mapped onto ikna's review log
  and replayed through FSRS-6. **The scheduler is not touched and no second
  scheduler is added:** the import produces answers, and the existing replay
  derives every schedule from them. The review log gains rows and loses none.
  History carries ratings and timing only, not Anki's internal scheduling state,
  and the report says so instead of implying a perfect transplant.
- Binary media is deliberately not imported. `[sound:…]` and `img` become
  `[image]` / `[audio]` markers, and a card whose only content is a picture or a
  sound is skipped and counted as skipped. A deck of hand-collected images is the
  homework this app exists to refuse, so the honest report is the feature.
- Suspended and buried cards stay behind and are counted. Safety ceilings are
  300 MiB package, 512 MiB extracted collection, 20,000 ZIP entries, 50,000 active
  cards, 100,000 newest review rows and 120,000 ms per recorded answer.
- Deck and card identity is deterministic — `anki-<collection>-deck-<id>` and
  `anki-<collection>-card-<id>` — so importing the same collection twice replaces
  its own decks instead of duplicating them, and never touches a deck that came
  from anywhere else. Pack replacement, the imported answers, the replay and plan
  invalidation are one transaction: a package that fails halfway leaves nothing.
- No Room schema change. The database version stays 3.
- There is no Anki *export*, and the JSONL backup is not labelled as one. The
  format is not documented for outside writers and its schema has changed on a
  patch release before; an exporter that made Anki ask for database repair would
  be worse than none. Remaining compatibility work is deferred rather than
  half-shipped here.

### Ink, all the way in

- A clean install now opens in **Чернила** instead of Уголь. A palette already
  chosen is left exactly as it is; nothing is migrated and nothing is reset.
- The launch window follows it. `window_background`, the Android 12+ splash field
  and the adaptive launcher icon were all still the retired default's near-black,
  so every cold start showed a warm tile in front of a navy app — the same fault
  0.6.1 fixed, in the other direction. The icon, the splash and the first frame
  are one surface again.
- The widget's four duplicated colours follow the new default too. It still wears
  the brand rather than the palette the user picked, because the launcher process
  cannot read app preferences at draw time and a tile one palette behind the app
  would read as broken rather than themed.
- `LaunchWindowTest` now pins those hexes to `DEFAULT_PALETTE_ID`, and
  `ContrastTest` was asserting the retired default's background — a test that
  would have failed the moment the default moved. Both are stated literally, so a
  test cannot pass by reading the same wrong value twice.

### A gentler return

- Return copy describes a finite plan for today and quiet adaptation. The words
  debt, backlog, missed and recovery countdown appear nowhere in the interface.
- Six complete localisation tables stay key-identical, UTF-8, NFC and free of
  U+FFFD: Russian, English, Polish, Spanish, French and German.

## 0.8.0 press

The field now remembers its own shape.

### First-run identity and colour

- The first onboarding frame now draws the real ikna wordmark instead of typing
  four letters in the interface font. Its letterforms stay exact, while its ink
  and square follow the active palette.
- Ultraviolet, Lagoon and Cobalt bring the chooser from nine palettes to twelve.
  Each has separately authored dark and light versions; every functional colour
  passes the same 4.5:1 contrast tests as the original set.

### Memory lattice

- Deck marks are mirrored 7×7 language seals generated deterministically from the
  language code. Four brighter cells vary by deck id, while a protected 5×5 centre
  keeps every pattern away from the two language letters. No flag imagery is used.
- The same cells now form progress tracks in deck lists, deck details, sessions,
  catalogue downloads and app updates. A partial cell preserves exact progress;
  tracks still draw nothing where zero progress is intentionally silent.
- Unused home space carries a dense but faint grain of independent square dots and
  short orthogonal strokes. There is no route, connected snake or decorative line.
  Empty states retain a compact lattice and the learning card remains fully clear.

### Shared-axis motion

- Route and tab changes use Material Shared Axis X: a restrained 14 dp shift
  over a fixed full-screen viewport. Forward destinations arrive from the right;
  Android system Back mirrors the same motion from the left.
- Fade-out owns the first 90 ms and fade-in starts only after that hand-off. The
  two route interfaces are never readable together, removing the stacked-layout
  flicker without a full-width shove, crop, scan, blur, bounce, spring or flash.
- Settings uses a lazy section list: only the visible controls are composed and
  measured during entry, while off-screen groups wait until they are approached.
- The Settings jump row targets stable lazy-item indices instead of measuring the
  entire document. Its active label still centres with a calm 180 ms rhythm.
- The daily-target row keeps a reserved line, and speech-engine warm-up starts
  only after both route settlement and the speech section becoming visible.
- Home deck data and LazyColumn position now live at graph scope. Back renders the
  previous populated list immediately, then refreshes it without an empty rebuild.
- The navigation viewport is painted and clipped, Settings owns an opaque surface,
  and Home grain is disabled whenever another route owns the foreground.
- Fast Settings flings no longer trigger simultaneous horizontal jump-strip motion:
  section tracking recomposes in a small scope and the strip recentres after rest.
- Switches, chips, enabled controls, conditional settings content and segmented
  progress use short non-bouncing interpolation, all governed by Animations.
- Turning Animations off removes both navigation and section motion immediately;
  every existing accessibility behaviour remains intact.

### Review ergonomics

- The display stays awake while an actual review card is visible, then returns to
  the phone's normal timeout on the finish screen, on exit and in the background.
  This uses Android's view flag and adds no permission, service or battery use
  outside a session.
- TalkBack now follows the same reveal-then-answer contract as touch: the front
  exposes only a reveal action, and `KNOW` / `DON'T KNOW` appear only after the
  answer is visible. The two-swipe interface is unchanged and no answer buttons
  were added.

### Invariants

- Unit tests pin language-seal uniqueness, mirroring, density and deck variation,
  as well as segmented progress arithmetic, the clear letter window, Shared Axis direction, fixed viewport, non-overlapping fade hand-off, lazy Settings entry, Home continuity and fling isolation.
- This release changes no database schema, scheduler, card content, answer log,
  catalogue format or network permission. No migration is required.

## 0.7.0 press

A wider interface, a smaller language picker, and support facts that stay private.

### Six interface languages

- Spanish, French and German join Russian, English and Polish. Every language has
  the complete 525-key interface table and is exposed to Android's per-app
  language picker.
- The in-app picker shows the system choice and the current language while folded;
  one button opens the complete two-column list, so more translations do not turn
  settings into a wall.

### Private diagnostics

- Settings can build and copy a local support summary with app/build version,
  Android/ABI, database and FSRS versions, interface language, and aggregate deck
  and card counts.
- It never includes deck names, card text, review history, paths or identifiers,
  and nothing is sent automatically.

### Text integrity

- README and all maintained text were normalized and scanned again.
- CI now rejects invalid UTF-8, non-NFC text, replacement marks, hidden bidi and
  zero-width controls, common mojibake fragments, malformed JSON/XML, duplicate
  localization keys, missing translations and undefined `S.t` keys.
- `.editorconfig` and `.gitattributes` pin UTF-8/LF handling before CI runs.

## 0.6.0 press

The same history, scheduled by the current memory model.

### Catalogue cards can be checked

- The `Tatoeba #…` suffix is separated from the answer and becomes a link to the
  public source sentence after the card is revealed.
- Marking a catalogue card wrong asks before hiding it, then copies a paste-ready
  report with the deck id, chunk id, card text and public source URL. Review state,
  device data and identity are never included.
- A catalogue row can show three real cards before download. The preview requests
  a byte range and also enforces a 96 KiB local ceiling when a server ignores it.

### Local concordance and a real starter deck

- A search screen finds text in phrases, context sentences and translations across
  installed decks. LIKE wildcards are escaped, the query is capped, and results
  are limited to 80; no network or new database table is involved.
- `catalog-en-ru-beginner` replaces the old 121-card seed on clean installs. CI
  fetches the catalogue release asset pinned to byte size and SHA-256, validates
  every JSONL line and only then lets Gradle build the APK.
- Broken UTF-8 replacement marks in the Russian catalogue level, two Polish UI
  lines and documentation were removed, and a repository-wide check now rejects
  any remaining `U+FFFD` character.

### FSRS-6

- The item scheduler moves from FSRS-4.5's 17 parameters to the official
  FSRS-6 default set of 21. The trainable forgetting-curve shape, the damped
  difficulty update and the FSRS-6 short-term stability formula are implemented
  directly in Kotlin.
- A repeat under 24 hours uses the short-term model. This matters here more than
  it does in a conventional deck: a card answered `AGAIN` deliberately returns
  to the same Ikna session, so same-day learning is the ordinary path.
- Desired retention, the one-day interval floor, the 04:00 study-day boundary,
  the governor and the one-way component prior do not change.

### The migration

- On the first launch, every card that still exists is replayed through FSRS-6
  from the append-only review log. `stability`, `difficulty` and `dueAt` are
  derived again; decks, chunks, reviews and statistics are not rewritten.
- Reviews belonging to a deleted deck stay in the log and remain part of the
  statistics, but do not resurrect the deleted cards. Introduced cards with no
  answer are preserved as-is; their first answer replaces the prior with a real
  FSRS-6 observation.
- The card replay and daily-plan invalidation are one Room transaction. The
  migration marker is written only after it commits; a killed process safely
  repeats the same deterministic replay on the next launch instead of leaving
  a database split between two schedulers.
- Screens and the nightly worker share one launch gate. Nothing can build a
  plan or answer a card while the derived card table is being replaced. A failed
  replay deletes nothing and offers a retry.
- Restoring an exported review log now derives its cards through FSRS-6 too.

### Verification

- Golden vectors cover all four long-term ratings and same-day ratings against
  py-fsrs 6.3.2 with the official defaults.
- Migration tests pin down idempotence, preservation of unanswered cards and
  the rule that old reviews never recreate a deleted deck.

## 0.5.0 press

Decks you did not have to write.

Until now a deck came from one of two places: the two that ship with the app, or a
model you pasted a prompt into. The second one works, and it is still the way to
get a deck about exactly what you want — but it asks somebody to go somewhere else,
ask a machine for text, and trust text that no one can check. A model that invents
a sentence cannot be looked up. That is the hole this release fills.

The plus screen now has a **catalogue**: finished decks cut out of open corpora on
the build server, listed with their licence, downloaded with a progress bar, and
imported through the same path a pasted deck already went through. Every card in
them names the sentence it came from, by number, on a public site.

### The catalogue screen

- One small index is fetched when the screen opens. Everything after that — the
  language pair, the topic, the level, the search box — is filtered on the phone,
  so trying ten combinations still costs one request.
- A row says the title, the pair, the card count and the size in megabytes. Tapping
  it unfolds the licence, who is credited, and which corpora the deck was cut out
  of, **before** the download button.
- The download draws the same band and the same percentage as the update download
  in `0.4.0 press`, because it is the same widget and the same arithmetic.
- The list not arriving is a sentence, not a spinner that never stops: the screen
  says the list did not come, offers to retry, and offers the catalogue page in a
  browser. Nothing else in the app is affected.

### What a deck brings with it

- **The licence travels with the deck.** It is in the index, on the screen before
  the download, and appended to every card's meaning as a `— Tatoeba #12345` line
  — the same source mark a hand-written deck's fourth column produces, so it
  survives an export and a share.
- **A catalogue deck cannot overwrite yours.** Its identifier starts with
  `catalog-`; a deck you imported yourself starts with `user-`. Downloading the
  same deck twice replaces it instead of leaving two copies.
- **The phrase was cut out of its sentence, not written beside it.** The pipeline
  stores the offsets it cut at, so the one fault a pasted deck sometimes has — a
  phrase that is not in its sentence — cannot exist in a catalogue deck, in any
  language.

### Eight languages taught, ten understood

The matrix is deliberately lopsided. A phrase is cut on word boundaries, so the
language being **learned** has to be one written with spaces: English, Russian,
Polish, Spanish, French, German, Italian, Portuguese. A translation is shown whole
and never cut, so the language the **meanings** are in can also be Chinese or
Japanese.

How well a pair is served is measured by the pipeline and published with the
catalogue — `full`, `thin`, or absent — rather than promised in a README. A deck's
size is a result of what the sieve kept, not a number anybody chose.

### The pipeline

- `tools/catalog/build_catalog.py` reads the Tatoeba exports, keeps only direct
  translations, picks the rarest word in an otherwise ordinary sentence as the
  card's phrase, cuts it out with offsets, and writes decks in the format the
  importer already reads.
- `tools/catalog/make_sample.py` writes a hundred and twenty invented sentences in
  Tatoeba's shape, so the whole pipeline runs end to end in about a second.
- `.github/workflows/catalog.yml` runs that sample first and checks that every
  card's phrase sits exactly at its stored offsets, then builds the real catalogue
  and attaches it to one release called `catalog`. That release is explicitly not
  marked as the latest one, so the update check still finds versions and not decks.
- Wiktionary is read at build time only, to tell the forms of one word apart. None
  of its text goes into a deck, so a deck carries Tatoeba's licence alone.

### The plus screen, rearranged

- The catalogue is the first thing the screen offers now, and the model way is
  folded behind one button underneath it. Adding cards is no longer a prompt, a
  paste and a hope that nothing came back malformed — that path still exists,
  unchanged, for the deck the catalogue does not have.
- The language of the deck moved down to where a deck actually arrives, so a file
  somebody sent you can still say which language it is in.
- A catalogue row whose deck is already installed says **ALREADY DOWNLOADED** and
  offers a small *download again* instead of the download button. The list of what
  is installed is read from the deck table every time the screen opens, so a deck
  deleted on the decks screen becomes downloadable again.
- The updater now recognises the actual `-legacy32.apk` name produced by CI. A
  64-bit phone always chooses the ordinary APK regardless of the order in which
  GitHub returns the two release assets; `-32bit.apk` remains understood for old
  releases.
- Chip rows wrap by measured width instead of four to a row. Four was a guess about
  how wide a word is, and it cut the last letters off «продвинутый» inside its own
  border.
- A deck name is cut to 40 characters on the way into the database, on a word
  boundary where there is one, and the deck list draws it on one line. A catalogue
  name three lines long used to push the progress bar down out of its row and leave
  every row in the list a different height.
- A deck named in the bundled manifest whose file is not in the build is skipped
  instead of stopping the other decks from installing.
- The Polish deck (`pl-ru-core`) is no longer shipped inside the APK: 121 chunks
  against the catalogue's Polish decks is not worth carrying for everybody. Nothing
  is removed from a phone that already installed it.

### What did not change

No account, no identifier, no statistics. The second network request exists only
when somebody taps a deck, and it is a GET for a static file, the same shape as the
update check. The review log is untouched, the database schema is unchanged, and
nothing in the session, the governor or the grading was modified by this release.

## 0.4.0 press

A pasted deck arrives whole, and the app can now update itself.

Two things, and they are both about the same failure: something was wrong, it had
already been fixed, and the person holding the phone had no way to find that out.
`0.3.0 press` shipped a paste bug that was fixed the same evening and the only
reason anybody knew is that they asked. So this release fixes the paste path, and
then fixes the reason it took a day to reach anyone.

This is the first version that opens a socket, and that is a change to what the
app promised rather than a feature added to it. Every claim about the network in
the README and in `docs/` has been rewritten to match; `docs/UPDATES.md` is the
whole of it.

### The update window

- Says what is available, in the order the questions arrive: the installed version
  and the offered one either side of an arrow, the download size, then what
  changed.
- The notes are the release's own text, fetched with it -- the build being offered
  knows what is in it and the installed one does not. Badges, rules and link
  syntax are stripped, and the text scrolls inside a fixed box so a long release
  cannot push the buttons off the screen.
- Two small words, `skip` and `update`. Skip silences that one version and the
  next release asks again; tapping outside behaves like skip without remembering
  it.
- `Update` downloads the file here, in the window that offered it, and hands it to
  the system installer. What that looks like is below.
- A phone with no 64-bit ABI is offered the 32-bit file. The speech runtime is
  native code, and the wrong APK installs and then fails at the first sentence.

### Settings -> Updates

- The same check on demand, for the case the window was waved away and the mind
  changed an hour later. Here the skipped version is ignored: pressing the button
  is the change of mind.
- Shows the installed version, the skipped one if there is one, and a link to the
  releases page for when the check cannot work at all.
- One switch turns the whole thing off, and off it opens no socket at all.

### What is sent

- Nothing. One GET with no body, at most once a day while the app is open, or when
  the button is pressed. No account, no identifier, no statistics, no card, no
  answer. The version is in the user agent so a broken release can be recognised.
- The review log is untouched by all of this: still append-only, still exported by
  hand to `Documents/ikna/`, still with `allowBackup` off.
- Short timeouts, a capped reply, and every failure returning nothing. A check that
  failed is not an event and says nothing.

### Downloading it

- Pressing `update` no longer sends anybody to the browser. The two words are
  replaced, in the same window, by a band that fills, the percentage beside it and
  the megabytes under it -- `18.9 / 40.2 MB` -- because a percentage of an unknown
  size tells somebody on a metered connection nothing.
- The browser was the deliberate choice until now, and the argument for it left out
  the person on the other end: an app that leaves, a file that lands in a folder
  they then have to find, and a notification that looks like every other one they
  ignore. The update was available and nobody installed it.
- When the file is whole the system installer opens by itself and puts the new
  version **over** the old one. Every release is signed with the same committed
  key, so the review log, the decks and the settings are all still there
  afterwards; that is what `docs/KEYSTORE.md` has always been for.
- The percentage cannot reach 100 before the last byte is written, so "100%" and
  "the installer is opening" are one moment rather than two seconds apart.
- A download that stopped short is thrown away rather than handed on. A truncated
  APK with the right name is refused by the installer, and that reads as "the
  update is broken" instead of "the network dropped".
- The file goes into the app's own cache, under `updates/`, one at a time, cleared
  before the next attempt. Nothing is resumed and nothing accumulates.
- While bytes are arriving a tap outside the window does nothing: a download
  cancelled by a misplaced finger at eighty percent is the worst thing this window
  could do. `Cancel` is there, and cancelling closes the socket rather than only
  the display.
- Android asks, per app and on a settings screen, before anything may be
  installed from this source. That screen is opened at the moment it is needed --
  file already downloaded, window saying what it is for -- and never on first
  launch. Granting it and pressing `install` again costs no second download.
- A failure says which way it failed and keeps both ways out within reach:
  `retry`, and `in the browser`. The app fetching the file is a convenience and is
  not allowed to become the only way to get it.
- The same download runs from **Settings -> Updates**, with the same band and the
  same percentage. Two ways in, one thing happening.

### Pasting a whole deck

- **Paste from clipboard**, the button under the field. A hundred kilobytes of
  table handed to a phone keyboard came back cut short and with its line breaks
  flattened into one line; the importer then read the whole deck as row one with
  six hundred columns and refused all of it -- "line 1 has not got three
  fields", about a paste that was, field for field, correct. This button reads
  the clipboard directly, so nothing passes through a keyboard at all.
- A paste that **did** come through the keyboard is now rescued: on create, if the
  text in the field is one line carrying a deck's worth of separators while the
  clipboard still holds the same deck with its line breaks intact, the clipboard
  is what gets imported. Silently -- the person did nothing wrong and has nothing
  to fix.
- Where that cannot be done, the importer **puts the line breaks back itself**: a
  line holding six or more fields is read as the rows it plainly is, three or four
  columns wide. Twelve fields and twenty-four divide by both widths, and there the
  count is not allowed to decide: the wrong width shifts every field one place
  along and turns a whole deck false without refusing a single line. The deck's own
  rule decides instead -- a phrase appears inside its own sentence -- and the width
  that holds on more rows wins.
- That rescue now works **line by line**, which is the whole of the fix. A keyboard
  does not flatten a text evenly: it keeps a break here and there and glues
  everything between them, so three hundred rows arrive as a handful of enormous
  lines rather than as one. Only a text of a single line was rescued before, so
  that far commoner case imported the one line that happened to hold three fields
  and refused the rest -- "1 card added" out of three hundred.
- A line is only split when the result reads like cards, on at least two rows and
  on at least half of them. A line with a stray bar in it stays one line and is
  reported as the mistake it is, rather than being cut into halves of sentences and
  imported as meanings.
- And where even that fails, the message says **which** thing went wrong: the line
  breaks were lost, press paste from clipboard. Not "line 1 has not got three
  fields" printed under three hundred rows that were all correct. It is said about
  the line it happened to, whether the text arrived as one line or as four.
- The pasted text is **folded away**. In place of the wall of text: one line saying
  how many lines and how many characters arrived, and **SHOW THE TEXT** beside it.
  Opened, it shows the first forty rows -- enough to see that the columns line up
  -- and says how many more there are. That is a fixed cost: opening the preview on
  ten thousand rows costs what opening it on forty costs.
- Nothing large is held in an editable field any more. Laying a megabyte of text
  out on the main thread, on every keystroke, is what made this screen take a
  minute to scroll to its own create button.
- The paste ceiling was a quarter of the file ceiling: four megabytes from a file,
  four hundred thousand characters from a paste. A ten-thousand-row deck is about
  a megabyte and a half, so a large paste was cut in silence. Both ends now hold a
  whole deck, and a paste that still does not fit **says it was cut** instead of
  installing a deck missing its last two hundred cards.

### The wrong-card action

- It is written as an order now: **MARK AS WRONG**, upper case, the way this app
  writes every other action. It read "this card is wrong" in the same muted grey
  as the captions around it, in the bar under every card that had been turned
  over -- so it looked like a verdict the app had passed on the card, on card
  after card, and the reasonable conclusion was that every card in the deck had
  been marked. Nothing was ever marked by it without a tap; Settings -> Data
  counts what actually was, and puts it all back with one button.

### The deck row

- The three dots moved to the **left** of the switch. They had been put on the
  right, which took the outer edge the switch has held since the first version --
  the one control on that row people already knew how to find, moved -- and made
  the pair look unintended.
- They are also the same height as the switch now. At 44dp against its 32dp they
  had made every row in the list twelve points taller, which pushed the progress
  bar and the percentage under it out of proportion.

### Notes

- No database migration. Room stays at version 3. The review log, the cards and the
  schedule are untouched; everything here happens before a deck becomes cards,
  after it already is, or outside the database entirely.
- New permissions: `INTERNET`, and `REQUEST_INSTALL_PACKAGES` for handing the
  downloaded file to the installer. The manifest says why, at length, next to each
  of them. Neither is reached with the update check switched off.
- The file provider now covers a second cache directory, `updates/`. Still not
  exported, still granting per intent, still nowhere near the review log.
- Version code 200040000.

## 0.3.0 press

What you can learn here, and what happens when a deck is wrong about it.

The app was built for languages, and its core turned out not to care -- a card is a
unit, a sentence that carries it and what it means, which is a definition in
neuroscience as well as a phrase in Polish. Four things were language-shaped;
all four now belong to the deck. And because a deck can be written by a model in
half a minute, the other half of this release is about not trusting it blindly.

### Subject decks

- The add-deck screen asks **what is being learned** -- a language or a subject --
  before anything else, and everything after that follows from the answer.
- A subject deck gets its own prompt (`assets/prompt/subject_prompt.txt`): four
  columns, no images, no hedging, order as curriculum, and a rule against padding.
- A subject deck stops at the **second** level. The third level asks the person to
  say the phrase out loud from its meaning, which is a question about a language; a
  definition has no pronunciation to produce, and the day's budget is no longer
  spent on a question that cannot be answered.
- New cards from a subject deck arrive **in the order the file was written**, not
  by frequency: line 40 can be meaningless before line 39. When a language deck and
  a subject deck are both active, new material is split between them instead of
  coming from whichever sorted first.
- A subject deck claims no language and is not read aloud. A voice guessing at
  Latin anatomy is worse than silence.

### Not trusting a generated deck

- A deck line may carry a **fourth column**: where the card came from. Optional,
  60 characters, and the only defence an app with no network can offer -- it cannot
  check a claim, but it can hand you somewhere to look. Four columns used to fail
  the whole line.
- Import now **counts what it accepted but doubts** and says so next to the number
  of cards added: definitions that repeat their own term, hedged wordings
  ("probably", "I think"), the same meaning under two different terms, and numbers
  of three digits or more. Nothing is refused; the deck installs in full.
- New in the session: **this card is wrong**. One tap under a revealed card. It
  leaves the rotation, and -- this is the point -- **nothing is written to the
  review log**: no lapse, no dent in the accuracy the governor reads, no week
  without new material because of a card the deck got wrong. If the card was
  introduced today, the day's new-material room is given back.
- Before this, the only way to say "this card is nonsense" was to answer *forgot*,
  which told the scheduler to show the nonsense more often and told the governor the
  learner was struggling. That was the single worst-behaved thing left in the app.
- Marked cards are **not deleted**. Settings -> Data says how many there are and
  puts them all back with one button; the day is then planned again with them in it.
### Notes

- No database migration: the schema stays at version 3. The list of marked cards is
  a preference, and a card's source travels at the end of its meaning. Both are
  compromises, both are written down in `docs/DECKS.md`, and both get a column of
  their own in the release that migrates the database.
- The review log is untouched, as always -- and this release exists partly to keep
  a bad deck from writing to it.

## 0.2.2 press

The day itself. Three things in settings behaved as if nobody used them, deck
names could not be changed at all, and the governor -- the part of this app that
is supposed to be the reason it works -- was quietly making decisions from
numbers it could not see.

### The day can be earned

The governor rules once, before the day's first answer. On a day whose queue
already fills the capacity it correctly finds no room for new material, and then
the user answers everything faster than the forecast expected -- and the app has
nothing unfamiliar left to show. Finishing changed nothing, which is the exact
treadmill this app was written against.

New material is now earned inside the session: every four reviews past the day's
obligation open one more chunk. Four, because that is what a chunk costs over the
following week, so it is paid for rather than borrowed from tomorrow. Gates are
not overridden -- a pile, a quiet week, poor accuracy, a return, an overheated day
still mean nothing new, however much work is done.

And there is now a hard daily ceiling on new material, a quarter of the day's
capacity, separate from the headroom arithmetic. Headroom answers "is there room
today"; this answers "should there be anything left for tomorrow". It is never
zero: a day with nothing unfamiliar in it is the day this becomes a chore.

### A day that ran hot is not repeated

Everything in the governor protected the queue from growing too fast. Nothing
protected the user from being spent, and one heroic evening is how the next four
days get skipped.

A day counts as overheated when it was far above the median day **and** either
its accuracy fell away from the usual or its plan was abandoned -- three
agreements, because any one alone is an ordinary day. A big, accurate, finished
day is a good day and is left alone. When it fires, new material stops and the
following day shrinks to three quarters of the norm. Reviews still arrive, and
the session says why.

### The norm survives a restart

The daily target was held in a field that only a live settings collector ever
filled in. A plan built by the nightly worker, or by the first screen of a freshly
started process, could therefore use the 40 from `governor.json` while the user's
own norm said 15 -- a day a third larger than the one that was asked for, with
nothing on any screen that could explain it. The stored value is now read at the
moment the plan is built.

### The log keeps the reason

The safety valve wrote its own name over the gate it was overriding, so the one
event most worth investigating -- something is wrong, and a chunk is being handed
out anyway -- recorded nothing about itself. It now logs both
(`SAFETY_VALVE/LOW_ACCURACY`). The accelerator's accuracy threshold moved into
the config too; it was a literal two lines from the three configured numbers that
mean the same thing, so tuning could not reach it.

### Renaming a deck

Possible at last, and where it should have been from the start. Deck settings
used to open by tapping the deck's title, which is not a place anyone looks for
settings -- and it took the title's place as the way into a session. There is now
a three-dot button beside the switch: settings there, the whole row opens the
session, and the title is a field you can edit.

### Settings that behave

The palette no longer changes when a tap lands in the empty space beside a tile;
only the tile itself and its caption are clickable. The row of section names at
the top follows the scroll and keeps the current section centred, so it is a
position indicator rather than a static list. The paragraph under the palettes,
the captions under four switches, the section subtitles that restated their own
headings and the leftover sentence about breaks are gone: explanations are kept
where an action cannot be undone, and nowhere else.

## 0.2.1 press

Adding a voice model that is large. Every part of that path was built for the
other kind -- a dozen small files that land in a second -- and the release people
actually want, Kokoro, is one file of a few hundred megabytes. It did not fail.
It sat there saying `1`, for as long as anyone was willing to watch, and there
was no way to tell from the outside that anything was happening at all.

### Progress that moves

The line under the button counted finished files. For a Piper voice that is a
count from one to twelve; for a Kokoro release there is one file to finish, so
the number was `1` from the first second until the last and then the model
appeared, minutes later, if the user had not given up.

It now counts bytes of the file that was picked, reported from inside the writing
of a single file, and shows a percentage. Two lines under it answer the two
questions that always followed: bzip2 is unpacked by the phone's own processor,
which is why this takes minutes, and leaving the screen is allowed.

### An install that outlives the screen

The copy used to run in the voice screen's own coroutine scope, which ends when
the screen does. A back press in the middle of a ten-minute unpacking cancelled
the work, deleted everything already written, and said nothing about either --
the user came back to a list with no new model in it and no reason given.

Installing is now owned by the app rather than by the screen, and the screen only
watches it. Come back later and the percentage is still climbing; come back after
it finished and the result is still there waiting to be read. It is deliberately
not a foreground service, so the system may still take the process while the app
is in the background -- which is why the screen asks not to put it away, instead
of promising something it cannot keep.

### A megabyte at a time

Both import paths copied in the standard library's default eight-kilobyte pieces.
Against three hundred megabytes that is forty thousand round trips through the
document provider and as many writes, and it is a large part of the wait that was
being reported as a freeze. Both now move a megabyte at a time.

### The screen stays awake while it copies

A long job with no touches in it lets the phone dim and lock, and a locked phone
is one whose process the system is free to reclaim. It did, halfway, leaving
nothing behind. The screen is now held awake for the length of a copy and
released the moment it ends.

### Unchanged

The review log, as always. Nothing here reads it, writes it, or migrates it, and
no database version moved. A model that is already installed is untouched: this
release changes how one arrives, not what one is.

## 0.2.0 press

Speech again, from the other end: what it does by itself, and how much of it was
ever worth showing. One regression of my own making is fixed here, and three
controls are gone for good.

### Cards read themselves again

A phrase met for the first time is supposed to speak the moment it appears. From
`0.1.1 press` it did not: the mark had to be pressed by hand, every time.

The cause was the cache key. Rendered audio is filed under the voice that made
it, and that name used to include the speed and the pitch this app applied to the
phone's engine. Both are read from storage, and storage answers a moment after a
session has already opened -- so the first card was rendered under one name and,
an instant later, looked for under another. Pressing the mark always worked,
because by then the numbers had arrived.

The key now names only who would actually say the words: a model with its voice
number and its own speed, or a constant standing in for the phone. Nothing in it
can change while a card is on screen.

Two smaller things went with it. A card only speaks by itself if it is still the
card in front when the audio is ready, so sound never arrives over the next
phrase. And a language that answered "not ready" once is asked again: that answer
usually came from a model still loading, and remembering it silenced the language
for the rest of the session with a working voice sitting right there.

### Speak every time, or only at first contact

A new switch. Reading itself belongs to the meeting that needs it -- the first
one -- and that stays the default. Whoever learns by ear turns this on and every
card speaks when it appears.

### Speed, pitch and a voice per language are gone

Three controls over an engine this app did not write, replaced by one switch:
**the phone's voice**, on or off.

- **Pitch** did nothing on most engines. It took the number and ignored it.
- **Speed** belongs to whoever set that engine up, in the phone's own speech
  settings, for every app that uses it. A model of your own keeps its speed,
  per model, on the voice screen -- where a Piper voice and a Kokoro voice can
  disagree about what 100% means.
- **A voice per language** was a list of engine voice names, phone by phone,
  that nobody could tell apart before hearing them.

The switch that remains means something: off, a language no model of yours covers
has no voice at all, and the speaker mark is not drawn for it rather than drawn
and dead. On, the phone reads exactly as the phone was set up to read.

A settings file written by an older build still carries the three old values.
They are read and dropped -- nothing to migrate them into -- and everything else
in the file is restored as before. No settings are lost by updating.
### The prompt comes out already answered

The prompt ended with six blank lines to fill in by hand -- which language is
being learned, which language the meanings should be in, how many cards, the
topic, the level. They were filled in inside a chat window, on a phone, before
anything had been learned, and a prompt sent with those lines still blank came
back as a deck in the wrong language, or as a question instead of a deck.

The add-deck screen now asks those questions itself, in chips: the language of
the meanings (the app's own language to begin with), how many cards, the level,
and one short line for the topic. **Copy prompt** hands over the text with the
answers already in it, and the two prompt buttons moved down, below the
questions they now carry answers to.

A question left alone stays blank rather than filled in with "none": a model
reads "none" as an instruction and a blank line as silence.

### Cards can be added to a deck that already exists

There was no way to do this at all. Every import made a deck, so a course
arriving in portions became five decks with the same name, and nothing in the
app could put them back together.

A deck's own screen now has **Add cards**: that button, then the file. Two taps,
no name to type and no choice to make. The deck keeps its name and its language
-- the name of the file a second portion happened to arrive in is not a reason to
rename a deck somebody is halfway through.

Underneath, three things had to stop depending on the file:

- **Card ids continue** from what the deck already holds instead of restarting
  at one, so a second portion cannot overwrite the first card by card.
- **The deck's count** is what the deck holds now, not what the last file
  brought.
- **Rows already in the deck are skipped.** Portions overlap, and a duplicate
  card is a card whose history is split in two.

### A deck may hold ten thousand rows

Was five thousand. Not a target and not a suggestion: the governor still lets in
a few new cards a day and cannot be hurried by a bigger deck. The old cap only
punished the opposite habit -- bringing a whole book once and being fed from it
for a year. A deck is storage; the day is what is rationed.

A file that large imports in seconds. Pasting it into the field is another
matter, and the field still has its own limit: bring it as a file.

## 0.1.1 press

Speech, and the six things about it that were either wrong or in the way. One of
them was a crash, and it is why this release exists.

### Choosing a Kokoro voice could kill the app

Kokoro addresses its voices by number, and the screen let the number climb with
no end: "+" was always enabled, and the store clamped at zero and at nothing
else. Past the last voice a number is not a wrong voice -- sherpa-onnx validates
the index down in C++ and calls `exit`, so there is no Kotlin frame anywhere to
catch and nothing in a log to find afterwards. The app was simply gone.

The number of voices is now asked of the loaded net itself, written into the
model's manifest, and it is the only thing that bounds the buttons. A number
nothing has confirmed is never handed to the runtime: until a net has answered,
voice 0 is offered, the one voice every model has. A number left behind by an
older version is pulled back into range the first time the model loads.

Two smaller things in the same file were the other half of it. The net in memory
was keyed by the model's cache id, which carries the voice number -- so every tap
on "+" freed a hundred megabytes of model and read it straight back in, for a
number that is an argument to one rendering and not a property of the net at all.
And loading did not share a lock with rendering, so that reload could free a net
that a rendering already in flight was still reading from: a second crash, with
the same absence of a stack trace. The net is now keyed by the file it came from,
and a load can no longer happen underneath a rendering.

### The first word of a session no longer waits

Warm-up existed to pay for the slow part -- reading a net in -- while the first
card was still being read. It did not: it asked whether any model was installed,
which is a folder listing, answered in a millisecond and loaded nothing. The cost
moved to the first card instead, where it was audible as a couple of seconds of
silence. Warm-up now loads the model, and a model that fails to load falls
through to starting the phone's engine rather than leaving that cold too.

### Speed belongs to a model, not to all of them

There was one speed and one pitch for every voice installed. Each model now
carries its own speed, in its own manifest, next to its language, and the cached
audio is keyed by it -- so moving a model's speed re-renders instead of playing
the old pace back from disk.

Pitch stayed in Settings, and that is not an oversight: a neural voice has one
pitch, its own, and the runtime has no parameter for it. The pair in Settings is
now labelled as what it always was -- the phone's own voice, where both numbers
do something.

### A model's language is only asked about when it is not known

Every model had four language chips under it, including the ones whose language
the app had already read off their own name. That is an invitation to overrule a
correct answer, and the price of overruling it is a deck that goes silent. A
detected language is now a line of text; the chips appear for a release that
names no language at all -- every multi-language one, Kokoro included, where the
question is real -- and behind one tap for the rest, since a folder can always be
renamed by hand.

### Two things removed from Settings

"Перерывы" was a heading, a rule and an empty room: a section that promised
settings and had none to make, because a break is measured rather than
configured. The sentence that explained it moved into "Нагрузка", beside the
number it is about. The section is gone.

The language section listed every interface language as a full-width chip, one
per row. Four is a section; a couple more is a wall. Chips now sit two to a row,
and past six languages the rest go behind one tap -- so adding a language no
longer adds a row to the screen.

---

## 0.1.0 press

The first build of the press epoch. Nothing new was added: this release is every
way the app could lose, delay or misreport work, closed, plus the tests that had
to exist before any of them could be called closed. Two of the fixes reach into
the scheduler and the governor, which is why they are described at length rather
than listed.

### The migrations are tested against a real old database

The schema history in `app/schemas` starts at version 3. Versions 1 and 2 were
never committed while they were current, which meant the two migrations every
existing install still has to run had never been executed against anything but a
developer's own phone. `fallbackToDestructiveMigration` is banned here, so a
wrong migration does not silently wipe the review log -- it makes the app refuse
to open at all, on a phone, after the update is installed. That is the one
failure this project cannot ship.

The old schemas were not faked into `app/schemas`: those files are Room's output,
and a hand-written one carries a hand-written identity hash that nobody can
check. Both migrations only ever add, so version 1 and version 2 were reversed
out of the committed version 3 exactly, and they now live as SQL in
`MigrationTest`, which upgrades a real version 1 and a real version 2 database
with rows in them and checks that the answers, the undo trail and the derived
`correctCount` all come out right. It runs on a device: `connectedDebugAndroidTest`.

A second test runs on every build without a device. It compares the schema of
version 1 plus everything the migrations add against the committed schema, column
for column, so a field added to an entity without a migration fails the build
instead of failing a user's install.

### "Ещё немного" no longer brings back a card you just answered

Adding cards to the day read the plan, appended to that copy, and wrote the whole
row back -- without holding the write lock the rest of the repository holds. The
button sits on the session screen, so there is always an answer in flight: the
answer wrote the plan, this copy overwrote it a moment later with a version read
before it, and the card that had just been answered reappeared with the counter
back up.

### One action at a time on the session screen

Swipe, undo and "ещё немного" each ran on their own coroutine. The database was
never corrupted -- the repository serialises its writes -- but the read that
decides what to write happened before the lock was taken, so undo pressed while
an answer was still being written retracted the answer before it. The three
actions now queue behind one another. Nothing slow is held: the six-second undo
window, speech and prefetching stay where they were.

### The progress band counts questions, not answers

It counted answers given. A card rated "again" comes back in the same session and
so does a first contact, so the band ran ahead of the work and a session of ten
could read ten out of ten with three still to come. It now counts distinct
questions of the session that are done, which is the number the label always
claimed to be.

### A streak is days, not rows

The clean-day streak the load governor uses to decide whether the daily ceiling
may rise was counted by walking the last thirty rows of `daily_stats`. A day with
no session writes no row, so the walk stepped over an absence and joined two
streaks together: a week off could still read as five clean days and buy a heavier
plan on the evening the user came back. And the first row is today, whose plan is
unfinished until it is finished, so every streak collapsed to zero each morning.
It now walks calendar days, a gap ends the streak, and today is allowed to be in
progress.

### A restored backup does not arrive as an avalanche

Replaying the log wrote every card visible, because the log records when an answer
happened and never records what was hidden at the time. A file two weeks old
therefore landed as a queue with two weeks of overdue cards in it -- exactly the
pile the amnesty pool exists to prevent, on the first screen after a restore. The
amnesty rule is now applied once at the end of the replay, before anything reads
the cards.

### The amnesty threshold is in the config

It was a `2` written next to the line that decides what a returning user sees.
Every load-bearing number in this app lives in `governor.json`; this one now does
too, as `amnestyAfterDays`. The value is unchanged.

### An interval of one day now means the next day, not the next night

A due time was the moment of the answer plus the interval: answer at 23:00 with a
one-day interval and the card came back at 23:00 the following night. Anybody who
studies in the evening met that card the day after that -- the interval FSRS had
chosen was stretched by up to a full day, on every review, compounding across a
card's whole history, always in the direction of forgetting. The daily plan is
keyed by a study day that begins at 04:00, so a due time now lands on the start of
the day the interval falls in.

This can only ever bring a card forward, never push it back, so nothing is hidden
for longer than the scheduler intended, and it cannot move a card into the past
because intervals are floored at one full day. The floor is now documented as
load-bearing rather than looking like a rounding convenience: a card being learned
is re-asked inside the same session anyway. Nothing in the review log changes; the
log stores what happened, and what happened is unaffected.

### A promotion is new material, and the governor gets to say when

When an item reaches three weeks of stability, the next way of asking it opens --
recognition to cloze to production. That new level is a card the user has never
been asked, written `isNew`, due tomorrow. It was created inside the answer path
without consulting the day's new-material budget and without being counted
anywhere. So on a day the governor had allowed nothing new -- after midnight, low
accuracy, backlog over the limit, the first days back after a break -- a long
session could still mint a pile of level-1 cards for tomorrow, and
`daily_stats.newIntroduced` never saw them, so the measured norm and the safety
valve both read the day as lighter than it had been and sized tomorrow from a day
that had not happened.

The rule now lives on its own in `LevelPromotion`, takes the day's remaining
budget as an argument, and a promotion is counted like the introduction it is.
Undo gives the budget back with the card it removes. Nothing is lost by waiting:
an item at three weeks of stability is still there tomorrow, and if it lapses in
the meantime it was not ready to be promoted.

### A chunk's score no longer depends on which chunks it was batched with

The selector's frequency term was `1 - rank / maxRank`, where `maxRank` was the
largest rank in the day's candidate batch -- and the batch is whatever the
frequency query happened to return. The same chunk therefore scored differently on
different days for reasons that had nothing to do with it: batched with rare words
its frequency bonus sat near 1, batched with common ones it collapsed towards 0,
and the component layer -- the one thing that makes this app more than a word list
-- was being outvoted by an accident of pagination. Frequency is now measured
against an absolute scale (`frequencyHalfRank`, 2000), so the score says something
about the chunk. Common phrases still come first; i+1 still comes before
frequency.

## 0.5.0 proof

### More than one voice

The voice screen held one model. Adding a second destroyed the first, which for
anybody learning two languages meant copying sixty megabytes every time they
switched -- and there is no reason a phone with room for ten should be asked to
keep one.

Models are now a list. Each row has a switch, the language it reads, and its own
delete button. Switching a model off keeps its files: "this voice is worse than my
phone's" no longer costs a re-install to undo.

One model per language speaks at a time. Switching one on switches off whichever
held that language before, because two models with an equal claim to a deck is a
coin toss, and a coin toss is not something an app should hide from you.

Only the model in use is held in memory, loaded when a card in its language comes
up and dropped when another language needs the room. Ten installed models cost
storage and nothing else.

### The archive unpacks itself

Every model on the sherpa-onnx page is a `.tar.bz2`. Android opens neither half of
that, so the instructions read "install ZArchiver, extract twice, come back" --
three apps deep into a language app that had not shown a card yet, and where most
attempts ended.

The app now takes the archive. Download it, press **Add a .tar.bz2 archive**, pick
the file; it is unpacked, checked, and installed, counting files as it goes. An
already-unpacked folder is still accepted, and is still the faster route when one
is already open.

The picker opens for any file rather than for bzip2 specifically. Phones disagree
about what a `.tar.bz2` is called and several answer nothing at all -- which is
exactly how a file picker greys out the file it was opened to choose. The contents
are what get checked.

Two refusals were added, both said in words on screen: a picked file that is not
an archive, and not enough free space -- an unpacked model is about three times
the download, and that is checked before unpacking rather than discovered on the
last file of sixty.

Nothing is trusted about the names inside an archive. An entry called
`../../databases/ikna.db` would, unpacked naively, overwrite the review log; every
path is resolved and anything landing outside the destination is skipped. The
archive is unpacked to one side and moved into place only once it turns out to be
a model, so a wrong pick or a dead battery leaves the installed models alone.

### Kokoro's voices are reachable

A Kokoro file holds around a hundred voices addressed by number and by nothing
else -- they have no names to list. The app always used the first. Kokoro rows now
carry that number, and the test button is how it is judged.

### The review log

Untouched. No migration, no schema change. Voice models live in the app's own
files directory and are not part of the database or of a backup.

## 0.4.0 proof

### The cards speak

A model could be added, proved out loud on the voice screen, and every card would
still be silent. Three separate reasons, all of them in the app:

- Readiness was decided by asking the phone's own engine, and nothing else. A
  phone whose engine is missing, disabled or slow to start answered no -- and the
  answer hid the speaker mark and skipped every prefetch, with a working model
  sitting right there. A model that loads is now an answer on its own.
- A phrase met for the first time is meant to read itself out. It asked for audio
  before anything had rendered it, so it played nothing, and the file it had just
  finished writing sat unplayed. Rendered first, played second, and only if the
  same card is still on screen.
- Readiness was one global yes or no, while a model speaks one language. A deck
  in another language showed a mark that did nothing when pressed. It is now
  asked per card language, remembered per language, and the mark appears only
  when something can actually say the words.

### The voice screen says who reads what

**Who reads which deck** lists every deck language and who would read it: the
model, the phone's voice, or nobody. The master switch moved onto this screen,
beside the test button that does not obey it -- the two facts that used to be one
screen apart and never connected.

### The per-language voice pickers are gone

Settings offered, for each deck language, a list reading `default`, `RU .
ORDINARY`, `RU . GOOD`. Those were the phone engine's own voice names, they said
nothing about who would read a card, and with a model installed they changed
nothing anybody could hear. Removed. Speed and pitch stay where they were.

Saved settings files are unchanged and still restore: the stored voice map is
kept in the format, simply no longer chosen by hand.

### 114 MB, and why it now is not

The speech engine is native code and 0.3.0 packed it for four architectures in
one file. A phone could run one of them. The release now carries
`ikna-<tag>.apk` for arm64 -- every phone sold since roughly 2017 -- and
`ikna-<tag>-legacy32.apk` for older 32-bit ones. Around 40 MB each instead of
114, with no feature removed. Emulator architectures are not built.

### Documentation

`docs/VOICE.md` says that model downloads are `.tar.bz2`, that Android's own file
manager will not open one, and how to unpack it on the phone. The app still
accepts folders only; unpacking inside the app is not built yet.

## 0.3.0 proof

Still the proof epoch. The largest one so far, and all of it is the same kind of
work: places where the app knew something useful and did not say it, or asked for
something it could have worked out itself.

### A new deck is asked which language it is in

Every imported deck used to arrive with no language at all, which meant no voice:
the engine has nothing to read with until it knows what it is reading. The one
screen that could fix that was the deck's own page, behind a deck nobody had
opened yet -- so a new deck was silent, and nothing on it said why.

The question is now asked where the deck is made, as a row of taps under the
prompt, and it defaults to *no voice*: no language claimed, nothing promised.
The answer is used for the voice and for nothing else, and it can still be
changed later on the deck's page, which is where it always was.

### The minutes stay on the screen

A session has always been able to say what it will cost -- "24 cards, ~6 min"
above the first card -- and almost never did. Two reasons, both fixed here.

The measurement threw away nearly every answer it was given. Anything faster
than 0.8s or slower than a minute was treated as a mis-swipe or a phone put
face-down, and a real answer is often both: a phrase recognised on sight goes
faster than that, a phrase being thought about takes longer. The bounds are now
0.4s to two minutes, which still drops the accidents and keeps the session, and
four measured answers are enough where eight were required.

The figure is also written down now. It used to be recomputed from recent history
every time, so a short evening pushed the history below the threshold and the
minutes vanished for no reason the reader could see. The last real measurement is
kept and used until a better one exists.

And it is shown where the decision is actually made: on the deck list, beside
what each deck owes today -- "today 24 · ~6 min". The question at that moment is
not how many cards there are, it is whether this fits in the time there is.
Nothing is shown until something has been measured; a guess that turns out to be
a lie would not be trusted twice.

### One download instead of two

Every release carried two APKs: the app, and the same app with the speech engine
inside. That split made sense while the engine came with a 300 MB model welded
to it. Once the model moved out to the file picker, the second file was ten
megabytes of runtime and a question -- "which one do I want?" -- asked of
somebody who came here to learn a language.

It was also broken. The script that downloads the runtime had a corrupted
address in it, so the second APK failed to build on every release, quietly,
because that step was allowed to fail. The release page kept a download button
pointing at a file that was never produced: a 404 with a green tick beside it.

So there is one file now, about 31 MB, with the engine inside and switched off
until it is turned on. The address is fixed, the runtime is fetched before
anything is compiled in both workflows, and a failed download now fails the run
instead of losing half the release.

### Deck squares carry letters, not emoji

The square could be given one of twenty-four emoji. On this app's flat
single-colour surfaces a full-colour emoji, drawn by the phone in its own style
with its own shading, looked like a sticker on a blueprint -- and it could not be
fixed by choosing better emoji, because the problem was that they are pictures.

The square now takes **one or two characters of your own**: initials, a language
pair, a number. Left empty it keeps working out its own letters, exactly as
before, so there is nothing to undo. The letters take the square's own colours,
which the emoji never could, so a deck that owes you cards still inverts
properly. The eight colours are unchanged.

### The translation arrives as one translation

Two habits of the models that write these decks, both repaired at import:

- **The punctuation of the phrase is copied onto its translation.** "how are
  you?" was coming back without the question mark, "watch out!" without the
  exclamation mark -- and the mark is half of what those phrases mean. A mark
  the phrase has not got is removed too.
- **A list of wordings becomes the first wording.** "tired, worn out", "tired /
  worn out", "tired (informal)": three answers on the back of a card turn every
  recall into multiple choice, because the person grades themselves and one of
  the three always matches what they thought. Brackets, slashes and semicolons
  go without question; a comma only counts as a list when the phrase itself has
  no comma and every piece is a word or two.

A translation that is simply long, or that contains a comma because the phrase
does, is left exactly as written -- an import step that edits correct lines
would be worse than none. The prompt behind the plus button now asks for both
things directly, and one of its own examples, which offered two wordings, has
been corrected.

## 0.2.0 proof

Still the proof epoch: the app is being proven, not polished. This one is about
the two places where it was asking more of the reader than it meant to.

### The phrase is marked inside the sentence

A recognition card shows a whole sentence and asks about one phrase in it. The
phrase was stored with its exact position from the very first import, and no
screen ever drew it, so the card was quietly asking two questions: which words
are being tested, and do you know them. Only the second one was ever meant to
be asked, and only the second one belongs in the schedule -- a card missed
because the eye was on the wrong word was recorded as a phrase forgotten, and
every interval after that was computed from it.

The phrase now carries a rule under it, in the colour of the palette, on the
front of a recognition card and on the back of a production one. Not bold --
bold changes the shape of the word being learned. Not a highlight -- a block of
colour in the middle of a line is harder to read, not easier. The sentence
around it stays untranslated, which was never the bug.

### Decks can be told apart

A deck can be given one of twenty-four icons and one of eight colours, on its
own page under *Appearance*. The square on the list takes them, and keeps doing
everything it already did: the fill still means the deck is on, the fading still
means it is off, the dot still means it owes cards.

This is stored beside the theme, not inside the deck. A mark is how one person
tells their own decks apart; a deck sent to somebody else arrives as cards and
nothing else. It also means no database migration for a decoration, and a deck
file that stays a list of phrases.

### The bottom bar can be moved to the other hand

Two switches in *Settings -> Appearance*:

- **The ikna mark** -- the one place the app says its own name. It earns its
  room on the first day and stops earning it later; switched off, the row goes
  to the controls.
- **For the left hand** -- the bar is mirrored. The plus takes the corner the
  left thumb rests in and the two everyday marks stay together at the other
  end. It is the same layout read the other way, not a second one to maintain.

What was asked for and deliberately not built: dragging the marks into cells
like a game's controls. There are three of them. A saved arrangement would also
have to survive every button added after it, and it would break on each one.

## 0.1.0 proof

The same app as 0.6.1, renumbered, plus everything done while this proof was
being brought to a state worth releasing. Nothing about the scheduler, the
governor, the packs or the database changed here.

### Added

- **The neural voice now reads with a model you add, and no model ships inside.**
  The `-voice` APK went from 466 MB at full precision, then 150 MB quantised, to
  about 31 MB: the sherpa-onnx runtime and nothing else. All those megabytes had
  bought exactly one language, and not one that any deck in this app is written
  in. A Kokoro or Piper folder is now added from the file picker, in whatever
  language is actually being learned. The app still holds no internet permission
  and downloads nothing.
- **A screen that says who is speaking.** Settings -> Voice names the engine
  reading the cards right now, proves it out loud with a test button, and shows
  the model's name, type, size and language. Before this, a 450 MB install and a
  21 MB install looked and behaved identically, which is how a voice that never
  worked went unnoticed.
- **Every refusal is a sentence.** A picked folder is judged before a byte is
  copied, and each of the six ways it can be wrong -- not a model, one level too
  high, several models at once, no `tokens.txt`, no `voices.bin`, nothing to
  pronounce with -- says so in those words instead of failing silently.
- **Adding, replacing and removing a model**, with a running count of files while
  it copies. The copy lands in a staging folder and is swapped in only once it is
  whole, so a dead battery cannot leave half a model looking installed.

### Fixed

- **Decks you made yourself are read aloud.** The importer stores them with the
  language `custom`, because a file of phrases does not declare one. The engine
  was asked whether it spoke `custom`, answered no, and every deck anybody
  actually created fell through to the phone's voice -- or to silence, where the
  phone had no voice for that language. An undeclared language is now answered
  with the model that is installed.
- **A model that is too slow for the phone gives way to the phone's own voice**
  after three long renders, rather than freezing the card each time.

### Changed

- **Versions are now an epoch plus a number.** `appVersionName` is
  `0.1.0 proof`. The old `0.x` line counted the app being assembled piece by
  piece; the `proof` epoch counts a finished app being brought to a releasable state, and
  continuing from `0.6.1` would have implied that the two scales are comparable.
  They are not, so the number restarts and the word makes the reset explicit.
- **`appVersionCode` does not restart.** It is now `100010000` — an epoch offset
  of `100000000` plus the version. Android refuses to install an APK whose version
  code is lower than the installed one, and the only irreplaceable thing in this
  app is the review log inside that installation. The version *you read* reset;
  the version *Android compares* never has and never will.
- **The release workflow slugifies the tag.** A git tag cannot contain a space, so
  the tag check now compares the pushed tag against `appVersionName` with the
  space replaced by a dash: `0.1.0 proof` -> `v0.1.0-proof`. A mismatch still
  aborts the release before anything is built or published.
- **One bilingual README.** `README.md` now carries English on top and a full
  Russian copy below it, reachable through a language switch at the top of each
  half. It has badges, a download link to the first release APK, and a section
  explaining what proof and press mean. `README.ru.md` is gone: two files drifted
  apart, one file cannot.

### Added

- **A screen behind the plus, and a prompt that writes the deck for you.** The
  plus used to open the system file browser with no filter on it, so the first
  thing anyone saw after deciding to add a deck was their camera roll — and the
  only format the app accepted was one JSON object per line with character
  offsets in it, which nobody writes by hand. Adding a deck was the hardest thing
  in an app built for people who lose the thread during setup. Now the plus opens
  a screen with a four-line explanation, a **Copy the prompt** button, a **Save
  the prompt as a file** button, a field to paste an answer into, and a file
  picker as the last option rather than the only one. The prompt is three
  kilobytes of English addressed to a model: it states the format, the rules and
  the failure modes, and leaves the language and the topic to the person sending
  it. The routine goes to the machine; the choice stays with the human.
- **A deck format a person can read.** Three columns separated by a bar — phrase,
  a sentence containing that phrase, translation. Token splitting, character
  offsets and frequency order are worked out on import, so the file carries only
  what a person could plausibly write. `.jsonl` packs still import; which of the
  two shapes a text is in is decided by reading it, not by its file name.
- **An import report that says what went wrong.** Bad lines are skipped and
  counted as before, but the first one is now named with its line number and the
  reason — not three columns, empty field, phrase missing from the sentence, too
  long, duplicate. "0 imported" with no explanation was a dead end.

- **The logo, in the app, wearing the palette.** The wordmark now sits at the
  left end of the bottom row on the deck screen, which until now was the only
  product in the world that never said its own name anywhere inside itself. The
  letters are the artwork's own pixels, resampled and tinted, never traced into
  paths — the same rule the launcher icon has always been under. The square over
  the i is not part of the bitmap: it is erased from the asset and drawn by the
  app in the accent colour, so the mark answers whichever of the nine palettes
  is on. It is not pressable, and the asset is checked before release for the
  two things that would fail silently — a stale aspect ratio, and a dot left in
  the bitmap under the one the app draws.

- **Three more palettes, nine in total.** Роза — a wine-dark field and a rose
  that reads as a highlighter rather than a ribbon; its accent sits at hue 333
  because the danger guard starts at 34 and an accent that trips it has to hand
  its warning colour back to the ink. Иней — the only scheme in the set with
  nothing warm in it anywhere, where every other one answers a cool background
  with a warm accent. Фосфор — a phosphor tube, and the one that breaks the
  pattern on purpose: the ink itself is the colour, so the whole surface is a
  single hue instead of a neutral with one coloured thing on it. All three are
  authored in both lightings and all three pass the 4.5:1 test on ink, muted,
  accent and danger, in both. The picker needed no change: it lays the palettes
  out three to a row, and nine is three rows.
- **`docs/GRADING.md`.** A design note, not a feature. It records why the card
  has one swipe axis instead of four, what the two-grade UI costs in scheduling
  resolution, and the decided replacement: derive `HARD`/`GOOD`/`EASY` from
  answer latency and the existing peek signal rather than asking the user for a
  self-assessment. It also fixes the constraints in advance — per-device
  calibration with no server and no internet permission, percentile thresholds
  over a rolling window, `GOOD` as the fallback whenever a signal is missing, a
  bounded effect on intervals, and log replay as the test that decides whether
  any of it ships. Nothing in it is implemented in this release.

### Fixed

- **The release build failed on a test that could not compile.** `WordmarkTest`
  read the wordmark PNG through `javax.imageio`, which exists in an ordinary JVM
  and not in an Android unit test: those compile against `android.jar`, which
  shadows the JDK. The test now reads the PNG header itself — signature, width,
  height — and checks the accent square's rectangle against the constants the
  composable draws with. Less is verified than before; all of it compiles.
- **The file picker offered files that were not decks.** It asked for `*/*`, so
  it listed photos, music and video, and picking a video read the whole file into
  a string and took the process down with it. It now asks for text, JSON and
  unnamed binary only, and refuses anything over four megabytes before opening it.
- **The empty deck list pointed at the wrong corner of the screen.** It had said
  the plus was at the top since the day the bar moved to the bottom.

- **Six broken characters in the Russian strings.** `StringsRu.kt` carried six
  U+FFFD replacement characters, left over from an encoding round-trip, inside two
  visible strings: `set.064` and `dbg.006`. Both now read correctly
  (`Спрятано не потому...` and `Слой слов пересчитан`). The whole repository was then
  scanned for replacement characters, mojibake, BOMs, CRLF line endings,
  non-breaking and zero-width spaces and stray control characters; nothing else
  was found. The typographic dashes and quotes throughout the sources are
  intentional and were left alone.

## 0.6.1

0.6.0 was never published: the first build of it failed to compile, and the fixes
below were found while getting it to a state worth releasing. Everything 0.6.0 was
going to contain is in this version, so there is one release note rather than two.

### Added

- **Six palettes, and a palette is not a theme.** The app used to have a dark
  scheme and a light scheme, which is what an app has when nobody decided what it
  looks like: near-black plus a blue accent is the default of every framework
  written in the last ten years. Colour is now one choice — Уголь, Библиотека,
  Чернила, Слива, Ноль, Нейтральная — and lighting is another. Each palette
  exists in both lightings and keeps its hue in both: the light version is tinted
  paper, not white with the colour drained out, which is what "light theme" has
  usually meant here and elsewhere.
- **Уголь is the default**, replacing the grey-and-blue pair. Warm near-black,
  bone-coloured ink, an ember accent. The launch window, the splash field and the
  home-screen widget were changed with it, so the first frame after tapping the
  icon is already the app's colour instead of a grey flash.
- **The palette is chosen by looking at it.** Settings shows the six as six tiles,
  each painted in the palette it offers and lit the way the app is lit right now:
  its own background, the wordmark in its own ink, a bar of accent beside a bar of
  muted. A row of names would have required switching to each one to find out what
  it was.
- **"Как в системе" lighting.** Dark, light, follow the phone, or your own four
  colours. Following the phone is a mode rather than a fifth palette, so it costs
  nothing to combine with any of the six. The wording is the same one the language
  section already uses for the same promise.
- **The warning colour belongs to the palette.** The single red used for "this
  cannot be undone" measured 3.5:1 on every dark background this app has ever
  shipped — the least readable colour in the product, on the one button with no
  way back. Each lighting now has its own, and when the palette's accent is itself
  a warm red the warning stops using colour at all and leans on the word and the
  frame, because a red warning next to a red everything is not a warning. Held to
  4.5:1 by a test, like every other pair.

### Changed

- **The introduction card is gone; there are two kinds of card left.** A chunk met
  for the first time used to be shown rather than asked: the phrase, its meaning
  and its sentence at once, with a tap to move on. It sounded right and worked
  badly. Every new chunk arrived twice — once as a reading, then, seconds later,
  as a question whose answer was still on the screen behind it — and the app filed
  that second pass as a genuine first success and pushed the chunk days into the
  future. Now every card is a question with the answer one tap away, and a first
  miss costs nothing. New chunks still arrive at the front of the day and still
  come back once more inside the same session, except that the second pass is now
  an actual recall instead of a second reading. Expect first answers on new
  material to be mostly "don't know" and first intervals to be short: that is the
  schedule being honest, not a regression.

- **Reading aloud is marked beta and starts switched off.** The feature works, but
  how good it sounds is decided by whichever speech engine is installed on the
  phone, and nothing in this app can inspect that. A bad voice is worse than
  silence, so it is now offered rather than assumed — and never speaks before
  being asked to.

### Fixed

- **New chunks alternated between a reading and a question without end.** The
  builder kept introductions apart by putting two of them between every three
  repetitions, and quietly did nothing when there were no repetitions to space
  them with — which is exactly the state of a fresh install, where every card is
  new. The result was introduction, question, introduction, question for the whole
  first session, and for every session after it until reviews began to arrive.
  Removing the introduction card removes the loop with it.

- **A deck could be switched on and still refuse to open.** Two separate causes,
  one symptom. The plan for today is cached, and turning a deck on did not throw
  that cache away, so the deck was active, its cards were due, and the number in
  front of them stayed zero until the next day rolled over. On top of that, both
  the day's block and each deck row were only clickable when they owed something:
  a deck with nothing due today, or one whose count had not been recomputed yet,
  was a dead row that swallowed the tap and said nothing. The plan is now
  invalidated the moment a deck is toggled, and both are always openable — an
  empty session says it is empty, which is an answer, unlike silence.
- **Nothing ever explained how to answer a card.** The first-run screens covered
  what the app teaches, what happens if you disappear and how little counts as a
  day — and then handed over a card without mentioning that it is swiped left for
  "не знаю" and right for "знаю". The words are printed at the bottom corners of
  a card, but they are only understood after the first answer has already been
  given, which is exactly one answer too late. There is now a fourth screen that
  draws the card and its two answers, using the same two strings and the same two
  colours the session screen uses. It is the last thing shown before the first
  card, and "ПРОПУСТИТЬ" lands on it rather than past it.
- **The technical screen is no longer in the app people install.** It was reachable
  from Settings → Advanced in every build, and it carried fifteen strings in three
  languages. It now exists only in the debug source set, with an empty stand-in
  compiled into release builds — R8 is switched off in this project, so a hidden
  button would still have shipped the screen. Nothing was lost with it: exporting
  the review log is in Settings → Д А Н Н Ы Е and exports the settings too,
  rebuilding the word layer is in Advanced, and the one question the governor log
  answers for a user — why nothing new arrived today — is already answered in a
  sentence on the session screen.
- **The database schema history is checked, and CI keeps it in the repository.**
  Room writes the schema of every version into `app/schemas`, and those files are
  the only way to tell an upgrade that preserves four months of answers from one
  that drops them. They had never been committed; CI merely uploaded them as an
  artifact. A build regenerates the current one, so no test can catch the absence
  — git can, and now does: the run fails if anything under `app/schemas` is
  untracked or changed. A unit test checks the part git cannot, that the schema on
  disk agrees with the migration meant to produce it and that every version step
  has a migration at all.
- **The launcher icon was still the old colour.** Its field was `#110F0F`, a colder
  near-black inherited from the original artwork, while the launch window, the
  splash and the widget had all moved to Уголь's `#17100C`. On a home screen the
  icon, the splash and the app's first frame are read as one surface, and this one
  was visibly grey next to the other two.
- **The restore path did not compile.** `rebuildFromReviews`, rewritten in 0.5.0 to
  batch its queries, wrapped them in a `Sequence` — which stores its lambda for
  later, cannot be inlined, and therefore cannot contain a suspending call. The
  chain is now an ordinary list chain, which is inline and keeps the coroutine
  context. Same queries, same batches, same result; it just builds them now
  instead of later. This was the only compile error in the tree and it was in the
  file that rebuilds the word layer after a restore.

## 0.5.0

### Changed

- **Two answers instead of four.** A card is thrown left when the chunk is not
  known and right when it is; up and down no longer mean anything. The vertical
  pair asked *how well* the answer went, which is a second decision stacked on
  the first one, and it collided with the hand: a thumb travelling right also
  travels up, the axis was chosen by whichever displacement was larger, and "I
  knew it" regularly landed as "that was easy" with different scheduling and no
  way to tell. Both grades stay in the data model and every review ever recorded
  stays readable — the interface simply stopped asking a question it could not
  ask well.
- **One card, one look.** The variant that marked a card returning from the
  amnesty pool is gone. It kept score of an absence on the material the user was
  in the middle of remembering, which is the one place this app had promised not
  to.
- **The card can be answered with TalkBack on.** Both verbs are also exposed as
  accessibility actions; an interface whose only verb is a swipe has none.

### Fixed

- **The words explaining the two sides slid off the screen.** They were drawn
  inside the card, and the card is the object that travels: pulling it to the
  right carried the label that explains the right side off the right edge,
  exactly when it was being looked for. The label under the thumb was the first
  thing to disappear. Both words now belong to the screen instead of the card,
  in the bottom corners, and stay put while the card slides underneath them.
  They fade out for good once the movement has been used enough times.
- **The gesture stopped working halfway through a drag.** The touch area moved
  with the card, so a long drag left the region that was listening to it.
- **A card whose back had not been seen could not be pulled.** Dragging one now
  turns it over — the same act as tapping, done with the hand that is already
  moving — and that gesture can never grade it: the answer needs a second,
  deliberate throw.
- **The line that says how to turn a card over was computed and never drawn.**
  The first card of a first session explained nothing at all.
- **New material arrived once a week instead of every day.** The rule meant to
  hold new chunks back after a *skipped* day compared "days since the last
  session" against one — but the plan for a day is built before that day's first
  answer exists, so studying yesterday evening and opening the app this morning
  already counted as a gap. The gate fired on every ordinary day of use, the
  allowance was zero, and the only new material that ever got through was the
  safety valve's single chunk a week. A skipped day is now a day with no answers
  in it, which is two calendar days.
- **The day's new chunks could be crowded out of the session.** The plan
  introduced new cards and then filled the same session from the due queue,
  which on a busy day returned a full session before a single new card was
  reached: they were introduced, counted, and not shown. New cards are now
  reserved a place first, and the rest of the session is built around them.
- **Coming back after a break lasted one session.** `returnModeDays` was
  declared, documented and never read, so the softer capacity ended the moment
  one session happened. It now covers the days after a return as well.
- **An idle-time adjustment quietly rewrote card history.** Skipping days
  shifted every schedule forward and falsified `lastReviewAt`, which is an input
  to the scheduler, so the interval after a break was computed from a review
  that never happened. Removed; the amnesty pool already handles absences, and
  handles them without inventing data.
- **The export could write a file it could not read back.** Lines were built by
  string concatenation, so an imported deck whose ids contain a quote, a
  backslash or a newline produced a log that no longer parsed — discovered, at
  the earliest, on the day someone needed it. Export and restore now share one
  serialised format, tested for both.
- **Restoring on a phone that had already been used mixed two sets of row ids.**
  Ids from the file were inserted verbatim, so they collided with existing rows
  and could attach an old retraction to an unrelated answer. Rows are inserted
  unnumbered and the undo trail is re-pointed at the ids assigned here; a file
  imported twice is now a no-op.
- **The word layer was rebuilt wrongly after a restore.** It replayed the raw
  log, counting retractions — stored with rating 0 — as failures, so undoing an
  answer damaged the words it contained instead of reverting them.
- **Cloud backup is off.** Android was uploading `ikna.db` — every phrase
  studied, every rating, every timestamp — to the user's Google account, which
  contradicts PRIVACY.md. Direct transfer to a new phone still works.
- **Accuracy was stored as a rounded average of averages**, drifting a little
  further from the truth with every answer. Correct answers are counted as an
  integer and the percentage is derived.
- **"Plan completed" was recorded for any day above the one-card minimum**, which
  is what feeds the acceleration rule, so the ceiling could rise off days that
  were nowhere near the plan. It now compares against the plan actually built.
- **The evening reminder drifted later every day.** A periodic worker repeats 24
  hours after the previous run, and Doze delays runs, so the time slipped. Each
  run now re-aims the next one at the chosen clock time.
- **The widget showed yesterday's number until the app was opened**, on a widget
  whose purpose is to be read instead of opening the app. The nightly job now
  refreshes it.
- **The nightly plan ran at whatever time the app was installed.** It is now
  anchored just after the study day rolls over.
- Restore no longer runs one database write per answer; a long history replays
  in batches instead of tens of thousands of round trips.

### Added

- Tests for the two gates above: an ordinary morning is not a skipped day, a
  real skipped day still has to be warmed up, and return mode outlives the
  session that ended the gap. Plus a round trip of the export format through an
  id full of quotes and newlines.
- CI keeps the Room schemas as an artifact, so a migration can be checked
  against the version it migrates from.

### Added — earlier in this cycle

- **Home screen widget.** One number — how much is left today — and a tap that
  opens the cards directly, skipping the deck list.
- **The reminder opens the session.** Tapping the daily notification lands on a
  card instead of the deck list.
- **System language support.** Android's per-app language picker now lists
  Russian, English and Polish. The in-app switch still wins when it is set to a
  specific language.
- **Screen reader names.** The hand-drawn marks (back, settings, statistics, add
  a deck, speak) had no names at all, so TalkBack skipped them silently. They are
  named now, in all three languages.
- **Tagged releases.** Pushing a `v*` tag builds a signed release APK and
  attaches it to the GitHub release automatically. The version inside the app is
  taken from the tag.

- **Speech speed and pitch.** Two steppers next to the voice picker, 50 to 150
  per cent, where 100 is whatever the phone itself is set to. Cards already
  spoken are spoken again at the new values.
- **The chosen font is used everywhere.** It reached the headings and the body
  text but not the small caps labels or the counters, which stayed monospaced, so
  a custom `.ttf` only ever half applied.

### Changed

- **Controls moved to the bottom of the screen.** The way out, the settings, the
  statistics and "add a deck" used to live in a bar across the top, which on a
  phone held in one hand is the only part of the screen a thumb cannot reach
  without regripping the device. Same marks, same order, bottom edge.
- **The statistics screen stopped explaining itself out loud.** Every figure had
  its paragraph printed underneath it permanently — nine figures, thirty-odd
  sentences of small grey prose. Each block now carries a "?" and hands the
  sentence over when it is asked for. Nothing was deleted; it is one tap away.
- **One number under each deck instead of three.** The row used to read
  "introduced 34 of 121, known 12" under a bar that already draws two of those
  numbers. It now shows how far through the deck you are, as a percentage.
- **Level names say what is being asked.** "вставить" described what the app does
  to the sentence rather than what you are being asked for, and "сказать" did not
  say out loud.
- **Cards leave the screen differently depending on the answer.** All four exits
  used to be one animation with the sign flipped. A card you kept is now flicked
  away light and lifts slightly; a card you lost drags and sinks, because it is
  going back into the pile. The scheduling is untouched — this is the answer
  restated in motion.

- **Both built-in decks rewritten in spoken language.** The chunks were
  textbook sentences — correct and lifeless. English went from 70 to 121 chunks
  (`no way`, `for real`, `my bad`, `hang in there`), Polish from 110 to 121
  (`no dobra`, `daj spokoj`, `jakos to bedzie`, `bez cisnienia`), both with a
  carrier sentence and a Russian gloss for every phrase. The packs are at version
  2. **Your review log is untouched:** the cards you have already met keep their
  schedule.

### Fixed

- **A font you picked was never actually applied.** Installing one reported "could
  not open the file" even when the file was perfectly good, and the setting stayed
  on the previous font. The success case was being turned into an error one line
  after it happened.

## 0.2.x

### Added

- Statistics screen: retention, minutes spent, median answer time, best hour of
  the day, and the words that keep slipping.
- Interface in Russian, English and Polish.
- Local speech: an installed engine reads a chunk aloud. Nothing is sent
  anywhere, and no voice model ships inside the app.
- Custom appearance: light, dark or four hand-picked colours, plus your own
  `.ttf` or `.otf` font.
- Backup and restore: the review log and the settings are written to
  `Documents/ikna/`, and either file can be read back in.
- Polish deck (`pl-ru-core`, 110 chunks), shipped switched off.
- Deck screen as the home screen; sessions open out of a deck.
- Swipe to answer: left for *not yet*, right for *got it*, up and down for the
  two in between. The buttons are gone.

### Changed

- The day starts at 04:00, not at midnight, so a session at 01:00 belongs to the
  evening it actually happened in.
- The visual language: flat right angles, hand-drawn marks, no Material
  components.

### Fixed

- A review log file picked in *Restore* could be mistaken for a settings file and
  silently reset the theme, the colours and the font.
- The session counter could grow while cards were being answered.

## 0.1.x

First working builds: FSRS-4.5 scheduling, the load governor, chunk packs, the
append-only review log, and the weekly export.

### Round64 candidate: Android suspending transactions

- Align Room runtime/compiler2.8.5 and SQLite2.6.2 to include the upstream
  AndroidSQLiteDriver suspension/thread-confinement fix, retaining schema14.
- Add actual-provider transaction and session/statistics/sync regression cases.
- Bound the existing Android instrumentation process and retain capped logcat
  diagnostics on failure. Actual Android execution/owner acceptance remains open;
  this candidate is not a release approval.
