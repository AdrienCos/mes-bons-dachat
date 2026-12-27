package io.cosson.bonsdachat

import org.junit.Assert.assertEquals
import org.junit.Test

class EurosTest {
    @Test
    fun `formats whole cents the French way`() {
        assertEquals("0,00\u00A0€", formatEuros(0))
        assertEquals("1\u202F234,05\u00A0€", formatEuros(123_405))
    }
}
