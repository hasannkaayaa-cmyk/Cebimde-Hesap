package com.example

import com.example.model.DuplicateMatchKind
import com.example.model.ReceiptCandidate
import com.example.model.ReceiptDuplicateMatcher
import com.example.model.ReceiptLineItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ReceiptDuplicateMatcherTest {

    private fun epochOf(year: Int, month: Int, day: Int, hour: Int = 13, minute: Int = 30): Long =
        Calendar.getInstance(TimeZone.getTimeZone("Europe/Istanbul")).apply {
            set(year, month - 1, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun detectsDuplicateWithoutInvoiceNoUsingTotalAndProductsAndPrices() {
        val existing = ReceiptCandidate(
            id = "tx1",
            merchant = "HAKMAR MAĞAZACILIK LTD. ŞTİ.",
            totalAmount = 732.76,
            currency = "TRY",
            invoiceNo = "", // forgotten receipt number
            dateEpoch = epochOf(2026, 12, 26),
            lineItems = listOf(
                ReceiptLineItem(id = "1", name = "TUVALET KAĞIDI 12Lİ", quantity = 1.0, unit = "Adet", unitPrice = 129.0, totalPrice = 129.0, vatRate = 20.0),
                ReceiptLineItem(id = "2", name = "KRAKER 50G ETI CRAX", quantity = 2.0, unit = "Adet", unitPrice = 24.5, totalPrice = 49.0, vatRate = 1.0),
                ReceiptLineItem(id = "3", name = "ARMUT SANTA MARIA", quantity = 0.645, unit = "kg", unitPrice = 75.0, totalPrice = 48.38, vatRate = 1.0),
                ReceiptLineItem(id = "4", name = "ZEYTİN KURU SELE 400G", quantity = 1.0, unit = "Adet", unitPrice = 119.5, totalPrice = 119.5, vatRate = 1.0)
            )
        )
        // Re-scanned without invoice number, slightly different merchant text & minor OCR typo in product name
        val candidate = ReceiptCandidate(
            merchant = "HAKMAR GIDA",
            totalAmount = 732.76,
            currency = "TRY",
            invoiceNo = "",
            dateEpoch = epochOf(2026, 12, 27),
            lineItems = listOf(
                ReceiptLineItem(id = "a", name = "TUVALET KAGIDI 12LI", quantity = 1.0, unit = "Adet", unitPrice = 129.0, totalPrice = 129.0, vatRate = 20.0),
                ReceiptLineItem(id = "b", name = "KRAKER ETI CRAX", quantity = 2.0, unit = "Adet", unitPrice = 24.5, totalPrice = 49.0, vatRate = 1.0),
                ReceiptLineItem(id = "c", name = "ARMUT SANTA MARIA KG", quantity = 0.645, unit = "kg", unitPrice = 75.0, totalPrice = 48.38, vatRate = 1.0),
                ReceiptLineItem(id = "d", name = "ZEYTINKURU SELE 400G", quantity = 1.0, unit = "Adet", unitPrice = 119.5, totalPrice = 119.5, vatRate = 1.0)
            )
        )
        val match = ReceiptDuplicateMatcher.findDuplicate(candidate, listOf(existing), "Europe/Istanbul")
        assertNotNull(match)
        assertEquals(DuplicateMatchKind.ITEMS_AND_TOTAL, match?.kind)
        assertEquals(4, match?.matchedItemCount)
    }

    @Test
    fun doesNotFlagDifferentProductsEvenWithSameMerchantTotalAndDay() {
        val existing = ReceiptCandidate(
            id = "tx1",
            merchant = "BIM BIRLESIK MAGAZALAR A.S.",
            totalAmount = 150.00,
            currency = "TRY",
            invoiceNo = "",
            dateEpoch = epochOf(2026, 12, 26, 10, 0),
            lineItems = listOf(
                ReceiptLineItem(id = "1", name = "SÜT 1L", quantity = 2.0, unit = "Adet", unitPrice = 40.0, totalPrice = 80.0, vatRate = 1.0),
                ReceiptLineItem(id = "2", name = "EKMEK", quantity = 2.0, unit = "Adet", unitPrice = 35.0, totalPrice = 70.0, vatRate = 1.0)
            )
        )
        val candidate = ReceiptCandidate(
            merchant = "BİM",
            totalAmount = 150.00,
            currency = "TRY",
            invoiceNo = "",
            dateEpoch = epochOf(2026, 12, 26, 18, 0),
            lineItems = listOf(
                ReceiptLineItem(id = "a", name = "DETERJAN 2KG", quantity = 1.0, unit = "Paket", unitPrice = 110.0, totalPrice = 110.0, vatRate = 20.0),
                ReceiptLineItem(id = "b", name = "BULAŞIK SÜNGERİ", quantity = 1.0, unit = "Paket", unitPrice = 40.0, totalPrice = 40.0, vatRate = 20.0)
            )
        )
        val match = ReceiptDuplicateMatcher.findDuplicate(candidate, listOf(existing), "Europe/Istanbul")
        assertNull(match)
    }

    @Test
    fun detectsManualEntryWithoutInvoiceNoUsingMerchantAmountAndDate() {
        val existing = ReceiptCandidate(
            id = "tx1",
            merchant = "Hakmar",
            totalAmount = 557.22,
            currency = "TRY",
            invoiceNo = "",
            dateEpoch = epochOf(2026, 12, 27, 13, 30),
            timeText = "13:30"
        )
        val candidate = ReceiptCandidate(
            merchant = "HAKMAR GIDA TUR HAY. VE İNŞ.S.",
            totalAmount = 557.22,
            currency = "TRY",
            invoiceNo = "",
            dateEpoch = epochOf(2026, 12, 27, 13, 35),
            timeText = "13:35"
        )
        val match = ReceiptDuplicateMatcher.findDuplicate(candidate, listOf(existing), "Europe/Istanbul")
        assertNotNull(match)
        assertEquals(DuplicateMatchKind.AMOUNT_MERCHANT_DATE, match?.kind)
    }

    @Test
    fun ignoresShortDailyReceiptNumberCollisionAcrossDifferentStoresAndTotals() {
        val existing = ReceiptCandidate(
            id = "tx1",
            merchant = "Hakmar",
            totalAmount = 949.14,
            currency = "TRY",
            invoiceNo = "0175",
            dateEpoch = epochOf(2026, 12, 20)
        )
        val candidate = ReceiptCandidate(
            merchant = "A101",
            totalAmount = 212.50,
            currency = "TRY",
            invoiceNo = "0175",
            dateEpoch = epochOf(2026, 12, 27)
        )
        val match = ReceiptDuplicateMatcher.findDuplicate(candidate, listOf(existing), "Europe/Istanbul")
        assertNull(match)
    }

    @Test
    fun detectsExactLongInvoiceNumberMatch() {
        val existing = ReceiptCandidate(
            id = "tx1",
            merchant = "BIM",
            totalAmount = 732.76,
            currency = "TRY",
            invoiceNo = "T122026158976082",
            dateEpoch = epochOf(2026, 12, 26)
        )
        val candidate = ReceiptCandidate(
            merchant = "BIM BIRLESIK MAGAZALAR",
            totalAmount = 732.76,
            currency = "TRY",
            invoiceNo = "t122026158976082",
            dateEpoch = epochOf(2026, 12, 26)
        )
        val match = ReceiptDuplicateMatcher.findDuplicate(candidate, listOf(existing), "Europe/Istanbul")
        assertNotNull(match)
        assertEquals(DuplicateMatchKind.INVOICE_NO, match?.kind)
    }

    @Test
    fun doesNotFlagWhenTotalDiffersEvenWithSimilarItems() {
        val items = listOf(
            ReceiptLineItem(id = "1", name = "SÜT", quantity = 1.0, unit = "L", unitPrice = 50.0, totalPrice = 50.0, vatRate = 1.0),
            ReceiptLineItem(id = "2", name = "PEYNİR", quantity = 1.0, unit = "Adet", unitPrice = 150.0, totalPrice = 150.0, vatRate = 1.0),
            ReceiptLineItem(id = "3", name = "YUMURTA", quantity = 1.0, unit = "Paket", unitPrice = 90.0, totalPrice = 90.0, vatRate = 1.0)
        )
        val existing = ReceiptCandidate(id = "tx1", merchant = "Hakmar", totalAmount = 290.00, lineItems = items)
        val candidate = ReceiptCandidate(merchant = "Hakmar", totalAmount = 325.00, lineItems = items)
        assertNull(ReceiptDuplicateMatcher.findDuplicate(candidate, listOf(existing), "Europe/Istanbul"))
    }
}
