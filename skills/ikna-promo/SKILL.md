---
name: ikna-promo
description: >-
  Create or update product promo videos for ikna using the reusable Remotion
  foundation in promo/. Use whenever the user asks to make a new ikna promo,
  update the promo for a new ikna release/version, add new feature shots,
  re-cut for vertical/no-BGM, or adjust promo audio/timing. Enforces ikna's
  anti-slop editorial visual language, pixel-verified close-up framing, native
  ikna UI sound cues, and mandatory frame-by-frame visual QA.
---

# ikna Promo Production Skill

Build and evolve `ikna` release promo videos directly on top of the committed
Remotion foundation in `promo/` — without re-designing plans from scratch,
without AI-slop templates, and without losing `ikna`'s calm editorial identity.

Read [references/framing-and-anti-slop.md](./references/framing-and-anti-slop.md)
before editing crops, adding new scenes, or changing visual styling.

## Locked Editorial Formula (do not regress)

1. **One clean studio backdrop (`StudioBackdrop`):** deep matte coffee base,
   **one** soft breathing studio key light (adapts color to active palette),
   and subtle vignette. Never add grids, dot lattices, diagonal beams, or bokeh
   dust motes.
2. **Centered eye flow (`EditorialIntertitle` -> `ProductFrame`):** show ONE
   short centered phrase (2–5 words, 1.0–1.5s) -> cut cleanly to a large
   close-up of the real `ikna` UI filling 85–95% of the frame. Never add bottom
   caption bars, corner badges, or top pagination dots that force the viewer's
   eyes to ping-pong around the screen.
3. **Flat `0°` for reading, 3D only as rare accents:** every screen where the
   viewer reads UI text (study cards, done screen, deck catalogue, profile &
   analytics) stays strictly flat (`0°` tilt). Reserve subtle 3D perspective for
   at most 2–3 purposeful moments (establishing onboarding entrance, palette
   orbit).
4. **Pure typographic pillars (never AI Bento):** summarize key advantages
   before the finale with bold, calm centered typography timed to the beat
   (`FSRS-6`, `100% offline`, `No accounts. No ads. No streaks.`,
   `Free & Open Source`). Never build Bento grids with empty card voids,
   hand-drawn SVG icons, or decorative pill tags.
5. **Authentic native `ikna` audio:** during real UI interactions (card reveal,
   answer rating, session complete, tab click), use the native synthesized cues
   in `promo/public/audio/sfx_norm/ikna_*.mp3` (sourced from
   `IknaSoundFeedback.kt`). Pair with restrained CC0 transitions (`whoosh_*`,
   `low_thud`, `click_a/b`) and beat-synced BGM ducking.
6. **Clean confident finale:** strictly centered `ikna` wordmark (`IknaWordmarkBrand`),
   version + license line (`vX.Y.Z · FREE & OPEN SOURCE`) centered underneath,
   clean matte GitHub link (`d1d2dopamine/ikna`), official full-color OS logos
   (Windows 11, Linux Tux, Android) directly on open space **without wrapper
   boxes**, and subtle music credit at the bottom.

## Foundation Layout (`promo/`)

- `promo/src/config.ts` — single place to update `APP_VERSION`, `REPO_SLUG`,
  `MUSIC_CREDIT`, `BGM_FILE`, and `MEDIA_DIR`.
- `promo/src/timeline.ts` — 60 fps beat grid (`BPM`, `SOURCE_BEAT0`, `BEAT_INT`,
  `beatF(n)`, `SHOTS`).
- `promo/src/components/Look.tsx` — `TOKENS`, `FontStyles`, `StudioBackdrop`,
  `IknaWordmarkBrand`, `EditorialIntertitle`.
- `promo/src/components/Stage3D.tsx` — `SceneTransition`, `ProductFrame`
  (supports explicit `width` + `height` workspace crops with zero sidebar sliver).
- `promo/src/components/BrandLogos.tsx` — official full-color SVG OS logos +
  GitHub Octocat.
- `promo/src/scenes/PromoScenes.tsx` — modular 7-act editorial sequence.
- `promo/src/audio/SfxTrack.tsx` — beat-ducked BGM + frame-pinned native `ikna`
  UI cues & CC0 SFX.
- `promo/public/` — committed reusable assets (fonts, brand wordmark masks,
  official OS SVGs, normalized native `ikna` + CC0 SFX). Release-specific screen
  captures (`public/media/`) and licensed BGM (`public/audio/bgm*.mp3`) are
  gitignored and supplied per render.

## Fast Workflow for a New Release Promo

1. **Capture clean 60 fps footage (English UI):**
   - Record at `1920×1080 @ 60 fps` (e.g. OBS `ikna_60fps` profile).
   - Slice the needed clips and stills into `promo/public/media/` (`onb_intro.mp4`,
     `study_card1.mp4`, `study_flow.mp4`, `still_done.png`, `pal_*.png`,
     `cat_pick.mp4`, `cat_done.mp4`, `profile_live.mp4`, plus any new feature
     clips for the release).
   - Place the chosen BGM track at `promo/public/audio/bgm.mp3` (if changing
     songs, measure BPM + beat0 and update `promo/src/timeline.ts`).
2. **Update version & scenes:**
   - Bump `APP_VERSION` and `MUSIC_CREDIT` in `promo/src/config.ts`.
   - To add a new feature act, copy the `EditorialIntertitle` -> `ProductFrame`
     pattern in `promo/src/scenes/PromoScenes.tsx`, add its beat window to
     `promo/src/timeline.ts`, and wire it into `promo/src/IknaPromo.tsx`.
3. **Frame-pin audio:**
   - Detect exact UI click/transition frames in every new MP4 clip (see
     `references/framing-and-anti-slop.md`) and align `SFX_CUES` in
     `promo/src/audio/SfxTrack.tsx` to those exact frames + beat hits.
4. **Mandatory QA gate (never hand over unverified video):**
   - Run `npm run typecheck` inside `promo/`.
   - Render still frames across every act (`npx remotion still src/index.ts IknaPromo ... --frame=<N>`)
     and **inspect every single still visually**:
     - Are all interactive buttons, snackbars (`answer recorded · UNDO`),
       headers, and banners 100% unclipped?
     - Is the left sidebar completely clean (either cleanly off-frame or cleanly
       shown whole — never a sliced sliver)?
     - Are there zero typos and zero AI-slop artifacts?
   - Render the final video (`npm run render`, and optionally `npm run render:nobgm`)
     and verify output resolution (`1920×1080`), framerate (`60 fps`), audio
     duration, and peak/RMS levels.
