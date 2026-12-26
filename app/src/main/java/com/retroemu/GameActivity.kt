package com.retroemu

import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class GameActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val coreId = intent.getStringExtra("core_id").orEmpty()
        val gameUri = intent.getStringExtra("game_uri").orEmpty()
        setContent { MaterialTheme(colorScheme = darkColorScheme()) { PlayerScreen(coreId, gameUri) } }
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
        try {
            val core = File(context.filesDir, "cores/$coreId.so")
            check(core.isFile && core.length() > 0) { "El núcleo $coreId no está instalado." }
            val gameFile = withContext(Dispatchers.IO) {
                val suffix = context.contentResolver.getType(Uri.parse(gameUri))
                    ?.substringAfter('/')?.takeIf { it.matches(Regex("[A-Za-z0-9]{1,8}")) } ?: "rom"
                File(context.cacheDir, "selected_game.$suffix").also { target ->
                    context.contentResolver.openInputStream(Uri.parse(gameUri))?.use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
                    } ?: throw IllegalStateException("No se pudo leer el archivo seleccionado.")
                }
            }
            val handle = withContext(Dispatchers.IO) {
                val created = bridge.nativeCreate()
                check(created != 0L) { "No se pudo crear la sesión de emulación." }
                check(bridge.nativeLoadCore(created, core.absolutePath)) { "No se pudo cargar el núcleo. Puede no ser compatible con este dispositivo." }
                check(bridge.nativeLoadGame(created, gameFile.absolutePath)) { "El núcleo rechazó el juego. Comprueba la ROM, BIOS y compatibilidad." }
                created
            }
            session = handle
            started = true
            while (true) {
                val frame = withContext(Dispatchers.Default) {
                    bridge.nativeRunFrame(handle)
                    val size = bridge.nativeGetFrameSize(handle)
                    val pixels = bridge.nativeGetFrame(handle)
                    if (pixels != null && size.size == 2 && size[0] > 0 && size[1] > 0 &&
                        pixels.size == size[0] * size[1]) {
                        Bitmap.createBitmap(pixels, size[0], size[1], Bitmap.Config.ARGB_8888)
                    } else null
                }
                if (frame != null) bitmap = frame
                delay(16)
            }
        } catch (t: Throwable) {
            error = t.message ?: "Error al iniciar el juego."
        }
    }

    DisposableEffect(session) {
        onDispose {
            if (session != 0L) {
                try { bridge.nativeDestroy(session) } catch (_: Throwable) { }
            }
        }
    }

    Column(Modifier.fillMaxSize().background(Color(0xFF080A10)), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("RetroEmu · $coreId", color = Color.White, modifier = Modifier.weight(1f))
            TextButton(onClick = { (context as? ComponentActivity)?.finish() }) { Text("Salir") }
        }
        Box(Modifier.weight(1f).fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
            bitmap?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
            if (error != null) Text(error!!, color = Color(0xFFFF8A80), modifier = Modifier.padding(24.dp))
            if (!started && error == null) CircularProgressIndicator()
        }
        if (error == null) {
            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    PadButton("↑", 4, bridge, session)
                    Row { PadButton("←", 6, bridge, session); PadButton("↓", 5, bridge, session); PadButton("→", 7, bridge, session) }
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
                scope.launch { delay(120); bridge.nativeSetButton(session, id, false) }
            }
        },
        modifier = Modifier.padding(3.dp).sizeIn(minWidth = 48.dp, minHeight = 42.dp),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(4.dp)
    ) { Text(label) }
}
