package io.cosson.bonsdachat

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.delete
import androidx.compose.foundation.text.input.insert

/** As printed on the voucher: "0000 0000 0000 0000 018". */
fun groupDigits(number: String): String = number.chunked(4).joinToString(" ")

/** Shows a number as [groupDigits] does, without changing the text of the field. */
val GroupDigits = OutputTransformation {
    for (group in (length - 1) / 4 downTo 1) insert(group * 4, " ")
}

/** For a number pasted with its spaces. */
val RemoveSpaces = InputTransformation {
    for (index in length - 1 downTo 0) {
        if (charAt(index).isWhitespace()) delete(index, index + 1)
    }
}
