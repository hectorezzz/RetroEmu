package com.retroemu

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import coil.compose.AsyncImage
import com.retroemu.metadata.EmulationStationXml
import com.retroemu.metadata.EsGame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private data class LibraryRom(
    val file: DocumentFile,
    val system: String,
    val metadata: EsGame?
) {
    val title: String get() = metadata?.name?.takeIf { it.isNotBlank() }
        ?: file.name?.substringBeforeLast('.') ?: "Juego"
    val artwork: String? get() = metadata?.image?.takeIf { it.isNotBlank() }
        ?: metadata?.thumbnail?.takeIf { it.isNotBlank() }
}

@Composable
fun EsLibraryScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("retroemu_library", android.content.Context.MODE_PRIVATE) }
    var treeUri by remember { mutableStateOf(prefs.getString("rom_tree_uri", null)) }
    var roms by remember { mutableStateOf(emptyList<LibraryRom>()) }
    var systems by remember { mutableStateOf(emptyList<String>()) }
    var selectedSystem by remember { mutableStateOf<String?>(null) }
    var selectedRom by remember { mutableStateOf<LibraryRom?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val installer = remember { com.retroemu.core.CoreInstaller(context) }
    var cores by remember { mutableStateOf(emptyList<com.retroemu.core.CoreEntry>()) }
    var selectedCore by remember { mutableStateOf("") }
    var coreMenu by remember { mutableStateOf(false) }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            } catch (_: Exception) { }
            treeUri = uri.toString()
            prefs.edit().putString("rom_tree_uri", treeUri).apply()
        }
    }

    LaunchedEffect(Unit) {
        cores = installer.catalog().filter { installer.installed(it) }
        if (selectedCore.isBlank()) selectedCore = cores.firstOrNull()?.id.orEmpty()
    }

    LaunchedEffect(treeUri) {
        val saved = treeUri ?: return@LaunchedEffect
        loading = true
        error = null
        try {
            val result = withContext(Dispatchers.IO) {
                val root = DocumentFile.fromTreeUri(context, android.net.Uri.parse(saved))
                    ?: throw IllegalStateException("No se puede abrir la carpeta seleccionada")
                val found = mutableListOf<LibraryRom>()
                root.listFiles().filter { it.isDirectory }.forEach { systemDir ->
                    val systemName = systemDir.name ?: "Otros"
                    val metadata = runCatching {
                        val gameList = systemDir.findFile("gamelist.xml")
                        if (gameList != null && gameList.isFile) {
                            context.contentResolver.openInputStream(gameList.uri)?.use {
                                EmulationStationXml.readGameList(it)
                            }.orEmpty()
                        } else emptyList()
                    }.getOrDefault(emptyList())
                    val files = systemDir.listFiles().filter { it.isFile && it.name?.substringAfterLast('.', "")?.lowercase(Locale.ROOT) in supportedRomExtensions }
                    files.forEach { file ->
                        val match = metadata.firstOrNull { entry ->
                            entry.path.substringAfterLast('/').equals(file.name, true)
                        }
                        found += LibraryRom(file, systemName, match)
                    }
                }
                found.sortedWith(compareBy({ it.system.lowercase(Locale.ROOT) }, { it.title.lowercase(Locale.ROOT) }))
            }
            roms = result
            systems = result.map { it.system }.distinct()
            if (selectedSystem == null || selectedSystem !in systems) selectedSystem = systems.firstOrNull()
        } catch (e: Exception) {
            error = e.message ?: "No se pudo leer la biblioteca"
        } finally {
            loading = false
        }
    }

    val visible = roms.filter { selectedSystem == null || it.system == selectedSystem }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("GAMES", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                Text(if (treeUri == null) "Selecciona la carpeta ROMs de tu tarjeta SD" else "${roms.size} juegos · biblioteca EmulationStation",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            FilledTonalButton(onClick = { folderPicker.launch(null) }) {
                Icon(Icons.Default.FolderOpen, null)
                Spacer(Modifier.width(6.dp))
                Text(if (treeUri == null) "Añadir carpeta" else "Cambiar")
            }
        }
        if (cores.isNotEmpty()) {
            Box {
                OutlinedButton(onClick = { coreMenu = true }) {
                    Text(cores.firstOrNull { it.id == selectedCore }?.name ?: "Núcleo")
                }
                DropdownMenu(expanded = coreMenu, onDismissRequest = { coreMenu = false }) {
                    cores.forEach { core ->
                        DropdownMenuItem(text = { Text(core.name) }, onClick = {
                            selectedCore = core.id
                            coreMenu = false
                        })
                    }
                }
            }
        }
        if (systems.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                systems.forEach { system ->
                    FilterChip(
                        selected = selectedSystem == system,
                        onClick = { selectedSystem = system; selectedRom = null },
                        label = { Text(system, maxLines = 1) }
                    )
                }
            }
        }
        when {
            loading -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            error != null -> Text(error!!, color = MaterialTheme.colorScheme.error)
            treeUri == null -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text("Elige la carpeta que contiene las carpetas de cada sistema:\n\n/roms/nes\n/roms/snes\n/roms/gb", textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
            visible.isEmpty() -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text("No se encontraron ROMs compatibles en esta carpeta.")
            }
            else -> LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(visible, key = { it.file.uri.toString() }) { game ->
                    ListItem(
                        headlineContent = { Text(game.title, maxLines = 1) },
                        supportingContent = { Text(game.metadata?.description?.takeIf { it.isNotBlank() } ?: game.file.name.orEmpty(), maxLines = 1) },
                        leadingContent = {
                            if (game.artwork != null) {
                                AsyncImage(model = game.artwork, contentDescription = null, modifier = Modifier.size(58.dp))
                            } else {
                                Surface(Modifier.size(58.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                    Box(contentAlignment = Alignment.Center) { Text(game.title.take(1).uppercase()) }
                                }
                            }
                        },
                        trailingContent = {
                            IconButton(onClick = { selectedRom = game }) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "Jugar")
                            }
                        },
                        modifier = Modifier.clickable { selectedRom = game }
                    )
                }
            }
        }
        selectedRom?.let { game ->
            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.medium) {
                Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(game.title, fontWeight = FontWeight.Bold)
                        Text(game.system, style = MaterialTheme.typography.bodySmall)
                    }
                    Button(enabled = selectedCore.isNotBlank(), onClick = {
                        context.startActivity(Intent(context, GameActivity::class.java).apply {
                            putExtra("core_id", selectedCore)
                            putExtra("game_uri", game.file.uri.toString())
                        })
                    }) { Text("Jugar") }
                }
            }
        }
    }
}

private val supportedRomExtensions = setOf(
    "nes", "unf", "unif", "sfc", "smc", "gb", "gbc", "gba", "nds",
    "n64", "z64", "v64", "iso", "bin", "cue", "chd", "pbp", "cso",
    "gen", "md", "smd", "sms", "gg", "a26", "a78", "lnx", "zip", "7z"
)
