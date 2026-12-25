# Núcleos Android reales de RetroEmu

RetroEmu ya incluye un catálogo de **40 paquetes binarios Libretro ARM64 descargables** desde el buildbot oficial. La pestaña **Núcleos** permite descargarlos e instalarlos en el almacenamiento privado de la app. Los paquetes son bibliotecas nativas `.so`, no nombres de catálogo ficticios.

La integración actual incorpora el instalador, el puente JNI y un cargador nativo inicial. **Todavía no equivale a una experiencia de juego completa**: faltan conectar la selección de ROM, renderizado en pantalla, audio y controles al bucle de emulación y validar cada core en dispositivos reales.

## Nintendo
| Sistema | Núcleos con paquete Android |
|---|---|
| NES / Famicom | FCEUmm |
| SNES | Snes9x |
| Game Boy / Color | Gambatte, SameBoy, TGB Dual |
| Game Boy Advance | mGBA, gpSP, VBA-M |
| Virtual Boy | Beetle VB |
| Nintendo 64 | Mupen64Plus-Next GLES3, ParaLLEl N64 |
| Nintendo DS / DSi | melonDS DS |
| Nintendo 3DS | Azahar, Citra (experimental) |
| GameCube / Wii | Dolphin (experimental) |
| Pokémon Mini | PokeMini |

## Sony
| Sistema | Núcleos con paquete Android | Estado |
|---|---|---|
| PlayStation 2 | PCSX2, ARMSX2, Play!, PCEE2 | Disponibles como builds ARM64 en el buildbot; integración y rendimiento por validar |
| PlayStation 2 | LRPS2 | No incluido: el core oficial no ofrece soporte Android/ARM |

## Atari
| Sistema | Núcleos con paquete Android |
|---|---|
| Atari 2600 | Stella, Stella 2014, Stella 2023 |
| Atari 5200 | a5200 |
| Atari 8-bit / XEGS | Atari800 |
| Atari 7800 | ProSystem |
| Atari Lynx | Handy, Gearlynx |
| Atari ST / STE / TT / Falcon | Hatari, hatariB |
| Atari Jaguar | Virtual Jaguar (experimental) |

## Arcade
| Familia | Núcleos con paquete Android |
|---|---|
| Multi-sistema | MAME Current |
| Versiones clásicas | MAME 2003-Plus, 2010, 2015, 2016 |
| Neo Geo / CPS / arcade 2D | FinalBurn Neo |
| Laserdisc | Daphne, DirkSimple |
| Electromecánicos / Pong | DICE |
| Homebrew arcade | HBMAME |

## Detalles técnicos
- ABI incluida en esta primera fase: `arm64-v8a`.
- Fuente de los paquetes: `https://buildbot.libretro.com/nightly/android/latest/arm64-v8a/`.
- Los ZIP se descargan a petición, se extrae la biblioteca `.so` y se guarda en `files/cores`.
- El frontend JNI carga la biblioteca con `dlopen`, inicializa la API Libretro, recoge frames de vídeo y ofrece callbacks provisionales/silenciosos de audio e input, además de directorios.
- El cargador admite juegos que requieren ruta completa y juegos que se pasan en memoria.
- No se incluyen ROMs, BIOS ni firmware. El usuario debe aportar los archivos que tenga derecho a utilizar.
- MAME Current y HBMAME ocupan bastante más que los cores clásicos y requieren conjuntos de ROM compatibles con su versión.

## Referencias oficiales
- [Instalación manual de cores Libretro](https://docs.libretro.com/guides/download-cores/)
- [Buildbot Android ARM64](https://buildbot.libretro.com/nightly/android/latest/arm64-v8a/)
- [API Libretro](https://docs.libretro.com/development/cores/developing-cores/)
- [Licencias de Libretro](https://docs.libretro.com/development/licenses/)
