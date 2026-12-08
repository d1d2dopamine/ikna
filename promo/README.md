# ikna Promo Video Foundation (Remotion — v5 Reference Standard)

Reusable Remotion foundation for `ikna` release promo videos (`1920×1080 @ 60 fps`).
Pairs directly with the repository skill [skills/ikna-promo/SKILL.md](../skills/ikna-promo/SKILL.md)
and framing/audio reference [skills/ikna-promo/references/framing-and-anti-slop.md](../skills/ikna-promo/references/framing-and-anti-slop.md).

## What is committed here

- Complete Remotion + TypeScript source (`src/`) implementing `ikna`'s v5 editorial
  promo standard:
  - clean studio lighting (`StudioBackdrop`),
  - centered intertitles (`EditorialIntertitle`),
  - live 60 fps onboarding walkthrough (`onb_flow.mp4`, Slide 2 → 3 → 4 → START),
  - flat `0°` pixel-verified close-ups (Study card, Keyboard flow, Done, Catalogue,
    full-workspace `1460×1010` Profile & Analytics),
  - live 60 fps 12-palette walkthrough (`palettes_live.mp4`) with live backdrop accent sync,
  - pure typographic pillars with zero repeated claims,
  - clean centered finale with official full-color OS logos.
- Reproducible continuous BGM mastering script (`scripts/master_bgm.py`):
  applies zero-phase 4th-order Butterworth Low-Pass pockets (`680 Hz`) and Mid/Side
  vocal-chop taming without ever splicing or restarting the music track.
- Reusable open-source brand & audio assets in `public/`:
  - `public/fonts/` — `Geologica` and `IBM Plex Mono`
  - `public/brand/` — authentic two-layer `ikna` wordmark masks + official
    full-color Windows 11, Linux Tux, Android, and GitHub SVG logos
  - `public/audio/sfx_norm/` — native synthesized `ikna` UI sound cues
    (`ikna_tap`, `ikna_reveal`, `ikna_know`, `ikna_complete`) + peak-normalized
    CC0 transitions (`public/audio/sfx/FREESOUND-CREDITS.md`)

Raw per-release 60 fps screen recordings (`public/media/`) and licensed BGM
tracks (`public/audio/bgm*.mp3`) are gitignored and supplied when rendering a
specific release.

## Quick start for a new release

1. **Record clean Showcase footage (`1920×1080 @ 60 fps`):**
   In `ikna`, open **Settings → Advanced**, enable **Developer Mode**, and toggle
   **Prepare for recording (Showcase)** (one switch seeds English UI, neutral
   default palette, 4 EU→EN decks, realistic 3-month Profile/Analytics history,
   and restarts cleanly on first-run onboarding).
2. **Install dependencies:**
   ```bash
   cd promo
   npm ci
   ```
3. **Slice 60 fps clips into `promo/public/media/`:**
   - `onb_flow.mp4` — live Slide 2 → NEXT → Slide 3 → NEXT → Slide 4 → START
     (trimmed strictly **before** the main app window appears so zero flash frames occur).
   - `study_card1.mp4` — first European→English card reveal + answer.
   - `study_flow.mp4` — continuous keyboard review flow across EU→EN decks.
   - `still_done.png` — clean `"That is all for today"` screen (after any toast fades).
   - `palettes_live.mp4` — live 60 fps clicks through all 12 palettes ending cleanly on `Moss`.
   - `cat_pick.mp4`, `cat_done.mp4` — expanding and installing a built-in deck in `Moss`.
   - `profile_live.mp4` — populated Profile → Analytics tab click (trimmed strictly **before** leaving Profile).
4. **Master the BGM continuously in code:**
   ```bash
   python scripts/master_bgm.py --input public/audio/bgm.mp3 --output public/audio/bgm_master.mp3
   ```
5. **Update version, click frames & scene timing:**
   - Bump `appVersion` and `musicCredit` in `src/config.ts`.
   - Measure exact click frames in each clip via `ffmpeg` (`image2pipe` + `mjpeg`) + `numpy`
     (see `skills/ikna-promo/references/framing-and-anti-slop.md`) and update `SFX_CUES` in `src/audio/SfxTrack.tsx`.
6. **Typecheck, inspect QA stills, and render:**
   ```bash
   npm run typecheck
   npm run render          # full MP4 with mastered BGM + SFX -> out/ikna-promo.mp4
   ```
   For a fast SFX-only (`nobgm`) export without re-encoding video (~15 s instead of ~5 min):
   ```bash
   npx remotion render src/index.ts IknaPromo out/nobgm_audio.wav --props='{"bgm":false}' --codec=wav
   ffmpeg -y -i out/ikna-promo.mp4 -i out/nobgm_audio.wav -map 0:v:0 -map 1:a:0 -c:v copy -c:a aac -b:a 256k -movflags +faststart out/ikna-promo-sfx-only.mp4
   ```
