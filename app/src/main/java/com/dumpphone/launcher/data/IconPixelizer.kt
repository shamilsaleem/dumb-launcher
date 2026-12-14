package com.dumpphone.launcher.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import kotlin.math.roundToInt

object IconPixelizer {
    private const val SOURCE_SIZE = 512
    private const val GRID = 32
    private const val BLOCK = SOURCE_SIZE / GRID

    private val BAYER_4X4 = intArrayOf(
        0, 8, 2, 10,
        12, 4, 14, 6,
        3, 11, 1, 9,
        15, 7, 13, 5
    )

    fun pixelize(drawable: Drawable): PixelMask? = runCatching {
        val source = Bitmap.createBitmap(SOURCE_SIZE, SOURCE_SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(source)
        canvas.drawColor(android.graphics.Color.WHITE)
        drawable.setBounds(0, 0, SOURCE_SIZE, SOURCE_SIZE)
        drawable.draw(canvas)

        val pixels = IntArray(SOURCE_SIZE * SOURCE_SIZE)
        source.getPixels(pixels, 0, SOURCE_SIZE, 0, 0, SOURCE_SIZE, SOURCE_SIZE)
        source.recycle()

        val luminance = FloatArray(GRID * GRID)
        for (gy in 0 until GRID) {
            for (gx in 0 until GRID) {
                var sum = 0f
                for (by in 0 until BLOCK) {
                    val row = (gy * BLOCK + by) * SOURCE_SIZE
                    for (bx in 0 until BLOCK) {
                        val color = pixels[row + gx * BLOCK + bx]
                        val r = (color shr 16) and 0xFF
                        val g = (color shr 8) and 0xFF
                        val b = color and 0xFF
                        sum += 0.299f * r + 0.587f * g + 0.114f * b
                    }
                }
                luminance[gy * GRID + gx] = sum / (BLOCK * BLOCK) / 255f
            }
        }

        stretchContrast(luminance, 0.02f, 0.98f)

        val bits = BooleanArray(GRID * GRID)
        var inkCount = 0
        for (y in 0 until GRID) {
            for (x in 0 until GRID) {
                val threshold = (BAYER_4X4[(y % 4) * 4 + (x % 4)] + 0.5f) / 16f
                val isInk = luminance[y * GRID + x] < threshold
                bits[y * GRID + x] = isInk
                if (isInk) inkCount++
            }
        }

        if (inkCount > GRID * GRID * 0.6f) {
            for (i in bits.indices) bits[i] = !bits[i]
            inkCount = GRID * GRID - inkCount
        }

        val total = GRID * GRID
        if (inkCount > total * 0.9f || inkCount < total * 0.1f) {
            null
        } else {
            PixelMask(GRID, GRID, bits)
        }
    }.getOrNull()

    private fun stretchContrast(values: FloatArray, lowPct: Float, highPct: Float) {
        val sorted = values.copyOf()
        sorted.sort()
        val low = sorted[((sorted.size - 1) * lowPct).roundToInt().coerceIn(0, sorted.lastIndex)]
        val high = sorted[((sorted.size - 1) * highPct).roundToInt().coerceIn(0, sorted.lastIndex)]
        val span = high - low
        if (span < 1e-5f) {
            for (i in values.indices) values[i] = if (values[i] >= 0.5f) 1f else 0f
            return
        }
        for (i in values.indices) {
            values[i] = ((values[i] - low) / span).coerceIn(0f, 1f)
        }
    }
}
