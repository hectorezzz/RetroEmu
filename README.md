# RetroEmu

Aplicación Android de emulación inspirada en la experiencia de RetroArch, con identidad e interfaz propias.

## Objetivo
- Dos interfaces intercambiables: XMB y panel moderno.
- Arquitectura preparada para Libretro.
- Biblioteca de juegos mediante acceso concedido por el usuario.
- Núcleos integrados y compatibles con ARM de 32/64 bits.
- Mandos, controles táctiles, audio/vídeo y estados de guardado.

## Estado actual
Primera base Android: interfaz y navegación. El motor Libretro y los núcleos nativos todavía deben integrarse y probarse. No se distribuyen ROMs ni BIOS.

## Compilar
El workflow **Android APK** compila automáticamente un APK debug en cada push a main y permite ejecución manual desde GitHub Actions.

Requisitos para compilación local: Android Studio, JDK 17 y Gradle 8.11.1.
