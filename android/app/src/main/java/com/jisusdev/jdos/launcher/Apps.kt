package com.jisusdev.jdos.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.net.Uri
import android.os.Process
import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

data class AppEntry(val label: String, val component: ComponentName, val icon: ImageBitmap) {
    val id: String get() = component.flattenToString()
}

class Apps(private val context: Context) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val prefs = context.getSharedPreferences("jdos", Context.MODE_PRIVATE)

    fun load(): List<AppEntry> =
        launcherApps.getActivityList(null, Process.myUserHandle())
            .filter { it.componentName.packageName != context.packageName }
            .map {
                AppEntry(
                    label = it.label.toString(),
                    component = it.componentName,
                    icon = it.getIcon(0).toBitmap(144, 144).asImageBitmap()
                )
            }
            .sortedBy { it.label.lowercase() }

    fun open(app: AppEntry) {
        runCatching {
            launcherApps.startMainActivity(app.component, Process.myUserHandle(), null, null)
        }
    }

    fun info(app: AppEntry) {
        launcherApps.startAppDetailsActivity(app.component, Process.myUserHandle(), null, null)
    }

    fun uninstall(app: AppEntry) {
        start(Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.component.packageName}")))
    }

    fun chooseDefaultLauncher() = start(Intent(Settings.ACTION_HOME_SETTINGS))

    fun changeWallpaper() = start(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), null))

    private fun start(intent: Intent) {
        runCatching { context.startActivity(intent) }
    }

    /** Ids del dock. La primera vez usa teléfono, mensajes, navegador y cámara. */
    fun dock(installed: List<AppEntry>): List<String> {
        prefs.getString("dock", null)?.let { saved ->
            return saved.split("\n").filter { it.isNotEmpty() }
        }
        val intents = listOf(
            Intent(Intent.ACTION_DIAL),
            Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")),
            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
        )
        return intents.mapNotNull { intent ->
            val pkg = context.packageManager.resolveActivity(intent, 0)?.activityInfo?.packageName
            installed.firstOrNull { it.component.packageName == pkg }?.id
        }.distinct()
    }

    fun saveDock(ids: List<String>) {
        prefs.edit().putString("dock", ids.joinToString("\n")).apply()
    }
}
