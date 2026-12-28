package io.cosson.bonsdachat

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BonsDatabaseTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun <T> withDatabase(block: suspend (VoucherDao) -> T): T {
        val database = BonsDatabase.open(context)
        return try {
            runBlocking { block(database.vouchers()) }
        } finally {
            database.close()
        }
    }

    @Test
    fun `vouchers survive closing and reopening the database`() {
        val today = LocalDate.of(2026, 6, 15)
        val voucher = Voucher(number = "0000000000000000018", initialCents = 5000, expiry = today.plusDays(90))
        withDatabase { it.add(voucher, spentCents = 1250, today = today) }

        val saved = withDatabase { it.all().first() }.single()
        assertEquals(voucher.copy(id = saved.voucher.id), saved.voucher)
        assertEquals(3750L, saved.balanceCents)
        assertEquals(today, saved.transactions.single().date)
    }

    @Test
    fun `correcting a voucher keeps its transactions and deleting it removes them`() {
        val today = LocalDate.of(2026, 6, 15)
        withDatabase { dao ->
            dao.add(Voucher(number = "0000000000000000018", initialCents = 5000, expiry = today), 1250, today)
            dao.update(dao.all().first().single().voucher.copy(initialCents = 6000))
            val corrected = dao.all().first().single()
            assertEquals(4750L, corrected.balanceCents)

            dao.delete(corrected.voucher)
            assertEquals(emptyList<VoucherWithTransactions>(), dao.all().first())
        }
    }

    @Test
    fun `undoing a transaction restores the exact balance`() {
        val today = LocalDate.of(2026, 6, 15)
        withDatabase { dao ->
            val id = dao.add(Voucher(number = "18", initialCents = 5000, expiry = today), spentCents = 1234, today)
            suspend fun saved() = dao.all().first().single()
            val before = saved()

            // A purchase, the whole balance, and a correction.
            for (spentCents in listOf(1L, 3766L, -1234L)) {
                val transactionId = dao.insert(VoucherTransaction(voucherId = id, spentCents = spentCents, date = today))
                assertEquals(3766 - spentCents, saved().balanceCents)

                dao.deleteTransaction(transactionId)
                assertEquals(before, saved())
            }
        }
    }
}
