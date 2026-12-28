#!/usr/bin/env python3
"""Generate Android launcher assets with adaptive-icon safe-zone padding."""
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "app" / "src" / "main" / "res"
SOURCE = RES / "drawable-nodpi" / "coupon_assistant_launcher.png"
if not SOURCE.is_file():
    raise SystemExit(f"Missing launcher artwork: {SOURCE}")

# Android adaptive icons use a 108dp canvas and a 66dp safe zone.
# Keep the full supplied rounded-square artwork inside the central safe area.
canvas_size = 432
art_size = 264
blue = (8, 123, 238, 255)
source = Image.open(SOURCE).convert("RGBA").resize(
    (art_size, art_size), Image.Resampling.LANCZOS
)

# The uploaded RGB artwork has black pixels outside its rounded-square edge.
mask = Image.new("L", (art_size, art_size), 0)
ImageDraw.Draw(mask).rounded_rectangle(
    (0, 0, art_size - 1, art_size - 1), radius=54, fill=255
)
source.putalpha(mask)

# Use a distinct resource name: the XML wrapper itself is named
# ic_launcher_foreground, so generating a PNG with that same name is invalid.
foreground = Image.new("RGBA", (canvas_size, canvas_size), blue)
offset = ((canvas_size - art_size) // 2, (canvas_size - art_size) // 2)
foreground.alpha_composite(source, offset)
drawable = RES / "drawable"
drawable.mkdir(parents=True, exist_ok=True)
foreground.save(drawable / "ic_launcher_foreground_safe.png", optimize=True)

# Keep legacy/package-installer fallback icons in sync with the same artwork.
for density, size in (("mdpi", 48), ("hdpi", 72), ("xhdpi", 96),
                      ("xxhdpi", 144), ("xxxhdpi", 192)):
    folder = RES / f"mipmap-{density}"
    folder.mkdir(parents=True, exist_ok=True)
    icon = Image.open(SOURCE).convert("RGBA").resize(
        (size, size), Image.Resampling.LANCZOS
    )
    alpha = Image.new("L", (size, size), 0)
    ImageDraw.Draw(alpha).rounded_rectangle(
        (0, 0, size - 1, size - 1), radius=round(size * 0.17), fill=255
    )
    icon.putalpha(alpha)
    icon.save(folder / "ic_launcher.png", optimize=True)
    icon.save(folder / "ic_launcher_round.png", optimize=True)

print("Generated safe-zone adaptive foreground and all density fallback icons.")
