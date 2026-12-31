package io.cosson.bonsdachat

import android.content.res.Resources
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.time.temporal.ChronoUnit

private val frenchDate = DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT)

fun formatDate(date: LocalDate): String = date.format(frenchDate)

/** Returns null when the date does not exist, such as 31/02/2027. */
fun parseDate(text: String): LocalDate? =
    try {
        LocalDate.parse(text, frenchDate)
    } catch (_: DateTimeParseException) {
        null
    }

fun Voucher.expiryText(today: LocalDate, resources: Resources): String = when {
    isExpired(today) -> resources.getString(R.string.expired_on, formatDate(expiry))
    expiresSoon(today) ->
        resources.getString(R.string.expires_soon, resources.daysLeft(today, expiry), formatDate(expiry))
    else -> resources.getString(R.string.expires_on, formatDate(expiry))
}

private fun Resources.daysLeft(today: LocalDate, expiry: LocalDate): String =
    when (val days = ChronoUnit.DAYS.between(today, expiry)) {
        0L -> getString(R.string.expires_today)
        1L -> getString(R.string.expires_tomorrow)
        else -> getString(R.string.expires_in_days, days)
    }
