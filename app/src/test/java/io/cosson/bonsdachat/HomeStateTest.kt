package io.cosson.bonsdachat

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeStateTest {
    private val today = LocalDate.of(2026, 6, 15)

    private fun voucher(id: Long, expiry: LocalDate, initial: Long = 5000, vararg spent: Long) =
        VoucherWithTransactions(
            Voucher(id = id, number = "0000000000000000018", initialCents = initial, expiry = expiry),
            spent.map { VoucherTransaction(voucherId = id, spentCents = it, date = today) },
        )

    @Test
    fun `the balance is the initial amount minus the transactions`() {
        assertEquals(5000L, voucher(1, today).balanceCents)
        assertEquals(1250L, voucher(1, today, 5000, 3000, 750).balanceCents)
    }

    @Test
    fun `orders by expiry date, then smallest balance`() {
        val state = homeState(
            listOf(
                voucher(1, today.plusDays(90)),
                voucher(2, today.plusDays(60), 5000),
                voucher(3, today.plusDays(60), 5000, 4000),
                voucher(4, today.minusDays(1)),
                voucher(5, today.minusDays(9)),
            ),
            today,
        )
        assertEquals(3L, state.next?.voucher?.id)
        assertEquals(listOf(2L, 1L), state.others.map { it.voucher.id })
        assertEquals(listOf(5L, 4L), state.expired.map { it.voucher.id })
    }

    @Test
    fun `expired and empty vouchers do not count in the total`() {
        val state = homeState(
            listOf(
                voucher(1, today, 5000, 1000),
                voucher(2, today.plusDays(1), 2000),
                voucher(3, today.minusDays(1), 10_000),
                voucher(4, today.plusDays(1), 3000, 3000),
            ),
            today,
        )
        assertEquals(6000L, state.totalCents)
        assertEquals(1, state.emptyCount)
        assertEquals(listOf(2L), state.others.map { it.voucher.id })
    }

    @Test
    fun `reminds of the most recently shown voucher that is not empty`() {
        fun VoucherWithTransactions.shown(daysAgo: Long) =
            copy(voucher = voucher.copy(shownOn = today.minusDays(daysAgo)))

        val never = voucher(1, today)
        val lastWeek = voucher(2, today).shown(7)
        val expiredYesterday = voucher(3, today.minusDays(1)).shown(1)
        val emptyToday = voucher(4, today, 5000, 5000).shown(0)

        fun reminder(vararg vouchers: VoucherWithTransactions) = homeState(vouchers.toList(), today).reminder
        assertEquals(expiredYesterday, reminder(never, lastWeek, expiredYesterday, emptyToday))
        assertEquals(lastWeek, reminder(never, lastWeek, emptyToday))
        assertNull(reminder(never, emptyToday))
    }

    @Test
    fun `an expired voucher is never the next one`() {
        assertNull(homeState(listOf(voucher(1, today.minusDays(1))), today).next)
    }

    @Test
    fun `a voucher is valid on its last day and expired the day after`() {
        val voucher = voucher(1, today).voucher
        assertFalse(voucher.isExpired(today))
        assertTrue(voucher.expiresSoon(today))
        assertTrue(voucher.isExpired(today.plusDays(1)))
        assertFalse(voucher.expiresSoon(today.plusDays(1)))
    }

    @Test
    fun `the date is highlighted during the last 30 days, last day included`() {
        assertTrue(voucher(1, today.plusDays(29)).voucher.expiresSoon(today))
        assertFalse(voucher(1, today.plusDays(30)).voucher.expiresSoon(today))
    }

    @Test
    fun `the archive holds the empty vouchers, last used first`() {
        fun used(id: Long, spentCents: Long, transactionId: Long) = voucher(id, today).copy(
            transactions = listOf(VoucherTransaction(transactionId, voucherId = id, spentCents = spentCents, date = today)),
        )
        val vouchers = listOf(
            used(1, 5000, transactionId = 7),
            used(2, 4999, transactionId = 8),
            used(3, 5000, transactionId = 9),
            voucher(4, today.minusDays(1), 5000, 6000, -1000),
            voucher(5, today),
        )
        assertEquals(listOf(3L, 1L, 4L), emptyVouchers(vouchers).map { it.voucher.id })
        assertEquals(emptyList<VoucherWithTransactions>(), emptyVouchers(emptyList()))
    }

    @Test
    fun `the history starts with the most recent transaction`() {
        fun transaction(id: Long, date: LocalDate) = VoucherTransaction(id, voucherId = 1, spentCents = 1, date = date)
        val item = voucher(1, today).copy(
            transactions = listOf(
                transaction(1, today.minusDays(1)),
                transaction(2, today),
                transaction(3, today),
                transaction(4, today.minusDays(2)),
            ),
        )
        assertEquals(listOf(3L, 2L, 1L, 4L), item.history.map { it.id })
    }
}
