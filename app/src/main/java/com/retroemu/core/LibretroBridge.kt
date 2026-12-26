package com.retroemu.core

/** JNI frontend para cargar bibliotecas Libretro descargadas para Android/ARM64. */
class LibretroBridge {
    external fun nativeCreate(): Long
    external fun nativeLoadCore(session: Long, corePath: String): Boolean
    external fun nativeLoadGame(session: Long, contentPath: String): Boolean
    external fun nativeRunFrame(session: Long)
    external fun nativeGetFrame(session: Long): IntArray?
    external fun nativeGetFrameSize(session: Long): IntArray
    external fun nativeSetButton(session: Long, button: Int, pressed: Boolean)
    external fun nativeGetAudioSampleRate(session: Long): Int
    external fun nativeGetAudio(session: Long, maxSamples: Int): ShortArray?
    external fun nativeDestroy(session: Long)

    companion object {
        const val FRONTEND_VERSION = "0.2.0"
        init { System.loadLibrary("retroemu_libretro") }
    }
}
