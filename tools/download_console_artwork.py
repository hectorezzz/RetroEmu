#!/usr/bin/env python3
"""Download the same console photographs used by RetroHub and bundle them in RetroEmu."""
from pathlib import Path
from urllib.parse import quote
from urllib.request import Request, urlopen
from urllib.error import URLError, HTTPError
import json
import time

ROOT = Path(__file__).resolve().parents[1]
DRAWABLES = ROOT / "app/src/main/res/drawable-nodpi"
ASSETS = ROOT / "app/src/main/assets"
DRAWABLES.mkdir(parents=True, exist_ok=True)
ASSETS.mkdir(parents=True, exist_ok=True)

FILES = {
    "retroemu_nes": "NES-Console-Set.png",
    "retroemu_snes": "SNES-Mod1-Console-Set.png",
    "retroemu_gb": "Game Boy Play It Loud! Transparent American Edition.png",
    "retroemu_gbc": "Nintendo-Game-Boy-Color-FL.png",
    "retroemu_gba": "GameBoyAdvance-transparent.png",
    "retroemu_n64": "N64-Console-Set.png",
    "retroemu_nds": "Nintendo-DS-Fat-Blue.png",
    "retroemu_psx": "PlayStationConsole bkg-transparent.png",
    "retroemu_atari2600": "Atari-2600-Jr-FL.png",
    "retroemu_atarilynx": "Atari-Lynx-I-Handheld.png",
    "retroemu_arcade": "Pong cabinet - 320846208 - axeldeviaje.png",
}

UA = "RetroEmu-Android/1.0 (https://github.com/hectorezzz/RetroEmu)"

def get(url):
    last = None
    for attempt in range(4):
        try:
            req = Request(url, headers={"User-Agent": UA, "Accept": "image/avif,image/webp,image/apng,image/svg+xml,image/*,*/*;q=0.8"})
            with urlopen(req, timeout=60) as response:
                return response.read(), response.headers.get("Content-Type", "")
        except (URLError, HTTPError, TimeoutError) as exc:
            last = exc
            time.sleep(2 * (attempt + 1))
    raise RuntimeError(f"Could not fetch {url}: {last}")

def clean(value):
    return " ".join((value or "").replace("<br />", " ").split())

credits = [
    "RetroEmu console artwork bundle",
    "These console photographs are downloaded at build time and packaged locally inside the APK.",
    "Each source file retains its own author and license; see the entries below.",
    "",
]
for resource, filename in FILES.items():
    title = quote("File:" + filename, safe="")
    api = ("https://commons.wikimedia.org/w/api.php?action=query&titles=" + title
           + "&prop=imageinfo&iiprop=url%7Cextmetadata&format=json")
    metadata_bytes, _ = get(api)
    payload = json.loads(metadata_bytes)
    page = next(iter(payload["query"]["pages"].values()))
    if "missing" in page or not page.get("imageinfo"):
        raise RuntimeError(f"Wikimedia Commons file not found: {filename}")
    info = page["imageinfo"][0]
    data, content_type = get(info["url"])
    if data.startswith(b"\x89PNG\r\n\x1a\n"):
        ext = "png"
    elif data.startswith(b"\xff\xd8\xff"):
        ext = "jpg"
    elif data.startswith(b"RIFF") and data[8:12] == b"WEBP":
        ext = "webp"
    else:
        raise RuntimeError(f"Invalid image bytes for {filename}: {content_type}, {len(data)} bytes")
    for old in DRAWABLES.glob(resource + ".*"):
        old.unlink()
    (DRAWABLES / f"{resource}.{ext}").write_bytes(data)
    meta = info.get("extmetadata", {})
    credits.extend([
        filename,
        f"Author: {clean(meta.get('Artist', {}).get('value')) or 'See source page'}",
        f"License: {clean(meta.get('LicenseShortName', {}).get('value')) or 'See source page'}",
        f"Source: https://commons.wikimedia.org/wiki/{title}",
        "",
    ])
    print(f"Bundled {resource}: {len(data)} bytes ({ext})")
    time.sleep(1)
(ASSETS / "CONSOLE_ARTWORK_LICENSES.txt").write_text("\n".join(credits), encoding="utf-8")
print(f"Bundled {len(FILES)} console images into Android resources.")
