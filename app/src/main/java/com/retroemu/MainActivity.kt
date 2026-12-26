package com.retroemu

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var refresh by mutableIntStateOf(0)
    private var importing by mutableStateOf(false)
    private var message by mutableStateOf<String?>(null)
    private var folderMode = false

    private val folderPicker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        uri?.let { importUri -> runImport { GameLibrary.importFolder(this, importUri) } }
    }
    private val zipPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let { importUri -> runImport { GameLibrary.importZip(this, importUri) } }
    }

    private fun runImport(block: suspend () -> Int) {
        lifecycleScope.launch {
            importing = true
            try {
                val n = block()
                refresh++
                message = if (n > 0) "Se han importado $n juegos" else "No se encontraron ROMs compatibles"
            } catch (e: Exception) {
                message = "No se pudo importar: ${e.localizedMessage ?: "error"}"
            } finally { importing = false }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                background = Color(0xFF101116), surface = Color(0xFF1A1C24),
                primary = Color(0xFFB6F36A), onBackground = Color(0xFFF4F4F5),
                onSurface = Color(0xFFF4F4F5)
            )) {
                var selected by remember { mutableStateOf<String?>(null) }
                var showImport by remember { mutableStateOf(false) }
                val games = remember(refresh) { GameLibrary.read(this) }
                val systems = remember(games) { games.map { it.system }.distinct().sorted() }
                Box(Modifier.fillMaxSize().background(Color(0xFF101116))) {
                    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            if (selected != null) {
                                IconButton(onClick = { selected = null }) { Icon(Icons.Default.ArrowBack, "Volver", tint = Color.White) }
                            }
                            Column(Modifier.weight(1f)) {
                                Text("RETROEMU", color = Color(0xFFB6F36A), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text(selected ?: "Tu colección", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                            }
                            Surface(shape = CircleShape, color = Color(0xFF252832), modifier = Modifier.size(42.dp).clickable { showImport = true }) {
                                Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Add, "Añadir ROMs", tint = Color(0xFFB6F36A)) }
                            }
                        }
                        Spacer(Modifier.height(24.dp))
                        if (selected == null) {
                            Text("CONSOLAS", color = Color(0xFF858995), style = MaterialTheme.typography.labelMedium)
                            Spacer(Modifier.height(12.dp))
                            if (systems.isEmpty()) {
                                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Tu biblioteca está vacía", color = Color.White, style = MaterialTheme.typography.titleLarge)
                                        Spacer(Modifier.height(8.dp))
                                        Text("Pulsa + para añadir una carpeta o un ZIP", color = Color(0xFF9A9DA8))
                                    }
                                }
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(systems) { system ->
                                        val count = games.count { it.system == system }
                                        Surface(color = Color(0xFF1B1E27), shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier.fillMaxWidth().clickable { selected = system }) {
                                            Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                                                SystemArtwork(system)
                                                Spacer(Modifier.width(14.dp))
                                                Column(Modifier.weight(1f)) {
                                                    Text(system, color = Color.White, fontWeight = FontWeight.SemiBold)
                                                    Spacer(Modifier.height(4.dp))
                                                    Text("$count juegos", color = Color(0xFF9A9DA8), style = MaterialTheme.typography.bodySmall)
                                                }
                                                Text("›", color = Color(0xFFB6F36A), style = MaterialTheme.typography.headlineMedium)
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            val entries = games.filter { it.system == selected }
                            Text("${entries.size} JUEGOS", color = Color(0xFF858995), style = MaterialTheme.typography.labelMedium)
                            Spacer(Modifier.height(12.dp))
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(entries) { game ->
                                    Surface(color = Color(0xFF1B1E27), shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().clickable {
                                            lifecycleScope.launch {
                                                importing = true
                                                try {
                                                    startActivity(android.content.Intent(this@MainActivity, EmulatorActivity::class.java).apply {
                                                        putExtra("game_path", game.path)
                                                        putExtra("game_system", game.system)
                                                    })
                                                } catch (e: Exception) {
                                                    message = e.localizedMessage ?: "No se pudo iniciar el juego"
                                                } finally { importing = false }
                                            }
                                        }) {
                                        Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) {
                                                Text(game.title, color = Color.White)
                                                Text("Toca para jugar", color = Color(0xFF9A9DA8), style = MaterialTheme.typography.bodySmall)
                                            }
                                            Text("▶", color = Color(0xFFB6F36A))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (importing) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .55f)), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color(0xFFB6F36A))
                    }
                }
                if (showImport) AlertDialog(
                    onDismissRequest = { showImport = false },
                    title = { Text("Añadir juegos") },
                    text = { Text("Elige cómo quieres importar tus ROMs.") },
                    confirmButton = {
                        TextButton(onClick = { showImport = false; folderPicker.launch(null) }) { Text("Carpeta") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showImport = false; zipPicker.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) }) { Text("Archivo ZIP") }
                    },
                    containerColor = Color(0xFF20232D), titleContentColor = Color.White, textContentColor = Color.LightGray
                )
                message?.let { msg ->
                    AlertDialog(onDismissRequest = { message = null }, confirmButton = { TextButton(onClick = { message = null }) { Text("Aceptar") } },
                        text = { Text(msg) }, containerColor = Color(0xFF20232D), textContentColor = Color.White)
                }
            }
        }
    }
}


@Composable
private fun SystemArtwork(system: String) {
    val palette = when (system) {
        "NES" -> listOf(Color(0xFFDC5555), Color(0xFF343945))
        "SNES" -> listOf(Color(0xFF8A78D6), Color(0xFF38334F))
        "Game Boy" -> listOf(Color(0xFF9DBB58), Color(0xFF34452D))
        "Game Boy Color" -> listOf(Color(0xFF48B8A7), Color(0xFF234A50))
        "Game Boy Advance" -> listOf(Color(0xFFB46BE0), Color(0xFF453052))
        "Nintendo 64" -> listOf(Color(0xFF4E9BE8), Color(0xFF263B59))
        "Nintendo DS" -> listOf(Color(0xFF67B8D9), Color(0xFF294958))
        "Nintendo 3DS" -> listOf(Color(0xFFE46B8A), Color(0xFF563344))
        "Nintendo GameCube / Wii" -> listOf(Color(0xFF8874E8), Color(0xFF373052))
        "PlayStation" -> listOf(Color(0xFF6E9BEA), Color(0xFF293A60))
        "PlayStation 2" -> listOf(Color(0xFF6C82B8), Color(0xFF252F4B))
        "Atari 2600" -> listOf(Color(0xFFDBA34D), Color(0xFF51402A))
        "Atari Lynx" -> listOf(Color(0xFF69B68C), Color(0xFF294B3A))
        else -> listOf(Color(0xFFD58A50), Color(0xFF4D3529))
    }
    Canvas(Modifier.size(76.dp)) {
        val w = size.width
        val h = size.height
        drawRoundRect(palette[1], size = Size(w, h), cornerRadius = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx()))
        drawCircle(palette[0].copy(alpha = .18f), radius = w * .42f, center = Offset(w * .5f, h * .5f))
        val handheld = system.contains("Boy") || system.contains("DS") || system.contains("Lynx") || system.contains("3DS")
        if (handheld) {
            drawRoundRect(palette[0], topLeft = Offset(w * .28f, h * .12f), size = Size(w * .44f, h * .76f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()))
            drawRoundRect(Color(0xFF18202A), topLeft = Offset(w * .34f, h * .22f), size = Size(w * .32f, h * .28f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()))
            drawCircle(Color(0xFF20252E), radius = w * .045f, center = Offset(w * .43f, h * .67f))
            drawCircle(Color(0xFF20252E), radius = w * .045f, center = Offset(w * .57f, h * .67f))
        } else {
            drawRoundRect(palette[0], topLeft = Offset(w * .16f, h * .3f), size = Size(w * .68f, h * .4f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(10.dp.toPx()))
            drawCircle(Color(0xFF20252E), radius = w * .085f, center = Offset(w * .34f, h * .5f))
            drawLine(Color.White.copy(alpha = .8f), Offset(w * .34f, h * .41f), Offset(w * .34f, h * .59f), strokeWidth = 2.dp.toPx())
            drawLine(Color.White.copy(alpha = .8f), Offset(w * .25f, h * .5f), Offset(w * .43f, h * .5f), strokeWidth = 2.dp.toPx())
            drawCircle(Color(0xFF20252E), radius = w * .055f, center = Offset(w * .66f, h * .45f))
            drawCircle(Color(0xFF20252E), radius = w * .055f, center = Offset(w * .74f, h * .55f))
        }
        drawRoundRect(Color.White.copy(alpha = .13f), size = Size(w, h), cornerRadius = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx()), style = Stroke(width = 1.dp.toPx()))
    }
}
