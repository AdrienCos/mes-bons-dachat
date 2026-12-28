package io.cosson.bonsdachat

import org.junit.Assert.assertEquals
import org.junit.Test

class PurchaseCheckTest {
    /** A voucher of 100,00 € with 62,68 € left. */
    private fun check(mode: PurchaseMode, typedCents: Long?) =
        checkPurchase(mode, typedCents, balanceCents = 6268, initialCents = 10_000)

    @Test
    fun `checks a new balance`() {
        mapOf(
            null to PurchaseCheck.Refused(PurchaseError.NEW_BALANCE_MISSING),
            0L to PurchaseCheck.EmptiesVoucher(6268),
            1L to PurchaseCheck.Purchase(6267),
            6267L to PurchaseCheck.Purchase(1),
            6268L to PurchaseCheck.Refused(PurchaseError.NEW_BALANCE_UNCHANGED),
            6269L to PurchaseCheck.Correction(-1),
            9999L to PurchaseCheck.Correction(-3731),
            10_000L to PurchaseCheck.Correction(-3732),
            10_001L to PurchaseCheck.Refused(PurchaseError.NEW_BALANCE_ABOVE_INITIAL),
        ).forEach { (typed, expected) -> assertEquals(expected, check(PurchaseMode.NEW_BALANCE, typed)) }
    }

    @Test
    fun `checks an amount spent`() {
        mapOf(
            null to PurchaseCheck.Refused(PurchaseError.SPENT_MISSING),
            0L to PurchaseCheck.Refused(PurchaseError.SPENT_ZERO),
            1L to PurchaseCheck.Purchase(1),
            6267L to PurchaseCheck.Purchase(6267),
            6268L to PurchaseCheck.EmptiesVoucher(6268),
            6269L to PurchaseCheck.Refused(PurchaseError.SPENT_ABOVE_BALANCE),
            10_000L to PurchaseCheck.Refused(PurchaseError.SPENT_ABOVE_BALANCE),
        ).forEach { (typed, expected) -> assertEquals(expected, check(PurchaseMode.SPENT, typed)) }
    }

    @Test
    fun `an unused voucher cannot be corrected upwards`() {
        fun check(typedCents: Long) =
            checkPurchase(PurchaseMode.NEW_BALANCE, typedCents, balanceCents = 5000, initialCents = 5000)
        assertEquals(PurchaseCheck.Purchase(1), check(4999))
        assertEquals(PurchaseCheck.Refused(PurchaseError.NEW_BALANCE_UNCHANGED), check(5000))
        assertEquals(PurchaseCheck.Refused(PurchaseError.NEW_BALANCE_ABOVE_INITIAL), check(5001))
    }
}
