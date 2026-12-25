package com.retroemu.core

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.URL
import java.util.zip.ZipInputStream
import java.io.File

data class CoreEntry(val id: String, val name: String, val system: String, val file: String)

class CoreInstaller(context: Context) {
    private val appContext = context.applicationContext
    private val coreDir = File(appContext.filesDir, "cores").apply { mkdirs() }
    private val baseUrl = "https://buildbot.libretro.com/nightly/android/latest/arm64-v8a/"

    fun catalog(): List<CoreEntry> {
        val json = appContext.assets.open("android-cores.json").bufferedReader().use { it.readText() }
        val array = JSONArray(json)
        return (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            CoreEntry(o.getString("id"), o.getString("name"), o.getString("system"), o.getString("file"))
        }
    }

    fun installed(entry: CoreEntry): Boolean =
        File(coreDir, entry.file.removeSuffix(".zip").removeSuffix("_android")).exists() ||
        File(coreDir, entry.file.removeSuffix(".zip").replace(".so", "")).exists() ||
        coreDir.listFiles()?.any { it.name.startsWith(entry.id) && it.extension == "so" } == true

    suspend fun install(entry: CoreEntry, onProgress: (Int) -> Unit = {}): File = withContext(Dispatchers.IO) {
        val archive = File(appContext.cacheDir, entry.file)
        URL(baseUrl + entry.file).openConnection().apply {
            connectTimeout = 20000
            readTimeout = 60000
            setRequestProperty("User-Agent", "RetroEmu/0.1")
        }.getInputStream().use { input ->
            archive.outputStream().use { output ->
                val buffer = ByteArray(64 * 1024)
                var total = 0L
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    output.write(buffer, 0, count)
                    total += count
                    onProgress(((total % 10000000L) / 100000L).toInt().coerceIn(0, 99))
                }
            }
        }
        var extracted: File? = null
        ZipInputStream(archive.inputStream().buffered()).use { zip ->
            while (true) {
                val item = zip.nextEntry ?: break
                if (!item.isDirectory && item.name.endsWith(".so")) {
                    val target = File(coreDir, entry.id + ".so")
                    target.outputStream().use { out -> zip.copyTo(out) }
                    extracted = target
                }
                zip.closeEntry()
            }
        }
        archive.delete()
        requireNotNull(extracted) { "El ZIP no contiene una biblioteca .so válida" }.also { onProgress(100) }
    }

    fun coreFile(entry: CoreEntry): File = File(coreDir, entry.id + ".so")
}
