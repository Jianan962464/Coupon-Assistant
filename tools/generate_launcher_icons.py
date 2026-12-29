#!/usr/bin/env python3
"""Build bitmap launcher icons from the approved full-size wallet artwork.

The supplied artwork already contains its own blue rounded-square tile.
Do not place it in an adaptive-icon foreground: Android would apply a second
mask and crop the ticket/wallet. Generate transparent rounded bitmap resources
for every density and remove adaptive-icon XML so all Android versions use
the same complete artwork.
"""
from pathlib import Path
from PIL import Image, ImageChops, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "app" / "src" / "main" / "res"
SOURCE = RES / "drawable-nodpi" / "file_00000000a94091f8babb36ccdb0c00c0.png"
if not SOURCE.is_file():
    raise SystemExit(f"Missing approved launcher artwork: {SOURCE}")

image = Image.open(SOURCE).convert("RGB")
h, s, v = image.convert("HSV").split()
# The tile's blue/cyan background defines the artwork bounds. This excludes
# the white presentation canvas without trimming the white wallet itself.
hue = h.point(lambda x: 255 if 105 <= x <= 185 else 0)
sat = s.point(lambda x: 255 if x >= 70 else 0)
val = v.point(lambda x: 255 if x >= 70 else 0)
blue_mask = ImageChops.multiply(ImageChops.multiply(hue, sat), val)
bbox = blue_mask.getbbox()
if not bbox:
    raise SystemExit("Could not detect the blue tile in the approved icon.")

left, top, right, bottom = bbox
side = max(right - left, bottom - top)
cx, cy = (left + right) / 2, (top + bottom) / 2
left = round(cx - side / 2)
top = round(cy - side / 2)
right, bottom = left + side, top + side
if left < 0 or top < 0 or right > image.width or bottom > image.height:
    raise SystemExit(f"Detected icon bounds exceed source image: {bbox}")
icon = image.crop((left, top, right, bottom)).resize(
    (1024, 1024), Image.Resampling.LANCZOS
).convert("RGBA")

# The source is RGB and uses black outside its rounded tile. Convert that
# exterior to transparency so launchers never display black corner pixels.
alpha = Image.new("L", (1024, 1024), 0)
ImageDraw.Draw(alpha).rounded_rectangle(
    (0, 0, 1023, 1023), radius=200, fill=255
)
icon.putalpha(alpha)

# Remove adaptive-icon XML: the source already has its own rounded-square
# design and must be treated as one complete bitmap, not a foreground layer.
adaptive = RES / "mipmap-anydpi-v26"
for name in ("ic_launcher.xml", "ic_launcher_round.xml"):
    path = adaptive / name
    if path.exists():
        path.unlink()

nodpi = RES / "mipmap-nodpi"
nodpi.mkdir(parents=True, exist_ok=True)
for name in ("ic_launcher.webp", "ic_launcher_round.webp"):
    path = nodpi / name
    if path.exists():
        path.unlink()
for name in ("ic_launcher.png", "ic_launcher_round.png"):
    icon.save(nodpi / name, optimize=True)

for density, size in (("mdpi", 48), ("hdpi", 72), ("xhdpi", 96),
                      ("xxhdpi", 144), ("xxxhdpi", 192)):
    folder = RES / f"mipmap-{density}"
    folder.mkdir(parents=True, exist_ok=True)
    scaled = icon.resize((size, size), Image.Resampling.LANCZOS)
    for name in ("ic_launcher.png", "ic_launcher_round.png"):
        scaled.save(folder / name, optimize=True)

print(f"Generated rounded transparent bitmap launcher icons from "
      f"{SOURCE.name}; source bounds={bbox}, square crop={(left, top, right, bottom)}.")
