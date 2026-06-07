package com.example.androiddocumentfilter

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object DocumentShadowRemover {
    private const val TARGET_BACKGROUND = 236f

    fun removeShadow(source: Bitmap): Bitmap {
        val bitmap = source.copy(Bitmap.Config.ARGB_8888, false)
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        val luminance = FloatArray(width * height)

        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        for (index in pixels.indices) {
            val color = pixels[index]
            luminance[index] = (
                0.299f * Color.red(color) +
                    0.587f * Color.green(color) +
                    0.114f * Color.blue(color)
                )
        }

        val blurRadius = max(18, min(width, height) / 22)
        val background = boxBlur(luminance, width, height, blurRadius)

        for (index in pixels.indices) {
            val color = pixels[index]
            val scale = TARGET_BACKGROUND / max(background[index], 24f)
            val red = enhanceChannel(Color.red(color) * scale)
            val green = enhanceChannel(Color.green(color) * scale)
            val blue = enhanceChannel(Color.blue(color) * scale)
            pixels[index] = Color.argb(Color.alpha(color), red, green, blue)
        }

        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }
    }

    private fun enhanceChannel(value: Float): Int {
        val contrasted = (value - 128f) * 1.08f + 138f
        return contrasted.roundToInt().coerceIn(0, 255)
    }

    private fun boxBlur(input: FloatArray, width: Int, height: Int, radius: Int): FloatArray {
        val horizontal = FloatArray(input.size)
        val output = FloatArray(input.size)
        val window = radius * 2 + 1

        for (y in 0 until height) {
            var sum = 0f
            val row = y * width

            for (x in -radius..radius) {
                sum += input[row + x.coerceIn(0, width - 1)]
            }

            for (x in 0 until width) {
                horizontal[row + x] = sum / window
                val oldX = (x - radius).coerceIn(0, width - 1)
                val newX = (x + radius + 1).coerceIn(0, width - 1)
                sum += input[row + newX] - input[row + oldX]
            }
        }

        for (x in 0 until width) {
            var sum = 0f

            for (y in -radius..radius) {
                sum += horizontal[y.coerceIn(0, height - 1) * width + x]
            }

            for (y in 0 until height) {
                output[y * width + x] = sum / window
                val oldY = (y - radius).coerceIn(0, height - 1)
                val newY = (y + radius + 1).coerceIn(0, height - 1)
                sum += horizontal[newY * width + x] - horizontal[oldY * width + x]
            }
        }

        return output
    }
}
