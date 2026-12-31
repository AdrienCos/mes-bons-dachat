package io.cosson.bonsdachat

import androidx.annotation.StringRes

enum class PurchaseMode(@StringRes val title: Int, @StringRes val amountLabel: Int) {
    NEW_BALANCE(R.string.new_balance, R.string.new_balance_label),
    SPENT(R.string.spent, R.string.reminder_title),
}

enum class PurchaseError(@StringRes val message: Int) {
    NEW_BALANCE_MISSING(R.string.error_new_balance_missing),
    NEW_BALANCE_UNCHANGED(R.string.error_new_balance_unchanged),
    NEW_BALANCE_ABOVE_INITIAL(R.string.error_new_balance_above_initial),
    SPENT_MISSING(R.string.error_spent_missing),
    SPENT_ZERO(R.string.error_spent_zero),
    SPENT_ABOVE_BALANCE(R.string.error_spent_above_balance),
}

sealed interface PurchaseCheck {
    data class Refused(val error: PurchaseError) : PurchaseCheck

    data class Purchase(override val spentCents: Long) : Accepted

    data class EmptiesVoucher(override val spentCents: Long) : Accepted

    /** The new balance is higher, so [spentCents] is negative. */
    data class Correction(override val spentCents: Long) : Accepted

    sealed interface Accepted : PurchaseCheck {
        val spentCents: Long
    }
}

fun checkPurchase(mode: PurchaseMode, typedCents: Long?, balanceCents: Long, initialCents: Long): PurchaseCheck =
    when (mode) {
        PurchaseMode.NEW_BALANCE -> when {
            typedCents == null -> PurchaseCheck.Refused(PurchaseError.NEW_BALANCE_MISSING)
            typedCents == balanceCents -> PurchaseCheck.Refused(PurchaseError.NEW_BALANCE_UNCHANGED)
            typedCents > initialCents -> PurchaseCheck.Refused(PurchaseError.NEW_BALANCE_ABOVE_INITIAL)
            typedCents > balanceCents -> PurchaseCheck.Correction(balanceCents - typedCents)
            typedCents == 0L -> PurchaseCheck.EmptiesVoucher(balanceCents)
            else -> PurchaseCheck.Purchase(balanceCents - typedCents)
        }
        PurchaseMode.SPENT -> when {
            typedCents == null -> PurchaseCheck.Refused(PurchaseError.SPENT_MISSING)
            typedCents == 0L -> PurchaseCheck.Refused(PurchaseError.SPENT_ZERO)
            typedCents > balanceCents -> PurchaseCheck.Refused(PurchaseError.SPENT_ABOVE_BALANCE)
            typedCents == balanceCents -> PurchaseCheck.EmptiesVoucher(typedCents)
            else -> PurchaseCheck.Purchase(typedCents)
        }
    }
