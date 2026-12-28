#!/usr/bin/env python3
"""Generate the legacy density-independent launcher fallbacks from the approved master icon."""
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "app" / "src" / "main" / "res"
SOURCE = RES / "drawable-nodpi" / "coupon_assistant_launcher.webp"
if not SOURCE.is_file():
    raise SystemExit(f"Missing approved launcher artwork: {SOURCE}")

icon = Image.open(SOURCE).convert("RGBA")
out = RES / "mipmap-nodpi"
out.mkdir(parents=True, exist_ok=True)
icon.save(out / "ic_launcher.webp", "WEBP", quality=96, method=6)
icon.save(out / "ic_launcher_round.webp", "WEBP", quality=96, method=6)
print("Generated both fallback launcher icons from the approved master artwork.")
