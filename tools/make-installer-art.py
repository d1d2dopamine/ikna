#!/usr/bin/env python3
"""Build the NSIS bitmaps and standalone pixel icon from ikna artwork.

The installer does not maintain a second logo. It uses the same two transparent
wordmark masks as Compose: the letterforms are tinted with the default Coffee
palette's dark espresso ink and the rounded cap above the i is tinted with its
terracotta accent.

Outputs:
  desktop/installer/sidebar.bmp  164 x 314, welcome and finish pages
  desktop/installer/header.bmp   150 x 57, directory and progress pages
  docs/pixel-icon.png             42 x 49, transparent reusable pixel icon

Run after the wordmark or default palette changes:

    python3 tools/make-installer-art.py

Pillow is used only to author committed artwork. Building the app or installer
does not run Python and does not depend on Pillow.
"""

from pathlib import Path
import argparse
import hashlib
import io
import sys

try:
    from PIL import Image, ImageDraw
except ImportError:
    sys.exit("Pillow is required: python3 -m pip install Pillow")

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "shared/src/desktopMain/resources/drawable/ikna_wordmark.png"
ACCENT_SOURCE = ROOT / "shared/src/desktopMain/resources/drawable/ikna_wordmark_accent.png"
APP_ICON = ROOT / "docs/assets/brand/ikna-app-icon-rounded.png"
VERTICAL_BANNER = ROOT / "docs/assets/brand/ikna-banner-vertical.png"
OUT = ROOT / "desktop/installer"
DOCS = ROOT / "docs"
BACKGROUND = (0xEA, 0xE5, 0xDC)
INK = (0x1E, 0x1D, 0x1A)
MUTED = (0x78, 0x71, 0x67)
ACCENT = (0xD9, 0x77, 0x57)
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


def tinted_layer(source: Image.Image, size: tuple[int, int], color: tuple[int, int, int]) -> Image.Image:
    resized = source.resize(size, Image.Resampling.LANCZOS)
    layer = Image.new("RGBA", size, (*color, 0))
    layer.putalpha(resized.getchannel("A"))
    return layer


def tinted_wordmark(width: int) -> Image.Image:
    letters = Image.open(SOURCE).convert("RGBA")
    accent = Image.open(ACCENT_SOURCE).convert("RGBA")
    if letters.size != accent.size:
        sys.exit(f"wordmark masks disagree: {letters.size} vs {accent.size}")
    height = max(1, round(width * letters.height / letters.width))
    size = (width, height)
    mark = Image.new("RGBA", size, (0, 0, 0, 0))
    mark.alpha_composite(tinted_layer(letters, size, INK))
    mark.alpha_composite(tinted_layer(accent, size, ACCENT))
    return mark


def pixel_cluster(draw: ImageDraw.ImageDraw, x: int, y: int, cell: int) -> None:
    for column, row in PIXEL_CELLS:
        color = ACCENT if (column, row) in PIXEL_HIGHLIGHTS else MUTED
        left = x + column * cell
        top = y + row * cell
        draw.rectangle((left, top, left + cell - 1, top + cell - 1), fill=color)


def pixel_icon() -> Image.Image:
    """Return the exact 7 px-cell cluster used on the installer welcome page."""
    image = Image.new("RGBA", (42, 49), (0, 0, 0, 0))
    pixel_cluster(ImageDraw.Draw(image), 0, 0, 7)
    return image


def paste_app_icon(image: Image.Image, position: tuple[int, int], size: int) -> None:
    with Image.open(APP_ICON) as source:
        icon = source.convert("RGBA").resize((size, size), Image.Resampling.LANCZOS)
    image.paste(icon, position, icon)


def sidebar() -> Image.Image:
    target_w, target_h = 164, 314
    with Image.open(VERTICAL_BANNER) as source:
        banner = source.convert("RGB")
        target_ratio = target_w / target_h
        src_ratio = banner.width / banner.height
        if src_ratio > target_ratio:
            crop_h = banner.height
            crop_w = round(crop_h * target_ratio)
            crop_x = (banner.width - crop_w) // 2
            crop_y = 0
        else:
            crop_w = banner.width
            crop_h = round(crop_w / target_ratio)
            crop_x = 0
            crop_y = (banner.height - crop_h) // 2
        cropped = banner.crop((crop_x, crop_y, crop_x + crop_w, crop_y + crop_h))
        return cropped.resize((target_w, target_h), Image.Resampling.LANCZOS)


def header() -> Image.Image:
    image = Image.new("RGB", (150, 57), BACKGROUND)
    mark = tinted_wordmark(76)
    image.paste(mark, (64, 13), mark)
    paste_app_icon(image, (8, 8), 41)
    return image


def bmp_bytes(image: Image.Image) -> bytes:
    output = io.BytesIO()
    image.save(output, format="BMP", bits=24)
    return output.getvalue()


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    OUT.mkdir(parents=True, exist_ok=True)
    DOCS.mkdir(parents=True, exist_ok=True)
    images = {"sidebar.bmp": sidebar(), "header.bmp": header()}
    changed = []
    for name, image in images.items():
        expected = bmp_bytes(image)
        path = OUT / name
        if args.check:
            if not path.is_file() or path.read_bytes() != expected:
                changed.append(name)
        else:
            path.write_bytes(expected)
            print(f"wrote {path.relative_to(ROOT)} {image.width}x{image.height} "
                  f"sha256={hashlib.sha256(expected).hexdigest()[:16]}")

    icon = pixel_icon()
    icon_path = DOCS / "pixel-icon.png"
    if args.check:
        try:
            with Image.open(icon_path) as actual:
                actual = actual.convert("RGBA")
                if actual.size != icon.size or actual.tobytes() != icon.tobytes():
                    changed.append(str(icon_path.relative_to(ROOT)))
        except OSError:
            changed.append(str(icon_path.relative_to(ROOT)))
    else:
        icon.save(icon_path, format="PNG", optimize=False)
        print(f"wrote {icon_path.relative_to(ROOT)} {icon.width}x{icon.height} RGBA")

    if changed:
        sys.exit("installer artwork is stale: " + ", ".join(changed))
    if args.check:
        print("NSIS artwork matches the shared ikna wordmark and Coffee palette")


if __name__ == "__main__":
    main()
