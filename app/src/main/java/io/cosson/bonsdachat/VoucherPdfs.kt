package io.cosson.bonsdachat

import android.content.Context
import android.net.Uri
import java.io.File

/** The PDFs of saved vouchers, named after the voucher id, and the one waiting for its form to be saved. */
class VoucherPdfs(private val context: Context) {
    private val directory = File(context.filesDir, "pdfs")
    private val pending = File(directory, "pending.pdf")

    fun import(uri: Uri): VoucherReading =
        try {
            directory.mkdirs()
            context.contentResolver.openInputStream(uri)!!.use { input ->
                pending.outputStream().use { input.copyTo(it) }
            }
            readMagasinsU(readFirstPage(pending))
        } catch (_: Exception) {
            // Other apps and damaged files can fail in many ways, with the same outcome here.
            discardPending()
            VoucherReading(problem = ReadingProblem.CANNOT_OPEN)
        }

    fun keepPending(voucherId: Long) {
        pending.renameTo(file(voucherId))
    }

    fun discardPending() {
        pending.delete()
    }

    fun delete(voucherId: Long) {
        file(voucherId).delete()
    }

    private fun file(voucherId: Long) = File(directory, "$voucherId.pdf")
}
