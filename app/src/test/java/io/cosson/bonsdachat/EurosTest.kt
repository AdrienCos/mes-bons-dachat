package io.cosson.bonsdachat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EurosTest {
    @Test
    fun `formats whole cents the French way`() {
        assertEquals("0,00\u00A0€", formatEuros(0))
        assertEquals("1\u202F234,05\u00A0€", formatEuros(123_405))
    }

    @Test
    fun `reads amounts with a comma, a dot or spaces`() {
        assertEquals(1250L, parseCents("12,5"))
        assertEquals(1250L, parseCents("12.50"))
        assertEquals(100_000L, parseCents("1 000,00"))
        assertEquals(100_000L, parseCents("1\u202F000,00"))
        assertEquals(5000L, parseCents(" 50 "))
        assertEquals(-500L, parseCents("-5"))
    }

    @Test
    fun `rejects text that is not an amount`() {
        listOf("", "abc", "12,", "12,345", "1.000,00", "12,5,0", "9999999999").forEach {
            assertNull(it, parseCents(it))
        }
    }

    @Test
    fun `an amount shown in the form can be read back`() {
        assertEquals("1234,05", formatForInput(123_405))
        assertEquals(123_405L, parseCents(formatForInput(123_405)))
    }
}
