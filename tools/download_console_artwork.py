#!/usr/bin/env python3
"""Download the same console photographs used by RetroHub and bundle them in RetroEmu."""
from pathlib import Path
from urllib.parse import quote
from urllib.request import Request, urlopen
import json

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

def get(url):
    req = Request(url, headers={"User-Agent": "RetroEmu-Android/1.0 (console artwork bundling; contact via GitHub)"})
    with urlopen(req, timeout=45) as response:
        return response.read(), response.headers.get("Content-Type", "")

credits = [
    "RetroEmu console artwork bundle",
    "Artwork files are downloaded at build time from Wikimedia Commons and packaged inside the APK.",
    "Each source file retains its own author and license; see the entries below.",
    "",
]
for resource, filename in FILES.items():
    encoded = quote(filename, safe="")
    data, content_type = get("https://commons.wikimedia.org/wiki/Special:FilePath/" + encoded)
    if not content_type.lower().startswith("image/") or len(data) < 1024:
        raise RuntimeError(f"Invalid artwork response for {filename}: {content_type}, {len(data)} bytes")
    (DRAWABLES / f"{resource}.png").write_bytes(data)

    api = "https://commons.wikimedia.org/w/api.php?action=query&titles=" + quote("File:" + filename, safe="") + "&prop=imageinfo&iiprop=extmetadata&format=json"
    metadata_bytes, _ = get(api)
    payload = json.loads(metadata_bytes)
    page = next(iter(payload["query"]["pages"].values()))
    info = page["imageinfo"][0]["extmetadata"]
    def plain(key):
        value = info.get(key, {}).get("value", "")
        return " ".join(value.replace("<br />", " ").split())
    credits.extend([
        f"{filename}",
        f"Author: {plain('Artist') or 'See source page'}",
        f"License: {plain('LicenseShortName') or 'See source page'}",
        f"Source: https://commons.wikimedia.org/wiki/File:{encoded}",
        "",
    ])
(ASSETS / "CONSOLE_ARTWORK_LICENSES.txt").write_text("\n".join(credits), encoding="utf-8")
print(f"Bundled {len(FILES)} console images into Android resources.")
