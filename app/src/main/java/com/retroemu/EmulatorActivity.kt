package com.retroemu

import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import dev.kotlinds.libretrokmp.Device
import dev.kotlinds.libretrokmp.JoypadButton
import dev.kotlinds.libretrokmp.LibretroCore
import dev.kotlinds.libretrokmp.LibretroFrontend
import dev.kotlinds.libretrokmp.VideoFrame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

class EmulatorActivity : ComponentActivity() {
    private val pressed = ConcurrentHashMap.newKeySet<Int>()
    private var frame by mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null)
    private var status by mutableStateOf("Preparando emulador…")
    private var audioTrack: AudioTrack? = null
    private var runningCore: LibretroCore? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE)

        val gamePath = intent.getStringExtra("game_path") ?: run { finish(); return }
        val system = intent.getStringExtra("game_system") ?: "NES"
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFFB6F36A))) {
                Box(Modifier.fillMaxSize().background(Color.Black)) {
                    frame?.let { bitmap ->
                        Image(bitmap, contentDescription = "Juego", modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit)
                    }
                    if (frame == null) Text(status, color = Color.White, modifier = Modifier.align(Alignment.Center))
                    Column(Modifier.align(Alignment.BottomStart).padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PadButton("↑", JoypadButton.UP)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PadButton("←", JoypadButton.LEFT)
                            PadButton("↓", JoypadButton.DOWN)
                            PadButton("→", JoypadButton.RIGHT)
                        }
                    }
                    Row(Modifier.align(Alignment.BottomEnd).padding(22.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PadButton("B", JoypadButton.B)
                        PadButton("A", JoypadButton.A)
                    }
                    Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PadButton("SELECT", JoypadButton.SELECT, compact = true)
                        PadButton("START", JoypadButton.START, compact = true)
                    }
                    TextButton(onClick = { finish() }, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                        Text("Cerrar", color = Color.White)
                    }
                }
            }
        }
        lifecycleScope.launch {
            try {
                status = "Descargando núcleo de $system…"
                val coreFile = withContext(Dispatchers.IO) { CoreInstaller.install(this@EmulatorActivity, system) }
                status = "Iniciando juego…"
                runCore(coreFile, File(gamePath))
            } catch (e: Exception) {
                status = e.localizedMessage ?: "No se pudo iniciar el juego"
            }
        }
    }

    @Composable
    private fun PadButton(label: String, id: Int, compact: Boolean = false) {
        Surface(
            color = Color(0xCC30343E),
            shape = if (compact) CircleShape else CircleShape,
            modifier = Modifier.size(if (compact) 54.dp else 58.dp)
                .pointerInput(id) {
                    detectTapGestures(onPress = {
                        pressed.add(id)
                        tryAwaitRelease()
                        pressed.remove(id)
                    })
                }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(label, color = Color.White, fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelMedium)
            }
        }
    }

    private suspend fun runCore(coreFile: File, gameFile: File) = withContext(Dispatchers.Default) {
        check(gameFile.isFile) { "No se encuentra el archivo de la ROM." }
        val minBuffer = AudioTrack.getMinBufferSize(48000,
            AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(4096)
        val track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(48000)
                .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
            .setBufferSizeInBytes(minBuffer * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        audioTrack = track
        val frontend = object : LibretroFrontend {
            override val systemDirectory = File(filesDir, "system").apply { mkdirs() }.absolutePath
            override val saveDirectory = File(filesDir, "saves").apply { mkdirs() }.absolutePath
            override fun onVideoFrame(frame: VideoFrame) {
                val bitmap = Bitmap.createBitmap(frame.pixels, frame.width, frame.height, Bitmap.Config.ARGB_8888)
                this@EmulatorActivity.frame = bitmap.asImageBitmap()
            }
            override fun onAudio(samples: ShortArray, frames: Int) {
                track.write(samples, 0, frames * 2, AudioTrack.WRITE_BLOCKING)
            }
            override fun inputState(port: Int, device: Int, index: Int, id: Int): Short =
                if (port == 0 && device == Device.JOYPAD && pressed.contains(id)) 1 else 0
        }
        var core: LibretroCore? = null
        try {
            core = LibretroCore(coreFile.absolutePath, frontend)
            runningCore = core
            core.loadGame(gameFile.absolutePath)
            core.setControllerPortDevice(0, Device.JOYPAD)
            track.play()
            val frameNanos = (1_000_000_000.0 / core.avInfo.timing.fps).toLong().coerceAtLeast(1)
            while (isActive) {
                val started = System.nanoTime()
                core.run()
                val remaining = frameNanos - (System.nanoTime() - started)
                if (remaining > 0) delay((remaining / 1_000_000L).coerceAtLeast(1))
            }
        } finally {
            try { core?.close() } catch (_: Exception) {}
            runningCore = null
            try { track.pause(); track.flush(); track.release() } catch (_: Exception) {}
            audioTrack = null
        }
    }

    override fun onDestroy() {
        pressed.clear()
        super.onDestroy()
    }
}
