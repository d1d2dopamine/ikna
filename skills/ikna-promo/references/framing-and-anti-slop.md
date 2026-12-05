# Framing, Crop Presets, Audio Pinning & Anti-Slop Rules

Reference sheet for `skills/ikna-promo/SKILL.md`. All coordinates assume a
`1920×1080` desktop capture of `ikna`.

## 1. Strict Anti-Slop Ban List

Every item below was rejected during real review rounds on `ikna` promos and
must NEVER return:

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

## 2. Pixel-Verified 1920×1080 `ikna` Crop Presets

In desktop `ikna` (`1920×1080`), the left sidebar ends cleanly at `x = 0.248`.
When zooming into the right workspace pane, ensure `x_min >= 0.254` so no
sliced sidebar sliver appears, AND check vertical bounds so bottom controls and
toasts stay 100% intact.

| Screen / Shot | `width` | `height` | `zoom` | `focusX` | `focusY` | Tilt | Why it works |
|---|---|---|---|---|---|---|---|
| **Onboarding (`This is ikna.`)** | `1680` | `945` (16:9) | `1.00 -> 1.08` | `0.50` | `0.50` | 3D Accent #1 (`rotX 14->2`, `rotY -10->4`) | Full establishing window, brand reveal |
| **Study Card & Keyboard Flow** | `1540` | `990` | `1.18 -> 1.21` | `0.628` | `0.520` | `0°` flat | `x ∈ [0.258, 1.0]` (zero sidebar), `y ∈ [0.10, 0.94]` — keeps full card border, `Don't know / Know` / `Show answer`, AND `answer recorded · UNDO` toast 100% unclipped above the bottom footer |
| **Done (`That is all for today`)** | `1780` | `1001` (16:9) | `1.40 -> 1.47` | `0.622` | `0.480` | `0°` flat | Centers cleanly on calm finish box with zero sidebar |
| **Settings → Look (12 Palettes)** | `1720` | `968` (16:9) | `1.34` | `0.635` | `0.430` | 3D Accent #2 (`rotY -9->8`, `rotX 4.5->0`) | Shows full `Look` header, left settings nav, all 12 palettes, `LIGHTING`, `INTERFACE LOOK`, and 2 full toggle rows |
| **Deck Catalogue** | `1780` | `1001` (16:9) | `1.36 -> 1.40` | `0.625` | `0.422` | `0°` flat | Cleanly frames level filters, active deck (`Done. Cards in the deck: 1440`), and next deck without slicing headers or bottom rows |
| **Profile & Analytics** | `1780` | `1001` (16:9) | `1.35 -> 1.38` | `0.628` | `0.438` | `0°` flat | Shows 100% of banner top, avatar, `Analytics` metrics, `12-week activity` heatmap, `Memory maturity`, and `Next 7 days` |

### When adding a NEW `ikna` screen
Before guessing `zoom` / `focusX` / `focusY`, render a `0.1` coordinate grid
over a representative frame of the new clip, measure `[x_min, x_max]` and
`[y_min, y_max]` of every required button/toast/header, compute:
- `effScale = max(width/1920, height/1080) * zoom`
- `visibleW = width / effScale / 1920`, `visibleH = height / effScale / 1080`
- verify `[focusX - visibleW/2, focusX + visibleW/2]` and
  `[focusY - visibleH/2, focusY + visibleH/2]` enclose 100% of required UI.

## 3. Exact UI Click Detection & Audio Alignment

To pin `ikna_reveal`, `ikna_know`, `ikna_tap`, or `ikna_complete` to the exact
visual frame inside a recorded MP4 clip:

```python
import cv2, numpy as np

cap = cv2.VideoCapture("promo/public/media/study_card1.mp4")
prev, idx = None, 0
while True:
    ok, img = cap.read()
    if not ok:
        break
    gray = cv2.cvtColor(img, cv2.COLOR_BGR2GRAY).astype(np.float32)
    if prev is not None:
        diff = float(np.mean(np.abs(gray - prev)))
        if diff > 0.6:
            print(idx, round(idx / 60.0, 2), round(diff, 2))
    prev = gray
    idx += 1
cap.release()
```

Then compute the cue peak frame in `promo/src/audio/SfxTrack.tsx`:
`peakAt = clipStartFrame + Math.round(detectedSourceFrame / playbackRate)`.

Keep BGM volume around `0.56` with smooth ducking (`* 0.76`) around major beat
impacts (`DUCK_BEATS`), and peak-normalize all SFX to `-1.0 dB`.
