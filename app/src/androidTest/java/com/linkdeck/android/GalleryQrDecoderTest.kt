package com.linkdeck.android

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.linkdeck.android.core.qr.GalleryQrDecoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class GalleryQrDecoderTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun largeGalleryImageIsDownsampledAndStillDecoded() {
        val payload = "https://example.com/item?id=42"
        val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, 1024, 1024)
        val pixels = IntArray(1024 * 1024) { i -> if (matrix[i % 1024, i / 1024]) Color.BLACK else Color.WHITE }
        val qr = Bitmap.createBitmap(pixels, 1024, 1024, Bitmap.Config.ARGB_8888)
        val image = Bitmap.createBitmap(3072, 2048, Bitmap.Config.ARGB_8888)
        val file = File.createTempFile("qr-gallery-", ".png", context.cacheDir)
        try {
            Canvas(image).apply { drawColor(Color.WHITE); drawBitmap(qr, 1024f, 512f, null) }
            file.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
            assertEquals(payload, GalleryQrDecoder.decode(context.contentResolver, Uri.fromFile(file)).getOrThrow())
        } finally {
            image.recycle()
            qr.recycle()
            file.delete()
        }
    }

    @Test
    fun unreadableImageReturnsAFailure() {
        val file = File(context.cacheDir, "missing-qr-image.png")
        assertTrue(GalleryQrDecoder.decode(context.contentResolver, Uri.fromFile(file)).isFailure)
    }
}
