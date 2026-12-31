package io.cosson.bonsdachat

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HistoryCheckTest {
    private val today = LocalDate.of(2026, 6, 15)

    /** A voucher of 100,00 €. */
    private fun voucher(vararg spent: Long) = VoucherWithTransactions(
        Voucher(id = 1, number = "0000000000000000018", initialCents = 10_000, expiry = today),
        spent.mapIndexed { index, cents ->
            VoucherTransaction(id = index + 1L, voucherId = 1, spentCents = cents, date = today)
        },
    )

    private fun VoucherWithTransactions.newAmount(typedCents: Long?) =
        checkNewAmount(this, transactions.first(), typedCents)

    @Test
    fun `a purchase can take what is left, but not more`() {
        val item = voucher(3000, 5000)
        assertNull(item.newAmount(1))
        assertNull(item.newAmount(3000))
        assertNull(item.newAmount(5000))
        assertEquals(HistoryError.BALANCE_BELOW_ZERO, item.newAmount(5001))
        assertEquals(HistoryError.SPENT_ZERO, item.newAmount(0))
        assertEquals(HistoryError.SPENT_MISSING, item.newAmount(null))
    }

    @Test
    fun `with a correction, the balance cannot go above the initial amount`() {
        val item = voucher(3000, -2000)
        assertNull(item.newAmount(2000))
        assertEquals(HistoryError.BALANCE_ABOVE_INITIAL, item.newAmount(1999))
        assertNull(item.newAmount(12_000))
        assertEquals(HistoryError.BALANCE_BELOW_ZERO, item.newAmount(12_001))
    }

    @Test
    fun `a purchase can be deleted unless a correction depends on it`() {
        fun VoucherWithTransactions.deletePurchase() = checkDeletion(this, transactions.first())
        assertNull(voucher(10_000).deletePurchase())
        assertNull(voucher(3000, 2000, -2000).deletePurchase())
        assertEquals(HistoryError.BALANCE_ABOVE_INITIAL, voucher(3000, 1999, -2000).deletePurchase())
    }

    @Test
    fun `a correction can be deleted unless its amount was spent since`() {
        fun VoucherWithTransactions.deleteCorrection() = checkDeletion(this, transactions.single { it.isCorrection })
        assertNull(voucher(3000, -2000).deleteCorrection())
        assertNull(voucher(3000, -2000, 7000).deleteCorrection())
        assertEquals(HistoryError.BALANCE_BELOW_ZERO, voucher(3000, -2000, 7001).deleteCorrection())
    }

    @Test
    fun `a correction can change, but the balance stays between zero and the initial amount`() {
        val item = voucher(-2000, 9000)
        assertNull(item.newAmount(-1))
        assertNull(item.newAmount(-9000))
        assertEquals(HistoryError.BALANCE_ABOVE_INITIAL, item.newAmount(-9001))
        val spentSince = voucher(-2000, 3000, 8500)
        assertNull(spentSince.newAmount(-1500))
        assertEquals(HistoryError.BALANCE_BELOW_ZERO, spentSince.newAmount(-1499))
    }

    @Test
    fun `gives the balance after each transaction, most recent first`() {
        assertEquals(
            listOf(4L to 5055L, 3L to 6285L, 2L to 5785L, 1L to 7660L),
            voucher(2340, 1875, -500, 1230).historyWithBalances.map { (transaction, balance) -> transaction.id to balance },
        )
    }

    @Test
    fun `the balance after a change`() {
        val item = voucher(3000, 5000)
        assertEquals(4000L, item.balanceWith(item.transactions.first(), 1000))
        assertEquals(5000L, item.balanceWith(item.transactions.first(), 0))
    }
}
