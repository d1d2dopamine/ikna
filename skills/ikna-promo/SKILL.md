---
name: ikna-promo
description: >-
  Create or update product promo videos for ikna using the reusable Remotion
  foundation in promo/. Use whenever the user asks to make a new ikna promo,
  update the promo for a new ikna release/version, add new feature shots,
  re-cut for vertical/no-BGM, or adjust promo audio/timing. Enforces ikna's
  anti-slop editorial visual language, Developer Mode Showcase capture setup,
  pixel-verified close-up framing, continuous code-driven BGM mastering, native
  ikna UI sound cues, copy de-duplication, and mandatory frame-by-frame visual QA.
---

# ikna Promo Production Skill (v5 Reference Standard)

Build and evolve `ikna` release promo videos directly on top of the committed
Remotion foundation in `promo/` — without re-designing plans from scratch,
without AI-slop templates, and without losing `ikna`'s calm editorial identity.

Before recording footage, editing crops, writing intertitles, mastering audio,
or adding new scenes, read:
- [references/framing-and-anti-slop.md](./references/framing-and-anti-slop.md)
- `promo/src/scenes/PromoScenes.tsx` (living v5 reference implementation)
- `promo/src/audio/SfxTrack.tsx` and `promo/scripts/master_bgm.py`

## Mandatory Pre-Recording Setup (1-Switch Developer Mode Showcase)

Never record a promo from a personal, empty, or Russian-deck profile, and never
edit OS/app config files manually when `ikna`'s built-in Developer Mode Showcase
handles everything cleanly:

1. In `ikna`, open **Settings → Advanced** and enable **Developer Mode**
   (isolated `DEVELOPER` sandbox — real learner data is never touched).
2. Enable the single **Prepare for recording (Showcase)** toggle. After restart
   this automatically guarantees:
   - **English UI** (`language = "en"`) and **default neutral dark palette**
     (`COFFEE` / `neutral`, `DARK`, `ROUNDED`, `TONAL`).
   - **First-run onboarding** ready cleanly on screen.
   - **4 authentic European→English decks** (`German`, `Spanish`, `French`,
     `Italian` → English) with round-robin due timestamps so every deck has
     due cards ready and zero Russian-translation cards appear.
   - **Realistic 3-month organic study history** in Profile & Analytics
     (`Clara Lindholm`, filled 12-week heatmap with natural rest days,
     `100 Mature cards`, `88% Recall`, populated `Memory maturity` and
     `Next 7 days`, clean calm bio — never `0 Mature cards`, `0 m Time`,
     1 heatmap cell, or placeholder text).
3. Record one continuous `1920×1080 @ 60 fps` session (OBS `ikna_60fps` or
   equivalent) covering in order:
   - Onboarding walkthrough (**Slide 2 → NEXT → Slide 3 → NEXT → Slide 4 → START**;
     pause ~1.2 s on each slide so text is readable).
   - Study flow on European→English cards (reveal first card slowly, rate a
     series of cards cleanly with keyboard shortcuts until `"That is all for today"`,
     then wait 2 s until any bottom snackbar fades).
   - Profile → click **Analytics** tab (hold Analytics for >= 3.5 s before
     navigating away!).
   - Settings → **Look**: live clicks through **all 12 palettes**, ending
     cleanly on **`Moss`** (so Act 4 Catalogue continues seamlessly in `Moss`).
   - Deck catalogue (`+`): expand a built-in deck (`SHOW THE TEXT`), click
     **DOWNLOAD**, hold `"Done. Cards in the deck: ..."` for >= 2 s.
   - Optional: About screen (`i`) in `Moss` for README screenshot updates.

## Locked Editorial Formula (v5 Standard — Do Not Regress)

1. **One clean studio backdrop (`StudioBackdrop`):** deep matte coffee base,
   **one** soft breathing studio key light (adapts color to active palette),
   and subtle vignette. Never add grids, dot lattices, diagonal beams, or bokeh
   dust motes.
2. **Centered eye flow (`EditorialIntertitle` → `ProductFrame`):** show ONE
   short centered phrase (2–5 words, 1.0–1.5 s) → cut cleanly to a large
   close-up of the real `ikna` UI filling 85–95% of the frame. Never add bottom
   caption bars, corner badges, or top pagination dots.
3. **Live, readable onboarding walkthrough — never a single static frame or a flash:**
   - **Skip Slide 1** (`This is ikna.` dense paragraph), and show a **live 60 fps
     walkthrough (`onb_flow.mp4`)** of **Slide 2 → NEXT → Slide 3 → NEXT → Slide 4 → START**.
   - Give the walkthrough calm, readable pacing (`~4.0 s` window at `playbackRate ~0.87`,
     `width={1760}`, `zoom: 1.10 -> 1.15`) so smaller body copy is effortless to read.
   - **Trim `onb_flow.mp4` strictly BEFORE the transition to the main `ikna` window**,
     and verify mathematically that `(sequenceFrames) * playbackRate < clipTotalFrames`
     so a 1–5 frame flash of the full main window can NEVER leak before `"One card. Full focus."`.
4. **Live 60 fps 12-palette walkthrough (`palettes_live.mp4`) — never recycled PNG stills:**
   - Always use fresh live 60 fps footage from the current release recording
     clicking through all 12 palettes and landing on `Moss`.
   - Sync `StudioBackdrop`'s key light (`LIVE_PALETTE_ACCENTS`) and native
     `ikna_tap` / `ikna_know` clicks to every live palette click frame.
5. **Language consistency across UI & cards:** in an English promo, **every
   study card on screen must translate into English** (`DE/ES/FR/IT -> EN`).
   Never show Russian card translations in an English promo.
6. **Full-window readable Profile & Analytics — never cropped, never rushed:**
   - Use the full-workspace crop (`width={1460}`, `height={1010}`,
     `zoom: 1.09 -> 1.13`, `focusX={0.629}`, `focusY={0.448}`) so 100% of the
     `Profile` header through `Show detailed journal` fits cleanly with zero
     sidebar sliver and zero top/bottom clipping.
   - Trim `profile_live.mp4` strictly **before** navigating away to Settings,
     and slow playback (`playbackRate ~0.78`) so the **Analytics** tab stays
     comfortably on screen for `>= 2.6–3.0 s` and every metric is legible.
7. **Flat `0°` for reading, 3D only as rare accents:** every reading screen
   (study cards, done screen, deck catalogue, profile & analytics) stays
   strictly flat (`0°`). Reserve subtle 3D perspective for at most 2 purposeful
   accents (live onboarding entrance, live 12-palette sweep).
8. **Pure typographic pillars with ZERO repeated claims (never AI Bento):**
   summarize key advantages before the finale with bold, calm centered
   typography timed to the beat (`FSRS-6`, `100% offline`,
   `No accounts. No ads. No tracking.`, `Free & Open Source`). Audit every
   intertitle + pillar line together so zero claims repeat across acts.
9. **Continuous code-driven BGM mastering + authentic native `ikna` SFX:**
   - Master BGM reproducibly via `promo/scripts/master_bgm.py` (`scipy.signal.sosfiltfilt`
     4th-order zero-phase Butterworth Low-Pass at `680 Hz`, `-3.0..-3.2 dB` on
     calm acts Done & Profile, plus Mid/Side vocal-chop taming `1150–3800 Hz`
     `-5.5 dB` on Catalogue, leaving the finale `0:38–0:48` untouched).
   - **STRICTLY BANNED: never splice/restart the track's intro in the middle of
     the song!** Even crossfaded intro splices sound like an audio restart bug.
   - Pin native synthesized cues (`promo/public/audio/sfx_norm/ikna_*.mp3`) to
     exact UI click frames; keep `whoosh_*` transitions `-4` to `-6 dB` softer
     than `ikna_*` cues and omit swooshes on kick-drum cuts.
10. **Clean confident finale:** strictly centered `ikna` wordmark (`IknaWordmarkBrand`),
    version + license line (`vX.Y.Z · FREE & OPEN SOURCE`) centered underneath,
    clean matte GitHub link (`d1d2dopamine/ikna`), official full-color OS logos
    (Windows 11, Linux Tux, Android) directly on open space **without wrapper
    boxes**, and subtle music credit at the bottom.

## Foundation Layout (`promo/`)

- `promo/src/config.ts` — single place to update `appVersion`, `repoSlug`,
  `musicCredit`, `bgmFile`, and `mediaDir`.
- `promo/src/timeline.ts` — 60 fps beat grid (`BPM`, `SOURCE_BEAT0`, `BEAT_INT`,
  `beatF(n)`, `SHOTS`).
- `promo/src/components/Look.tsx` — `TOKENS`, `FontStyles`, `StudioBackdrop`,
  `IknaWordmarkBrand`, `EditorialIntertitle`.
- `promo/src/components/Stage3D.tsx` — `SceneTransition`, `ProductFrame`
  (explicit `width` + `height` workspace crops with zero sidebar sliver).
- `promo/src/components/BrandLogos.tsx` — official full-color SVG OS logos +
  GitHub Octocat.
- `promo/src/scenes/PromoScenes.tsx` — modular 7-act v5 editorial sequence.
- `promo/src/audio/SfxTrack.tsx` — beat-ducked mastered BGM + frame-pinned
  native `ikna` UI cues & restrained CC0 transitions.
- `promo/scripts/master_bgm.py` — reproducible continuous BGM mastering script
  (auto-locates Remotion's bundled `ffmpeg`).
- `promo/public/` — committed reusable assets (fonts, brand wordmark masks,
  official OS SVGs, normalized native `ikna` + CC0 SFX). Release-specific screen
  captures (`public/media/`) and licensed BGM (`public/audio/bgm*.mp3`) are
  gitignored and supplied per render.

## Fast Workflow & Tooling for a New Release Promo

1. **Record Showcase capture (`1920×1080 @ 60 fps`)** using Developer Mode ->
   **Prepare for recording (Showcase)**.
2. **Slice clips into `promo/public/media/`** using Remotion's bundled `ffmpeg`
   (`-c:v libx264 -crf 16 -pix_fmt yuv420p -r 60 -an`):
   - `onb_flow.mp4`, `study_card1.mp4`, `study_flow.mp4`, `still_done.png`,
     `palettes_live.mp4`, `cat_pick.mp4`, `cat_done.mp4`, `profile_live.mp4`.
   - Note: Remotion's bundled `ffmpeg.exe` omits the `fps` filter and `rawvideo`
     muxer; use `-vf scale=320:180 -f image2pipe -vcodec mjpeg` + `numpy`/`PIL`
     for fast exact click-frame detection (see `references/framing-and-anti-slop.md`).
3. **Master BGM continuously:**
   ```bash
   python promo/scripts/master_bgm.py --input promo/public/audio/bgm.mp3 --output promo/public/audio/bgm_master.mp3
   ```
4. **Update config, timings, and exact click cues:**
   - Bump `appVersion` and `musicCredit` in `promo/src/config.ts`.
   - Update `playbackRate` and frame-pinned `SFX_CUES` in `promo/src/audio/SfxTrack.tsx`.
   - Audit every intertitle + pillar string as one list for zero duplicate claims.
5. **Mandatory QA gate (never hand over unverified video):**
   - Run `npm run typecheck` inside `promo/`.
   - Render still frames across every act **including transition tails** (e.g.
     last frame of `onb_flow.mp4` before `"One card."` and last frame of
     `profile_live.mp4` before Act 6) and inspect **every still visually**:
     - Zero main-window flashes at the end of onboarding; zero Settings leaks
       at the end of Profile/Analytics.
     - Onboarding & Analytics text is crisp, unclipped, and held long enough to read.
     - Zero sliced sidebar slivers, zero clipped buttons or `UNDO` snackbars,
       zero Russian translations in English promos, zero duplicate slogans.
   - Render final video (`npm run render`). For GitHub README embedded video
     attachments (strict **10 MB** upload limit), also export a 2-pass H.264
     `< 9.5 MB` copy (`-b:v 1320k -maxrate 1900k -preset slow -c:a aac -b:a 128k
     -movflags +faststart`). For a fast SFX-only (`nobgm`) export
     in ~15 s without re-encoding video, render audio-only WAV
     (`npx remotion render src/index.ts IknaPromo out/nobgm_audio.wav --props='{"bgm":false}' --codec=wav`)
     and mux with `ffmpeg -i out/ikna-promo.mp4 -i out/nobgm_audio.wav -map 0:v:0 -map 1:a:0 -c:v copy -c:a aac -b:a 256k -movflags +faststart out/ikna-promo-nobgm.mp4`.
   - Verify output resolution (`1920×1080`), framerate (`60 fps`), duration,
     peak `< 0 dBFS`, and continuous RMS curve.
6. **Sync back to the `ikna` repository:**
   - Keep `promo/` in the `ikna` repo updated to the latest release standard,
     and keep `skills/ikna-promo/` 100% identical to the global skill copy.
