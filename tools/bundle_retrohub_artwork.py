#!/usr/bin/env python3
"""Bundle RetroHub's exact per-console Wikimedia Commons photos into Android resources."""
from pathlib import Path
from urllib.request import Request, urlopen
from urllib.error import URLError, HTTPError
from urllib.parse import quote
import time

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "app/src/main/res/drawable-nodpi"
OUT.mkdir(parents=True, exist_ok=True)

# Resource name -> exact Wikimedia Commons filename used by RetroHub's index.html.
ART = {
    "retrohub_nes": "NES-Console-Set.png",
    "retrohub_snes": "SNES-Mod1-Console-Set.png",
    "retrohub_gb": "Game Boy Play It Loud! Transparent American Edition.png",
    "retrohub_gbc": "Nintendo-Game-Boy-Color-FL.png",
    "retrohub_gba": "GameBoyAdvance-transparent.png",
    "retrohub_n64": "N64-Console-Set.png",
    "retrohub_nds": "Nintendo-DS-Fat-Blue.png",
    "retrohub_3ds": "Nintendo-3DS-AquaOpen.png",
    "retrohub_mega": "Sega-Mega-Drive-JP-Mk1-Console-Set.png",
    "retrohub_master": "Sega-Master-System-Set.png",
    "retrohub_saturn": "Sega-Saturn-Console-Set-Mk1.png",
    "retrohub_32x": "Sega 32x No BG.png",
    "retrohub_atari2600": "Atari-2600-Jr-FL.png",
    "retrohub_atari5200": "Atari 5200.png",
    "retrohub_atari7800": "Atari-7800-Console-Set.png",
    "retrohub_jaguar": "Atari-Jaguar-Console-Set.png",
    "retrohub_lynx": "Atari-Lynx-I-Handheld.png",
    "retrohub_coleco": "ColecoVision-wController-L.png",
    "retrohub_c64": "Commodore64.png",
    "retrohub_pet": "Commodore 2001 Series-IMG 0448b.png",
    "retrohub_vic20": "Commodore-VIC-20-FL.png",
    "retrohub_3do": "3DO-FZ-1-Console-FL.png",
    "retrohub_psx": "PlayStationConsole bkg-transparent.png",
    "retrohub_psp": "PSP-1000.png",
    "retrohub_vb": "Virtual-Boy-Set.png",
    "retrohub_gamegear": "Sega-Game-Gear-WB.png",
    "retrohub_amiga": "Amiga500 system.jpg",
    "retrohub_pce": "NEC-PC-Engine-Console-FL.png",
    "retrohub_pcfx": "PC-FX-Console-Set.png",
    "retrohub_ngp": "Neo-Geo-Pocket-Color-Anthra-Left.png",
    "retrohub_ws": "WonderSwan-Black-Left.png",
    "retrohub_arcade": "Pong cabinet - 320846208 - axeldeviaje.png",
    "retrohub_segacd": "MegaCD.png",
    "retrohub_c128": "Commodore-128.png",
    "retrohub_plus4": "Commodore Plus 4 Knurri.png",
    "retrohub_dos": "IBM PC 5150.jpg",
}

UA = "RetroEmu Android build (console artwork bundler; https://github.com/hectorezzz/RetroEmu)"

def fetch(url):
    last = None
    for attempt in range(6):
        try:
            req = Request(url, headers={"User-Agent": UA, "Accept": "image/avif,image/webp,image/apng,image/*,*/*;q=0.8"})
            with urlopen(req, timeout=90) as response:
                return response.read(), response.headers.get("Content-Type", "")
        except (URLError, HTTPError, TimeoutError) as exc:
            last = exc
            time.sleep(2 + attempt * 3)
    raise RuntimeError(f"Download failed after retries: {url}: {last}")

def extension(data, content_type):
    if data.startswith(b"\x89PNG\r\n\x1a\n"): return "png"
    if data.startswith(b"\xff\xd8\xff"): return "jpg"
    if data.startswith(b"RIFF") and data[8:12] == b"WEBP": return "webp"
    if data.startswith((b"GIF87a", b"GIF89a")): return "gif"
    raise RuntimeError(f"Unexpected image response ({content_type}, {len(data)} bytes)")

credits = [
    "RetroEmu includes the same console artwork file selections as RetroHub (nodexezzz-spec/RetroEmulators).",
    "Images are packaged in the APK; they do not need to be downloaded at runtime.",
    "Original authorship and licenses belong to each Wikimedia Commons file; see source pages below.",
    "",
]
for resource, filename in ART.items():
    url = "https://commons.wikimedia.org/wiki/Special:FilePath/" + quote(filename, safe="")
    data, content_type = fetch(url)
    ext = extension(data, content_type)
    # Delete stale extensions to avoid duplicate Android resource definitions.
    for stale in OUT.glob(resource + ".*"):
        stale.unlink()
    target = OUT / f"{resource}.{ext}"
    target.write_bytes(data)
    credits.extend([filename, f"Source: https://commons.wikimedia.org/wiki/File:{filename.replace(' ', '_')}", ""])
    print(f"OK {resource}: {len(data)} bytes ({ext})")
    time.sleep(0.7)

(ROOT / "app/src/main/assets").mkdir(parents=True, exist_ok=True)
(ROOT / "app/src/main/assets/RETROHUB_ARTWORK_SOURCES.txt").write_text("\n".join(credits), encoding="utf-8")
print(f"Bundled {len(ART)} distinct console photos into the APK resources.")
