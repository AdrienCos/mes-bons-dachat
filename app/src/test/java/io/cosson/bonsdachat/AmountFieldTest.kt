package io.cosson.bonsdachat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AmountFieldTest {
    /** The amount after each key, starting from [start]. */
    private fun type(vararg keys: String, start: Long? = null) =
        keys.asList().runningFold(start, ::typeDigits).drop(1)

    @Test
    fun `digits fill the amount from the right`() {
        assertEquals(listOf(8L, 87L, 873L, 8732L), type("8", "7", "3", "2"))
        assertEquals(listOf(1L, 100L, 10_000L), type("1", "00", "00"))
    }

    @Test
    fun `zeros do nothing in an empty field`() {
        assertEquals(listOf(null, null, 5L), type("0", "00", "5"))
    }

    @Test
    fun `deletes down to empty`() {
        assertEquals(87L, deleteDigit(873))
        assertEquals(8L, deleteDigit(87))
        assertNull(deleteDigit(8))
        assertNull(deleteDigit(null))
    }

    @Test
    fun `ignores digits beyond the maximum length`() {
        assertEquals(listOf(999_999L, 9_999_990L, 9_999_990L), type("00", "0", "1", start = 999_999))
    }

    @Test
    fun `edits an existing amount`() {
        assertEquals(1000L, deleteDigit(10_000))
        assertEquals(listOf(10_005L), type("5", start = 1000))
        assertNull(deleteDigit(0))
    }
}
