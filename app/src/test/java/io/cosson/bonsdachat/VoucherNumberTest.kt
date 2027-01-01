package io.cosson.bonsdachat

import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldState
import org.junit.Assert.assertEquals
import org.junit.Test

class VoucherNumberTest {
    private fun edited(text: String, edit: TextFieldBuffer.() -> Unit) =
        TextFieldState(text).apply { edit(edit) }.text.toString()

    @Test
    fun `groups the digits by four`() {
        mapOf(
            "" to "",
            "1234" to "1234",
            "12345" to "1234 5",
            "12345678" to "1234 5678",
            "0000000000000000018" to "0000 0000 0000 0000 018",
        ).forEach { (number, grouped) ->
            assertEquals(grouped, groupDigits(number))
            assertEquals(grouped, edited(number) { with(GroupDigits) { transformOutput() } })
        }
    }

    @Test
    fun `removes the spaces of a pasted number`() {
        assertEquals("0000000018", edited(" 0000 0000\u00A018\n") { with(RemoveSpaces) { transformInput() } })
    }
}
