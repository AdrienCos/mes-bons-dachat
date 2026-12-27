package io.cosson.bonsdachat

import com.google.zxing.common.BitArray
import com.google.zxing.oned.Code128Reader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BarcodeTest {
    private fun decode(modules: BooleanArray): String {
        val quietZone = 10
        val row = BitArray(modules.size + 2 * quietZone)
        modules.forEachIndexed { index, black -> if (black) row.set(quietZone + index) }
        return Code128Reader().decodeRow(0, row, null).text
    }

    @Test
    fun `the barcode holds exactly the number`() {
        listOf("0000000000000000018", "00000000000000000018", "7", "42", "123", "9".repeat(80)).forEach {
            assertEquals(it, decode(encodeCode128(it)!!))
        }
    }

    @Test
    fun `a number too long for Code 128 gives no barcode`() {
        assertNull(encodeCode128("9".repeat(81)))
    }
}
