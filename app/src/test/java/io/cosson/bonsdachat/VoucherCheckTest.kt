package io.cosson.bonsdachat

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoucherCheckTest {
    private val expiry = LocalDate.of(2027, 1, 31)

    private fun check(
        number: String = "0000000000000000018",
        initial: String = "50",
        expiry: LocalDate? = this.expiry,
        balance: String = "",
        alreadySpentCents: Long = 0,
    ) = checkVoucher(number, initial, expiry, balance, alreadySpentCents)

    @Test
    fun `accepts a valid voucher`() {
        assertEquals(VoucherCheck.Accepted("0000000000000000018", 5000, expiry, 5000), check())
        assertEquals(
            VoucherCheck.Accepted("0000000000000000018", 5000, expiry, 1250),
            check(number = "0000 0000 0000 0000 018", balance = "12,5"),
        )
        assertEquals(
            VoucherCheck.Accepted("0000000000000000018", 5000, expiry, 5000),
            check(balance = "50", alreadySpentCents = 5000),
        )
    }

    @Test
    fun `says why a voucher is refused`() {
        mapOf(
            check(number = " ") to VoucherError.NUMBER_MISSING,
            check(number = "12a") to VoucherError.NUMBER_NOT_DIGITS,
            check(initial = "") to VoucherError.INITIAL_MISSING,
            check(initial = "abc") to VoucherError.INITIAL_UNREADABLE,
            check(initial = "0") to VoucherError.INITIAL_NOT_POSITIVE,
            check(initial = "-5") to VoucherError.INITIAL_NOT_POSITIVE,
            check(alreadySpentCents = 5001) to VoucherError.INITIAL_BELOW_SPENT,
            check(expiry = null) to VoucherError.EXPIRY_MISSING,
            check(balance = "abc") to VoucherError.BALANCE_UNREADABLE,
            check(balance = "0") to VoucherError.BALANCE_NOT_POSITIVE,
            check(balance = "50,01") to VoucherError.BALANCE_ABOVE_INITIAL,
        ).forEach { (check, error) -> assertEquals(VoucherCheck.Refused(error), check) }
    }

    @Test
    fun `checks the Luhn key`() {
        assertTrue(passesLuhn("0000000000000000018"))
        assertFalse(passesLuhn("0000000000000000019"))
    }
}
