#!/usr/bin/env python3
"""Render the approved white wallet launcher icon from a crisp SVG master."""
from io import BytesIO
from pathlib import Path
import cairosvg
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "app" / "src" / "main" / "res"
SOURCE = RES / "drawable-nodpi" / "coupon_assistant_icon_master.svg"

if not SOURCE.is_file():
    raise SystemExit(f"Missing approved wallet vector master: {SOURCE}")

png = cairosvg.svg2png(url=str(SOURCE), output_width=1024, output_height=1024)
master = Image.open(BytesIO(png)).convert("RGBA")
if master.size != (1024, 1024):
    raise SystemExit(f"Unexpected launcher master size: {master.size}")

nodpi = RES / "mipmap-nodpi"
nodpi.mkdir(parents=True, exist_ok=True)
for name in ("ic_launcher.png", "ic_launcher_round.png"):
    master.save(nodpi / name, optimize=True)

for density, size in (("mdpi",48),("hdpi",72),("xhdpi",96),("xxhdpi",144),("xxxhdpi",192)):
    folder = RES / f"mipmap-{density}"
    folder.mkdir(parents=True, exist_ok=True)
    scaled = master.resize((size,size), Image.Resampling.LANCZOS)
    for name in ("ic_launcher.png", "ic_launcher_round.png"):
        scaled.save(folder / name, optimize=True)

# Remove obsolete adaptive-icon resources and the old compressed raster master.
for path in (
    RES / "mipmap-anydpi-v26" / "ic_launcher.xml",
    RES / "mipmap-anydpi-v26" / "ic_launcher_round.xml",
    RES / "drawable" / "ic_launcher_background.xml",
    RES / "drawable" / "ic_launcher_foreground.xml",
    RES / "drawable-nodpi" / "coupon_assistant_icon_master.webp",
    RES / "drawable-nodpi" / "coupon_assistant_icon.webp",
    RES / "drawable-nodpi" / "coupon_assistant_launcher.webp",
    nodpi / "ic_launcher.webp",
    nodpi / "ic_launcher_round.webp",
):
    if path.exists():
        path.unlink()

print("Rendered 1024px vector master; wallet artwork scaled to 85%; generated all launcher densities.")
