# Framing, Crop Presets, Audio Pinning & Anti-Slop Rules (v5 Reference)

Reference sheet for `skills/ikna-promo/SKILL.md`. All coordinates assume a
`1920×1080 @ 60 fps` desktop capture of `ikna` recorded with Developer Mode ->
**Prepare for recording (Showcase)**.

## 1. Strict Anti-Slop & Content Quality Ban List

Every item below was caught and rejected during real review rounds on `ikna`
promos (v1–v5) and must NEVER return:

- **Backdrop clutter:** CSS square grids, dot lattices, diagonal light beams,
  floating bokeh dust motes, or multi-orb neon clouds. Keep ONLY the matte
  coffee base, ONE soft breathing studio key light, and a subtle edge vignette.
- **Bottom caption bars & corner badges:** never overlay `• CAPS KICKER + title`
  at bottom-left with a bordered badge at bottom-right or dot paginators at
  top-right. Use centered `EditorialIntertitle` cards *between* product shots.
- **AI Bento feature grids:** never build 2×2 / 3×2 summary cards with empty
  dark voids, hand-drawn icons inside tinted squares, or struck-through pill
  tags. Use pure centered kinetic typography on the beat.
- **Neon rims & repetitive sheen:** never wrap every product window in a glowing
  accent border or sweep a diagonal glass glare across every scene.
- **Cluttered finale:** never put 3 identical rounded-square wrapper boxes
  around OS logos, never put blurry dark corner tiles behind the wordmark,
  never place a version pill to the right of `ikna` (it shifts optical center),
  and never add decorative chapter dividers above/below the hook or finale.
- **External card-shuffling / game SFX:** never use paper-shuffle or cartoon
  sounds over `ikna` UI actions. Use only `ikna_tap`, `ikna_reveal`,
  `ikna_know`, `ikna_complete` for in-app actions.
- **BGM intro-splicing / mid-track restarts (v5 catch — STRICTLY BANNED):**
  never splice an earlier beatless intro bar into the middle of the song (e.g.
  at 0:18 under `"That is all for today"`). Even with cosine crossfades it
  breaks harmonic continuity and sounds like an audio restart bug. Always keep
  the BGM playback **100% continuous** and create breathing pockets solely with
  zero-phase Low-Pass filtering (`master_bgm.py`).
- **Static single-frame onboarding or tail flash (v5 catch):** never replace
  the onboarding demo with a single frozen screenshot, and never let the end of
  `onb_flow.mp4` reach the transition into the full main `ikna` window (a 5–10
  frame flash ruins the cut into `"One card. Full focus."`). Always show live
  clicks `Slide 2 → NEXT → Slide 3 → NEXT → Slide 4 → START`, trimmed strictly
  inside `PREPARING CARDS...` with `(sequenceFrames) * playbackRate < clipFrames`,
  and paced calmly (`~0.85–0.87x`) so small body copy is readable.
- **Recycled static PNG palette slides (v5 catch):** never reuse old PNG
  screenshots for the palette showcase when fresh 60 fps footage exists. Use
  live 60 fps `palettes_live.mp4` walking through all 12 palettes and landing
  cleanly on `Moss`.
- **Cropped or rushed Profile & Analytics (v5 catch):** never use `width=1780,
  zoom=1.35..1.38` on Profile/Analytics (it clips the `Profile` header and
  `Show detailed journal`), never let the clip tail leak into Settings, and
  never speed up `Analytics` above `1.0x` so metrics flash past unread. Use full
  workspace framing (`1460×1010`, `zoom 1.09->1.13`), trim strictly before
  leaving Profile, and hold `Analytics` at `~0.78x` (`>= 2.6 s` visible).
- **Harsh / loud transition swooshes (v4/v5 catch):** keep `whoosh_*` cues
  `-4` to `-6 dB` softer (`volume ~0.24–0.34`) than hero `ikna_*` UI cues, and
  omit swooshes on cuts that land on a kick drum.
- **Empty analytics, Russian card translations in English promos, or duplicate
  slogans (v4 catch):** always use **Prepare for recording (Showcase)** (`DE/ES/FR/IT
  -> EN` decks + populated 3-month `Clara Lindholm` analytics), and audit all
  intertitles + pillars together so zero claims repeat (`"Honest progress. No
  streaks."` + `"No accounts. No ads. No tracking."`).

## 2. Pixel-Verified 1920×1080 `ikna` Crop Presets (v5)

In desktop `ikna` (`1920×1080`), the left sidebar ends cleanly at `x = 0.248`.
When zooming into the right workspace pane, ensure `x_min >= 0.254` so no
sliced sidebar sliver appears, AND check vertical bounds so top headers, bottom
controls, and `UNDO` toasts stay 100% intact.

| Screen / Shot | `width` | `height` | `zoom` | `focusX` | `focusY` | Tilt | Why it works |
|---|---|---|---|---|---|---|---|
| **Live Onboarding (`onb_flow.mp4`)** | `1760` | `990` (16:9) | `1.10 -> 1.15` | `0.50` | `0.50` | 3D Accent #1 (`rotX 11->1.5`, `rotY -7->3`) | Large, legible live flow `Slide 2 → 3 → 4 → START` (`4.07 s @ 0.87x`), zero clipped buttons, trimmed strictly before main window |
| **Study Card & Keyboard Flow** | `1540` | `990` | `1.18 -> 1.21` | `0.628` | `0.520` | `0°` flat | `x ∈ [0.258, 1.0]` (zero sidebar), `y ∈ [0.10, 0.94]` — keeps full card border, `Don't know / Know` / `Show answer`, AND `answer recorded · UNDO` toast 100% unclipped |
| **Done (`That is all for today`)** | `1780` | `1001` (16:9) | `1.40 -> 1.47` | `0.622` | `0.480` | `0°` flat | Centers cleanly on calm finish box with zero sidebar (captured after toast fades) |
| **Settings → Look (`palettes_live.mp4`)** | `1720` | `968` (16:9) | `1.34` | `0.635` | `0.430` | 3D Accent #2 (`rotY -8->7`, `rotX 4->0`) | Live 60 fps click-through across all 12 palettes ending on `Moss`, showing full `Look` header, nav, grid, `LIGHTING`, `INTERFACE LOOK`, and toggle rows |
| **Deck Catalogue (`cat_pick` / `cat_done`)** | `1780` | `1001` (16:9) | `1.36 -> 1.40` | `0.625` | `0.440 / 0.422` | `0°` flat | Cleanly frames filters, active deck (`Done. Cards in the deck: 3000`), and next deck without slicing headers or bottom rows |
| **Profile & Analytics (`profile_live.mp4`)** | `1460` | `1010` | `1.09 -> 1.13` | `0.629` | `0.448` | `0°` flat | Full workspace height from `Profile` header down to `Show detailed journal` with zero sidebar and zero top/bottom clipping; `0.78x` holds Analytics `>= 2.67 s` |

### When adding a NEW `ikna` screen
Before guessing `zoom` / `focusX` / `focusY`, measure `[x_min, x_max]` and
`[y_min, y_max]` of every required button/toast/header, compute:
- `effScale = max(width/1920, height/1080) * zoom`
- `visibleW = width / effScale / 1920`, `visibleH = height / effScale / 1080`
- verify `[focusX - visibleW/2, focusX + visibleW/2]` and
  `[focusY - visibleH/2, focusY + visibleH/2]` enclose 100% of required UI.

## 3. Exact UI Click Detection & Continuous BGM Mastering

Remotion's bundled `ffmpeg` (`node_modules/@remotion/compositor-*/ffmpeg*`) does
not include `rawvideo` muxer or the `fps` filter, so detect exact UI click and
screen-transition frames reliably using `image2pipe` + `mjpeg` + `numpy`/`PIL`:

```python
import io, subprocess, numpy as np
from PIL import Image

ff = r"promo/node_modules/@remotion/compositor-win32-x64-msvc/ffmpeg.exe"
p = subprocess.Popen(
    [ff, "-i", "promo/public/media/profile_live.mp4",
     "-vf", "scale=320:180", "-f", "image2pipe", "-vcodec", "mjpeg", "-q:v", "4", "-"],
    stdout=subprocess.PIPE, stderr=subprocess.DEVNULL,
)
data = p.stdout.read(); p.wait()
frames, pos = [], 0
while (s := data.find(b"\xff\xd8", pos)) >= 0:
    e = data.find(b"\xff\xd9", s + 2)
    frames.append(np.asarray(Image.open(io.BytesIO(data[s:e+2])), dtype=np.float32))
    pos = e + 2

for i in range(1, len(frames)):
    diff = float(np.mean(np.abs(frames[i] - frames[i - 1])))
    if diff > 1.0:
        print(f"f={i:3d} ({i/60:.2f}s) diff={diff:.2f}")
```

Compute each cue peak frame in `promo/src/audio/SfxTrack.tsx`:
`peakAt = clipStartFrame + Math.round(detectedSourceFrame / playbackRate)`.

### Continuous BGM Mastering (`promo/scripts/master_bgm.py`)
All BGM shaping runs reproducibly in Python (`scipy.signal.sosfiltfilt` +
bundled `ffmpeg`) on the uninterrupted original track:
- **Zero-phase Low-Pass breathing pockets (`680 Hz`, 4th-order Butterworth via
  `sosfiltfilt` — zero phase shift, zero comb-filtering):**
  - Act 2 Done (`beat 33.5..37`): `-3.0 dB` smooth cosine ramp (`0.22 s` in, `0.18 s` out).
  - Act 5 Profile & Analytics (`beat 64..75`): `-3.2 dB` smooth cosine ramp (`0.30 s` in, `0.18 s` out), snapping cleanly back to full spectrum on Act 6 `"FSRS-6"` (`beat 75`).
- **Mid/Side vocal-chop taming (`1150–3800 Hz`, `-5.5 dB` on Mid channel only):**
  - Applied during Act 4 Catalogue (`beat 55..64`) so reading deck info stays calm while stereo energy stays intact.
- **Finale preservation (`beat 75..end`):** 100% untouched original track energy
  through the typographic pillars and chord drop onto the `ikna` wordmark.
- **SfxTrack mix targets:** BGM base `0.56` with beat ducking (`* 0.76`) on
  `DUCK_BEATS`; native `ikna_*` UI cues `0.48–0.88`; restrained `whoosh_*`
  transitions `0.24–0.34` (omitted on kick-drum cuts at beats `40`, `58`, `66.5`).

## 4. Pre-Render Copy, Pacing & Visual Audit Checklist

Run this 7-point check on every promo cut before rendering final MP4:
1. **Script de-duplication:** list every intertitle + pillar line; confirm zero
   repeated slogans (`No streaks`, `100% offline`, etc. appear at most once).
2. **Readable dwell time & pacing:** onboarding slides (`~0.87x`) and Analytics
   tab (`~0.78x`, `>= 2.6 s`) hold long enough for small text to be read easily.
3. **Zero tail leaks:** visually inspect the **last rendered frame** of
   `onb_flow.mp4` (must still be Slide 4 / `PREPARING CARDS...`, zero main
   window flash) and `profile_live.mp4` (must still be `Analytics`, zero jump
   into `Settings`).
4. **Card language check:** all visible flashcards match the promo audience
   language (`DE/ES/FR/IT -> EN` for English promos).
5. **Analytics proof & full crop:** Profile & Analytics shows header through
   `Show detailed journal` unclipped (`1460×1010`), filled 12-week heatmap,
   non-zero `Mature cards`, and clean bio.
6. **Live footage check:** onboarding and 12 palettes both use live 60 fps
   clips from the current release capture — never static or legacy stills.
7. **Continuous audio check:** zero BGM restart/splice artifacts, peak `< 0 dBFS`,
   native `ikna_*` clicks aligned frame-accurately, swooshes `-4..-6 dB` softer.
