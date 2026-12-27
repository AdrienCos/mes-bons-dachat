package io.cosson.bonsdachat

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

fun formatEuros(cents: Long): String =
    NumberFormat.getCurrencyInstance(Locale.FRANCE).format(BigDecimal.valueOf(cents, 2))

fun formatForInput(cents: Long): String =
    BigDecimal.valueOf(cents, 2).toPlainString().replace('.', ',')
