package io.cosson.bonsdachat

import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import androidx.room3.Relation
import java.time.LocalDate

enum class Shop { MAGASINS_U }

enum class BarcodeType { CODE_128 }

@Entity(tableName = "vouchers")
data class Voucher(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val shop: Shop = Shop.MAGASINS_U,
    val number: String,
    val barcodeType: BarcodeType = BarcodeType.CODE_128,
    val initialCents: Long,
    val expiry: LocalDate,
    /** The last day its barcode was shown, until what was spent is known. */
    val shownOn: LocalDate? = null,
) {
    // The printed date is the last valid day.
    fun isExpired(today: LocalDate) = today > expiry

    fun expiresSoon(today: LocalDate) = !isExpired(today) && today > expiry.minusDays(30)
}

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = Voucher::class,
            parentColumns = ["id"],
            childColumns = ["voucherId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("voucherId")],
)
data class VoucherTransaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val voucherId: Long,
    val spentCents: Long,
    val date: LocalDate,
) {
    val isCorrection get() = spentCents < 0
}

data class VoucherWithTransactions(
    @Embedded val voucher: Voucher,
    @Relation(parentColumns = ["id"], entityColumns = ["voucherId"])
    val transactions: List<VoucherTransaction>,
) {
    val spentCents get() = transactions.sumOf { it.spentCents }
    val balanceCents get() = voucher.initialCents - spentCents

    /** The transactions, most recent first. */
    val history
        get() = transactions.sortedWith(compareByDescending(VoucherTransaction::date).thenByDescending { it.id })

    /** The [history], each transaction with the balance it left. */
    val historyWithBalances
        get() = history.zip(history.runningFold(balanceCents) { balance, next -> balance + next.spentCents })
}
