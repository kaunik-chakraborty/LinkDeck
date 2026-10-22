package com.linkdeck.android.core.qr

import android.content.ContentResolver
import android.graphics.ImageDecoder
import android.net.Uri

internal object GalleryQrDecoder {
    private const val MAX_DIMENSION = 2048

    fun decode(resolver: ContentResolver, uri: Uri): Result<String?> = runCatching {
        val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val largest = maxOf(info.size.width, info.size.height)
            if (largest > MAX_DIMENSION) {
                decoder.setTargetSize(
                    maxOf(1, (info.size.width.toLong() * MAX_DIMENSION / largest).toInt()),
                    maxOf(1, (info.size.height.toLong() * MAX_DIMENSION / largest).toInt())
                )
            }
        }
        try {
            QrCodeDecoder.decodeBitmap(bitmap)
        } finally {
            bitmap.recycle()
        }
    }
}
