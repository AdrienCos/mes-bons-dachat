package io.cosson.bonsdachat

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "fr-rFR")
class DatesTest {
    @Test
    fun `counts the days left during the last 30`() {
        val resources = ApplicationProvider.getApplicationContext<Context>().resources
        val expiry = LocalDate.of(2027, 1, 20)
        val voucher = Voucher(number = "18", initialCents = 5000, expiry = expiry)
        mapOf(
            30 to "Expire le 20/01/2027",
            29 to "Expire dans 29 jours, le 20/01/2027",
            2 to "Expire dans 2 jours, le 20/01/2027",
            1 to "Expire demain, le 20/01/2027",
            0 to "Expire aujourd’hui, le 20/01/2027",
            -1 to "Expiré le 20/01/2027",
        ).forEach { (days, text) ->
            assertEquals(text, voucher.expiryText(expiry.minusDays(days.toLong()), resources))
        }
    }
}
