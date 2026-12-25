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
    Text("Hoja de ruta de integración · consulta CORE_MATRIX.md", color = Muted, fontSize = 11.sp)
    Spacer(Modifier.height(10.dp))
    val systems = listOf(
        Triple("NINTENDO · NES / FAMICOM", "FCEUmm · Nestopia · Mesen", "Por integrar"),
        Triple("NINTENDO · SNES", "Snes9x · bsnes · Mesen-S", "Por integrar"),
        Triple("NINTENDO · GAME BOY / COLOR", "SameBoy · Gambatte · TGB Dual", "Por integrar"),
        Triple("NINTENDO · GAME BOY ADVANCE", "mGBA · gpSP · VBA-M", "Por integrar"),
        Triple("NINTENDO · VIRTUAL BOY", "Beetle VB", "Por integrar"),
        Triple("NINTENDO · NINTENDO 64", "Mupen64Plus-Next · ParaLLEl N64", "Pruebas GPU pendientes"),
        Triple("NINTENDO · DS / DSi", "melonDS DS · DeSmuME", "Pruebas táctiles pendientes"),
        Triple("NINTENDO · 3DS", "Azahar · Citra", "Experimental · validar Android"),
        Triple("NINTENDO · GAMECUBE / WII", "Dolphin", "Experimental · validar Android"),
        Triple("NINTENDO · POKÉMON MINI", "PokeMini", "Por integrar"),
        Triple("SONY · PLAYSTATION 2", "LRPS2 · PCEE2 · Play!", "LRPS2 no disponible en Android/ARM"),
        Triple("ATARI · 2600", "Stella · Stella 2014 · Stella 2023", "Por integrar"),
        Triple("ATARI · 5200 / 8-BIT / XEGS", "a5200 · Atari800", "Por integrar"),
        Triple("ATARI · 7800", "ProSystem", "Por integrar"),
        Triple("ATARI · LYNX", "Handy · Beetle Lynx · Gearlynx", "Por integrar"),
        Triple("ATARI · ST / STE / TT / FALCON", "Hatari · hatariB", "Por integrar"),
        Triple("ATARI · JAGUAR", "Virtual Jaguar", "Experimental · validar ARM"),
        Triple("ARCADE · MULTISISTEMA", "MAME Current", "Por integrar · exigente"),
        Triple("ARCADE · CLÁSICO", "MAME 2003+ · 2003 · 2010 · 2015 · 2016", "Por integrar · ROM sets específicos"),
        Triple("ARCADE · NEO GEO / CPS / 2D", "FinalBurn Neo", "Por integrar"),
        Triple("ARCADE · LASERDISC", "Daphne · DirkSimple", "Por integrar"),
        Triple("ARCADE · PONG / PRE-CPU", "DICE", "Por integrar"),
        Triple("ARCADE · HOMEBREW", "HBMAME", "Por integrar")
    )
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(systems) { (system, core, status) ->
            Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                Column(Modifier.fillMaxWidth().padding(13.dp)) {
                    Text(system, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(core, color = Muted, fontSize = 12.sp)
                    Text(status, color = Accent, fontSize = 10.sp)
                }
            }
        }
    }
    Text("Aviso: catálogo objetivo, no cores ya instalados. Cada binario requiere revisión de licencia, compilación por ABI y pruebas reales. BIOS y ROMs no se distribuyen.",
        color = Muted, fontSize = 10.sp, modifier = Modifier.padding(top = 10.dp))
}

@Composable
private fun InfoScreen(title: String, body: String) {
    Text(title.uppercase(), color = Accent, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(12.dp))
    Text(body, color = Muted)
}
