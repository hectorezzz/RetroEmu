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
    MaterialTheme(colorScheme = darkColorScheme(
        primary = Accent, background = Bg, surface = Panel,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Row(Modifier.fillMaxSize().background(Bg)) {
            NavigationRail(containerColor = Color(0xFF0D1120)) {
                Spacer(Modifier.height(12.dp))
                Text("RE", color = Accent, fontSize = 21.sp, fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(12.dp))
                listOf("Inicio", "Juegos", "Núcleos", "Mandos", "Ajustes").forEach { item ->
                    NavigationRailItem(
                        selected = page == item,
                        onClick = { page = item },
                        icon = {
                            val icon = when (item) {
                                "Juegos" -> Icons.Default.SportsEsports
                                "Núcleos" -> Icons.Default.Memory
                                "Mandos" -> Icons.Default.Gamepad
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
                    "Inicio" -> HomeScreen(uiMode)
                    "Juegos" -> GameScreen()
                    "Núcleos" -> CoreScreen()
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
    Text("CATÁLOGO DE NÚCLEOS", color = Accent, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(10.dp))
    val systems = listOf(
        "NES" to "Nestopia / FCEUmm",
        "SNES" to "Snes9x",
        "Mega Drive" to "Genesis Plus GX",
        "Game Boy Advance" to "mGBA",
        "PlayStation" to "PCSX ReARMed"
    )
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(systems) { (system, core) ->
            Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(system, fontWeight = FontWeight.Bold)
                        Text(core, color = Muted, fontSize = 12.sp)
                    }
                    Text("Por integrar", color = Accent, fontSize = 11.sp)
                }
            }
        }
    }
    Text("Los núcleos se incorporarán como bibliotecas nativas compatibles con la arquitectura del dispositivo y sus licencias.",
        color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 12.dp))
}

@Composable
private fun InfoScreen(title: String, body: String) {
    Text(title.uppercase(), color = Accent, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(12.dp))
    Text(body, color = Muted)
}
