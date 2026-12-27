package io.cosson.bonsdachat

import androidx.annotation.Keep
import java.time.LocalDate

private val numberPattern = Regex("(?<![0-9])[0-9]{19}(?![0-9])")
private val datePattern = Regex("(?<![0-9])[0-9]{2}/[0-9]{2}/[0-9]{4}(?![0-9])")

// Always with cents. Thousands may be separated by a dot, a comma or a (non-breaking) space.
private val amountPattern =
    Regex("(?<![0-9.,])([0-9]{1,3}([ \u00A0\u202F.,][0-9]{3})+|[0-9]+)[.,][0-9]{2}(?=[ \u00A0\u202F]?€)")

@Keep
enum class ReadingProblem { CANNOT_OPEN, NUMBERS_DIFFER }

/** What a PDF says about a voucher. A field is null when it is missing or has several candidates. */
data class VoucherReading(
    val number: String? = null,
    val initialCents: Long? = null,
    val expiry: LocalDate? = null,
    val problem: ReadingProblem? = null,
)

fun readMagasinsU(page: PdfPage): VoucherReading {
    val printed = page.findAll(numberPattern)
    val number = (printed + page.code128).singleOrNull()?.takeIf(numberPattern::matches)
    val amounts = page.findAll(amountPattern).map { amount -> amount.filter(Char::isDigit).toLongOrNull() }
    return VoucherReading(
        number = number,
        initialCents = amounts.distinct().singleOrNull(),
        expiry = page.findAll(datePattern).singleOrNull()?.let(::parseDate),
        problem = ReadingProblem.NUMBERS_DIFFER.takeIf {
            number == null && printed.isNotEmpty() && page.code128.isNotEmpty()
        },
    )
}

private fun PdfPage.findAll(pattern: Regex): Set<String> =
    pattern.findAll(text).mapTo(mutableSetOf()) { it.value }
