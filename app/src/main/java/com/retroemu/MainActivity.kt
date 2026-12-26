package com.retroemu

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

private val Ink = Color(0xFF090B10)
private val Panel = Color(0xFF151923)
private val Muted = Color(0xFF9299A8)
private val Lime = Color(0xFFB8F36B)
private val White = Color(0xFFF4F5F7)

class MainActivity : ComponentActivity() {
    private var refresh by mutableIntStateOf(0)
    private var importing by mutableStateOf(false)
    private var message by mutableStateOf<String?>(null)

    private val folderPicker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        uri?.let { runImport { GameLibrary.importFolder(this, it) } }
    }
    private val zipPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let { runImport { GameLibrary.importZip(this, it) } }
    }

    private fun runImport(block: suspend () -> Int) {
        lifecycleScope.launch {
            importing = true
            try {
                val n = block()
                refresh++
                message = if (n > 0) "Se han añadido $n juegos a tu biblioteca" else "No se encontraron ROMs compatibles"
            } catch (e: Exception) {
                message = "No se pudo importar: ${e.localizedMessage ?: "error"}"
            } finally { importing = false }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                background = Ink, surface = Panel, primary = Lime,
                onBackground = White, onSurface = White
            )) {
                var selected by remember { mutableStateOf<String?>(null) }
                var showImport by remember { mutableStateOf(false) }
                var query by remember { mutableStateOf("") }
                val games = remember(refresh) { GameLibrary.read(this) }
                val systems = remember(games) { games.map { it.system }.distinct().sorted() }
                val visibleGames = remember(games, selected, query) {
                    games.filter { (selected == null || it.system == selected) &&
                        it.title.contains(query, ignoreCase = true) }
                }

                Box(Modifier.fillMaxSize().background(Ink)) {
                    Column(Modifier.fillMaxSize()) {
                        TopBar(
                            selected = selected,
                            totalGames = games.size,
                            onBack = { selected = null; query = "" },
                            onAdd = { showImport = true }
                        )
                        if (selected == null) {
                            HomeScreen(
                                systems = systems,
                                games = games,
                                onSelect = { selected = it }
                            )
                        } else {
                            LibraryScreen(
                                system = selected!!,
                                games = visibleGames,
                                query = query,
                                onQuery = { query = it },
                                onLaunch = { game ->
                                    try {
                                        startActivity(android.content.Intent(this@MainActivity, EmulatorActivity::class.java).apply {
                                            putExtra("game_path", game.path)
                                            putExtra("game_system", game.system)
                                        })
                                    } catch (e: Exception) {
                                        message = e.localizedMessage ?: "No se pudo iniciar el juego"
                                    }
                                }
                            )
                        }
                    }
                    if (importing) {
                        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .68f)), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = Lime)
                                Spacer(Modifier.height(14.dp))
                                Text("Preparando tu biblioteca…", color = White)
                            }
                        }
                    }
                }

                if (showImport) AlertDialog(
                    onDismissRequest = { showImport = false },
                    title = { Text("Añadir juegos", fontWeight = FontWeight.Bold) },
                    text = { Text("Importa una carpeta completa o un archivo ZIP con tus ROMs.") },
                    confirmButton = {
                        TextButton(onClick = { showImport = false; folderPicker.launch(null) }) { Text("Elegir carpeta") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showImport = false; zipPicker.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) }) { Text("Elegir ZIP") }
                    },
                    containerColor = Panel, titleContentColor = White, textContentColor = Muted
                )
                message?.let { msg ->
                    AlertDialog(onDismissRequest = { message = null },
                        confirmButton = { TextButton(onClick = { message = null }) { Text("Aceptar") } },
                        text = { Text(msg) }, containerColor = Panel, textContentColor = White)
                }
            }
        }
    }
}

@Composable
private fun TopBar(selected: String?, totalGames: Int, onBack: () -> Unit, onAdd: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Color(0xFF0D1017)).padding(horizontal = 22.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selected != null) {
            IconButton(onClick = onBack, modifier = Modifier.size(42.dp)) {
                Icon(Icons.Default.ArrowBack, "Volver", tint = White)
            }
            Spacer(Modifier.width(8.dp))
        } else {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(Lime), contentAlignment = Alignment.Center) {
                Text("R", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text("RETROEMU", color = Lime, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
            Text(selected ?: "GAME COLLECTION", color = White, fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("$totalGames", color = White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Text("JUEGOS", color = Muted, fontSize = 9.sp, letterSpacing = 1.5.sp)
        }
        Spacer(Modifier.width(14.dp))
        Surface(shape = CircleShape, color = Lime, modifier = Modifier.size(43.dp).clickable(onClick = onAdd)) {
            Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Add, "Añadir ROMs", tint = Ink) }
        }
    }
}

@Composable
private fun HomeScreen(systems: List<String>, games: List<Game>, onSelect: (String) -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 30.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item {
            Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(174.dp).clip(RoundedCornerShape(24.dp))) {
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(brush = Brush.linearGradient(listOf(Color(0xFF273B32), Color(0xFF141C24), Color(0xFF25213A))))
                    drawCircle(Color(0xFFB8F36B).copy(alpha = .12f), size.minDimension * .72f, Offset(size.width * .88f, size.height * .18f))
                    drawCircle(Color(0xFFB8F36B).copy(alpha = .07f), size.minDimension * .52f, Offset(size.width * .78f, size.height * .7f))
                }
                Column(Modifier.align(Alignment.CenterStart).padding(start = 24.dp, end = 120.dp)) {
                    Text("TU PRÓXIMA AVENTURA", color = Lime, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Spacer(Modifier.height(9.dp))
                    Text("Todo tu retro\nen un solo lugar.", color = White, fontSize = 25.sp, lineHeight = 29.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(8.dp))
                    Text("${games.size} juegos · ${systems.size} sistemas", color = Color(0xFFC1C8C7), fontSize = 12.sp)
                }
                Text("✦", Modifier.align(Alignment.CenterEnd).padding(end = 28.dp), color = Lime, fontSize = 65.sp)
            }
        }
        item {
            Column {
                SectionHeading("TUS CONSOLAS", "Desliza para explorar")
                Spacer(Modifier.height(13.dp))
                if (systems.isEmpty()) {
                    EmptyLibrary()
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(13.dp)
                    ) {
                        items(systems) { system ->
                            val count = games.count { it.system == system }
                            SystemCard(system, count, onClick = { onSelect(system) })
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionHeading("AÑADIDOS A TU COLECCIÓN", "Tus juegos importados")
                Spacer(Modifier.height(12.dp))
                if (games.isEmpty()) {
                    Text("Pulsa el botón + para importar una carpeta o un ZIP.", color = Muted, fontSize = 13.sp)
                } else {
                    games.take(5).forEach { game ->
                        GameRow(game, onClick = { onSelect(game.system) })
                        Spacer(Modifier.height(9.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String) {
    Column(Modifier.padding(horizontal = 20.dp)) {
        Text(title, color = White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.4.sp)
        Text(subtitle, color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun SystemCard(system: String, count: Int, onClick: () -> Unit) {
    Column(
        Modifier.width(150.dp).clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(systemPalette(system)))
            .clickable(onClick = onClick).padding(13.dp)
    ) {
        Box(Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
            SystemArtwork(system, Modifier.size(106.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(system.uppercase(), color = White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(3.dp))
        Text("$count JUEGOS  ·  ABRIR  ›", color = Color.White.copy(alpha = .72f), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = .5.sp)
    }
}

@Composable
private fun LibraryScreen(
    system: String,
    games: List<Game>,
    query: String,
    onQuery: (String) -> Unit,
    onLaunch: (Game) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(118.dp).clip(RoundedCornerShape(20.dp))) {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(Brush.linearGradient(systemPalette(system)))
                drawCircle(Color.White.copy(alpha = .10f), size.minDimension * .8f, Offset(size.width * .88f, size.height * .15f))
            }
            Row(Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                SystemArtwork(system, Modifier.size(94.dp))
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(system.uppercase(), color = White, fontSize = 19.sp, fontWeight = FontWeight.Black)
                    Text("${games.size} JUEGOS EN LA BIBLIOTECA", color = Color.White.copy(alpha = .75f), fontSize = 10.sp, letterSpacing = 1.sp)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).clip(RoundedCornerShape(13.dp)).background(Panel).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("⌕", color = Lime, fontSize = 22.sp)
            Spacer(Modifier.width(9.dp))
            BasicTextField(
                value = query, onValueChange = onQuery, singleLine = true,
                modifier = Modifier.weight(1f),
                textStyle = androidx.compose.ui.text.TextStyle(color = White, fontSize = 14.sp),
                decorationBox = { inner ->
                    if (query.isEmpty()) Text("Buscar juego…", color = Muted, fontSize = 14.sp)
                    inner()
                }
            )
        }
        Spacer(Modifier.height(13.dp))
        if (games.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(if (query.isBlank()) "Todavía no hay juegos en este sistema." else "No hay resultados para «$query».", color = Muted)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 3.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                items(games) { game -> GameRow(game, onClick = { onLaunch(game) }, playable = true) }
            }
        }
    }
}

@Composable
private fun GameRow(game: Game, onClick: () -> Unit, playable: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
            .background(Panel).clickable(onClick = onClick).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GameCover(game, Modifier.size(width = 57.dp, height = 68.dp))
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(game.title, color = White, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Text(game.system, color = Muted, fontSize = 10.sp)
            Spacer(Modifier.height(5.dp))
            Text(if (playable) "TOCA PARA JUGAR" else "EN TU BIBLIOTECA", color = Lime, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }
        Text(if (playable) "▶" else "›", color = Lime, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(5.dp))
    }
}

@Composable
private fun GameCover(game: Game, modifier: Modifier = Modifier) {
    val colors = systemPalette(game.system)
    Box(modifier.clip(RoundedCornerShape(9.dp)).background(Brush.verticalGradient(colors)), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Color.White.copy(alpha = .10f), size.minDimension * .43f, Offset(size.width * .78f, size.height * .22f))
            drawRoundRect(Color.Black.copy(alpha = .18f), topLeft = Offset(size.width * .12f, size.height * .12f), size = Size(size.width * .76f, size.height * .76f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()), style = Stroke(1.dp.toPx()))
        }
        Text(game.title.take(1).uppercase(), color = White, fontSize = 26.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun EmptyLibrary() {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp).clip(RoundedCornerShape(18.dp)).background(Panel).padding(25.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("＋", color = Lime, fontSize = 35.sp)
        Text("Tu colección está vacía", color = White, fontWeight = FontWeight.Bold)
        Text("Añade tus ROMs con el botón de arriba.", color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun SystemArtwork(system: String, modifier: Modifier = Modifier) {
    val colors = systemPalette(system)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val handheld = system.contains("Boy") || system.contains("DS") || system.contains("Lynx") || system.contains("3DS")
        drawCircle(colors.first().copy(alpha = .20f), w * .46f, Offset(w * .5f, h * .5f))
        if (handheld) {
            drawRoundRect(colors.first(), Offset(w * .30f, h * .08f), Size(w * .40f, h * .84f), androidx.compose.ui.geometry.CornerRadius(w * .09f))
            drawRoundRect(Color(0xFF111722), Offset(w * .36f, h * .19f), Size(w * .28f, h * .28f), androidx.compose.ui.geometry.CornerRadius(w * .025f))
            drawCircle(Color(0xFF202633), w * .045f, Offset(w * .43f, h * .69f))
            drawCircle(Color(0xFF202633), w * .045f, Offset(w * .57f, h * .69f))
        } else {
            drawRoundRect(colors.first(), Offset(w * .10f, h * .30f), Size(w * .80f, h * .40f), androidx.compose.ui.geometry.CornerRadius(w * .13f))
            drawCircle(Color(0xFF1B2330), w * .10f, Offset(w * .31f, h * .50f))
            drawLine(Color.White, Offset(w * .31f, h * .42f), Offset(w * .31f, h * .58f), w * .035f)
            drawLine(Color.White, Offset(w * .23f, h * .50f), Offset(w * .39f, h * .50f), w * .035f)
            drawCircle(Color(0xFF1B2330), w * .065f, Offset(w * .68f, h * .44f))
            drawCircle(Color(0xFF1B2330), w * .065f, Offset(w * .76f, h * .56f))
        }
    }
}

private fun systemPalette(system: String): List<Color> = when (system) {
    "NES" -> listOf(Color(0xFFDA5B56), Color(0xFF38242B))
    "SNES" -> listOf(Color(0xFF9A82DB), Color(0xFF302A50))
    "Game Boy" -> listOf(Color(0xFFB4C86A), Color(0xFF35452E))
    "Game Boy Color" -> listOf(Color(0xFF4CBBAA), Color(0xFF214A4B))
    "Game Boy Advance" -> listOf(Color(0xFFB26FE0), Color(0xFF432D5B))
    "Nintendo 64" -> listOf(Color(0xFF4F9DE6), Color(0xFF263B59))
    "Nintendo DS" -> listOf(Color(0xFF65B9D7), Color(0xFF294959))
    "Nintendo 3DS" -> listOf(Color(0xFFE36F91), Color(0xFF583144))
    "Nintendo GameCube / Wii" -> listOf(Color(0xFF8A79E7), Color(0xFF332E59))
    "PlayStation" -> listOf(Color(0xFF719DE9), Color(0xFF293B61))
    "PlayStation 2" -> listOf(Color(0xFF7587BD), Color(0xFF252F4B))
    "Atari 2600" -> listOf(Color(0xFFE0A64E), Color(0xFF51402A))
    "Atari Lynx" -> listOf(Color(0xFF6CB98F), Color(0xFF294B3A))
    else -> listOf(Color(0xFFD58A50), Color(0xFF4D3529))
}
