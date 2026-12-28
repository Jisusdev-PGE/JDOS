package com.jisusdev.jdos.launcher

import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.roundToInt

/** Fondo desenfocado y tamaño de la pantalla donde se dibuja. */
data class Backdrop(val blurred: ImageBitmap? = null, val size: IntSize = IntSize.Zero)

val LocalBackdrop = compositionLocalOf { Backdrop() }

/**
 * Cristal líquido: cada panel dibuja la zona del fondo que tiene detrás,
 * desenfocada y ligeramente ampliada (efecto lente), con brillo en el borde.
 */
fun Modifier.glass(radius: Int): Modifier = composed {
    val backdrop = LocalBackdrop.current
    var position by remember { mutableStateOf(Offset.Zero) }
    val shape = RoundedCornerShape(radius.dp)

    onGloballyPositioned { position = it.positionInRoot() }
        .clip(shape)
        .drawBehind {
            val image = backdrop.blurred
            if (image != null && backdrop.size.width > 0) {
                // Mismo recorte "cubrir" que usa el fondo nítido.
                val factor = max(
                    backdrop.size.width / image.width.toFloat(),
                    backdrop.size.height / image.height.toFloat()
                )
                val width = (image.width * factor).roundToInt()
                val height = (image.height * factor).roundToInt()
                val left = (backdrop.size.width - width) / 2 - position.x.roundToInt()
                val top = (backdrop.size.height - height) / 2 - position.y.roundToInt()
                scale(1.12f) {
                    drawImage(
                        image = image,
                        dstOffset = IntOffset(left, top),
                        dstSize = IntSize(width, height),
                        filterQuality = FilterQuality.Low
                    )
                }
            }
            drawRect(Brush.verticalGradient(listOf(Color(0x40FFFFFF), Color(0x1FFFFFFF))))
            // Reflejo diagonal.
            drawRect(
                Brush.linearGradient(
                    0f to Color(0x45FFFFFF),
                    0.35f to Color.Transparent,
                    0.8f to Color.Transparent,
                    1f to Color(0x26FFFFFF)
                )
            )
        }
        .border(
            1.dp,
            Brush.linearGradient(listOf(Color(0xCCFFFFFF), Color(0x1AFFFFFF), Color(0x80FFFFFF))),
            shape
        )
}
