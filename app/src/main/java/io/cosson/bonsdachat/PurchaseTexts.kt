package io.cosson.bonsdachat

import android.content.res.Resources

/** What the save button will record. */
fun PurchaseCheck.saveText(resources: Resources): String = when (this) {
    is PurchaseCheck.Refused -> resources.getString(R.string.save)
    is PurchaseCheck.Correction -> resources.getString(R.string.correction_confirm)
    is PurchaseCheck.Purchase, is PurchaseCheck.EmptiesVoucher ->
        resources.getString(R.string.save_spent, resources.amountSpent(spentCents))
}

fun SavedTransaction.message(resources: Resources): String = when {
    transaction.isCorrection -> resources.getString(R.string.correction_saved, formatEuros(balanceCents))
    balanceCents == 0L -> resources.getString(R.string.voucher_emptied, resources.amountSpent(transaction.spentCents))
    else -> resources.getString(
        R.string.purchase_saved,
        resources.amountSpent(transaction.spentCents),
        formatEuros(balanceCents),
    )
}

private fun Resources.amountSpent(cents: Long): String =
    getQuantityString(R.plurals.amount_spent, (cents / 100).toInt(), formatEuros(cents))
