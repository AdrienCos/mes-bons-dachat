package io.cosson.bonsdachat

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

fun formatEuros(cents: Long): String =
    NumberFormat.getCurrencyInstance(Locale.FRANCE).format(BigDecimal.valueOf(cents, 2))

fun formatForInput(cents: Long): String =
    BigDecimal.valueOf(cents, 2).toPlainString().replace('.', ',')

private val amountPattern = Regex("-?[0-9]{1,9}([.,][0-9]{1,2})?")

/** Returns null when the text is not an amount. */
fun parseCents(text: String): Long? {
    val compact = text.filterNot(Char::isWhitespace)
    if (!amountPattern.matches(compact)) return null
    return compact.replace(',', '.').toBigDecimal().movePointRight(2).longValueExact()
}
