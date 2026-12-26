package com.retroemu

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Bg = Color(0xFF090B13)
private val Panel = Color(0xFF171B2A)
private val Accent = Color(0xFF8B7CFF)
private val Muted = Color(0xFF9AA3B8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RetroEmuApp() }
    }
}

@Composable
private fun RetroEmuApp() {
    var page by remember { mutableStateOf("Inicio") }
    var uiMode by remember { mutableStateOf("XMB") }
    var selectedTheme by remember { mutableStateOf(RetroEmuThemes.carbon) }
    MaterialTheme(colorScheme = darkColorScheme(
        primary = selectedTheme.accent, background = selectedTheme.background, surface = selectedTheme.panel,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Row(Modifier.fillMaxSize().background(Bg)) {
            NavigationRail(containerColor = Color(0xFF0D1120)) {
                Spacer(Modifier.height(12.dp))
                Text("RE", color = Accent, fontSize = 21.sp, fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(12.dp))
                listOf("Inicio", "Juegos", "Núcleos", "Mandos", "Temas", "Ajustes").forEach { item ->
                    NavigationRailItem(
                        selected = page == item,
                        onClick = { page = item },
                        icon = {
                            val icon = when (item) {
                                "Juegos" -> Icons.Default.SportsEsports
                                "Núcleos" -> Icons.Default.Memory
                                "Mandos" -> Icons.Default.Gamepad
                                "Temas" -> Icons.Default.Palette
                                "Ajustes" -> Icons.Default.Settings
                                else -> Icons.Default.Home
                            }
                            Icon(icon, contentDescription = item)
                        },
                        label = { Text(item, fontSize = 10.sp) }
                    )
                }
            }
            Column(Modifier.fillMaxSize().padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("RETROEMU", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
                        Text("Tu centro de emulación", color = Muted, fontSize = 12.sp)
                    }
                    TextButton(onClick = { uiMode = if (uiMode == "XMB") "Moderno" else "XMB" }) {
                        Icon(Icons.Default.SwapHoriz, null, tint = Accent)
                        Spacer(Modifier.width(4.dp))
                        Text(uiMode)
                    }
                }
                Spacer(Modifier.height(24.dp))
                when (page) {
                    "Inicio" -> EmulationStationHome(selectedTheme, onOpenGames = { page = "Juegos" }, onOpenCores = { page = "Núcleos" }, onOpenThemes = { page = "Temas" })
                    "Juegos" -> GameScreen()
                    "Núcleos" -> CoreScreen()
                    "Temas" -> ThemeScreen(selectedTheme) { selectedTheme = it }
                    "Mandos" -> InfoScreen("Mandos", "En la siguiente fase añadiremos mandos Bluetooth, gamepads USB y asignación personalizada de botones.")
                    else -> InfoScreen("Ajustes", "Preferencias de vídeo, audio, interfaz, rutas de juegos e idioma.")
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(mode: String) {
    Text(if (mode == "XMB") "MENÚ PRINCIPAL  /  XMB" else "PANEL PRINCIPAL",
        color = Accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(12.dp))
    if (mode == "XMB") {
        listOf("Cargar contenido", "Colecciones", "Núcleos", "Ajustes", "Historial").forEachIndexed { index, label ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 5.dp)
                    .background(if (index == 0) Accent.copy(alpha = .20f) else Panel, RoundedCornerShape(12.dp))
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.ChevronRight, null, tint = Accent)
                Spacer(Modifier.width(10.dp))
                Text(label, fontSize = 17.sp, fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Normal)
            }
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Tile("Biblioteca", "Tus juegos por sistema", Icons.Default.Collections, Modifier.weight(1f))
            Tile("Núcleos", "Sistemas compatibles", Icons.Default.Memory, Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        Tile("Seguir jugando", "Aquí aparecerán tus partidas recientes", Icons.Default.PlayArrow, Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        Tile("Configuración rápida", "Mandos · Vídeo · Audio", Icons.Default.Tune, Modifier.fillMaxWidth())
    }
    Spacer(Modifier.height(20.dp))
    Text("ESTADO", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    Text("Interfaz inicial lista · Integración Libretro en desarrollo", color = Color.White, fontSize = 13.sp)
}

@Composable
private fun Tile(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(16.dp)) {
            Icon(icon, null, tint = Accent, modifier = Modifier.size(26.dp))
            Spacer(Modifier.height(10.dp))
            Text(title, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun GameScreen() {
    Text("BIBLIOTECA", color = Accent, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(10.dp))
    Text("Todavía no hay juegos añadidos.", color = Muted)
    Spacer(Modifier.height(12.dp))
    Button(onClick = { }) {
        Icon(Icons.Default.FolderOpen, null)
        Spacer(Modifier.width(8.dp))
        Text("Seleccionar carpeta de juegos")
    }
    Text("La biblioteca utilizará únicamente archivos a los que concedas acceso. No se incluyen ROMs ni BIOS.",
        color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 12.dp))
}

@Composable
private fun CoreScreen() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val installer = remember { com.retroemu.core.CoreInstaller(context) }
    val scope = rememberCoroutineScope()
    var entries by remember { mutableStateOf(emptyList<com.retroemu.core.CoreEntry>()) }
    var installed by remember { mutableStateOf(setOf<String>()) }
    var busy by remember { mutableStateOf<String?>(null) }
    var downloadProgress by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        entries = try {
            installer.catalogOnline()
        } catch (_: Exception) {
            installer.catalog()
        }
        installed = entries.filter { installer.installed(it) }.map { it.id }.toSet()
    }

    Text("DESCARGADOR DE NÚCLEOS", color = Accent, fontWeight = FontWeight.Bold)
    Text("Descarga e instala núcleos directamente desde RetroEmu, como en RetroArch. No necesitas salir de la aplicación.",
        color = Muted, fontSize = 11.sp)
    message?.let {
        Spacer(Modifier.height(8.dp))
        Text(it, color = Accent, fontSize = 11.sp)
    }
    if (busy != null) {
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(progress = { downloadProgress / 100f }, modifier = Modifier.fillMaxWidth())
        Text("$downloadProgress%", color = Muted, fontSize = 10.sp)
    }
    Spacer(Modifier.height(10.dp))
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(entries) { entry ->
            Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(entry.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(entry.system, color = Muted, fontSize = 11.sp)
                        Text(if (entry.id in installed) "Instalado · ARM64" else "Disponible para descargar",
                            color = if (entry.id in installed) Color(0xFF71D6A0) else Accent, fontSize = 10.sp)
                    }
                    Button(
                        enabled = busy == null,
                        onClick = {
                            scope.launch {
                                busy = entry.id
                                downloadProgress = 0
                                message = "Descargando ${entry.name}…"
                                try {
                                    installer.install(entry) { value -> downloadProgress = value }
                                    installed = installed + entry.id
                                    message = "${entry.name} instalado y listo."
                                } catch (error: Exception) {
                                    message = "Error al instalar ${entry.name}: ${error.message ?: "descarga fallida"}"
                                } finally {
                                    busy = null
                                }
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(if (busy == entry.id) "…" else if (entry.id in installed) "Actualizar" else "Instalar",
                            fontSize = 11.sp)
                    }
                }
            }
        }
    }
    Text("Fuente oficial: Libretro Buildbot. Los núcleos se descargan e instalan dentro de la app. No se incluyen juegos, BIOS ni firmware.",
        color = Muted, fontSize = 10.sp, modifier = Modifier.padding(top = 10.dp))
}

@Composable
private fun InfoScreen(title: String, body: String) {
    Text(title.uppercase(), color = Accent, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(12.dp))
    Text(body, color = Muted)
}
