package com.dumpphone.launcher.ui.theme

import androidx.compose.animation.core.Easing
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dumpphone.launcher.R
import com.dumpphone.launcher.data.DEFAULT_BG
import com.dumpphone.launcher.data.DEFAULT_INK
import com.dumpphone.launcher.data.parseHexToArgb
import kotlin.math.ceil

val Vt323 = FontFamily(Font(R.font.vt323_regular))
val PixelFont = FontFamily(Font(R.font.press_start_2p_regular))

data class RetroColors(val bg: Color, val ink: Color) {
    val inkGhost: Color get() = ink.copy(alpha = 0.18f)
    val scanline: Color get() = ink.copy(alpha = 0.05f)
}

val LocalRetroColors = compositionLocalOf {
    RetroColors(
        bg = Color(parseHexToArgb(DEFAULT_BG) ?: 0xFFAAB894.toInt()),
        ink = Color(parseHexToArgb(DEFAULT_INK) ?: 0xFF1E2A1A.toInt())
    )
}

@Composable
fun rememberRetroColors(bgHex: String, inkHex: String): RetroColors {
    val defaultBg = parseHexToArgb(DEFAULT_BG) ?: 0xFFAAB894.toInt()
    val defaultInk = parseHexToArgb(DEFAULT_INK) ?: 0xFF1E2A1A.toInt()
    return remember(bgHex, inkHex) {
        RetroColors(
            bg = Color(parseHexToArgb(bgHex) ?: defaultBg),
            ink = Color(parseHexToArgb(inkHex) ?: defaultInk)
        )
    }
}

class SteppedEasing(private val steps: Int = 10) : Easing {
    override fun transform(fraction: Float): Float {
        if (fraction <= 0f) return 0f
        if (fraction >= 1f) return 1f
        return (ceil(fraction * steps) / steps).coerceIn(0f, 1f)
    }
}

fun Modifier.retroSurface(
    ink: Color,
    bg: Color,
    pressed: Boolean = false,
    enabled: Boolean = true,
    shadowSize: Dp = 3.dp
): Modifier {
    val shift = if (pressed && enabled) shadowSize else 0.dp
    return this
        .then(Modifier.offset(shift, shift))
        .drawBehind {
            if (enabled && !pressed) {
                val offsetPx = shadowSize.toPx()
                drawRect(
                    color = ink,
                    topLeft = Offset(offsetPx, offsetPx),
                    size = Size(size.width, size.height)
                )
            }
        }
        .background(bg)
        .then(
            if (enabled) {
                Modifier.border(3.dp, ink)
            } else {
                Modifier.dashedBorder(ink)
            }
        )
}

fun Modifier.retroPanel(ink: Color, bg: Color, shadowSize: Dp = 3.dp): Modifier =
    this
        .drawBehind {
            val offsetPx = shadowSize.toPx()
            drawRect(
                color = ink,
                topLeft = Offset(offsetPx, offsetPx),
                size = Size(size.width, size.height)
            )
        }
        .background(bg)
        .border(3.dp, ink)

fun Modifier.dashedBorder(
    color: Color,
    width: Dp = 3.dp,
    dash: Dp = 6.dp
): Modifier = drawBehind {
    val stroke = width.toPx()
    val dashPx = dash.toPx()
    drawRect(
        color = color,
        topLeft = Offset(stroke / 2f, stroke / 2f),
        size = Size(size.width - stroke, size.height - stroke),
        style = Stroke(
            width = stroke,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dashPx, dashPx), 0f)
        )
    )
}

fun Modifier.scanlines(color: Color): Modifier = drawWithContent {
    drawContent()
    val spacing = 3f
    var y = 0f
    while (y < size.height) {
        drawLine(
            color = color,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1f
        )
        y += spacing
    }
}
