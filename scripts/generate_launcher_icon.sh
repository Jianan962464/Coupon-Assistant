#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
OUT="$ROOT/app/src/main/res/drawable-nodpi/coupon_assistant_icon_hd.png"
mkdir -p "$(dirname "$OUT")"
rsvg-convert --format=png --width=1024 --height=1024 "$ROOT/artwork/coupon-assistant-icon.svg" > "$OUT"
file "$OUT"
