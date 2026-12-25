package com.retroemu.core

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream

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

    /**
     * Consulta el índice del servidor Libretro al abrir el descargador.
     * Solo muestra paquetes que existen en el buildbot para esta ABI.
     */
    suspend fun catalogOnline(): List<CoreEntry> = withContext(Dispatchers.IO) {
        val connection = (URL(baseUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 20000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "RetroEmu Android")
        }
        try {
            val html = connection.inputStream.bufferedReader().use { it.readText() }
            val availableFiles = Regex("[A-Za-z0-9_.-]+\\.so\\.zip")
                .findAll(html).map { it.value }.toSet()
            catalog().filter { it.file in availableFiles }
        } finally {
            connection.disconnect()
        }
    }

    fun coreFile(entry: CoreEntry): File = File(coreDir, "${entry.id}.so")

    fun installed(entry: CoreEntry): Boolean = coreFile(entry).let { it.isFile && it.length() > 0L }

    /**
     * Descarga el ZIP oficial directamente desde la app, extrae el .so en el
     * directorio privado ejecutable y lo deja listo para dlopen().
     * progress recibe un porcentaje entre 0 y 100.
     */
    suspend fun install(entry: CoreEntry, progress: (Int) -> Unit = {}): File =
        withContext(Dispatchers.IO) {
            require(entry.id.matches(Regex("[a-zA-Z0-9_]+"))) { "Identificador de núcleo no válido" }
            require(entry.file.matches(Regex("[a-zA-Z0-9_.-]+\\.zip"))) { "Nombre de paquete no válido" }

            val destination = coreFile(entry)
            val archive = File(appContext.cacheDir, "${entry.id}.download")
            val extracted = File(coreDir, "${entry.id}.so.tmp")
            archive.delete()
            extracted.delete()

            val connection = (URL(baseUrl + entry.file).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20000
                readTimeout = 120000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "RetroEmu Android")
                setRequestProperty("Accept", "application/zip")
            }

            try {
                connection.connect()
                val status = connection.responseCode
                if (status !in 200..299) {
                    throw IllegalStateException("El servidor de Libretro respondió HTTP $status")
                }
                val total = connection.contentLengthLong
                connection.inputStream.use { input ->
                    archive.outputStream().buffered().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var received = 0L
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                            received += count
                            if (total > 0L) progress(((received * 100L) / total).toInt().coerceIn(0, 99))
                        }
                    }
                }
            } finally {
                connection.disconnect()
            }

            var found = false
            try {
                ZipInputStream(archive.inputStream().buffered()).use { zip ->
                    while (true) {
                        val item = zip.nextEntry ?: break
                        if (!item.isDirectory && item.name.substringAfterLast('/').endsWith(".so")) {
                            extracted.outputStream().buffered().use { output -> zip.copyTo(output) }
                            found = true
                            zip.closeEntry()
                            break
                        }
                        zip.closeEntry()
                    }
                }
                check(found && extracted.isFile && extracted.length() > 0L) {
                    "El paquete descargado no contiene una biblioteca Libretro válida"
                }

                // Android moderno exige que el código dinámico cargado sea de solo lectura.
                check(extracted.setReadable(true, true)) { "No se pudo ajustar el permiso de lectura" }
                check(extracted.setWritable(false, false)) { "No se pudo proteger el núcleo contra escritura" }
                if (destination.exists()) destination.delete()
                check(extracted.renameTo(destination)) { "No se pudo instalar el núcleo" }
                progress(100)
                destination
            } finally {
                archive.delete()
                extracted.delete()
            }
        }
}
