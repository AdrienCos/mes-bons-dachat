package io.cosson.bonsdachat

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle

private val frenchDate = DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT)

fun formatDate(date: LocalDate): String = date.format(frenchDate)

/** Returns null when the date does not exist, such as 31/02/2027. */
fun parseDate(text: String): LocalDate? =
    try {
        LocalDate.parse(text, frenchDate)
    } catch (_: DateTimeParseException) {
        null
    }
