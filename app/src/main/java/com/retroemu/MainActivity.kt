package com.retroemu

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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
                                                Text(system, color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                                Text("$count juegos", color = Color(0xFFB6F36A))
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
                                    Surface(color = Color(0xFF1B1E27), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                        Text(game.title, color = Color.White, modifier = Modifier.padding(18.dp))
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
