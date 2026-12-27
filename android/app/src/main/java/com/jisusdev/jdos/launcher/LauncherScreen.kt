package com.jisusdev.jdos.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Efecto de cristal: relleno translúcido y borde con brillo. */
private fun Modifier.glass(radius: Int): Modifier {
    val shape = RoundedCornerShape(radius.dp)
    return clip(shape)
        .background(Brush.verticalGradient(listOf(Color(0x66FFFFFF), Color(0x33FFFFFF))))
        .border(1.dp, Brush.verticalGradient(listOf(Color(0xB3FFFFFF), Color(0x26FFFFFF))), shape)
}

private val labelStyle = TextStyle(
    color = Color.White,
    fontSize = 12.sp,
    textAlign = TextAlign.Center,
    shadow = Shadow(color = Color.Black, blurRadius = 6f)
)

@Composable
fun LauncherScreen(
    apps: List<AppEntry>,
    dockIds: List<String>,
    homePresses: Int,
    actions: Apps,
    onToggleDock: (AppEntry) -> Unit
) {
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val dock = dockIds.mapNotNull { id -> apps.firstOrNull { it.id == id } }

    fun closeSearch() {
        searching = false
        query = ""
    }
    // En la pantalla de inicio, "Atrás" no debe cerrar el launcher.
    BackHandler { closeSearch() }

    MaterialTheme(colorScheme = darkColorScheme()) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().imePadding().padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (searching) {
                TextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text("Buscar apps") },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                )
                val results = apps.filter { it.label.contains(query.trim(), ignoreCase = true) }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(80.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth().glass(28).padding(8.dp)
                ) {
                    items(results, key = { it.id }) { app ->
                        AppIcon(app, app.id in dockIds, actions, onToggleDock) {
                            actions.open(app)
                            closeSearch()
                        }
                    }
                }
                Pill("Cerrar") { closeSearch() }
            } else {
                Clock()
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    val columns = if (maxWidth > 600.dp) 6 else 4
                    val rows = (maxHeight / 100.dp).toInt().coerceAtLeast(1)
                    val pages = apps.chunked(columns * rows)
                    val pager = rememberPagerState { pages.size }
                    LaunchedEffect(homePresses) {
                        closeSearch()
                        if (pages.isNotEmpty()) pager.animateScrollToPage(0)
                    }
                    HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
                        Column(Modifier.fillMaxSize()) {
                            pages[page].chunked(columns).forEach { line ->
                                Row(Modifier.fillMaxWidth().height(100.dp)) {
                                    line.forEach { app ->
                                        Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                                            AppIcon(app, app.id in dockIds, actions, onToggleDock) {
                                                actions.open(app)
                                            }
                                        }
                                    }
                                    repeat(columns - line.size) { Box(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                    if (pages.size > 1) {
                        Row(
                            Modifier.align(Alignment.BottomCenter),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            repeat(pages.size) { index ->
                                val alpha = if (index == pager.currentPage) 1f else 0.4f
                                Box(Modifier.size(7.dp).clip(CircleShape).background(Color.White.copy(alpha)))
                            }
                        }
                    }
                }
                Pill("Buscar") { searching = true }
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp).glass(32).padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    if (dock.isEmpty()) {
                        Text("Mantén pulsada una app para añadirla", style = labelStyle)
                    }
                    dock.forEach { app ->
                        AppIcon(app, true, actions, onToggleDock, showLabel = false) {
                            actions.open(app)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Pill(text: String, onClick: () -> Unit) {
    Box(
        Modifier.padding(vertical = 10.dp).glass(20).clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 9.dp)
    ) {
        Text(text, style = labelStyle.copy(fontSize = 14.sp))
    }
}

/** Widget de hora y fecha. Mantenlo pulsado para abrir las opciones de JDOS. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Clock() {
    var menu by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val actions = remember { Apps(context) }
    val now by produceState(Date()) {
        while (true) {
            value = Date()
            delay(1_000)
        }
    }
    val timePattern = if (android.text.format.DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm"

    Box {
        Column(
            Modifier.padding(vertical = 16.dp).fillMaxWidth().glass(32)
                .combinedClickable(onClick = {}, onLongClick = { menu = true })
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                SimpleDateFormat("EEEE, d 'de' MMMM", Locale("es")).format(now),
                style = labelStyle.copy(fontSize = 16.sp)
            )
            Text(
                SimpleDateFormat(timePattern, Locale.getDefault()).format(now),
                style = labelStyle.copy(fontSize = 64.sp, fontWeight = FontWeight.SemiBold)
            )
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text("Usar JDOS como inicio") },
                onClick = { menu = false; actions.chooseDefaultLauncher() }
            )
            DropdownMenuItem(
                text = { Text("Cambiar fondo de pantalla") },
                onClick = { menu = false; actions.changeWallpaper() }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppIcon(
    app: AppEntry,
    inDock: Boolean,
    actions: Apps,
    onToggleDock: (AppEntry) -> Unit,
    showLabel: Boolean = true,
    onOpen: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    Box {
        Column(
            Modifier.width(76.dp)
                .combinedClickable(onClick = onOpen, onLongClick = { menu = true }),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                bitmap = app.icon,
                contentDescription = app.label,
                modifier = Modifier.size(60.dp).clip(RoundedCornerShape(16.dp))
            )
            if (showLabel) {
                Text(
                    app.label,
                    style = labelStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text(if (inDock) "Quitar del dock" else "Añadir al dock") },
                onClick = { menu = false; onToggleDock(app) }
            )
            DropdownMenuItem(
                text = { Text("Información") },
                onClick = { menu = false; actions.info(app) }
            )
            DropdownMenuItem(
                text = { Text("Desinstalar") },
                onClick = { menu = false; actions.uninstall(app) }
            )
        }
    }
}
