package io.cosson.bonsdachat

import android.content.Context
import androidx.room3.AutoMigration
import androidx.room3.ColumnTypeConverter
import androidx.room3.ColumnTypeConverters
import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.Transaction
import androidx.room3.Update
import androidx.sqlite.driver.AndroidSQLiteDriver
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

@Dao
interface VoucherDao {
    @Transaction
    @Query("SELECT * FROM vouchers")
    fun all(): Flow<List<VoucherWithTransactions>>

    @Insert
    suspend fun insert(voucher: Voucher): Long

    @Insert
    suspend fun insert(transaction: VoucherTransaction): Long

    @Update
    suspend fun update(voucher: Voucher)

    @Delete
    suspend fun delete(voucher: Voucher)

    @Update
    suspend fun update(transaction: VoucherTransaction)

    @Delete
    suspend fun delete(transaction: VoucherTransaction)

    @Query("DELETE FROM transactions WHERE id = :id AND spentCents = :spentCents")
    suspend fun deleteUnchanged(id: Long, spentCents: Long): Int

    @Query("UPDATE vouchers SET shownOn = :date WHERE id = :id")
    suspend fun setShownOn(id: Long, date: LocalDate?)

    // A barcode shown again since the purchase has a newer date, which stays.
    @Query("UPDATE vouchers SET shownOn = :date WHERE id = :id AND shownOn IS NULL")
    suspend fun restoreShownOn(id: Long, date: LocalDate?)

    @Transaction
    suspend fun spend(transaction: VoucherTransaction): Long {
        setShownOn(transaction.voucherId, null)
        return insert(transaction)
    }

    /** [voucher] is as it was before the transaction. Does nothing if the history changed the transaction since. */
    @Transaction
    suspend fun undo(transaction: VoucherTransaction, voucher: Voucher) {
        if (deleteUnchanged(transaction.id, transaction.spentCents) > 0) restoreShownOn(voucher.id, voucher.shownOn)
    }

    @Transaction
    suspend fun add(voucher: Voucher, spentCents: Long, today: LocalDate): Long {
        val id = insert(voucher)
        if (spentCents > 0) {
            insert(VoucherTransaction(voucherId = id, spentCents = spentCents, date = today))
        }
        return id
    }
}

class Converters {
    @ColumnTypeConverter
    fun dateToText(date: LocalDate): String = date.toString()

    @ColumnTypeConverter
    fun textToDate(text: String): LocalDate = LocalDate.parse(text)
}

@Database(
    entities = [Voucher::class, VoucherTransaction::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
@ColumnTypeConverters(Converters::class)
abstract class BonsDatabase : RoomDatabase() {
    abstract fun vouchers(): VoucherDao

    companion object {
        // Never add a destructive migration fallback: the next backup would copy the loss.
        fun open(context: Context): BonsDatabase =
            Room.databaseBuilder<BonsDatabase>(context, "bons.db")
                .setDriver(AndroidSQLiteDriver())
                .build()
    }
}
