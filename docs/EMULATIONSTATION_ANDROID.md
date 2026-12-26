# EmulationStation native integration (Android)

RetroEmu tracks the MIT-licensed EmuELEC EmulationStation source as a pinned Git submodule:

- Upstream: https://github.com/EmuELEC/emuelec-emulationstation
- Pinned revision: 57e183b3f0585384261bb2b4eba37d3254d1d702
- License: MIT (see the upstream LICENSE.md).

## Checkout

```sh
git submodule update --init --recursive
```

## Android port status

This is the upstream source import, not yet a working Android frontend. The upstream project documents a desktop/Linux dependency set (SDL2, FreeImage, FreeType, cURL, RapidJSON, Boost, VLC and SDL_mixer) and assumes a Unix-like runtime/configuration. Those dependencies and assumptions cannot be linked unchanged into an Android APK.

The Android port still needs:
1. Android-compatible builds or replacements for the required libraries (starting with SDL2, FreeType, FreeImage and cURL).
2. An Android entry/activity and lifecycle bridge, with touch and gamepad input routed into SDL.
3. Android storage/config paths and a ROM-launch adapter that calls RetroEmu's existing Libretro bridge instead of shell launch commands.
4. An Android CMake target for the supported EmulationStation source subset, plus CI validation on arm64-v8a.

The current Compose frontend remains the active UI until those steps compile and run on-device. The submodule is deliberately pinned so upstream changes do not silently break the Android build.
