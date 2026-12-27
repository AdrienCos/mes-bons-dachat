package io.cosson.bonsdachat

import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val frenchDate = DateTimeFormatter.ofPattern("dd/MM/uuuu")

fun formatDate(date: LocalDate): String = date.format(frenchDate)
