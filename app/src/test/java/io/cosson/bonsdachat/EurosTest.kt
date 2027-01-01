package io.cosson.bonsdachat

import org.junit.Assert.assertEquals
import org.junit.Test

class EurosTest {
    @Test
    fun `formats whole cents the French way`() {
        assertEquals("0,00\u00A0€", formatEuros(0))
        assertEquals("1\u202F234,05\u00A0€", formatEuros(123_405))
    }

    @Test
    fun `shows the sign of a change`() {
        assertEquals("\u221212,30\u00A0€", formatChange(-1230))
        assertEquals("+5,00\u00A0€", formatChange(500))
    }

    @Test
    fun `formats an amount for its field`() {
        assertEquals("0,08", formatForInput(8))
        assertEquals("1234,05", formatForInput(123_405))
    }
}
