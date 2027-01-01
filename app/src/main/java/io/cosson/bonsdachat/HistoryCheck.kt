package io.cosson.bonsdachat

import androidx.annotation.StringRes

enum class HistoryError(@StringRes val message: Int) {
    SPENT_MISSING(R.string.error_amount_missing),
    SPENT_ZERO(R.string.error_amount_zero),
    BALANCE_BELOW_ZERO(R.string.error_balance_below_zero),
    BALANCE_ABOVE_INITIAL(R.string.error_balance_above_initial_after_change),
}

/** Returns null when [transaction], one of [item], can change to [typedCents]. */
fun checkNewAmount(item: VoucherWithTransactions, transaction: VoucherTransaction, typedCents: Long?): HistoryError? =
    when (typedCents) {
        null -> HistoryError.SPENT_MISSING
        0L -> HistoryError.SPENT_ZERO
        else -> checkBalance(item, item.balanceWith(transaction, typedCents))
    }

/** Returns null when [transaction], one of [item], can be deleted. */
fun checkDeletion(item: VoucherWithTransactions, transaction: VoucherTransaction): HistoryError? =
    checkBalance(item, item.balanceWith(transaction, 0))

/** The balance if [transaction] had spent [newSpentCents]. */
fun VoucherWithTransactions.balanceWith(transaction: VoucherTransaction, newSpentCents: Long): Long =
    balanceCents + transaction.spentCents - newSpentCents

private fun checkBalance(item: VoucherWithTransactions, balanceCents: Long): HistoryError? = when {
    balanceCents < 0 -> HistoryError.BALANCE_BELOW_ZERO
    balanceCents > item.voucher.initialCents -> HistoryError.BALANCE_ABOVE_INITIAL
    else -> null
}
