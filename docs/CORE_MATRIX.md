# Matriz de núcleos objetivo de RetroEmu

Este documento es una hoja de ruta de compatibilidad. **No afirma que estos núcleos estén ya compilados, integrados ni probados en Android.**

## Nintendo
| Sistema | Núcleos objetivo | Estado |
|---|---|---|
| NES / Famicom | FCEUmm, Nestopia, Mesen | Por integrar |
| SNES / Super Famicom | Snes9x, bsnes, Mesen-S | Por integrar |
| Game Boy / Color | SameBoy, Gambatte, TGB Dual | Por integrar |
| Game Boy Advance | mGBA, gpSP, VBA-M | Por integrar |
| Virtual Boy | Beetle VB | Por integrar |
| Nintendo 64 | Mupen64Plus-Next, ParaLLEl N64 | Por integrar; pruebas GPU |
| Nintendo DS / DSi | melonDS DS, DeSmuME | Por integrar; validar controles táctiles |
| Nintendo 3DS | Azahar, Citra | Experimental; validar ABI/licencia/rendimiento |
| GameCube / Wii | Dolphin | Experimental; validar Android |
| Pokémon Mini | PokeMini | Por integrar |

## Sony
| Sistema | Núcleos objetivo | Estado |
|---|---|---|
| PlayStation 2 | LRPS2, PCEE2, Play! | LRPS2 oficial no está disponible para Android/ARM. No marcar como compatible Android hasta validar una alternativa nativa real. |

## Atari
| Sistema | Núcleos objetivo | Estado |
|---|---|---|
| Atari 2600 | Stella, Stella 2014, Stella 2023 | Por integrar |
| Atari 5200 | a5200, Atari800 | Por integrar |
| Atari 7800 | ProSystem | Por integrar |
| Atari 8-bit / XEGS | Atari800 | Por integrar |
| Atari Lynx | Handy, Beetle Lynx, Gearlynx | Por integrar |
| Atari ST / STE / TT / Falcon | Hatari, hatariB | Por integrar |
| Atari Jaguar | Virtual Jaguar | Experimental; validar ARM |

## Arcade
| Familia | Núcleos objetivo | Estado |
|---|---|---|
| Arcade multi-sistema | MAME Current | Por integrar; muy exigente y dependiente de versión de ROM set |
| Arcade clásico | MAME 2003-Plus, 2003, 2010, 2015, 2016 | Por integrar; ROM sets por versión |
| Neo Geo / CPS / arcade 2D | FinalBurn Neo | Por integrar |
| Laserdisc | Daphne, DirkSimple | Por integrar; medios adicionales |
| Pre-CPU / Pong | DICE | Por integrar |
| Homebrew arcade | HBMAME | Por integrar |

## Reglas de integración
1. Cada core debe tener revisión de licencia y avisos de copyright.
2. Compilar por ABI Android (arm64-v8a primero; armeabi-v7a solo cuando el core lo soporte).
3. Verificar símbolos/exportaciones Libretro y callbacks antes de empaquetar.
4. Ejecutar pruebas de arranque, carga de contenido, vídeo, audio, input y cierre.
5. No empaquetar BIOS, firmware ni ROMs protegidos. La app solo debe permitir al usuario seleccionar archivos que tenga derecho a usar.
6. No mostrar un core como «instalado» hasta que el binario correcto esté empaquetado y pase una prueba en dispositivo.

## Fuentes de referencia
- Lista oficial de cores: https://docs.libretro.com/guides/core-list/
- Documentación LRPS2 y sus limitaciones de plataforma: https://docs.libretro.com/library/lrps2/
- Licencias de Libretro y sus cores: https://docs.libretro.com/development/licenses/
