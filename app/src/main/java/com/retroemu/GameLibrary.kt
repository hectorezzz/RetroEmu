package com.retroemu

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipInputStream

data class Game(val title: String, val system: String, val path: String)

object GameLibrary {
    private val extensions = mapOf(
        "NES" to setOf("nes", "unf", "unif"),
        "SNES" to setOf("sfc", "smc"),
        "Game Boy" to setOf("gb"),
        "Game Boy Color" to setOf("gbc"),
        "Game Boy Advance" to setOf("gba"),
        "Nintendo 64" to setOf("n64", "z64", "v64"),
        "Nintendo DS" to setOf("nds"),
        "Nintendo 3DS" to setOf("3ds", "cci", "cia"),
        "Nintendo GameCube / Wii" to setOf("iso", "gcm", "rvz", "wbfs"),
        "PlayStation" to setOf("bin", "cue", "chd", "pbp"),
        "PlayStation 2" to setOf("iso", "chd", "cso"),
        "Atari 2600" to setOf("a26", "bin"),
        "Atari Lynx" to setOf("lnx"),
        "Arcade" to setOf("zip", "7z")
    )
    private val rootName = "roms"

    private fun systemFor(fileName: String): String? {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return extensions.entries.firstOrNull { ext in it.value }?.key
    }

    private fun safeName(name: String) = name.replace(Regex("[^A-Za-z0-9._ -]"), "_").take(120)

    suspend fun importFolder(context: Context, uri: Uri): Int = withContext(Dispatchers.IO) {
        val folder = DocumentFile.fromTreeUri(context, uri) ?: return@withContext 0
        var count = 0
        fun walk(dir: DocumentFile) {
            dir.listFiles().forEach { child ->
                if (child.isDirectory) walk(child)
                else {
                    val name = child.name ?: return@forEach
                    val system = systemFor(name) ?: return@forEach
                    val input = context.contentResolver.openInputStream(child.uri) ?: return@forEach
                    input.use { stream ->
                        val outDir = File(context.filesDir, "$rootName/${safeName(system)}").apply { mkdirs() }
                        val out = File(outDir, safeName(name))
                        out.outputStream().use { stream.copyTo(it) }
                        add(context, Game(out.nameWithoutExtension, system, out.absolutePath))
                        count++
                    }
                }
            }
        }
        walk(folder)
        count
    }

    suspend fun importZip(context: Context, uri: Uri): Int = withContext(Dispatchers.IO) {
        var count = 0
        val input = context.contentResolver.openInputStream(uri) ?: return@withContext 0
        ZipInputStream(input).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val name = entry.name.substringAfterLast('/')
                    val system = systemFor(name)
                    if (system != null && name.isNotBlank()) {
                        val outDir = File(context.filesDir, "$rootName/${safeName(system)}").apply { mkdirs() }
                        val out = File(outDir, safeName(name))
                        out.outputStream().use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                val read = zip.read(buffer)
                                if (read < 0) break
                                output.write(buffer, 0, read)
                            }
                        }
                        add(context, Game(out.nameWithoutExtension, system, out.absolutePath))
                        count++
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        count
    }

    private fun add(context: Context, game: Game) {
        val all = read(context).filterNot { it.path == game.path }.toMutableList()
        all.add(game)
        val array = JSONArray()
        all.forEach {
            array.put(JSONObject().put("title", it.title).put("system", it.system).put("path", it.path))
        }
        File(context.filesDir, "library.json").writeText(array.toString())
    }

    fun read(context: Context): List<Game> {
        val file = File(context.filesDir, "library.json")
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Game(o.getString("title"), o.getString("system"), o.getString("path"))
            }.filter { File(it.path).exists() }
        } catch (_: Exception) { emptyList() }
    }

    fun systems(context: Context): List<String> = read(context).map { it.system }.distinct().sorted()
}
