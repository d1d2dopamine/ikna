#!/usr/bin/env python3
"""Regenerate Android, desktop and in-app artwork from the committed Ikna masters."""

from pathlib import Path
import sys

try:
    from PIL import Image, ImageChops, ImageDraw
except ImportError:
    sys.exit("Pillow is required: python3 -m pip install Pillow")

ROOT = Path(__file__).resolve().parents[1]
BRAND = ROOT / "docs" / "assets" / "brand"
WORDMARK = BRAND / "ikna-wordmark-master.png"
APP_MASTER = BRAND / "ikna-app-icon.png"
ROUNDED_MASTER = BRAND / "ikna-app-icon-rounded.png"

ADAPTIVE_SIZE = 432
# The artwork is scaled together so its furthest corner stays within Android's
# central circular safe zone. The separate solid background fills the launcher mask.
ADAPTIVE_ART_SIZE = 336
LEGACY = {
    "mipmap-mdpi": 48,
    "mipmap-hdpi": 72,
    "mipmap-xhdpi": 96,
    "mipmap-xxhdpi": 144,
    "mipmap-xxxhdpi": 192,
}
ICO_SIZES = [256, 128, 64, 48, 32, 24, 16]

# Exact 6x7 pixel cluster matching ikna's launcher icon master.
PIXEL_CELLS = [
    (0, 0), (1, 0), (2, 0), (4, 0), (5, 0),
    (0, 1), (2, 1), (3, 1), (5, 1),
    (1, 2), (2, 2), (4, 2), (5, 2),
    (0, 3), (3, 3), (4, 3),
    (0, 4), (1, 4), (4, 4),
    (2, 5), (4, 5),
    (2, 6),
]
PIXEL_HIGHLIGHTS = {(5, 0), (4, 2), (0, 3), (2, 6)}

# Built-in palettes from Theme.kt (dark variant) for Android selectable launcher icons.
# Order and ids match IknaPalettes 1:1.
ANDROID_ICON_PALETTES = [
    ("ink",         "#141926", "#DDE3EE", "#E38D76"),
    ("library",     "#141C17", "#DFE6DC", "#D7B26E"),
    ("ember",       "#1E1612", "#E9DFD4", "#DE7E57"),
    ("plum",        "#1B1522", "#E5DFEB", "#72C5A8"),
    ("rose",        "#1F151B", "#ECE0E6", "#DF8AB0"),
    ("frost",       "#181F2D", "#D5DFEE", "#74B2B8"),
    ("phosphor",    "#111A14", "#CBE8D4", "#6EC98E"),
    ("zero",        "#121212", "#E2E2E2", "#C8C8C8"),
    ("neutral",     "#1E1D1A", "#E6E1D6", "#D97757"),
    ("ultraviolet", "#181426", "#E6DFF2", "#B494E8"),
    ("lagoon",      "#111E1D", "#D9ECE8", "#75C8B5"),
    ("cobalt",      "#161B15", "#E1E8DC", "#A7C97E"),
]


def load_masters() -> tuple[Image.Image, Image.Image, Image.Image]:
    mark = Image.open(WORDMARK).convert("RGBA")
    square = Image.open(APP_MASTER).convert("RGB")
    rounded = Image.open(ROUNDED_MASTER).convert("RGBA")
    if square.size != (1024, 1024) or rounded.size != square.size:
        sys.exit("expected matching 1024px square and rounded icon masters")
    return mark, square, rounded


def circular_icon(source: Image.Image, size: int) -> Image.Image:
    supersample = size * 8
    mask = Image.new("L", (supersample, supersample))
    ImageDraw.Draw(mask).ellipse((0, 0, supersample - 1, supersample - 1), fill=255)
    icon = source.resize((size, size), Image.Resampling.LANCZOS).convert("RGBA")
    icon.putalpha(mask.resize((size, size), Image.Resampling.LANCZOS))
    return icon


def write_dynamic_wordmark_masks(mark: Image.Image) -> None:
    # The transparent master has already been decontaminated from its old black
    # presentation field. Classifying its visible pixels by colour gives two
    # antialiased masks with no dark fringe for ColorFilter.tint to expose.
    px = mark.load()
    letters = Image.new("RGBA", mark.size, (255, 255, 255, 0))
    accent = Image.new("RGBA", mark.size, (255, 255, 255, 0))
    lp = letters.load()
    ap = accent.load()
    for y in range(mark.height):
        for x in range(mark.width):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            # The accent is the rounded cap above the i and lives only in the
            # top-left of the supplied wordmark. Restricting colour classification
            # to that region prevents faint antialias pixels on the pale letters
            # from being amplified into stray accent specks.
            is_accent = (
                x < mark.width * 0.16
                and y < mark.height * 0.38
                and g > r * 1.15
                and b > r * 1.15
            )
            if is_accent:
                ap[x, y] = (255, 255, 255, a)
            else:
                lp[x, y] = (255, 255, 255, a)

    targets = [
        ROOT / "shared" / "src" / "androidMain" / "res" / "drawable-nodpi",
        ROOT / "shared" / "src" / "desktopMain" / "resources" / "drawable",
    ]
    for folder in targets:
        folder.mkdir(parents=True, exist_ok=True)
        letters.save(folder / "ikna_wordmark.png", "PNG", optimize=True)
        accent.save(folder / "ikna_wordmark_accent.png", "PNG", optimize=True)


def write_android(square: Image.Image, rounded: Image.Image) -> None:
    resources = ROOT / "app/src/main/res"
    drawables = resources / "drawable-nodpi"
    background_color = square.getpixel((0, 0))
    uniform = Image.new("RGB", square.size, background_color)
    alpha = ImageChops.difference(square, uniform).convert("L").point(lambda value: 255 if value else 0)
    artwork = square.convert("RGBA")
    artwork.putalpha(alpha)
    art = artwork.resize((ADAPTIVE_ART_SIZE, ADAPTIVE_ART_SIZE), Image.Resampling.LANCZOS)
    foreground = Image.new("RGBA", (ADAPTIVE_SIZE, ADAPTIVE_SIZE))
    inset = (ADAPTIVE_SIZE - ADAPTIVE_ART_SIZE) // 2
    foreground.alpha_composite(art, (inset, inset))
    foreground.save(drawables / "ic_launcher_wordmark.png", optimize=True)
    Image.new("RGB", foreground.size, background_color).save(
        drawables / "ic_launcher_background_art.png", optimize=True
    )

    for folder, size in LEGACY.items():
        out = resources / folder
        rounded.resize((size, size), Image.Resampling.LANCZOS).save(out / "ic_launcher.png", optimize=True)
        circular_icon(square, size).save(out / "ic_launcher_round.png", optimize=True)


def _pixel_path(cells: list[tuple[int, int]], cell: float = 6.55, ox: float = 34.35, oy: float = 31.075) -> str:
    parts = []
    for col, row in cells:
        x0 = ox + col * cell
        y0 = oy + row * cell
        x1 = x0 + cell
        y1 = y0 + cell
        parts.append(f"M{x0:.2f},{y0:.2f}H{x1:.2f}V{y1:.2f}H{x0:.2f}Z")
    return " ".join(parts)


def write_android_palette_icons() -> None:
    """Generate lightweight adaptive VectorDrawable launcher icons for all 12 built-in palettes."""
    resources = ROOT / "app/src/main/res"
    drawable_dir = resources / "drawable"
    mipmap_v26 = resources / "mipmap-anydpi-v26"
    values_dir = resources / "values"
    drawable_dir.mkdir(parents=True, exist_ok=True)
    mipmap_v26.mkdir(parents=True, exist_ok=True)
    values_dir.mkdir(parents=True, exist_ok=True)

    ink_cells = [c for c in PIXEL_CELLS if c not in PIXEL_HIGHLIGHTS]
    acc_cells = [c for c in PIXEL_CELLS if c in PIXEL_HIGHLIGHTS]
    ink_path = _pixel_path(ink_cells)
    acc_path = _pixel_path(acc_cells)
    all_path = _pixel_path(PIXEL_CELLS)

    # Monochrome layer for Android 13+ themed icons (shared across all 12 adaptive icons).
    (drawable_dir / "ic_launcher_monochrome.xml").write_text(
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        '    android:width="108dp"\n'
        '    android:height="108dp"\n'
        '    android:viewportWidth="108"\n'
        '    android:viewportHeight="108">\n'
        f'    <path android:fillColor="#FFFFFFFF" android:pathData="{all_path}" />\n'
        '</vector>\n',
        encoding="utf-8",
    )

    color_lines = [
        '<?xml version="1.0" encoding="utf-8"?>',
        '<!-- Generated by tools/make-brand-assets.py from IknaPalettes (Theme.kt). -->',
        '<resources>',
    ]
    for palette_id, bg_hex, ink_hex, acc_hex in ANDROID_ICON_PALETTES:
        color_lines.append(f'    <color name="ic_launcher_bg_{palette_id}">{bg_hex}</color>')
        if palette_id == "neutral":
            # Default Coffee icon uses the raster master layers + shared monochrome layer.
            continue
        (drawable_dir / f"ic_launcher_fg_{palette_id}.xml").write_text(
            '<?xml version="1.0" encoding="utf-8"?>\n'
            '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
            '    android:width="108dp"\n'
            '    android:height="108dp"\n'
            '    android:viewportWidth="108"\n'
            '    android:viewportHeight="108">\n'
            f'    <path android:fillColor="{ink_hex}" android:pathData="{ink_path}" />\n'
            f'    <path android:fillColor="{acc_hex}" android:pathData="{acc_path}" />\n'
            '</vector>\n',
            encoding="utf-8",
        )
        (mipmap_v26 / f"ic_launcher_{palette_id}.xml").write_text(
            '<?xml version="1.0" encoding="utf-8"?>\n'
            '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
            f'    <background android:drawable="@color/ic_launcher_bg_{palette_id}" />\n'
            f'    <foreground android:drawable="@drawable/ic_launcher_fg_{palette_id}" />\n'
            '    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />\n'
            '</adaptive-icon>\n',
            encoding="utf-8",
        )
    color_lines.append('</resources>')
    (values_dir / "app_icon_colors.xml").write_text("\n".join(color_lines) + "\n", encoding="utf-8")


def main() -> None:
    mark, square, rounded = load_masters()
    write_dynamic_wordmark_masks(mark)
    write_android(square, rounded)
    write_android_palette_icons()
    print(f"Updated Android icons (12 palettes) and wordmark masks ({mark.width}x{mark.height})")


if __name__ == "__main__":
    main()
