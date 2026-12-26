package com.retroemu

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object RetroArchLauncher {
    private val packages = listOf("com.retroarch.aarch64", "com.retroarch", "com.retroarch.ra32")

    suspend fun launch(context: Context, game: Game) {
        val installed = packages.firstOrNull { pkg ->
            try { context.packageManager.getPackageInfo(pkg, 0); true }
            catch (_: Exception) { false }
        } ?: throw IllegalStateException("Necesitas instalar RetroArch para ejecutar juegos. Instálalo desde Google Play o retroarch.com y vuelve a intentarlo.")

        val rom = withContext(Dispatchers.IO) { copyToSharedDownloads(context, game) }
        val activityName = "$installed.browser.retroactivity.RetroActivityFuture"
        val intent = Intent(Intent.ACTION_MAIN).apply {
            component = ComponentName(installed, activityName)
            putExtra("ROM", rom.absolutePath)
            putExtra("QUITFOCUS", "")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        context.startActivity(intent)
    }

    private fun copyToSharedDownloads(context: Context, game: Game): File {
        if (android.os.Build.VERSION.SDK_INT < 29)
            throw IllegalStateException("Para iniciar juegos desde RetroEmu necesitas Android 10 o superior.")
        val source = File(game.path)
        if (!source.isFile) throw IllegalStateException("No se encuentra el archivo del juego.")
        val directory = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "RetroEmu")
        val target = File(directory, source.name)
        val values = android.content.ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, source.name)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/octet-stream")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/RetroEmu")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val existing = resolver.query(collection, arrayOf(MediaStore.MediaColumns._ID),
            "${MediaStore.MediaColumns.DISPLAY_NAME}=? AND ${MediaStore.MediaColumns.RELATIVE_PATH}=?",
            arrayOf(source.name, "Download/RetroEmu/"), null)
        existing?.use { cursor ->
            if (cursor.moveToFirst())
                resolver.delete(Uri.withAppendedPath(collection, cursor.getLong(0).toString()), null, null)
        }
        val uri = resolver.insert(collection, values)
            ?: throw IllegalStateException("Android no ha permitido preparar el archivo del juego.")
        try {
            resolver.openOutputStream(uri, "w")!!.use { output ->
                source.inputStream().use { input -> input.copyTo(output) }
            }
            val ready = android.content.ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
            resolver.update(uri, ready, null, null)
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
        return target
    }
}
