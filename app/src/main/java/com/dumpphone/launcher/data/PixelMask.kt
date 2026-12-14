package com.dumpphone.launcher.data

class PixelMask(val width: Int, val height: Int, val bits: BooleanArray) {
    init {
        require(width > 0 && height > 0) { "A pixel mask must not be empty" }
        require(bits.size == width * height) { "Pixel mask size does not match its data" }
    }

    operator fun get(x: Int, y: Int): Boolean = bits[y * width + x]

    fun toCacheString(): String = buildString(width * height + 16) {
        append(width)
        append('x')
        append(height)
        append('\n')
        for (bit in bits) append(if (bit) '1' else '0')
    }

    companion object {
        const val SIZE = 16

        fun fromRows(rows: List<String>): PixelMask {
            require(rows.isNotEmpty()) { "A pixel mask needs at least one row" }
            val width = rows.maxOf { it.length }
            val bits = BooleanArray(width * rows.size)
            for (y in rows.indices) {
                val row = rows[y]
                for (x in 0 until width) {
                    bits[y * width + x] = row.getOrNull(x) == '#'
                }
            }
            return PixelMask(width, rows.size, bits)
        }

        fun fromCacheString(value: String): PixelMask? {
            val newline = value.indexOf('\n')
            if (newline < 0) {
                if (value.length != SIZE * SIZE) return null
                return PixelMask(SIZE, SIZE, BooleanArray(SIZE * SIZE) { value[it] == '1' })
            }
            val header = value.substring(0, newline).split('x')
            if (header.size != 2) return null
            val width = header[0].toIntOrNull() ?: return null
            val height = header[1].toIntOrNull() ?: return null
            if (width <= 0 || height <= 0) return null
            val data = value.substring(newline + 1)
            if (data.length != width * height) return null
            return PixelMask(width, height, BooleanArray(data.length) { data[it] == '1' })
        }
    }
}
