package com.example

import com.example.data.LocalDocumentOcrParser
import com.example.data.LocalFinanceAnalyzer
import com.example.model.AccountType
import com.example.model.BankAccount
import com.example.model.ChatMessage
import com.example.model.FinanceTransaction
import com.example.model.ParsedReceiptResult
import com.example.model.ScanHistoryEntry
import com.example.model.ScanLearningCodec
import com.example.model.StandingOrderAccountMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
class ScanLearningModelsTest {

    private fun epochOf(year: Int, month: Int, day: Int): Long =
        Calendar.getInstance(TimeZone.getTimeZone("Europe/Istanbul")).apply {
            set(year, month - 1, day, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun learnsTemplateFromOnlineScanAndAppliesToOfflineParser() {
        val sampleOcr = """
            KUZEY ENERJI DAGITIM A.S.
            Fatura Tarihi: 12.12.2026
            Sozlesme Kodu: KZE-445566
            Belge Kodu: 9988776655
            Tahsil Edilecek Miktar: 842,50 TL
            Vergi Tutari: 140,42 TL
        """.trimIndent()

        val onlineParsed = ParsedReceiptResult(
            merchant = "Kuzey Enerji Elektrik",
            category = "Elektrik",
            totalAmount = 842.50,
            vatRate = 20.0,
            vatAmount = 140.42,
            currency = "TRY",
            invoiceNo = "9988776655",
            cardLast4 = "4405",
            dateText = "12.12.2026",
            isRegular = true,
            utilityProvider = "Kuzey Enerji",
            consumptionUnit = "kWh",
            contractNo = "KZE-445566"
        )

        val learned = LocalDocumentOcrParser.learnTemplateFromOnlineScan(sampleOcr, onlineParsed)
        assertNotNull(learned)
        assertEquals("Kuzey Enerji", learned!!.provider)
        assertEquals("Elektrik", learned.category)
        assertTrue(learned.isRegular)
        assertEquals("kWh", learned.consumptionUnit)
        assertEquals("4405", learned.defaultCardLast4)

        val nextMonthOcr = """
            KUZEY ENERJI DAGITIM A.S.
            Fatura Tarihi: 12.01.2027
            Sozlesme Kodu: KZE-445566
            Belge Kodu: 9988779999
            Tahsil Edilecek Miktar: 910,00 TL
            Vergi Tutari: 151,67 TL
        """.trimIndent()

        val offlineRes = LocalDocumentOcrParser.parseReceiptFromText(
            rawText = nextMonthOcr,
            learnedTemplates = listOf(learned)
        ).getOrThrow()

        assertEquals("Elektrik", offlineRes.category)
        assertEquals("Kuzey Enerji", offlineRes.utilityProvider)
        assertTrue(offlineRes.isRegular)
        assertEquals("kWh", offlineRes.consumptionUnit)
        assertEquals(910.00, offlineRes.totalAmount, 0.01)
        assertEquals("4405", offlineRes.cardLast4)
        assertEquals("9988779999", offlineRes.invoiceNo)
        assertEquals("KZE-445566", offlineRes.contractNo)
    }

    @Test
    fun matchesStandingOrderCardByContractNo() {
        val accounts = listOf(
            BankAccount(
                id = "acc_enpara",
                bankName = "Enpara",
                accountName = "Kredi Kartı",
                accountType = AccountType.KREDI_KARTI.name,
                last4Digits = "4405"
            ),
            BankAccount(
                id = "acc_garanti",
                bankName = "Garanti",
                accountName = "Bonus",
                accountType = AccountType.KREDI_KARTI.name,
                last4Digits = "1234"
            )
        )
        val existingTx = listOf(
            FinanceTransaction(
                id = "tx_iski_prev",
                kind = "EXPENSE",
                regular = true,
                autoPay = true,
                title = "İSKİ Su",
                category = "Su",
                utilityProvider = "İSKİ",
                contractNo = "AL 65186284 9",
                accountId = "acc_enpara",
                cardLast4 = "4405",
                familyMember = "Aile",
                amount = 420.0,
                amountTry = 420.0
            )
        )
        val scanned = ParsedReceiptResult(
            merchant = "İSKİ Su",
            category = "Su",
            totalAmount = 471.0,
            vatRate = 4.15,
            vatAmount = 18.75,
            currency = "TRY",
            invoiceNo = "3227283268",
            cardLast4 = "",
            dateText = "07.12.2026",
            contractNo = "AL651862849" // formatting difference should still match
        )

        val match = StandingOrderAccountMatcher.matchForParsedReceipt(scanned, existingTx, accounts)
        assertNotNull(match)
        assertEquals("acc_enpara", match!!.accountId)
        assertEquals("4405", match.cardLast4)
        assertTrue(match.autoPay)
        assertEquals("Aile", match.familyMember)
    }

    @Test
    fun codecsRoundTripTemplatesHistoryAndChatMessages() {
        val sampleHistory = listOf(
            ScanHistoryEntry(
                id = "h1",
                timestampEpoch = 1700000000000L,
                merchant = "İSKİ Su",
                amount = 471.0,
                engine = "ONLINE",
                status = "LEARNED_RULE",
                invoiceNo = "3227283268"
            )
        )
        val decodedHistory = ScanLearningCodec.decodeHistory(ScanLearningCodec.encodeHistory(sampleHistory))
        assertEquals(1, decodedHistory.size)
        assertEquals("İSKİ Su", decodedHistory.first().merchant)
        assertEquals(471.0, decodedHistory.first().amount, 0.01)

        val sampleChat = listOf(
            ChatMessage(id = "welcome", isUser = false, text = "Merhaba", timestamp = 1L),
            ChatMessage(id = "u1", isUser = true, text = "Bu ay ne kadar harcadım?", timestamp = 2L)
        )
        val decodedChat = ScanLearningCodec.decodeChatMessages(ScanLearningCodec.encodeChatMessages(sampleChat))
        assertEquals(2, decodedChat.size)
        assertEquals("Bu ay ne kadar harcadım?", decodedChat[1].text)
        assertTrue(decodedChat[1].isUser)
    }

    @Test
    fun localAnomalyScannerIgnoresSameAmountMonthlyBillsPaidSameDayWithDifferentInvoiceDates() {
        val novBill = FinanceTransaction(
            id = "net_nov",
            kind = "EXPENSE",
            regular = true,
            title = "TürkNet İnternet",
            category = "İnternet",
            contractNo = "TN-123",
            amount = 499.90,
            amountTry = 499.90,
            invoiceDateEpoch = epochOf(2026, 11, 10),
            paymentDateEpoch = epochOf(2026, 12, 10)
        )
        val decBill = FinanceTransaction(
            id = "net_dec",
            kind = "EXPENSE",
            regular = true,
            title = "TürkNet İnternet",
            category = "İnternet",
            contractNo = "TN-123",
            amount = 499.90,
            amountTry = 499.90,
            invoiceDateEpoch = epochOf(2026, 12, 10),
            paymentDateEpoch = epochOf(2026, 12, 10)
        )
        val finding = LocalFinanceAnalyzer.detectWrongEntryOffline(
            transactions = listOf(novBill, decBill),
            debts = emptyList(),
            accounts = emptyList()
        )
        assertNull(finding)
    }
}
