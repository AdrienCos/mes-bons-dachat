package io.cosson.bonsdachat

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.core.graphics.createBitmap
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.NotFoundException
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.multi.GenericMultipleBarcodeReader
import com.google.zxing.oned.Code128Reader
import java.io.File

private const val LONGEST_SIDE_PIXELS = 2400f

data class PdfPage(val text: String, val code128: Set<String>)

fun readFirstPage(file: File): PdfPage = openFirstPage(file) { page ->
    PdfPage(
        text = page.textContents.joinToString("\n") { it.text },
        code128 = decodeCode128(render(page)),
    )
}

fun renderFirstPage(file: File): Bitmap = openFirstPage(file, ::render)

/** Throws when the file is not a PDF, is damaged or needs a password. */
private fun <T> openFirstPage(file: File, block: (PdfRenderer.Page) -> T): T =
    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
        PdfRenderer(descriptor).use { pdf -> pdf.openPage(0).use(block) }
    }

private fun render(page: PdfRenderer.Page): Bitmap {
    val scale = LONGEST_SIDE_PIXELS / maxOf(page.width, page.height)
    val width = (page.width * scale).toInt().coerceAtLeast(1)
    val height = (page.height * scale).toInt().coerceAtLeast(1)
    val bitmap = createBitmap(width, height)
    bitmap.eraseColor(Color.WHITE)
    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
    return bitmap
}

private fun decodeCode128(bitmap: Bitmap): Set<String> {
    val pixels = IntArray(bitmap.width * bitmap.height)
    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
    val image = BinaryBitmap(HybridBinarizer(RGBLuminanceSource(bitmap.width, bitmap.height, pixels)))
    return try {
        GenericMultipleBarcodeReader(Code128Reader())
            .decodeMultiple(image, mapOf(DecodeHintType.TRY_HARDER to true))
            .mapTo(mutableSetOf()) { it.text }
    } catch (_: NotFoundException) {
        emptySet()
    }
}
