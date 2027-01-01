package io.cosson.bonsdachat

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.absoluteValue

fun formatEuros(cents: Long): String =
    NumberFormat.getCurrencyInstance(Locale.FRANCE).format(BigDecimal.valueOf(cents, 2))

/** With its sign, and a real minus: "−12,30 €" or "+5,00 €". */
fun formatChange(cents: Long): String = (if (cents < 0) "−" else "+") + formatEuros(cents.absoluteValue)

fun formatForInput(cents: Long): String =
    BigDecimal.valueOf(cents, 2).toPlainString().replace('.', ',')
