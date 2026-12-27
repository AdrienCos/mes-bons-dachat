package io.cosson.bonsdachat

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.time.LocalDate
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class VouchersViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = (application as BonsApplication).database.vouchers()

    // Restarts whenever the app comes back to the foreground.
    private val today = flow {
        while (true) {
            emit(LocalDate.now())
            delay(1.minutes)
        }
    }

    /** Null until loaded. */
    val vouchers = dao.all().stateIn(viewModelScope, SharingStarted.WhileSubscribed(), null)

    /** Null until loaded. */
    val home = combine(dao.all(), today, ::homeState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), null)

    fun add(voucher: Voucher, spentCents: Long) {
        viewModelScope.launch { dao.add(voucher, spentCents, LocalDate.now()) }
    }

    fun update(voucher: Voucher) {
        viewModelScope.launch { dao.update(voucher) }
    }

    fun delete(voucher: Voucher) {
        viewModelScope.launch { dao.delete(voucher) }
    }
}
