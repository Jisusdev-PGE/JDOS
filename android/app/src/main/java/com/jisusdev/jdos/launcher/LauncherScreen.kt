package com.jisusdev.jdos.launcher

import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.os.BatteryManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
    background: Pair<ImageBitmap, ImageBitmap>?,
    onPickWallpaper: () -> Unit,
    onDefaultWallpaper: () -> Unit,
    onToggleDock: (AppEntry) -> Unit
) {
    var controls by remember { mutableStateOf(false) }
    var folder by remember { mutableStateOf<String?>(null) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    val groups = apps.groupBy { categoryName(it.category) }.toSortedMap()
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val dock = dockIds.mapNotNull { id -> apps.firstOrNull { it.id == id } }

    fun closeSearch() {
        searching = false
        query = ""
    }
    // En la pantalla de inicio, "Atrás" no debe cerrar el launcher.
    fun closeAll() {
        closeSearch()
        controls = false
        folder = null
    }
    BackHandler { closeAll() }
    LaunchedEffect(homePresses) { closeAll() }

    MaterialTheme(colorScheme = darkColorScheme()) {
      CompositionLocalProvider(LocalBackdrop provides Backdrop(background?.second, rootSize)) {
        Box(Modifier.fillMaxSize().background(Color.Black).onSizeChanged { rootSize = it }) {
        background?.let {
            Image(it.first, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Column(
            // Deslizar hacia abajo: a la derecha, centro de control; en el resto, buscador.
            Modifier.fillMaxSize().pointerInput(Unit) {
                var startX = 0f
                var distance = 0f
                detectVerticalDragGestures(
                    onDragStart = { startX = it.x; distance = 0f },
                    onDragEnd = {
                        if (distance > 120f) {
                            if (startX > size.width * 0.6f) controls = true else searching = true
                        }
                    }
                ) { _, delta -> distance += delta }
            }.systemBarsPadding().imePadding().padding(horizontal = 16.dp),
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
                Widgets(actions, onPickWallpaper, onDefaultWallpaper)
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    val columns = if (maxWidth > 600.dp) 6 else 4
                    val rows = (maxHeight / 100.dp).toInt().coerceAtLeast(1)
                    val pages = apps.chunked(columns * rows)
                    // La última página es la biblioteca de apps.
                    val total = pages.size + 1
                    val pager = rememberPagerState { total }
                    LaunchedEffect(homePresses) { pager.animateScrollToPage(0) }
                    HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
                        if (page == pages.size) {
                            Library(groups) { folder = it }
                        } else Column(Modifier.fillMaxSize()) {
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
                    if (total > 1) {
                        Row(
                            Modifier.align(Alignment.BottomCenter),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            repeat(total) { index ->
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
        folder?.let { name ->
            Box(
                Modifier.fillMaxSize().background(Color(0x99000000))
                    .clickable { folder = null }.systemBarsPadding().padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(Modifier.fillMaxWidth().glass(36).padding(12.dp)) {
                    Text(name, style = labelStyle.copy(fontSize = 18.sp), modifier = Modifier.padding(8.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(80.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.heightIn(max = 420.dp)
                    ) {
                        items(groups[name].orEmpty(), key = { it.id }) { app ->
                            AppIcon(app, app.id in dockIds, actions, onToggleDock) {
                                folder = null
                                actions.open(app)
                            }
                        }
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = controls,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + scaleOut(targetScale = 0.92f)
        ) {
            ControlCenter { controls = false }
        }
        }
      }
    }
}

private fun categoryName(category: Int): String = when (category) {
    ApplicationInfo.CATEGORY_GAME -> "Juegos"
    ApplicationInfo.CATEGORY_AUDIO -> "Música"
    ApplicationInfo.CATEGORY_VIDEO -> "Video"
    ApplicationInfo.CATEGORY_IMAGE -> "Fotos"
    ApplicationInfo.CATEGORY_SOCIAL -> "Social"
    ApplicationInfo.CATEGORY_NEWS -> "Noticias"
    ApplicationInfo.CATEGORY_MAPS -> "Mapas"
    ApplicationInfo.CATEGORY_PRODUCTIVITY -> "Productividad"
    else -> "Otras"
}

@Composable
private fun Library(groups: Map<String, List<AppEntry>>, onOpen: (String) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().padding(bottom = 14.dp)
    ) {
        items(groups.keys.toList(), key = { it }) { name ->
            Column(
                Modifier.glass(28).clickable { onOpen(name) }.padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                groups[name].orEmpty().take(4).chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach {
                            Image(it.icon, it.label, Modifier.size(48.dp).clip(RoundedCornerShape(13.dp)))
                        }
                    }
                }
                Text(name, style = labelStyle)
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

/** Widgets de hora y batería. Mantén pulsado el reloj para las opciones de JDOS. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Widgets(actions: Apps, onPickWallpaper: () -> Unit, onDefaultWallpaper: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val now by produceState(Date()) {
        while (true) {
            value = Date()
            delay(1_000)
        }
    }
    val battery by produceState(0) {
        while (true) {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            value = level * 100 / scale.coerceAtLeast(1)
            delay(30_000)
        }
    }
    val timePattern = if (android.text.format.DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm"

    Row(
        Modifier.fillMaxWidth().padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.weight(2f)) {
            Column(
                Modifier.fillMaxWidth().height(132.dp).glass(32)
                    .combinedClickable(onClick = {}, onLongClick = { menu = true }),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    SimpleDateFormat("EEE, d 'de' MMM", Locale("es")).format(now),
                    style = labelStyle.copy(fontSize = 15.sp)
                )
                Text(
                    SimpleDateFormat(timePattern, Locale.getDefault()).format(now),
                    style = labelStyle.copy(fontSize = 56.sp, fontWeight = FontWeight.SemiBold)
                )
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text("Usar JDOS como inicio") },
                    onClick = { menu = false; actions.chooseDefaultLauncher() }
                )
                DropdownMenuItem(
                    text = { Text("Elegir foto de fondo") },
                    onClick = { menu = false; onPickWallpaper() }
                )
                DropdownMenuItem(
                    text = { Text("Usar fondo JDOS") },
                    onClick = { menu = false; onDefaultWallpaper() }
                )
            }
        }
        Column(
            Modifier.weight(1f).height(132.dp).glass(32),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { battery / 100f },
                    modifier = Modifier.size(68.dp),
                    color = Color(0xFF4ADE80),
                    trackColor = Color(0x40FFFFFF),
                    strokeWidth = 7.dp
                )
                Text("$battery%", style = labelStyle.copy(fontSize = 15.sp))
            }
            Text("Batería", style = labelStyle, modifier = Modifier.padding(top = 6.dp))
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
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val zoom by animateFloatAsState(
        if (pressed) 0.86f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "icono"
    )
    Box {
        Column(
            Modifier.width(76.dp)
                .graphicsLayer { scaleX = zoom; scaleY = zoom }
                .combinedClickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onOpen,
                    onLongClick = { menu = true }
                ),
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
