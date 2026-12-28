package io.cosson.bonsdachat

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.time.LocalDate
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** A transaction that was just saved, the [voucher] as it was before, and the balance that it left. */
data class SavedTransaction(val transaction: VoucherTransaction, val voucher: Voucher, val balanceCents: Long)

class VouchersViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = (application as BonsApplication).database.vouchers()
    private val pdfs = VoucherPdfs(application)

    // Served in order: leaving the form just after a save cannot discard the PDF being saved.
    private val pendingPdfLock = Mutex()

    // Restarts whenever the app comes back to the foreground.
    private val today = flow {
        while (true) {
            emit(LocalDate.now())
            delay(1.minutes)
        }
    }

    /** A PDF shared by another app, until its import starts. */
    val sharedPdf = MutableStateFlow<Uri?>(null)

    /** The last transaction, while it can be undone. */
    val undoable = MutableStateFlow<SavedTransaction?>(null)

    /** Null until loaded. */
    val vouchers = dao.all().stateIn(viewModelScope, SharingStarted.WhileSubscribed(), null)

    /** Null until loaded. Keeps [vouchers] up to date for the purchase screen, which can open from here. */
    val home = combine(vouchers.filterNotNull(), today, ::homeState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), null)

    suspend fun importPdf(uri: Uri): VoucherReading = withPendingPdf { pdfs.import(uri) }

    fun discardPdf() {
        viewModelScope.launch { withPendingPdf { pdfs.discardPending() } }
    }

    fun add(voucher: Voucher, spentCents: Long, withPdf: Boolean) {
        viewModelScope.launch {
            if (withPdf) {
                withPendingPdf { pdfs.keepPending(dao.add(voucher, spentCents, LocalDate.now())) }
            } else {
                dao.add(voucher, spentCents, LocalDate.now())
            }
        }
    }

    fun update(voucher: Voucher) {
        undoable.value = null
        viewModelScope.launch { dao.update(voucher) }
    }

    fun delete(voucher: Voucher) {
        undoable.value = null
        viewModelScope.launch {
            dao.delete(voucher)
            withContext(Dispatchers.IO) { pdfs.delete(voucher.id) }
        }
    }

    fun spend(item: VoucherWithTransactions, spentCents: Long) {
        undoable.value = null
        viewModelScope.launch {
            val transaction =
                VoucherTransaction(voucherId = item.voucher.id, spentCents = spentCents, date = LocalDate.now())
            val saved = transaction.copy(id = dao.spend(transaction))
            undoable.value = SavedTransaction(saved, item.voucher, item.balanceCents - spentCents)
        }
    }

    fun update(transaction: VoucherTransaction) {
        undoable.value = null
        viewModelScope.launch { dao.update(transaction) }
    }

    fun delete(transaction: VoucherTransaction) {
        undoable.value = null
        viewModelScope.launch { dao.delete(transaction) }
    }

    fun undo(saved: SavedTransaction) {
        viewModelScope.launch { dao.undo(saved.transaction, saved.voucher) }
    }

    fun remind(voucherId: Long) {
        viewModelScope.launch { dao.setShownOn(voucherId, LocalDate.now()) }
    }

    fun dismissReminder(voucherId: Long) {
        viewModelScope.launch { dao.setShownOn(voucherId, null) }
    }

    fun hasPdf(voucherId: Long): Boolean = pdfs.file(voucherId).exists()

    suspend fun pdfPage(voucherId: Long): Result<Bitmap> =
        withContext(Dispatchers.IO) { runCatching { renderFirstPage(pdfs.file(voucherId)) } }

    private suspend fun <T> withPendingPdf(block: suspend () -> T): T =
        pendingPdfLock.withLock { withContext(Dispatchers.IO) { block() } }
}
