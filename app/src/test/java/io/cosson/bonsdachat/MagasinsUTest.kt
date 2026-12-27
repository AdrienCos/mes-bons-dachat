package io.cosson.bonsdachat

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

private const val NUMBER = "0000000000000000018"
private const val OTHER_NUMBER = "0000000000000000026"
private const val CONDITIONS = "Bon valable dans les magasins participants,\nen une ou plusieurs fois."

class MagasinsUTest {
    private val complete = VoucherReading(NUMBER, 10000, LocalDate.of(2027, 6, 15))

    private fun read(
        amount: String = "100.00 €",
        expiry: String = "15/06/2027",
        printed: String = NUMBER,
        barcodes: Set<String> = setOf(NUMBER),
    ) = readMagasinsU(PdfPage(listOf(CONDITIONS, amount, expiry, printed).joinToString("\n"), barcodes))

    @Test
    fun `reads all fields after the conditions`() {
        assertEquals(complete, read())
    }

    @Test
    fun `leaves out each missing field`() {
        assertEquals(complete.copy(number = null), read(printed = "", barcodes = emptySet()))
        assertEquals(complete.copy(initialCents = null), read(amount = ""))
        assertEquals(complete.copy(expiry = null), read(expiry = ""))
        assertEquals(VoucherReading(), readMagasinsU(PdfPage("", emptySet())))
    }

    @Test
    fun `leaves out a field with two candidates`() {
        assertEquals(complete.copy(initialCents = null), read(amount = "100.00 €\n50.00 €"))
        assertEquals(complete.copy(expiry = null), read(expiry = "15/06/2027\n16/06/2027"))
        assertEquals(
            complete.copy(number = null),
            read(printed = "$NUMBER\n$OTHER_NUMBER", barcodes = emptySet()),
        )
    }

    @Test
    fun `accepts the same value printed twice`() {
        assertEquals(complete, read(amount = "100.00 €\n100,00 €", printed = "$NUMBER\n$NUMBER"))
    }

    @Test
    fun `reads amounts with a dot, a comma and thousands`() {
        mapOf(
            "12.34 €" to 1234L,
            "12,34€" to 1234L,
            "1000.00 €" to 100000L,
            "1 000,00 €" to 100000L,
            "1\u202F000,00\u00A0€" to 100000L,
            "1,000.00 €" to 100000L,
            "1.000,00 €" to 100000L,
            "100 €" to null,
            "100.00" to null,
        ).forEach { (text, cents) -> assertEquals(text, cents, read(amount = text).initialCents) }
    }

    @Test
    fun `does not mix the amount with the date or number before it`() {
        assertEquals(10000L, read(amount = "$NUMBER 100.00 €").initialCents)
        assertEquals(10000L, read(amount = "15/06/2027 100.00 €").initialCents)
    }

    @Test
    fun `leaves out an impossible date`() {
        assertEquals(complete.copy(expiry = null), read(expiry = "31/02/2027"))
    }

    @Test
    fun `uses the barcode or the printed number when the other is missing`() {
        assertEquals(complete, read(printed = ""))
        assertEquals(complete, read(barcodes = emptySet()))
    }

    @Test
    fun `reports a barcode that differs from the printed number`() {
        val differ = complete.copy(number = null, problem = ReadingProblem.NUMBERS_DIFFER)
        assertEquals(differ, read(barcodes = setOf(OTHER_NUMBER)))
        assertEquals(differ, read(barcodes = setOf("12345")))
    }

    @Test
    fun `ignores a barcode that is not a voucher number`() {
        assertEquals(complete.copy(number = null), read(printed = "", barcodes = setOf("12345")))
    }
}
