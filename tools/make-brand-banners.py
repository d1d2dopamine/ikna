#!/usr/bin/env python3
"""Generate ikna's Coffee-palette brand banners and app-icon masters.

Uses the committed two-layer wordmark masks (shared/src/desktopMain/resources/drawable/)
and the Geologica font bundled with the app so every banner matches ikna's default
Coffee palette (Theme.kt: #1E1D1A / #E6E1D6 / #9D968A / #D97757) exactly.

Outputs in docs/assets/brand/:
  - ikna-app-icon.png          1024 x 1024 RGB  (Coffee master)
  - ikna-app-icon-rounded.png  1024 x 1024 RGBA (Coffee rounded master)
  - ikna-banner.png            1600 x 500  RGB  (GitHub README header)
  - ikna-link-preview.png      1200 x 630  RGB  (GitHub Social Preview)
  - ikna-banner-square.png     1080 x 1080 RGB  (Square posts)
  - ikna-banner-vertical.png   1080 x 1920 RGB  (Vertical posts + NSIS sidebar source)
  - ikna-banner-x.png          1500 x 500  RGB  (X profile header)
"""

from __future__ import annotations

import math
from pathlib import Path
import sys

try:
    import numpy as np
    from PIL import Image, ImageDraw, ImageFont
except ImportError:
    sys.exit("Pillow and numpy are required: python3 -m pip install Pillow numpy")

ROOT = Path(__file__).resolve().parents[1]
BRAND = ROOT / "docs" / "assets" / "brand"
WORDMARK_LETTERS = ROOT / "shared/src/desktopMain/resources/drawable/ikna_wordmark.png"
WORDMARK_ACCENT = ROOT / "shared/src/desktopMain/resources/drawable/ikna_wordmark_accent.png"
FONT_MEDIUM = ROOT / "shared/src/desktopMain/resources/font/geologica_medium.ttf"

# Exact default Coffee palette tokens from Theme.kt (id = "neutral", dark variant).
COFFEE_BG = (0x1E, 0x1D, 0x1A)       # #1E1D1A
COFFEE_BG_DEEP = (0x15, 0x14, 0x12)  # #151412 (subtle outer vignette)
COFFEE_INK = (0xE6, 0xE1, 0xD6)      # #E6E1D6
COFFEE_MUTED = (0x9D, 0x96, 0x8A)    # #9D968A
COFFEE_ACCENT = (0xD9, 0x77, 0x57)   # #D97757

# Exact 6x7 pixel cluster used in the app icon & desktop background pattern.
PIXEL_CELLS = {
    (0, 0), (1, 0), (2, 0), (4, 0), (5, 0),
    (0, 1), (2, 1), (3, 1), (5, 1),
    (1, 2), (2, 2), (4, 2), (5, 2),
    (0, 3), (3, 3), (4, 3),
    (0, 4), (1, 4), (4, 4),
    (2, 5), (4, 5),
    (2, 6),
}
PIXEL_HIGHLIGHTS = {(5, 0), (4, 2), (0, 3), (2, 6)}

# Legacy Ink icon colours (exact RGB values from the original 1024px masters).
OLD_BG = (27, 34, 50)
OLD_INK = (190, 202, 226)
OLD_ACCENT = (98, 170, 176)


def recolor_icon_masters() -> None:
    """Recolour the exact 1024px pixel-icon masters to Coffee while preserving geometry and alpha."""
    square_path = BRAND / "ikna-app-icon.png"
    rounded_path = BRAND / "ikna-app-icon-rounded.png"

    sq = np.asarray(Image.open(square_path).convert("RGB"), dtype=np.uint8)
    rd = np.asarray(Image.open(rounded_path).convert("RGBA"), dtype=np.uint8)

    if sq.shape[:2] != (1024, 1024) or rd.shape[:2] != (1024, 1024):
        sys.exit("Expected 1024x1024 icon masters")

    def remap_rgb(rgb: np.ndarray) -> np.ndarray:
        # Classify each pixel by Euclidean distance to either legacy Ink or Coffee tokens
        # so the script is 100% idempotent on repeated runs.
        pts = rgb.astype(np.float32)
        bg_refs = np.array([OLD_BG, COFFEE_BG], dtype=np.float32)
        ink_refs = np.array([OLD_INK, COFFEE_INK], dtype=np.float32)
        acc_refs = np.array([OLD_ACCENT, COFFEE_ACCENT], dtype=np.float32)

        d_bg = np.min(np.sum((pts[:, :, None, :] - bg_refs[None, None, :, :]) ** 2, axis=-1), axis=-1)
        d_ink = np.min(np.sum((pts[:, :, None, :] - ink_refs[None, None, :, :]) ** 2, axis=-1), axis=-1)
        d_acc = np.min(np.sum((pts[:, :, None, :] - acc_refs[None, None, :, :]) ** 2, axis=-1), axis=-1)

        out = np.empty_like(rgb)
        out[:, :] = COFFEE_BG
        is_ink = (d_ink < d_bg) & (d_ink <= d_acc)
        is_acc = (d_acc < d_bg) & (d_acc < d_ink)
        out[is_ink] = COFFEE_INK
        out[is_acc] = COFFEE_ACCENT
        return out

    new_sq = remap_rgb(sq)
    new_rd_rgb = remap_rgb(rd[:, :, :3])
    new_rd = np.dstack([new_rd_rgb, rd[:, :, 3]])

    Image.fromarray(new_sq, mode="RGB").save(square_path, "PNG", optimize=True)
    Image.fromarray(new_rd, mode="RGBA").save(rounded_path, "PNG", optimize=True)
    print(f"wrote {square_path.relative_to(ROOT)} and {rounded_path.relative_to(ROOT)} (Coffee 1024x1024)")


def load_tinted_wordmark(target_width: int) -> Image.Image:
    letters = Image.open(WORDMARK_LETTERS).convert("RGBA")
    accent = Image.open(WORDMARK_ACCENT).convert("RGBA")
    if letters.size != accent.size:
        sys.exit("Wordmark masks size mismatch")

    # Trim transparent margins cleanly so optical centering is exact.
    union_alpha = np.maximum(np.asarray(letters)[:, :, 3], np.asarray(accent)[:, :, 3])
    bbox = Image.fromarray(union_alpha).getbbox()
    if bbox:
        letters = letters.crop(bbox)
        accent = accent.crop(bbox)

    target_height = max(1, round(target_width * letters.height / letters.width))
    size = (target_width, target_height)

    def tint(src: Image.Image, color: tuple[int, int, int]) -> Image.Image:
        resized = src.resize(size, Image.Resampling.LANCZOS)
        layer = Image.new("RGBA", size, (*color, 0))
        layer.putalpha(resized.getchannel("A"))
        return layer

    mark = Image.new("RGBA", size, (0, 0, 0, 0))
    mark.alpha_composite(tint(letters, COFFEE_INK))
    mark.alpha_composite(tint(accent, COFFEE_ACCENT))
    return mark


def make_rotated_cluster_tile(cell: int, angle_deg: float = -13.0) -> Image.Image:
    """Create one subtle anti-aliased Coffee pixel-cluster stamp matching ikna's UI wallpaper."""
    w, h = 6 * cell, 7 * cell
    pad = cell * 2
    canvas = Image.new("RGBA", (w + pad * 2, h + pad * 2), (0, 0, 0, 0))
    draw = ImageDraw.Draw(canvas)

    # Subtle warm tones close to COFFEE_BG so the wallpaper breathes quietly like in-app settings.
    base_fill = (0x32, 0x2F, 0x29, 145)
    accent_fill = (0x6B, 0x45, 0x35, 165)

    for col, row in PIXEL_CELLS:
        x0 = pad + col * cell
        y0 = pad + row * cell
        fill = accent_fill if (col, row) in PIXEL_HIGHLIGHTS else base_fill
        draw.rectangle((x0, y0, x0 + cell - 1, y0 + cell - 1), fill=fill)

    return canvas.rotate(angle_deg, resample=Image.Resampling.BICUBIC, expand=True)


def render_coffee_backdrop(width: int, height: int, cell: int, spacing_x: int, spacing_y: int) -> Image.Image:
    """Render matte Coffee studio base + subtle ikna pixel wallpaper + quiet center calm zone."""
    yy, xx = np.mgrid[0:height, 0:width].astype(np.float32)
    nx = (xx / max(1, width - 1)) * 2.0 - 1.0
    ny = (yy / max(1, height - 1)) * 2.0 - 1.0

    # Soft studio key light centered slightly above middle + gentle outer edge vignette.
    dist_light = np.sqrt((nx * 0.92) ** 2 + ((ny + 0.08) * 1.08) ** 2)
    warm_glow = np.exp(-(dist_light ** 2) * 1.85)  # 0..1

    dist_edge = np.sqrt((nx * 0.85) ** 2 + (ny * 0.85) ** 2)
    vignette = np.clip((dist_edge - 0.35) / 1.05, 0.0, 1.0) ** 1.6

    base = np.zeros((height, width, 3), dtype=np.float32)
    for c in range(3):
        bg_c = float(COFFEE_BG[c])
        deep_c = float(COFFEE_BG_DEEP[c])
        acc_c = float(COFFEE_ACCENT[c])
        # Base -> slight warm studio lift toward terracotta -> soft vignette at edges
        ch = bg_c * (1.0 - 0.085 * warm_glow) + acc_c * (0.085 * warm_glow)
        ch = ch + 5.5 * warm_glow
        ch = ch * (1.0 - 0.65 * vignette) + deep_c * (0.65 * vignette)
        base[:, :, c] = np.clip(ch, 0, 255)

    bg_img = Image.fromarray(base.astype(np.uint8), mode="RGB").convert("RGBA")

    # Tile subtle rotated pixel clusters across the canvas (staggered brick layout).
    stamp = make_rotated_cluster_tile(cell=cell, angle_deg=-13.0)
    pattern = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    rows = math.ceil(height / spacing_y) + 2
    cols = math.ceil(width / spacing_x) + 2
    for r in range(-1, rows):
        y = r * spacing_y - stamp.height // 2
        row_shift = (spacing_x // 2) if (r % 2 != 0) else 0
        for c in range(-1, cols):
            x = c * spacing_x + row_shift - stamp.width // 2
            pattern.alpha_composite(stamp, (x, y))

    # Calm-zone mask: softly attenuate wallpaper directly behind the centered wordmark & tagline
    # so typography reads effortlessly while the pattern stays rich around the margins.
    pat_arr = np.asarray(pattern, dtype=np.float32)
    aspect_rx = 0.56 if width >= height else 0.72
    aspect_ry = 0.52 if width >= height else 0.28
    quiet_dist = np.sqrt((nx / aspect_rx) ** 2 + (ny / aspect_ry) ** 2)
    quiet_mask = np.clip(0.24 + 0.76 * np.clip((quiet_dist - 0.35) / 0.95, 0.0, 1.0) ** 1.3, 0.24, 1.0)
    # Also gently fade pattern right at the darkest vignette corners.
    edge_fade = 1.0 - 0.28 * vignette
    pat_arr[:, :, 3] = np.clip(pat_arr[:, :, 3] * quiet_mask * edge_fade, 0, 255)

    pattern_masked = Image.fromarray(pat_arr.astype(np.uint8), mode="RGBA")
    bg_img.alpha_composite(pattern_masked)
    return bg_img


def measure_text(draw: ImageDraw.ImageDraw, text: str, font: ImageFont.FreeTypeFont) -> tuple[int, int]:
    l, t, r, b = draw.textbbox((0, 0), text, font=font)
    return r - l, b - t


def render_banner(
    filename: str,
    width: int,
    height: int,
    wordmark_width: int,
    tagline_size: int,
    two_line_tagline: bool,
    cell: int,
    spacing_x: int,
    spacing_y: int,
    gap_after_mark: int,
) -> None:
    canvas = render_coffee_backdrop(width, height, cell=cell, spacing_x=spacing_x, spacing_y=spacing_y)
    mark = load_tinted_wordmark(wordmark_width)
    font = ImageFont.truetype(str(FONT_MEDIUM), tagline_size)
    draw = ImageDraw.Draw(canvas)

    part1 = "know / don't know."
    part2 = "we handle the rest."

    if two_line_tagline:
        w1, h1 = measure_text(draw, part1, font)
        w2, h2 = measure_text(draw, part2, font)
        line_gap = round(tagline_size * 0.44)
        tagline_h = h1 + line_gap + h2
    else:
        full_w, tagline_h = measure_text(draw, f"{part1} {part2}", font)
        w1, _ = measure_text(draw, f"{part1} ", font)

    total_h = mark.height + gap_after_mark + tagline_h
    top_y = (height - total_h) // 2 - round(height * 0.01)

    # Paste authentic two-layer wordmark.
    mark_x = (width - mark.width) // 2
    canvas.alpha_composite(mark, (mark_x, top_y))

    # Crisp Geologica tagline directly below the wordmark (clean, zero divider clutter).
    tag_y = top_y + mark.height + gap_after_mark
    draw = ImageDraw.Draw(canvas)
    if two_line_tagline:
        draw.text(((width - w1) // 2, tag_y), part1, font=font, fill=(*COFFEE_INK, 245))
        draw.text(((width - w2) // 2, tag_y + h1 + line_gap), part2, font=font, fill=(*COFFEE_ACCENT, 255))
    else:
        start_x = (width - full_w) // 2
        draw.text((start_x, tag_y), f"{part1} ", font=font, fill=(*COFFEE_INK, 245))
        draw.text((start_x + w1, tag_y), part2, font=font, fill=(*COFFEE_ACCENT, 255))

    out_path = BRAND / filename
    canvas.convert("RGB").save(out_path, "PNG", optimize=True)
    print(f"wrote {out_path.relative_to(ROOT)} ({width}x{height})")


def main() -> None:
    recolor_icon_masters()

    # 1. GitHub README banner (1600 x 500)
    render_banner(
        filename="ikna-banner.png",
        width=1600,
        height=500,
        wordmark_width=470,
        tagline_size=36,
        two_line_tagline=False,
        cell=18,
        spacing_x=188,
        spacing_y=172,
        gap_after_mark=36,
    )

    # 2. X profile header (1500 x 500)
    render_banner(
        filename="ikna-banner-x.png",
        width=1500,
        height=500,
        wordmark_width=450,
        tagline_size=34,
        two_line_tagline=False,
        cell=18,
        spacing_x=184,
        spacing_y=172,
        gap_after_mark=36,
    )

    # 3. GitHub Social Link Preview (1200 x 630)
    render_banner(
        filename="ikna-link-preview.png",
        width=1200,
        height=630,
        wordmark_width=520,
        tagline_size=38,
        two_line_tagline=False,
        cell=20,
        spacing_x=204,
        spacing_y=188,
        gap_after_mark=42,
    )

    # 4. Square post banner (1080 x 1080)
    render_banner(
        filename="ikna-banner-square.png",
        width=1080,
        height=1080,
        wordmark_width=620,
        tagline_size=44,
        two_line_tagline=False,
        cell=23,
        spacing_x=226,
        spacing_y=210,
        gap_after_mark=52,
    )

    # 5. Vertical post banner (1080 x 1920) — also cropped to 164x314 for NSIS sidebar.bmp!
    # Keep comfortable horizontal margins (>=14%) so NSIS crop (ratio 0.522 vs 0.5625) clips nothing.
    render_banner(
        filename="ikna-banner-vertical.png",
        width=1080,
        height=1920,
        wordmark_width=660,
        tagline_size=50,
        two_line_tagline=True,
        cell=25,
        spacing_x=240,
        spacing_y=224,
        gap_after_mark=64,
    )


if __name__ == "__main__":
    main()
