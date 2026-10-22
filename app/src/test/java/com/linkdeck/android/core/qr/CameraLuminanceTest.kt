package com.linkdeck.android.core.qr

import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.nio.ByteBuffer

class CameraLuminanceTest {
    @Test
    fun paddedCameraRowsStillDecodeTheSameQrPayload() {
        val payload = "https://example.com/item?id=42"
        val size = 256
        val stride = size + 32
        val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, size, size)
        val buffer = ByteBuffer.allocate((size - 1) * stride + size)
        for (y in 0 until size) for (x in 0 until size) {
            buffer.put(y * stride + x, if (matrix[x, y]) 0 else 255.toByte())
        }
        val unpacked = CameraLuminance.unpack(buffer, size, size, stride, 1)
        assertEquals(payload, QrCodeDecoder.decodeLuminance(unpacked, size, size))
    }

    @Test
    fun pixelStrideAndBufferOffsetAreRespectedWithoutChangingPosition() {
        val buffer = ByteBuffer.wrap(byteArrayOf(99, 1, 9, 2, 9, 9, 3, 9, 4))
        buffer.position(1)
        assertArrayEquals(byteArrayOf(1, 2, 3, 4), CameraLuminance.unpack(buffer, 2, 2, 5, 2))
        assertEquals(1, buffer.position())
    }

    @Test
    fun tightlyPackedRowsWorkInReadOnlyAndDirectBuffers() {
        val buffer = ByteBuffer.allocateDirect(4).put(byteArrayOf(1, 2, 3, 4))
        buffer.flip()
        assertArrayEquals(byteArrayOf(1, 2, 3, 4), CameraLuminance.unpack(buffer.asReadOnlyBuffer(), 2, 2, 2, 1))
    }

    @Test
    fun incompleteRowsAndInvalidStridesAreRejected() {
        val buffer = ByteBuffer.allocate(10)
        assertNull(CameraLuminance.unpack(buffer, 3, 3, 4, 1))
        assertNull(CameraLuminance.unpack(buffer, 3, 1, 3, 2))
        assertNull(CameraLuminance.unpack(buffer, 0, 1, 1, 1))
        assertNull(CameraLuminance.unpack(buffer, 1, 1, 1, 0))
        assertNull(CameraLuminance.unpack(buffer, Int.MAX_VALUE, Int.MAX_VALUE, Int.MAX_VALUE, 1))
    }
}
