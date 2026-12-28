package com.jisusdev.jdos.launcher

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.content.pm.LauncherApps
import android.os.Bundle
import android.os.UserHandle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private lateinit var apps: Apps
    private var installed by mutableStateOf<List<AppEntry>>(emptyList())
    private var dock by mutableStateOf<List<String>>(emptyList())
    private var homePresses by mutableIntStateOf(0)
    private var loading: Job? = null
    private lateinit var wallpaper: Wallpaper
    private var background by mutableStateOf<Pair<ImageBitmap, ImageBitmap>?>(null)

    // El selector de fotos del sistema no necesita permisos.
    private val pickPhoto = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) loadBackground { wallpaper.save(uri) }
    }

    // Actualiza la lista al instalar, actualizar o quitar apps.
    private val packageCallback = object : LauncherApps.Callback() {
        override fun onPackageAdded(packageName: String, user: UserHandle) = refresh()
        override fun onPackageRemoved(packageName: String, user: UserHandle) = refresh()
        override fun onPackageChanged(packageName: String, user: UserHandle) = refresh()
        override fun onPackagesAvailable(names: Array<String>, user: UserHandle, replacing: Boolean) = refresh()
        override fun onPackagesUnavailable(names: Array<String>, user: UserHandle, replacing: Boolean) = refresh()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        apps = Apps(applicationContext)
        getSystemService(LauncherApps::class.java).registerCallback(packageCallback)
        wallpaper = Wallpaper(applicationContext)
        loadBackground()
        refresh()

        setContent {
            LauncherScreen(
                apps = installed,
                dockIds = dock,
                homePresses = homePresses,
                actions = apps,
                background = background,
                onPickWallpaper = {
                    pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onDefaultWallpaper = { loadBackground { wallpaper.useDefault() } },
                onToggleDock = { app ->
                    val present = dock.filter { id -> installed.any { it.id == id } }
                    dock = if (app.id in present) present - app.id else (present + app.id).takeLast(4)
                    apps.saveDock(dock)
                }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Pulsar Inicio vuelve a la primera página.
        homePresses++
    }

    override fun onDestroy() {
        getSystemService(LauncherApps::class.java).unregisterCallback(packageCallback)
        super.onDestroy()
    }

    private fun loadBackground(change: () -> Unit = {}) {
        lifecycleScope.launch {
            background = withContext(Dispatchers.IO) {
                change()
                val sharp: Bitmap = wallpaper.load()
                sharp.asImageBitmap() to blur(sharp).asImageBitmap()
            }
        }
    }

    private fun refresh() {
        loading?.cancel()
        loading = lifecycleScope.launch {
            val list = withContext(Dispatchers.IO) { apps.load() }
            installed = list
            dock = apps.dock(list)
        }
    }
}
