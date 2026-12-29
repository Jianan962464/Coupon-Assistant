#!/usr/bin/env python3
"""Generate all Android launcher bitmap resources from the approved white wallet icon.

The master artwork is a complete square image with a WHITE background. It is
not an adaptive foreground layer. Keep the artwork intact and do not add a
blue tile, crop it again, or apply a second rounded mask.
"""
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "app" / "src" / "main" / "res"
SOURCE = RES / "drawable-nodpi" / "coupon_assistant_icon_master.webp"

if not SOURCE.is_file():
    raise SystemExit(f"Missing approved white wallet icon: {SOURCE}")

master = Image.open(SOURCE).convert("RGB")
if master.width != master.height:
    raise SystemExit(f"Launcher master must be square, got {master.size}")

# The white canvas and the original wallet artwork are both intentional.
# No background recoloring, alpha cutout, content crop, or foreground padding.
nodpi = RES / "mipmap-nodpi"
nodpi.mkdir(parents=True, exist_ok=True)
for name in ("ic_launcher.png", "ic_launcher_round.png"):
    master.save(nodpi / name, optimize=True)

for density, size in (
    ("mdpi", 48),
    ("hdpi", 72),
    ("xhdpi", 96),
    ("xxhdpi", 144),
    ("xxxhdpi", 192),
):
    folder = RES / f"mipmap-{density}"
    folder.mkdir(parents=True, exist_ok=True)
    scaled = master.resize((size, size), Image.Resampling.LANCZOS)
    for name in ("ic_launcher.png", "ic_launcher_round.png"):
        scaled.save(folder / name, optimize=True)

# Do not let Android 8+ select the old blue adaptive-icon background or
# foreground. All Android versions now resolve the same complete white icon.
for path in (
    RES / "mipmap-anydpi-v26" / "ic_launcher.xml",
    RES / "mipmap-anydpi-v26" / "ic_launcher_round.xml",
    RES / "drawable" / "ic_launcher_background.xml",
    RES / "drawable" / "ic_launcher_foreground.xml",
    RES / "drawable-nodpi" / "coupon_assistant_icon.webp",
    RES / "drawable-nodpi" / "coupon_assistant_launcher.webp",
    RES / "drawable-nodpi" / "file_00000000a94091f8babb36ccdb0c00c0.png",
    nodpi / "ic_launcher.webp",
    nodpi / "ic_launcher_round.webp",
):
    if path.exists():
        path.unlink()

print(
    "Generated white-background wallet launcher icons from "
    f"{SOURCE.name}; master={master.size}; density sizes=48,72,96,144,192."
)
