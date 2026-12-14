package com.dumpphone.launcher.data

import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

fun normalizeHex(input: String): String? {
    var value = input.trim().removePrefix("#").lowercase()
    if (value.length == 3) {
        value = buildString {
            for (c in value) {
                append(c)
                append(c)
            }
        }
    }
    if (value.length != 6) return null
    if (value.any { it !in '0'..'9' && it !in 'a'..'f' }) return null
    return "#$value"
}

fun parseHexToArgb(input: String): Int? {
    val normalized = normalizeHex(input) ?: return null
    return (0xFF000000L or normalized.substring(1).toLong(16)).toInt()
}

fun argbToHex(argb: Int): String =
    String.format(Locale.US, "#%06x", argb and 0xFFFFFF)

fun relativeLuminance(argb: Int): Double {
    fun channel(component: Int): Double {
        val s = (component and 0xFF) / 255.0
        return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
    }
    val r = channel(argb shr 16)
    val g = channel(argb shr 8)
    val b = channel(argb)
    return 0.2126 * r + 0.7152 * g + 0.0722 * b
}

fun contrastRatio(first: Int, second: Int): Double {
    val l1 = relativeLuminance(first)
    val l2 = relativeLuminance(second)
    val light = max(l1, l2)
    val dark = min(l1, l2)
    return (light + 0.05) / (dark + 0.05)
}
