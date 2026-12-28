package com.jisusdev.jdos.launcher

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

@Composable
fun ControlCenter(onClose: () -> Unit) {
    val context = LocalContext.current
    val audio = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val camera = remember { context.getSystemService(Context.CAMERA_SERVICE) as CameraManager }
    val torchId = remember {
        runCatching {
            camera.cameraIdList.firstOrNull {
                camera.getCameraCharacteristics(it)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }
    var torchOn by remember { mutableStateOf(false) }
    DisposableEffect(torchId) {
        val callback = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                if (cameraId == torchId) torchOn = enabled
            }
        }
        camera.registerTorchCallback(callback, null)
        onDispose { camera.unregisterTorchCallback(callback) }
    }

    val maxVolume = remember { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }
    var volume by remember {
        mutableFloatStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat())
    }

    fun open(intent: Intent) {
        onClose()
        runCatching { context.startActivity(intent) }
    }

    Box(
        Modifier.fillMaxSize().background(Color(0x80000000))
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClose)
            .systemBarsPadding().padding(24.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Tile("Linterna", if (torchOn) "Encendida" else "Apagada", Modifier.weight(1f), torchOn) {
                    torchId?.let { runCatching { camera.setTorchMode(it, !torchOn) } }
                }
                // Android no deja a una app activar Wi-Fi o Bluetooth: se abren sus ajustes.
                Tile("Internet", "Abrir panel", Modifier.weight(1f)) {
                    val action = if (Build.VERSION.SDK_INT >= 29) {
                        Settings.Panel.ACTION_INTERNET_CONNECTIVITY
                    } else {
                        Settings.ACTION_WIFI_SETTINGS
                    }
                    open(Intent(action))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Tile("Bluetooth", "Ajustes", Modifier.weight(1f)) {
                    open(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                }
                Tile("Modo avión", "Ajustes", Modifier.weight(1f)) {
                    open(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Tile("Cámara", "Abrir", Modifier.weight(1f)) {
                    open(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
                }
                Tile("Ajustes", "Abrir", Modifier.weight(1f)) {
                    open(Intent(Settings.ACTION_SETTINGS))
                }
            }
            Column(Modifier.fillMaxWidth().glass(28).padding(18.dp)) {
                Text("Volumen multimedia", color = Color.White, fontSize = 14.sp)
                Slider(
                    value = volume,
                    onValueChange = {
                        volume = it
                        runCatching {
                            audio.setStreamVolume(AudioManager.STREAM_MUSIC, it.roundToInt(), 0)
                        }
                    },
                    valueRange = 0f..maxVolume.toFloat()
                )
            }
        }
    }
}

@Composable
private fun Tile(
    title: String,
    subtitle: String,
    modifier: Modifier,
    active: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        modifier.height(84.dp).glass(28)
            .background(if (active) Color(0xCC3B82F6) else Color.Transparent)
            .clickable(onClick = onClick).padding(16.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(title, color = Color.White, fontSize = 15.sp)
        Text(subtitle, color = Color(0xCCFFFFFF), fontSize = 12.sp)
    }
}
