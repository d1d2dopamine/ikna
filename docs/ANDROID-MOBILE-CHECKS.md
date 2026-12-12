# Android mobile checks

**Unreleased.** These checks apply to `work/ikna-mobile-audit-20261212`.
The [changelog](../CHANGELOG.md) links each change to its commit. Use a
disposable profile and synthetic images. Do not remove a working installation
or copy a learner's database to try a debug build.

## Pick the right build

1. Open [Ikna mobile checks](../.github/workflows/work-mobile.yml) and find the
   run for the commit being tested. A green **quick** job checks source
   contracts and fixtures. It does not compile an APK.
2. A push whose head message contains `[test-apk]` also requests the **android**
   job. Check that the tests, debug assembly, temporary-certificate comparison
   and artifact upload all passed. A successful Gradle step alone is not enough.
3. Match the SHA in `ikna-fresh-install-debug-<SHA>` to the run. The temporary
   signing key changes between jobs. Use a separate test device or clean
   emulator, not an update over a release or another job's APK.

[Run 48956446560](https://github.com/d1d2dopamine/ikna/actions/runs/48956446560)
built the application but stopped before upload because the signature check
failed. [Run 48957237470](https://github.com/d1d2dopamine/ikna/actions/runs/48957237470)
verified the certificate and uploaded a debug artifact for `9a56c26`. That
artifact predates the catalogue row, local start order and palette changes.

## Reproduce the checks

| Scenario | What to check on a device |
| --- | --- |
| Avatar and cover | Choose a synthetic image for each. Restart, try an invalid image and cancel a replacement. The last successful image should survive. |
| Profile statistics | Open Profile, change tabs and return. Confirm that a newly answered test card still updates statistics. |
| Scrolling and presses | Scroll a long list, tap a row, cancel a press by dragging and return. No stray frame or extra tap should appear. With a mouse, verify that the border follows the control under the pointer. |
| Catalogue | During a download, scroll the active row off screen and back. Only that row should show progress. After a successful install, verify the installed badge. |
| Palette | Open Settings → Appearance. Try one change, then several in quick succession. Repeat with the animated background on and off, a dark and a light custom background, and animations off. Check the last selected colour, the background pattern and the small emblem preview. |

## What has been measured

- **Host Compose, not Android:** the palette comparison used the shared theme,
  picker, background and emblem preview with a fixed starting phase. Across
  four viewport/density combinations at simulated 60 or 120 Hz, 662 sampled
  frames matched the original pixels and selected colours. Repeating the
  original run gave the same results. This is not a recording of the full app.
- In the 1080 × 1470, density 3 fixture, one palette change after initial
  drawing previously created 15 tile bitmaps, each 336 × 624 pixels. Reusing
  a buffer per backdrop eliminated those subsequent `ImageBitmap` calls.
  That is about 12 MiB of **cumulative pixel allocation** at four bytes per
  pixel, not retained memory, a GPU allocation count or a measured FPS gain.
- **Catalogue, host Room/SQLite:** with 25 synthetic decks, 24,000 cards and
  26,400 memberships, the median installed-badge lookup took 27.9 ms with the
  full statistics query and 1.2 ms with the deck list alone (11 alternating
  pairs after warm-up). This is one local query on the host, not network
  time or total screen loading time. `DeckListIntegrationTest` checks empty,
  disabled, shared and removed decks.
- **Android tab layout on the Compose host:** `SettingsPaletteTest` compares
  the selected tab with an immediate-colour reference while a palette change
  is interrupted. In a separate 60/120 Hz host trace, the active icon reached
  the new accent 75–83 ms after the theme did. Both now reach it on the same
  sampled frame, including after several fast taps. This measures relative
  colour timing, not touch latency or frame delivery on a particular phone.
  The original 160 ms theme transition and ordinary tab selection are unchanged.
- `PaletteBackdropTest` compares a reused tile to a fresh render, including
  translucent colours. `ContrastTest` checks the original brightness formula
  for every 8-bit channel value and a wide-gamut input.
  `SignalFrameOverlayTest` covers hidden borders and mouse tracking.

A physical-device comparison is still needed. Record the SHA, Android
version, model, screen refresh rate and animation settings. Repeat the same
tap sequence after warm-up on each build; compare missed frames and frame
times in an Android system trace, not just average FPS. Check that the last
tap takes effect when the animation is interrupted.
