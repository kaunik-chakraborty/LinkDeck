package com.linkdeck.android.core.qr

import java.nio.ByteBuffer

internal object CameraLuminance {
    fun unpack(buffer: ByteBuffer, width: Int, height: Int, rowStride: Int, pixelStride: Int): ByteArray? {
        if (width <= 0 || height <= 0 || rowStride <= 0 || pixelStride <= 0) return null
        val rowBytes = (width - 1L) * pixelStride + 1
        val requiredBytes = (height - 1L) * rowStride + rowBytes
        val pixels = width.toLong() * height
        if (rowBytes > rowStride || requiredBytes > buffer.remaining() || pixels > Int.MAX_VALUE) return null

        // Camera planes may pad each row, and the final row need not include that padding.
        val source = buffer.duplicate()
        val start = source.position()
        return ByteArray(pixels.toInt()).also { result ->
            for (y in 0 until height) {
                val row = start + y * rowStride
                if (pixelStride == 1) {
                    source.position(row)
                    source.get(result, y * width, width)
                } else {
                    for (x in 0 until width) result[y * width + x] = source[row + x * pixelStride]
                }
            }
        }
    }
}
