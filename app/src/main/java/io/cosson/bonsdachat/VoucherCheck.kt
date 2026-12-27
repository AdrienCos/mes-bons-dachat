package io.cosson.bonsdachat

import androidx.annotation.StringRes
import java.time.LocalDate

enum class VoucherError(@StringRes val message: Int) {
    NUMBER_MISSING(R.string.error_number_missing),
    NUMBER_NOT_DIGITS(R.string.error_number_not_digits),
    INITIAL_MISSING(R.string.error_initial_missing),
    INITIAL_UNREADABLE(R.string.error_initial_unreadable),
    INITIAL_NOT_POSITIVE(R.string.error_initial_not_positive),
    INITIAL_BELOW_SPENT(R.string.error_initial_below_spent),
    EXPIRY_MISSING(R.string.error_expiry_missing),
    BALANCE_UNREADABLE(R.string.error_balance_unreadable),
    BALANCE_NOT_POSITIVE(R.string.error_balance_not_positive),
    BALANCE_ABOVE_INITIAL(R.string.error_balance_above_initial),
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
    initial: String,
    expiry: LocalDate?,
    balance: String,
    alreadySpentCents: Long,
): VoucherCheck {
    val digits = number.filterNot(Char::isWhitespace)
    val initialCents = parseCents(initial)
    val balanceCents = if (balance.isBlank()) initialCents else parseCents(balance)
    val error = when {
        digits.isEmpty() -> VoucherError.NUMBER_MISSING
        digits.any { it !in '0'..'9' } -> VoucherError.NUMBER_NOT_DIGITS
        initial.isBlank() -> VoucherError.INITIAL_MISSING
        initialCents == null -> VoucherError.INITIAL_UNREADABLE
        initialCents <= 0 -> VoucherError.INITIAL_NOT_POSITIVE
        initialCents < alreadySpentCents -> VoucherError.INITIAL_BELOW_SPENT
        expiry == null -> VoucherError.EXPIRY_MISSING
        balanceCents == null -> VoucherError.BALANCE_UNREADABLE
        balanceCents <= 0 -> VoucherError.BALANCE_NOT_POSITIVE
        balanceCents > initialCents -> VoucherError.BALANCE_ABOVE_INITIAL
        else -> return VoucherCheck.Accepted(digits, initialCents, expiry, balanceCents)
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
