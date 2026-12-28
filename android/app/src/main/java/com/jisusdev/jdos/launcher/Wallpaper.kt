package com.jisusdev.jdos.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import java.io.File

/** Fondo propio de JDOS: se dibuja dentro de la app para poder desenfocarlo. */
class Wallpaper(private val context: Context) {
    private val file = File(context.filesDir, "wallpaper.jpg")

    fun load(): Bitmap =
        (if (file.exists()) BitmapFactory.decodeFile(file.path) else null) ?: default()

    fun useDefault() {
        file.delete()
    }

    /** Guarda una copia reducida de la foto elegida. */
    fun save(uri: Uri): Boolean = runCatching {
        val bitmap = decode(uri) ?: return false
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }
    }.getOrDefault(false)

    private fun decode(uri: Uri): Bitmap? {
        if (Build.VERSION.SDK_INT >= 28) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val largest = maxOf(info.size.width, info.size.height)
                decoder.setTargetSampleSize(maxOf(1, largest / 2000))
            }
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = maxOf(1, maxOf(bounds.outWidth, bounds.outHeight) / 2000)
        }
        return context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        }
    }

    private fun default(): Bitmap {
        val width = 540
        val height = 1170
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            Color.rgb(12, 18, 60), Color.rgb(70, 20, 90), Shader.TileMode.CLAMP
        )
        canvas.drawPaint(paint)

        fun orb(x: Float, y: Float, radius: Float, color: Int) {
            paint.shader = RadialGradient(
                x, y, radius,
                intArrayOf(color, color, Color.TRANSPARENT),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(x, y, radius, paint)
        }
        orb(80f, 220f, 290f, Color.rgb(40, 150, 255))
        orb(500f, 520f, 320f, Color.rgb(235, 70, 160))
        orb(130f, 900f, 300f, Color.rgb(255, 150, 50))
        orb(470f, 1100f, 260f, Color.rgb(40, 200, 180))
        return bitmap
    }
}

/** Desenfoque barato: reducir la imagen y promediar vecinos. Funciona desde Android 8. */
fun blur(source: Bitmap): Bitmap {
    val width = 90
    val height = (source.height * width / source.width).coerceAtLeast(1)
    val small = Bitmap.createScaledBitmap(source, width, height, true)
    var pixels = IntArray(width * height)
    small.getPixels(pixels, 0, width, 0, 0, width, height)

    repeat(3) {
        val output = IntArray(pixels.size)
        for (y in 0 until height) {
            for (x in 0 until width) {
                var r = 0
                var g = 0
                var b = 0
                var count = 0
                for (dy in -2..2) {
                    for (dx in -2..2) {
                        val px = (x + dx).coerceIn(0, width - 1)
                        val py = (y + dy).coerceIn(0, height - 1)
                        val color = pixels[py * width + px]
                        r += Color.red(color)
                        g += Color.green(color)
                        b += Color.blue(color)
                        count++
                    }
                }
                output[y * width + x] = Color.rgb(r / count, g / count, b / count)
            }
        }
        pixels = output
    }
    return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
}
