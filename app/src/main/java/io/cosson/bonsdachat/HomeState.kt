package io.cosson.bonsdachat

import java.time.LocalDate

data class HomeState(
    val totalCents: Long,
    val reminder: VoucherWithTransactions?,
    val next: VoucherWithTransactions?,
    val others: List<VoucherWithTransactions>,
    val expired: List<VoucherWithTransactions>,
    val emptyCount: Int,
    val today: LocalDate,
)

fun homeState(vouchers: List<VoucherWithTransactions>, today: LocalDate): HomeState {
    val (expired, usable) = vouchers
        .filter { it.balanceCents > 0 }
        .sortedWith(compareBy({ it.voucher.expiry }, { it.balanceCents }))
        .partition { it.voucher.isExpired(today) }
    return HomeState(
        totalCents = usable.sumOf { it.balanceCents },
        reminder = (usable + expired)
            .filter { it.voucher.shownOn != null }
            .maxWithOrNull(compareBy { it.voucher.shownOn }),
        next = usable.firstOrNull(),
        others = usable.drop(1),
        expired = expired,
        emptyCount = emptyVouchers(vouchers).size,
        today = today,
    )
}

/** The archive, starting with the last one used. */
fun emptyVouchers(vouchers: List<VoucherWithTransactions>): List<VoucherWithTransactions> =
    vouchers
        .filter { it.balanceCents <= 0 }
        .sortedByDescending { item -> item.transactions.maxOfOrNull { it.id } }
