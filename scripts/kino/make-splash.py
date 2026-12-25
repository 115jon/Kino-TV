#!/usr/bin/env python3
"""Builds Kino's launch splash from the wordmark. Needs Pillow.

The files overlay upstream's of the same name (app/src/kino/res wins over app/src/main/res), so a sync
never conflicts on them. Sizes follow LaunchAnimation.kt: the still icon is drawn at 288dp and Android
masks it to a 192dp circle; the animation starts at 220dp and grows to 352dp. The wordmark has the same
width in the still icon and in the first animation frame, so nothing jumps between the two.
"""
import base64
import io
import json
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "app/src/kino/res"
ICON_DP, OPENING_DP = 288, 220
ICON_PX, STAGE = 864, 1536
FILL = 0.82  # wordmark width as a share of the animation stage

mark = Image.open(ROOT / "app/src/main/res/drawable-nodpi/app_logo_wordmark.png").convert("RGBA")
mark = mark.crop(mark.getbbox())


def fit(width):
    return mark.resize((width, round(width * mark.height / mark.width)), Image.LANCZOS)


icon = Image.new("RGBA", (ICON_PX, ICON_PX))
small = fit(round(ICON_PX * FILL * OPENING_DP / ICON_DP))
icon.paste(small, ((ICON_PX - small.width) // 2, (ICON_PX - small.height) // 2))
icon.save(RES / "drawable-nodpi/ic_splash_logo.webp", lossless=False, quality=92, method=6)

big = fit(1024)
data = io.BytesIO()
big.save(data, "WEBP", quality=88, method=6)
scale = STAGE * FILL / big.width * 100
still = lambda value: {"a": 0, "k": value}
splash = {
    "v": "5.12.2", "fr": 60, "ip": 0, "op": 60, "w": STAGE, "h": STAGE, "nm": "Kino splash", "ddd": 0,
    "assets": [{
        "id": "wordmark", "w": big.width, "h": big.height, "u": "", "e": 1,
        "p": "data:image/webp;base64," + base64.b64encode(data.getvalue()).decode(),
    }],
    "layers": [{
        "ddd": 0, "ind": 1, "ty": 2, "nm": "Wordmark", "refId": "wordmark", "sr": 1, "ao": 0, "bm": 0,
        "ip": 0, "op": 60, "st": 0,
        "ks": {
            "o": still(100), "r": still(0), "p": still([STAGE / 2, STAGE / 2, 0]),
            "a": still([big.width / 2, big.height / 2, 0]), "s": still([scale, scale, 100]),
        },
    }],
}
(RES / "raw/splash.json").write_text(json.dumps(splash, separators=(",", ":")) + "\n")
print("splash.json", (RES / "raw/splash.json").stat().st_size, "bytes")
