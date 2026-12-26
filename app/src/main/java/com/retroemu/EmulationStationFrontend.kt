package com.retroemu

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class RetroEmuTheme(
    val id: String,
    val name: String,
    val background: Color,
    val panel: Color,
    val accent: Color,
    val secondary: Color,
    val description: String
)

object RetroEmuThemes {
    // R36S / ArkOS theme-inspired presets. These are native Compose adaptations,
    // not redistributed copies of the original third-party theme packages.
    val epicAeolus = RetroEmuTheme(
        "epicaeolus", "EpicAeolus", Color(0xFF08090D), Color(0xFF191B22),
        Color(0xFFB88A42), Color(0xFFB7B7BD), "Estética oscura R36S con arte a pantalla completa"
    )
    val artBook = RetroEmuTheme(
        "artbook", "Art Book Next", Color(0xFF101317), Color(0xFF202830),
        Color(0xFF65B9D2), Color(0xFFB6C5CE), "Galería editorial con carátulas y fichas"
    )
    val alekfull = RetroEmuTheme(
        "alekfull", "Alekfull-SOLO", Color(0xFF11101A), Color(0xFF242033),
        Color(0xFFE6A04B), Color(0xFFC1B6D8), "Diseño simétrico y colorido para sistemas y juegos"
    )
    val carbon = RetroEmuTheme(
        "carbon", "ArkOS Carbon", Color(0xFF090D14), Color(0xFF171F2B),
        Color(0xFF00C8B4), Color(0xFF8A9BAD), "Interfaz sobria inspirada en los temas Carbon de ArkOS"
    )
    val all = listOf(epicAeolus, artBook, alekfull, carbon)
    fun byId(id: String): RetroEmuTheme = all.firstOrNull { it.id == id } ?: epicAeolus
}

private data class ConsoleSystem(
    val name: String,
    val shortName: String,
    val count: String,
    val color: Color,
    val artwork: String
)

private val consoleSystems = listOf(
    ConsoleSystem("Nintendo Entertainment System", "NES", "8-bit", Color(0xFFE45B55), "https://commons.wikimedia.org/wiki/Special:FilePath/NES-Console-Set.jpg?width=1000"),
    ConsoleSystem("Super Nintendo", "SNES", "16-bit", Color(0xFF9B83E8), "https://commons.wikimedia.org/wiki/Special:FilePath/Nintendo-Super-NES-Console-FL.jpg?width=1000"),
    ConsoleSystem("Game Boy", "GB", "Handheld", Color(0xFF8DBB75), "https://commons.wikimedia.org/wiki/Special:FilePath/Game-Boy-Original.jpg?width=1000"),
    ConsoleSystem("Game Boy Advance", "GBA", "Handheld", Color(0xFF6D8EE8), "https://commons.wikimedia.org/wiki/Special:FilePath/Nintendo-Game-Boy-Advance-Milky-Blue-FL.jpg?width=1000"),
    ConsoleSystem("Nintendo 64", "N64", "3D", Color(0xFFE9A34B), "https://commons.wikimedia.org/wiki/Special:FilePath/N64-Console-Set.jpg?width=1000"),
    ConsoleSystem("PlayStation", "PS1", "32-bit", Color(0xFF6D9ED8), "https://commons.wikimedia.org/wiki/Special:FilePath/PlayStation-Console-Set.jpg?width=1000"),
    ConsoleSystem("Arcade", "ARCADE", "MAME", Color(0xFFE66FA3), "https://commons.wikimedia.org/wiki/Special:FilePath/Arcade_machine.jpg?width=1000"),
    ConsoleSystem("Sega Mega Drive", "MD", "16-bit", Color(0xFF65B9B1), "https://commons.wikimedia.org/wiki/Special:FilePath/Sega-Genesis-Mod1-Set.jpg?width=1000")
)

@Composable
fun EmulationStationHome(
    theme: RetroEmuTheme,
    onOpenGames: () -> Unit,
    onOpenCores: () -> Unit,
    onOpenThemes: () -> Unit
) {
    var selected by remember { mutableIntStateOf(0) }
    val system = consoleSystems[selected]
    Column(
        Modifier.fillMaxSize().background(theme.background).verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("RETROEMU", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                Text("EMULATION STATION FRONTEND", color = theme.secondary, fontSize = 9.sp, letterSpacing = 2.sp)
            }
            Surface(color = theme.panel, shape = RoundedCornerShape(50)) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Circle, null, tint = theme.accent, modifier = Modifier.size(8.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("LISTO", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("SISTEMAS", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, letterSpacing = 1.5.sp)
                Spacer(Modifier.weight(1f))
                Text("${consoleSystems.size} PLATAFORMAS", color = theme.secondary, fontSize = 10.sp)
            }
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                consoleSystems.forEachIndexed { index, item ->
                    val active = selected == index
                    Column(
                        Modifier.width(112.dp).clip(RoundedCornerShape(14.dp))
                            .background(if (active) item.color.copy(alpha = .20f) else theme.panel)
                            .border(if (active) 1.dp else 0.dp, if (active) item.color else Color.Transparent, RoundedCornerShape(14.dp))
                            .clickable { selected = index }.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(Modifier.fillMaxWidth().height(78.dp).clip(RoundedCornerShape(10.dp))) {
                            AsyncImage(
                                model = item.artwork,
                                contentDescription = "Fotografía de ${item.name}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .72f)))))
                            Text(item.shortName, Modifier.align(Alignment.BottomStart).padding(7.dp),
                                color = Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp)
                        }
                        Text(item.shortName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(item.count, color = theme.secondary, fontSize = 10.sp)
                    }
                }
            }
        }

        Box(
            Modifier.fillMaxWidth().height(188.dp).clip(RoundedCornerShape(20.dp))
                .background(Brush.linearGradient(listOf(system.color.copy(alpha = .72f), theme.panel, theme.background)))
                .border(1.dp, system.color.copy(alpha = .55f), RoundedCornerShape(20.dp))
        ) {
            AsyncImage(
                model = system.artwork,
                contentDescription = "Fotografía de ${system.name}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(Modifier.fillMaxSize().background(
                Brush.horizontalGradient(listOf(Color.Black.copy(alpha = .92f), Color.Black.copy(alpha = .62f), Color.Transparent))
            ))
            Column(Modifier.align(Alignment.CenterStart).padding(20.dp).fillMaxWidth(.78f)) {
                Text("PLATAFORMA SELECCIONADA", color = Color.White.copy(alpha = .72f), fontSize = 9.sp, letterSpacing = 1.5.sp)
                Spacer(Modifier.height(7.dp))
                Text(system.name, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(system.count, color = Color.White.copy(alpha = .75f), fontSize = 12.sp)
                Spacer(Modifier.height(14.dp))
                Button(onClick = onOpenGames, colors = ButtonDefaults.buttonColors(containerColor = system.color), contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)) {
                    Icon(Icons.Default.SportsEsports, null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("ABRIR BIBLIOTECA")
                }
            }
            Text(system.shortName, Modifier.align(Alignment.BottomEnd).padding(12.dp), color = Color.White.copy(alpha = .12f), fontSize = 42.sp, fontWeight = FontWeight.Black)
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("ACCESO RÁPIDO", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, letterSpacing = 1.5.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickAction("Biblioteca", "Importar tus juegos", Icons.Default.FolderOpen, theme, Modifier.weight(1f), onOpenGames)
                QuickAction("Núcleos", "Gestionar emuladores", Icons.Default.Memory, theme, Modifier.weight(1f), onOpenCores)
            }
            QuickAction("Temas", "Personalizar EmulationStation", Icons.Default.Palette, theme, Modifier.fillMaxWidth(), onOpenThemes)
        }

        Surface(color = theme.panel, shape = RoundedCornerShape(14.dp)) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Info, null, tint = theme.accent)
                Spacer(Modifier.width(10.dp))
                Text("Añade una carpeta de juegos para empezar. RetroEmu no incluye ROMs ni BIOS.", color = theme.secondary, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun QuickAction(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    theme: RetroEmuTheme,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        color = theme.panel,
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = theme.accent, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(subtitle, color = theme.secondary, fontSize = 10.sp)
            }
            Icon(Icons.Default.ChevronRight, null, tint = theme.secondary)
        }
    }
}

@Composable
fun ThemeScreen(selectedTheme: RetroEmuTheme, onThemeChange: (RetroEmuTheme) -> Unit) {
    Column(
        Modifier.fillMaxSize().background(selectedTheme.background).verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("TEMAS R36S / ARKOS", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black)
        Text(
            "Selecciona un estilo inspirado en los temas más conocidos de EmulationStation para R36S. La adaptación Android usa Compose; todavía no interpreta paquetes XML externos.",
            color = selectedTheme.secondary, fontSize = 11.sp
        )
        RetroEmuThemes.all.forEach { theme ->
            val active = selectedTheme.id == theme.id
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { onThemeChange(theme) },
                color = theme.background,
                shape = RoundedCornerShape(15.dp),
                border = androidx.compose.foundation.BorderStroke(
                    if (active) 2.dp else 1.dp,
                    if (active) theme.accent else theme.panel
                )
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    // Compact theme preview inspired by the selected R36S layout.
                    Row(Modifier.fillMaxWidth().height(78.dp).clip(RoundedCornerShape(10.dp))
                        .background(Brush.horizontalGradient(listOf(theme.panel, theme.background))),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f).padding(10.dp)) {
                            Text("RETROEMU", color = theme.accent, fontSize = 9.sp, fontWeight = FontWeight.Black)
                            Text(theme.name.uppercase(), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black)
                            Text("SYSTEMS  •  GAMES  •  COLLECTION", color = theme.secondary, fontSize = 7.sp)
                        }
                        Column(Modifier.padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            repeat(3) { index ->
                                Box(Modifier.width((58 - index * 8).dp).height(13.dp).clip(RoundedCornerShape(3.dp))
                                    .background(if (index == 0) theme.accent else theme.secondary.copy(alpha = .35f)))
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(theme.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(theme.description, color = theme.secondary, fontSize = 10.sp)
                        }
                        if (active) Icon(Icons.Default.CheckCircle, null, tint = theme.accent)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf(theme.background, theme.panel, theme.accent, theme.secondary).forEach { color ->
                            Box(Modifier.weight(1f).height(7.dp).clip(RoundedCornerShape(4.dp)).background(color))
                        }
                    }
                    if (active) Text("ACTIVO", color = theme.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Text(
            "Créditos de referencia: EpicAeolus (AeolusUX), Art Book Next (Anthony Caccese), Alekfull-SOLO (AeolusUX) y estilos Carbon de ArkOS. Esta versión no incluye sus recursos gráficos originales ni afirma compatibilidad con sus theme.xml.",
            color = selectedTheme.secondary, fontSize = 9.sp
        )
    }
}
