package com.retroemu.core

/**
 * Punto de entrada JNI previsto para el frontend Libretro.
 * La carga nativa se habilitará al incorporar y compilar los cores .so.
 */
class LibretroBridge {
    external fun nativeCreate(): Long
    external fun nativeLoadCore(session: Long, corePath: String): Boolean
    external fun nativeLoadGame(session: Long, contentPath: String): Boolean
    external fun nativeRunFrame(session: Long)
    external fun nativeDestroy(session: Long)

    companion object {
        const val FRONTEND_VERSION = "0.1.0"
    }
}
