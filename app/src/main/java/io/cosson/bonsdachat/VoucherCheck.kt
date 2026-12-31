package io.cosson.bonsdachat

import androidx.annotation.StringRes
import java.time.LocalDate

enum class VoucherField { NUMBER, INITIAL, EXPIRY, BALANCE }

enum class VoucherError(val field: VoucherField, @StringRes val message: Int) {
    NUMBER_MISSING(VoucherField.NUMBER, R.string.error_number_missing),
    NUMBER_NOT_DIGITS(VoucherField.NUMBER, R.string.error_number_not_digits),
    INITIAL_MISSING(VoucherField.INITIAL, R.string.error_initial_missing),
    INITIAL_NOT_POSITIVE(VoucherField.INITIAL, R.string.error_initial_not_positive),
    INITIAL_BELOW_SPENT(VoucherField.INITIAL, R.string.error_initial_below_spent),
    EXPIRY_MISSING(VoucherField.EXPIRY, R.string.error_expiry_missing),
    BALANCE_NOT_POSITIVE(VoucherField.BALANCE, R.string.error_balance_not_positive),
    BALANCE_ABOVE_INITIAL(VoucherField.BALANCE, R.string.error_balance_above_initial),
}

sealed interface VoucherCheck {
    data class Refused(val error: VoucherError) : VoucherCheck

    data class Accepted(
        val number: String,
        val initialCents: Long,
        val expiry: LocalDate,
        val balanceCents: Long,
    ) : VoucherCheck
}

fun checkVoucher(
    number: String,
    initialCents: Long?,
    expiry: LocalDate?,
    balanceCents: Long?,
    alreadySpentCents: Long,
): VoucherCheck {
    val digits = number.filterNot(Char::isWhitespace)
    val error = when {
        digits.isEmpty() -> VoucherError.NUMBER_MISSING
        digits.any { it !in '0'..'9' } -> VoucherError.NUMBER_NOT_DIGITS
        initialCents == null -> VoucherError.INITIAL_MISSING
        initialCents <= 0 -> VoucherError.INITIAL_NOT_POSITIVE
        initialCents < alreadySpentCents -> VoucherError.INITIAL_BELOW_SPENT
        expiry == null -> VoucherError.EXPIRY_MISSING
        balanceCents != null && balanceCents <= 0 -> VoucherError.BALANCE_NOT_POSITIVE
        balanceCents != null && balanceCents > initialCents -> VoucherError.BALANCE_ABOVE_INITIAL
        else -> return VoucherCheck.Accepted(digits, initialCents, expiry, balanceCents ?: initialCents)
    }
    return VoucherCheck.Refused(error)
}

fun passesLuhn(digits: String): Boolean {
    val sum = digits.reversed().mapIndexed { index, char ->
        val digit = char.digitToInt()
        if (index % 2 == 0) digit else (digit * 2).let { if (it > 9) it - 9 else it }
    }.sum()
    return sum % 10 == 0
}
