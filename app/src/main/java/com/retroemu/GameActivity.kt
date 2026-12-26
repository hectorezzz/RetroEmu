package com.retroemu

import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.net.Uri
import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.coroutineContext

class GameActivity : ComponentActivity() {
    @Suppress("DEPRECATION")
    private fun enterImmersiveMode() {
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enterImmersiveMode()
        val coreId = intent.getStringExtra("core_id").orEmpty()
        val gameUri = intent.getStringExtra("game_uri").orEmpty()
        setContent { MaterialTheme(colorScheme = darkColorScheme()) { PlayerScreen(coreId, gameUri) } }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enterImmersiveMode()
    }
}

@Composable
private fun PlayerScreen(coreId: String, gameUri: String) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var started by remember { mutableStateOf(false) }
    var session by remember { mutableLongStateOf(0L) }
    val bridge = remember { com.retroemu.core.LibretroBridge() }

    LaunchedEffect(coreId, gameUri) {
        var created = 0L
        var audioTrack: AudioTrack? = null
        try {
            require(coreId.isNotBlank() && gameUri.isNotBlank()) { "Falta seleccionar un núcleo o un juego." }
            val core = File(context.filesDir, "cores/$coreId.so")
            check(core.isFile && core.length() > 0) { "El núcleo $coreId no está instalado o está vacío." }
            val gameFile = withContext(Dispatchers.IO) {
                val sourceUri = Uri.parse(gameUri)
                // Mantener la extensión real: muchos núcleos Libretro la usan
                // para reconocer el formato y rechazan archivos renombrados a .rom.
                val displayName = runCatching {
                    context.contentResolver.query(sourceUri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                        ?.use { cursor ->
                            if (cursor.moveToFirst()) cursor.getString(0) else null
                        }
                }.getOrNull() ?: sourceUri.lastPathSegment.orEmpty()
                val suffix = displayName.substringAfterLast('.', "rom")
                    .lowercase(java.util.Locale.ROOT)
                    .takeIf { it.matches(Regex("[a-z0-9]{1,8}")) } ?: "rom"
                File(context.cacheDir, "retroemu_content.$suffix").also { target ->
                    context.contentResolver.openInputStream(sourceUri)?.use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
                    } ?: throw IllegalStateException("Android no permitió leer el archivo seleccionado.")
                    check(target.length() > 0) { "El archivo del juego está vacío." }
                }
            }
            created = withContext(Dispatchers.IO) {
                val handle = bridge.nativeCreate()
                check(handle != 0L) { "No se pudo crear la sesión de emulación." }
                try {
                    check(bridge.nativeLoadCore(handle, core.absolutePath)) {
                        "No se pudo cargar el núcleo $coreId. Comprueba que sea ARM64 y compatible con Libretro."
                    }
                    check(bridge.nativeLoadGame(handle, gameFile.absolutePath)) {
                        "El núcleo no acepta esta ROM. Comprueba el formato, la BIOS y la compatibilidad."
                    }
                    handle
                } catch (t: Throwable) {
                    try { bridge.nativeDestroy(handle) } catch (_: Throwable) { }
                    throw t
                }
            }
            val sampleRate = bridge.nativeGetAudioSampleRate(created).coerceIn(8000, 192000)
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(sampleRate / 5)
            audioTrack = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build())
                .setAudioFormat(AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .build())
                .setBufferSizeInBytes(minBuffer * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
            audioTrack?.play()
            session = created
            started = true
            while (coroutineContext.isActive) {
                val output = withContext(Dispatchers.Default) {
                    bridge.nativeRunFrame(created)
                    val pcm = bridge.nativeGetAudio(created, 2048)
                    val size = bridge.nativeGetFrameSize(created)
                    val pixels = bridge.nativeGetFrame(created)
                    val frame = if (pixels != null && size.size == 2 && size[0] in 1..4096 && size[1] in 1..4096 &&
                        pixels.size == size[0] * size[1]) {
                        Bitmap.createBitmap(pixels, size[0], size[1], Bitmap.Config.ARGB_8888)
                    } else null
                    frame to pcm
                }
                if (output.first != null) bitmap = output.first
                val pcm = output.second
                if (pcm != null && pcm.isNotEmpty()) {
                    withContext(Dispatchers.IO) {
                        audioTrack?.write(pcm, 0, pcm.size, AudioTrack.WRITE_BLOCKING)
                    }
                }
                delay(8)
            }
        } catch (t: Throwable) {
            if (created != 0L) {
                try { bridge.nativeDestroy(created) } catch (_: Throwable) { }
                if (session == created) session = 0L
            }
            error = t.message ?: t.javaClass.simpleName
        } finally {
            try { audioTrack?.pause() } catch (_: Throwable) { }
            try { audioTrack?.flush() } catch (_: Throwable) { }
            try { audioTrack?.release() } catch (_: Throwable) { }
        }
    }

    DisposableEffect(session) {
        onDispose {
            if (session != 0L) {
                try { bridge.nativeDestroy(session) } catch (_: Throwable) { }
            }
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        bitmap?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = "Pantalla del juego",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }
        if (!started && error == null) {
            CircularProgressIndicator(Modifier.align(Alignment.Center))
        }
        if (error != null) {
            Column(
                Modifier.align(Alignment.Center).padding(24.dp)
                    .background(Color(0xE6202230), RoundedCornerShape(16.dp)).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("No se pudo iniciar el juego", color = Color(0xFFFF8A80), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text(error!!, color = Color.White)
                Spacer(Modifier.height(12.dp))
                Button(onClick = { (context as? ComponentActivity)?.finish() }) { Text("Volver") }
            }
        }
        if (error == null && started) {
            Row(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .background(Color(0x55000000)).navigationBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    PadButton("↑", 4, bridge, session)
                    Row {
                        PadButton("←", 6, bridge, session)
                        PadButton("↓", 5, bridge, session)
                        PadButton("→", 7, bridge, session)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PadButton("SELECT", 2, bridge, session)
                    PadButton("START", 3, bridge, session)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row { PadButton("Y", 1, bridge, session); PadButton("X", 9, bridge, session) }
                    Row { PadButton("B", 0, bridge, session); PadButton("A", 8, bridge, session) }
                }
            }
            TextButton(
                onClick = { (context as? ComponentActivity)?.finish() },
                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)
            ) { Text("Salir", color = Color.White) }
        }
    }
}

@Composable
private fun PadButton(label: String, id: Int, bridge: com.retroemu.core.LibretroBridge, session: Long) {
    val scope = rememberCoroutineScope()
    Button(
        onClick = {
            if (session != 0L) {
                bridge.nativeSetButton(session, id, true)
                scope.launch {
                    delay(120)
                    if (session != 0L) bridge.nativeSetButton(session, id, false)
                }
            }
        },
        modifier = Modifier.padding(3.dp).sizeIn(minWidth = 44.dp, minHeight = 40.dp),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(4.dp)
    ) { Text(label) }
}
