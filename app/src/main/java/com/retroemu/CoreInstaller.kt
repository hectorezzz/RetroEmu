package com.retroemu

import android.content.Context
import android.os.Build
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream

object CoreInstaller {
    private const val BASE = "https://buildbot.libretro.com/nightly/android/latest/"
    private val cores = mapOf(
        "NES" to "fceumm",
        "SNES" to "snes9x",
        "Game Boy" to "gambatte",
        "Game Boy Color" to "gambatte",
        "Game Boy Advance" to "mgba",
        "Nintendo 64" to "mupen64plus_next_gles3",
        "Nintendo DS" to "melonds",
        "PlayStation" to "pcsx_rearmed",
        "Atari 2600" to "stella",
        "Atari 7800" to "prosystem",
        "Atari Lynx" to "handy",
        "Arcade" to "fbneo"
    )

    fun coreId(system: String): String = cores[system]
        ?: throw IllegalStateException("Todavía no hay un núcleo integrado disponible para $system.")

    fun install(context: Context, system: String): File {
        val id = coreId(system)
        val abi = Build.SUPPORTED_ABIS.firstOrNull { it == "arm64-v8a" || it == "armeabi-v7a" || it == "x86_64" }
            ?: throw IllegalStateException("Arquitectura Android no compatible.")
        val suffix = if (id == "mupen64plus_next_gles3") "mupen64plus_next_gles3_libretro_android.so.zip" else "${id}_libretro_android.so.zip"
        val targetDir = File(context.filesDir, "cores/$abi").apply { mkdirs() }
        val target = File(targetDir, "${id}_libretro_android.so")
        if (target.exists() && target.length() > 100_000) return target

        val temp = File(targetDir, "core-download.tmp")
        val url = URL("$BASE$abi/$suffix")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 20000
            readTimeout = 60000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "RetroEmu-Android")
        }
        try {
            connection.connect()
            if (connection.responseCode != 200)
                throw IllegalStateException("El núcleo $id no está disponible para $abi (HTTP ${connection.responseCode}).")
            connection.inputStream.use { input -> temp.outputStream().use { output -> input.copyTo(output) } }
        } finally { connection.disconnect() }

        var extracted = false
        ZipInputStream(temp.inputStream().buffered()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory && entry.name.endsWith(".so")) {
                    val candidate = File(targetDir, "core-install.tmp")
                    candidate.outputStream().use { output ->
                        val buffer = ByteArray(32 * 1024)
                        while (true) {
                            val count = zip.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                        }
                    }
                    if (candidate.length() < 100_000) {
                        candidate.delete()
                        throw IllegalStateException("El archivo del núcleo descargado está incompleto.")
                    }
                    if (target.exists()) target.delete()
                    if (!candidate.renameTo(target)) {
                        candidate.copyTo(target, overwrite = true)
                        candidate.delete()
                    }
                    extracted = true
                    break
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        temp.delete()
        if (!extracted || !target.exists())
            throw IllegalStateException("El ZIP de $id no contiene una biblioteca Android válida.")
        return target
    }
}
