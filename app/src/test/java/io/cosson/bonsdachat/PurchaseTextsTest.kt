package io.cosson.bonsdachat

import android.content.Context
import android.content.res.Resources
import androidx.test.core.app.ApplicationProvider
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "fr-rFR")
class PurchaseTextsTest {
    private val resources: Resources = ApplicationProvider.getApplicationContext<Context>().resources
    private val today = LocalDate.of(2026, 6, 15)

    @Test
    fun `the save button says what will be recorded`() {
        fun text(mode: PurchaseMode, typedCents: Long?) =
            checkPurchase(mode, typedCents, balanceCents = 3160, initialCents = 5000).saveText(resources)

        assertEquals("Enregistrer 19,45\u00A0€ dépensés", text(PurchaseMode.NEW_BALANCE, 1215))
        assertEquals("Enregistrer 12,15\u00A0€ dépensés", text(PurchaseMode.SPENT, 1215))
        assertEquals("Enregistrer 31,60\u00A0€ dépensés", text(PurchaseMode.NEW_BALANCE, 0))
        assertEquals("Enregistrer 0,50\u00A0€ dépensé", text(PurchaseMode.SPENT, 50))
        assertEquals("Enregistrer 1,99\u00A0€ dépensé", text(PurchaseMode.SPENT, 199))
        assertEquals("Enregistrer 2,00\u00A0€ dépensés", text(PurchaseMode.SPENT, 200))
        assertEquals("Corriger le solde", text(PurchaseMode.NEW_BALANCE, 4000))
        assertEquals("Enregistrer", text(PurchaseMode.NEW_BALANCE, null))
        assertEquals("Enregistrer", text(PurchaseMode.SPENT, 3161))
    }

    @Test
    fun `the message on the home screen gives both numbers`() {
        fun message(spentCents: Long, balanceCents: Long) = SavedTransaction(
            VoucherTransaction(voucherId = 1, spentCents = spentCents, date = today),
            Voucher(id = 1, number = "18", initialCents = 10_000, expiry = today),
            balanceCents,
        ).message(resources)

        assertEquals("12,15\u00A0€ dépensés, il reste 19,45\u00A0€", message(1215, 1945))
        assertEquals("31,60\u00A0€ dépensés, le bon est vide", message(3160, 0))
        assertEquals("Solde corrigé\u00A0: 62,85\u00A0€", message(-500, 6285))
    }
}
