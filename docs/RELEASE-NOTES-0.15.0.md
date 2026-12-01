# ikna 0.15.0 press

This release brings silent in-app updates across Desktop and Android, major LAN and encrypted device sync upgrades, a cleaner local Profile with refined built-in covers, and extensive SQLite and learning-engine refactoring.

## In-app updates & test builds

- **Silent desktop updates (Windows & Linux):** Pressing **Update** on Windows (NSIS installer or Portable) or Linux (AppImage) now downloads the package directly inside `ikna` with live progress, installs silently without a setup wizard, and restarts the app automatically while keeping all cards, progress, and settings intact.
- **NSIS silent relaunch & lock wait:** The Windows NSIS installer now waits cleanly for a closing `Ikna.exe` during silent updates and supports `/RELAUNCH=1`.
- **Opt-in `main` test channel:** Added a **Test builds (`main`)** toggle under **Settings → Updates** on both Android and Desktop (off by default). Verified pushes to `main` publish a rolling `main-stable` prerelease so testers can update directly inside the app; the current short commit hash is shown beside the installed version.

## Device sync & reliability

- **Zero-storage E2EE internet sync & unpair confirmation:** Added zero-storage end-to-end encrypted internet sync support, decoupled manual vs automatic sync controls, and added an explicit confirmation dialog before unpairing a device.
- **Inviter-driven LAN sync with compact QR v2:** Upgraded LAN pairing to compact QR v2, added two-sided profile previews, live stage progress, specific protocol error messages, inline consent with dismiss, 1.5 s setup fast-polling, and a live diagnostic log.
- **Hardened transfers & recovery:** Fixed LAN sync clock skew, hardened sync under VPN, added automatic pre-sync safety snapshots and SHA-256 payload checks, enabled gzip compression for LAN payloads, raised the initial profile transfer cap to 48 MiB, and fixed recovery from cancelled sync proposals.

## Profile & interface polish

- **Open editorial Profile layout (Desktop & Android):** Removed nested card boxes on the **Profile** tab to match **Analytics**, replaced the empty `+` avatar placeholder with a clean typographic monogram (showing `+` while editing), removed the duplicate badge pill from the header, unified header actions with `ikna` tile geometry, balanced all 5 factual badges into an even single row on desktop (and a clean list on mobile), and aligned the Study Rhythm and Milestones columns without mismatched card heights.
- **Analytics refinements:** Added an explicit answer-count label under 30-day study time and balanced the 12-week activity heatmap proportions with subtle empty-cell outlines.
- **Built-in cover banners:** Removed the redundant double-emblem cover (`obsidian`, automatically falling back to `aurora`), and removed stray vertical tick artifacts from the accent lines in `horizon` and `prism`.
- **UI cleanup:** Kept active deck marks dark with a colored seal and removed the unused optional hard-card review UI/service.

## Performance & architecture

- **Modular learning repository & unified replay:** Extracted `JournalReplayEngine` and split `LearningRepository` into focused, transactional services (`AnswerService`, `UndoService`, `SessionReader`, `BrowseReader`, `DailyPlanService`, `DailyPlanStore`, `DailyPlanGovernor`, `DailyPlanProgression`, `DailyPlanExtension`, `DailyReviewStats`, `GovernorSignalReader`, `WrongCardPlanReconciliation`, and `DeveloperDiagnosticsReader`).
- **SQLite & query optimizations:** Added targeted projections and single-query aggregations across deck progress, daily plan forecasts, governor accuracy, session observations, queue counters, and profile charts; added 999-bind SQLite batching in `SessionBuilder` for older Android devices; and added a TTS timing guard.
- **Regression coverage:** Expanded JVM and Room integration test suites (`EngineCoreAuditIntegrationTest`, `StudyStatsRepositoryTest`, `DeckListIntegrationTest`, `DesktopUpdateAssetsTest`, `UpdateLogicTest`, and `ProfileStatsCardTest`).

## Downloads

| Platform | File |
| --- | --- |
| Android 10+ (arm64) | `ikna-android-arm64.apk` |
| Android 10+ (32-bit ARM) | `ikna-android-legacy32.apk` |
| Windows x64 (Installer) | `ikna-windows-x64-setup.exe` |
| Windows x64 (Portable) | `ikna-windows-x64-portable.zip` |
| Linux x86_64 | `ikna-linux-x86_64.AppImage` |
