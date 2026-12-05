# ikna Promo Video Foundation (Remotion)

Reusable Remotion foundation for `ikna` release promo videos (`1920×1080 @ 60 fps`).
Pairs with the repository skill [skills/ikna-promo/SKILL.md](../skills/ikna-promo/SKILL.md).

## What is committed here

- Complete Remotion + TypeScript source (`src/`) implementing ikna's editorial
  promo format (clean studio lighting, centered intertitles, pixel-verified
  close-ups, kinetic typographic pillars, clean centered finale).
- Reusable open-source brand & audio assets in `public/`:
  - `public/fonts/` — `Geologica` and `IBM Plex Mono`
  - `public/brand/` — authentic two-layer `ikna` wordmark masks + official
    full-color Windows 11, Linux Tux, Android, and GitHub SVG logos
  - `public/audio/sfx_norm/` — native synthesized `ikna` UI sound cues
    (`ikna_tap`, `ikna_reveal`, `ikna_know`, `ikna_complete`) + peak-normalized
    CC0 transitions (`public/audio/sfx/FREESOUND-CREDITS.md`)

Raw per-release 60 fps screen recordings (`public/media/`) and licensed BGM
tracks (`public/audio/bgm.mp3`) are gitignored and dropped in when rendering a
specific release.

## Quick start for a new release

1. Install dependencies:
   ```bash
   cd promo
   npm ci
   ```
2. Drop your 60 fps `1920×1080` captures into `promo/public/media/`
   (`onb_intro.mp4`, `study_card1.mp4`, `study_flow.mp4`, `still_done.png`,
   `pal_*.png`, `cat_pick.mp4`, `cat_done.mp4`, `profile_live.mp4`) and your
   music track at `promo/public/audio/bgm.mp3`.
3. Update `APP_VERSION` and `MUSIC_CREDIT` in `src/config.ts`, and adjust
   `src/timeline.ts` / `src/scenes/PromoScenes.tsx` / `src/audio/SfxTrack.tsx`
   for any new features.
4. Typecheck and render:
   ```bash
   npm run typecheck
   npm run render          # full MP4 with BGM + SFX -> out/ikna-promo.mp4
   npm run render:nobgm    # SFX-only export         -> out/ikna-promo-sfx-only.mp4
   ```
