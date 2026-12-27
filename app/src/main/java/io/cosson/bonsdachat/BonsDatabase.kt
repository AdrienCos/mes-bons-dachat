package io.cosson.bonsdachat

import android.content.Context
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

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransaction(id: Long)

    /** Returns the id of the added transaction: deleting it undoes the mark. */
    suspend fun markEmpty(item: VoucherWithTransactions, today: LocalDate): Long =
        insert(VoucherTransaction(voucherId = item.voucher.id, spentCents = item.balanceCents, date = today))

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

@Database(entities = [Voucher::class, VoucherTransaction::class], version = 1)
@ColumnTypeConverters(Converters::class)
abstract class BonsDatabase : RoomDatabase() {
    abstract fun vouchers(): VoucherDao

    companion object {
        // Never add a destructive migration fallback: the vouchers exist nowhere else.
        fun open(context: Context): BonsDatabase =
            Room.databaseBuilder<BonsDatabase>(context, "bons.db")
                .setDriver(AndroidSQLiteDriver())
                .build()
    }
}
