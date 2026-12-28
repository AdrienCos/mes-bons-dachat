package io.cosson.bonsdachat

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    fun `updating from version 1 keeps every value and gives no reminder`() {
        val schema = JSONObject(File("schemas/io.cosson.bonsdachat.BonsDatabase/1.json").readText())
            .getJSONObject("database")
        fun JSONArray.objects() = (0 until length()).map(::getJSONObject)
        context.openOrCreateDatabase("bons.db", Context.MODE_PRIVATE, null).use { old ->
            schema.getJSONArray("entities").objects().forEach { table ->
                (listOf(table) + table.optJSONArray("indices")?.objects().orEmpty()).forEach {
                    old.execSQL(it.getString("createSql").replace("\${TABLE_NAME}", table.getString("tableName")))
                }
            }
            val setup = schema.getJSONArray("setupQueries")
            (0 until setup.length()).forEach { old.execSQL(setup.getString(it)) }
            old.execSQL("INSERT INTO vouchers VALUES (3, 'MAGASINS_U', '0000000000000000018', 'CODE_128', 5000, '2027-06-15')")
            old.execSQL("INSERT INTO vouchers VALUES (7, 'MAGASINS_U', '0000000000000000026', 'CODE_128', 2000, '2026-01-31')")
            old.execSQL("INSERT INTO transactions VALUES (4, 3, 1250, '2026-06-01'), (9, 3, -50, '2026-06-02')")
            old.version = 1
        }

        val expected = listOf(
            VoucherWithTransactions(
                Voucher(3, number = "0000000000000000018", initialCents = 5000, expiry = LocalDate.of(2027, 6, 15)),
                listOf(
                    VoucherTransaction(4, voucherId = 3, spentCents = 1250, date = LocalDate.of(2026, 6, 1)),
                    VoucherTransaction(9, voucherId = 3, spentCents = -50, date = LocalDate.of(2026, 6, 2)),
                ),
            ),
            VoucherWithTransactions(
                Voucher(7, number = "0000000000000000026", initialCents = 2000, expiry = LocalDate.of(2026, 1, 31)),
                emptyList(),
            ),
        )
        assertEquals(expected, withDatabase { it.all().first() })
    }

    @Test
    fun `correcting a voucher keeps its transactions and deleting it removes them`() {
        val today = LocalDate.of(2026, 6, 15)
        withDatabase { dao ->
            dao.add(Voucher(number = "0000000000000000018", initialCents = 5000, expiry = today, shownOn = today), 1250, today)
            dao.update(dao.all().first().single().voucher.copy(initialCents = 6000))
            val corrected = dao.all().first().single()
            assertEquals(4750L, corrected.balanceCents)
            assertEquals(today, corrected.voucher.shownOn)

            dao.delete(corrected.voucher)
            assertEquals(emptyList<VoucherWithTransactions>(), dao.all().first())
        }
    }

    @Test
    fun `a transaction clears the reminder and undoing it restores both`() {
        val today = LocalDate.of(2026, 6, 15)
        withDatabase { dao ->
            val voucher = Voucher(number = "18", initialCents = 5000, expiry = today, shownOn = today.minusDays(1))
            val id = dao.add(voucher, spentCents = 1234, today)
            suspend fun saved() = dao.all().first().single()
            val before = saved()

            // A purchase, the whole balance, and a correction.
            for (spentCents in listOf(1L, 3766L, -1234L)) {
                val transaction = dao.save(VoucherTransaction(voucherId = id, spentCents = spentCents, date = today))
                assertEquals(3766 - spentCents, saved().balanceCents)
                assertNull(saved().voucher.shownOn)

                dao.undo(transaction, before.voucher)
                assertEquals(before, saved())
            }

            val transaction = dao.save(VoucherTransaction(voucherId = id, spentCents = 1, date = today))
            dao.setShownOn(id, today)
            dao.undo(transaction, before.voucher)
            assertEquals(today, saved().voucher.shownOn)
        }
    }

    @Test
    fun `editing and deleting a transaction change the balance and keep the reminder`() {
        val today = LocalDate.of(2026, 6, 15)
        withDatabase { dao ->
            val id = dao.add(Voucher(number = "18", initialCents = 5000, expiry = today), spentCents = 1234, today)
            val emptied = dao.save(VoucherTransaction(voucherId = id, spentCents = 3766, date = today))
            dao.setShownOn(id, today)
            suspend fun saved() = dao.all().first().single()
            assertEquals(listOf(id), emptyVouchers(listOf(saved())).map { it.voucher.id })

            dao.update(emptied.copy(spentCents = 1000))
            assertEquals(2766L, saved().balanceCents)
            dao.delete(emptied)
            assertEquals(3766L, saved().balanceCents)
            assertEquals(emptyList<VoucherWithTransactions>(), emptyVouchers(listOf(saved())))
            assertEquals(today, saved().voucher.shownOn)
        }
    }

    @Test
    fun `undoing a transaction that was edited or deleted since changes nothing`() {
        val today = LocalDate.of(2026, 6, 15)
        withDatabase { dao ->
            dao.add(Voucher(number = "18", initialCents = 5000, expiry = today, shownOn = today), spentCents = 0, today)
            suspend fun saved() = dao.all().first().single()
            val before = saved().voucher
            val transaction = dao.save(VoucherTransaction(voucherId = before.id, spentCents = 5000, date = today))

            dao.update(transaction.copy(spentCents = 1000))
            dao.undo(transaction, before)
            assertEquals(4000L, saved().balanceCents)
            assertNull(saved().voucher.shownOn)

            dao.delete(transaction)
            dao.undo(transaction, before)
            assertEquals(5000L, saved().balanceCents)
            assertNull(saved().voucher.shownOn)
        }
    }

    private suspend fun VoucherDao.save(transaction: VoucherTransaction) = transaction.copy(id = spend(transaction))
}
