package com.example

import com.example.data.LocalDocumentOcrParser
import com.example.data.LocalFinanceAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalDocumentOcrParserTest {

    @Test
    fun parsesHakmarReceiptWithDiscountAndMixedVatAccurately() {
        val hakmarOcr = """
            HAKMAR MAGAZACILIK LTD. ŞTİ.
            Orta Mah. Erkılıç Sok. No: 28 D/A-A1
            Tuzla/İSTANBUL
            A.KURUMLARI V.D 455 032 7411
            MERSİS NO: 0-4550-3274-1100013
            TARİH:26/12/2026     SAAT:13:30
            FİŞ NO :0175
            YUMURTA BEYAZ L BOY  %1  *85,00
            PEKMEZ ÜZÜM-DUT 1300  %1  *349,00
            20 TL Üzerine İndirim PE%1  *-130,00
            2 AD x 1,00 TL/AD
            POŞET BASKILI ADET  %20  *2,00
            TOPKDV  *9,71
            TOPLAM  *949,14
            Kredi Kart Ent  *949,14
            İNDİRİM TOPLAMI: 130,00
            SATIŞ
            45063480****1343
            *949,14 TL
            EKÜ NO:0002  Z NO:1971
        """.trimIndent()

        val result = LocalDocumentOcrParser.parseReceiptFromText(hakmarOcr).getOrThrow()
        assertEquals("Market", result.category)
        assertEquals("TRY", result.currency)
        assertEquals(949.14, result.totalAmount, 0.01)
        assertEquals(9.71, result.vatAmount, 0.01)
        assertEquals(1.03, result.vatRate, 0.02)
        assertEquals("0175", result.invoiceNo)
        assertEquals("1343", result.cardLast4)
        assertFalse(result.isRegular)
    }

    @Test
    fun parsesHakmarTiltedSplitSummaryRows() {
        val hakmarTilted = """
            HAKMAR MAGAZACILIK LTD. ŞTİ.
            TARİH:26/12/2026
            SAAT:13:30
            FİŞ NO :0175
            20 TL Üzerine İndirim PE%1  *-130,00
            TOPKDV
            TOPLAM
            *9,71
            *949,14
            Kredi Kart Ent *949,14
            İNDİRİM TOPLAMI: 130,00
        """.trimIndent()

        val result = LocalDocumentOcrParser.parseReceiptFromText(hakmarTilted).getOrThrow()
        assertEquals(949.14, result.totalAmount, 0.01)
        assertEquals(9.71, result.vatAmount, 0.01)
        assertEquals(1.03, result.vatRate, 0.02)
    }

    @Test
    fun parsesBimEArsivReceiptWithMatrahTableAndPayableTotalAccurately() {
        val bimOcr = """
            E-Arsiv Fatura
            BIM BIRLESIK MAGAZALAR A.S.
            ORTA MAH. ORHANGAZI CAD.ORHANLI NO:2
            TUZLA / ISTANBUL
            Büyük Mükellefler VDM 1750051846
            FATURA NO:T122026158976082
            26.12.2026 13:00  Sira No : 173
            ETTN:2fdf51c3-940c-436c-bd3e-e07650dfb84b
            ALIŞVERİŞ POŞETİ BİM %20  *2.00
            TUVALET KAĞIDI 12Lİ %20  *129.00
            KRAKER 50G ETİ CRAX %1.  *49.00
            ARMUT SANTA MARIA %1.  *48.38
            KİVİ KG %1.  *103.88
            UN 2 KG EFSANE %1.  *67.50
            ZEYTİNKURU SELE 400G %1.  *119.50
            VİŞNE REÇELİ 1KG %1.  *148.50
            ÇEŞİT EKMEK %1.  *65.00
            TOPLAM KDV  *27.79
            Ödenecek KDV Dahil Tutar  *732.76
            Banka Kredi Kartı (1)  *732.76
            GARANTİ BANKASI
            450634******1343
            KDV  MATRAH  KDV TUTAR  KDV DAHIL
            %1.  595.80  *5.96  *601.76
            %20  109.17  *21.83  *131.00
        """.trimIndent()

        val result = LocalDocumentOcrParser.parseReceiptFromText(bimOcr).getOrThrow()
        assertEquals("Market", result.category)
        assertEquals("TRY", result.currency)
        assertEquals(732.76, result.totalAmount, 0.01)
        assertEquals(27.79, result.vatAmount, 0.01)
        assertEquals(3.94, result.vatRate, 0.02)
        assertEquals("T122026158976082", result.invoiceNo)
        assertEquals("1343", result.cardLast4)
        assertFalse(result.isRegular)
    }

    @Test
    fun excludesSupermarketsAndClothingFromRecurringSuggestions() {
        assertTrue(LocalFinanceAnalyzer.isVariableRetailMerchant("HAKMAR MAGAZACILIK LTD. ŞTİ.", "Diğer"))
        assertTrue(LocalFinanceAnalyzer.isVariableRetailMerchant("BIM BIRLESIK MAGAZALAR A.S.", "Market"))
        assertTrue(LocalFinanceAnalyzer.isVariableRetailMerchant("LC Waikiki", "Aile Gideri"))
        assertFalse(LocalFinanceAnalyzer.isVariableRetailMerchant("Enerjisa Elektrik", "Elektrik"))
    }

    @Test
    fun parsesUnseenHakmarReceiptsWithTopkdvOcrTyposAndLayouts() {
        val unseenTypo = """
            HAKMAR MAGAZACILIK LTD. ŞTİ.
            TARİH:28/12/2026  SAAT:17:45
            FİŞ NO :0241
            DOMATES KG  %1  *64,90
            DETERJAN 2KG  %20  *110,00
            POŞET BASKILI ADET  %20  *2,00
            TOPKOV  *24,85
            TOPLAM  *612,40
            Kredi Kart Ent  *612,40
        """.trimIndent()
        val r1 = LocalDocumentOcrParser.parseReceiptFromText(unseenTypo).getOrThrow()
        assertEquals(612.40, r1.totalAmount, 0.01)
        assertEquals(24.85, r1.vatAmount, 0.01)
        assertEquals(4.23, r1.vatRate, 0.02)

        val dotSeparator = """
            HAKMAR MAGAZACILIK LTD. ŞTİ.
            TARİH:28/12/2026
            FİŞ NO :0310
            PEYNİR  %1  *180,00
            POŞET BASKILI ADET  %20  *1,00
            TOP.KDV  *14, 32
            TOPLAM  *418,50
        """.trimIndent()
        val r2 = LocalDocumentOcrParser.parseReceiptFromText(dotSeparator).getOrThrow()
        assertEquals(418.50, r2.totalAmount, 0.01)
        assertEquals(14.32, r2.vatAmount, 0.01)
        assertEquals(3.54, r2.vatRate, 0.02)

        val reverseTilted = """
            HAKMAR MAGAZACILIK LTD. ŞTİ.
            POŞET BASKILI ADET  %20  *2,00
            *14,32
            TOPKDV  *418,50
            TOPLAM
            Kredi Kart Ent  *418,50
        """.trimIndent()
        val r3 = LocalDocumentOcrParser.parseReceiptFromText(reverseTilted).getOrThrow()
        assertEquals(418.50, r3.totalAmount, 0.01)
        assertEquals(14.32, r3.vatAmount, 0.01)
        assertEquals(3.54, r3.vatRate, 0.02)

        val shiftedDown = """
            HAKMAR MAGAZACILIK LTD. ŞTİ.
            POŞET BASKILI ADET  %20  *2,00
            TOPKDV
            TOPLAM  *14,32
            *418,50
            Kredi Kart Ent  *418,50
        """.trimIndent()
        val r4 = LocalDocumentOcrParser.parseReceiptFromText(shiftedDown).getOrThrow()
        assertEquals(418.50, r4.totalAmount, 0.01)
        assertEquals(14.32, r4.vatAmount, 0.01)
        assertEquals(3.54, r4.vatRate, 0.02)

        val mergedLine = """
            HAKMAR MAGAZACILIK LTD. ŞTİ.
            POŞET BASKILI ADET  %20  *2,00
            TOPKDV *14,32  TOPLAM *418,50
        """.trimIndent()
        val r5 = LocalDocumentOcrParser.parseReceiptFromText(mergedLine).getOrThrow()
        assertEquals(418.50, r5.totalAmount, 0.01)
        assertEquals(14.32, r5.vatAmount, 0.01)
        assertEquals(3.54, r5.vatRate, 0.02)

        val hint = LocalDocumentOcrParser.extractExplicitSummaryVatHint(mergedLine)!!
        assertEquals(418.50, hint.totalAmount, 0.01)
        assertEquals(14.32, hint.vatAmount, 0.01)
        assertEquals(3.54, hint.effectiveRate, 0.02)

        val allBasicFood = """
            HAKMAR MAGAZACILIK LTD. ŞTİ.
            EKMEK  %1  *500,00
            TOPKDV  *4,95
            TOPLAM  *500,00
        """.trimIndent()
        val r6 = LocalDocumentOcrParser.parseReceiptFromText(allBasicFood).getOrThrow()
        assertEquals(500.00, r6.totalAmount, 0.01)
        assertEquals(4.95, r6.vatAmount, 0.01)
        assertEquals(1.0, r6.vatRate, 0.01)
    }

    @Test
    fun extractsHakmarAndBimLineItemsWithPerItemVatAndQtyAboveRow() {
        val hakmar = """
            HAKMAR MAGAZACILIK LTD. ŞTİ.
            TARİH:26/12/2026     SAAT:13:30
            FİŞ NO :0175
            YUMURTA BEYAZ L BOY  %1  *85,00
            2.825 KG  x 49,95 TL/KG
            SEBZE PATATES KG FİY  %1  *141,11
            20 TL Üzerine İndirim PE%1  *-130,00
            2 AD  x 1,00 TL/AD
            POŞET BASKILI ADET  %20  *2,00
            TOPKDV  *9,71
            TOPLAM  *949,14
            Kredi Kart Ent  *949,14
        """.trimIndent()

        val hakmarRes = LocalDocumentOcrParser.parseReceiptFromText(hakmar).getOrThrow()
        assertEquals(4, hakmarRes.lineItems.size)
        assertEquals("YUMURTA BEYAZ L BOY", hakmarRes.lineItems[0].name)
        assertEquals(85.00, hakmarRes.lineItems[0].totalPrice, 0.01)
        assertEquals(1.0, hakmarRes.lineItems[0].vatRate, 0.01)

        // Qty row directly above product line belongs to SEBZE PATATES
        assertEquals(2.825, hakmarRes.lineItems[1].quantity, 0.001)
        assertEquals("kg", hakmarRes.lineItems[1].unit)
        assertEquals(49.95, hakmarRes.lineItems[1].unitPrice, 0.01)
        assertEquals(141.11, hakmarRes.lineItems[1].totalPrice, 0.01)
        assertEquals(1.0, hakmarRes.lineItems[1].vatRate, 0.01)

        // Negative discount captured cleanly
        assertTrue(hakmarRes.lineItems[2].isDiscount)
        assertEquals(-130.00, hakmarRes.lineItems[2].totalPrice, 0.01)

        // Plastic bag has %20 VAT and qty 2
        assertEquals(2.0, hakmarRes.lineItems[3].quantity, 0.001)
        assertEquals("Adet", hakmarRes.lineItems[3].unit)
        assertEquals(20.0, hakmarRes.lineItems[3].vatRate, 0.01)

        val bim = """
            E-Arsiv Fatura
            BIM BIRLESIK MAGAZALAR A.S.
            FATURA NO:T122026158976082
            2 ad X 1.00
            ALIŞVERİŞ POŞETİ BİM %20  *2.00
            TUVALET KAĞIDI 12Lİ %20  *129.00
            0.645 kg X 75.00
            ARMUT SANTA MARIA %1.  *48.38
            TOPLAM KDV  *27.79
            Ödenecek KDV Dahil Tutar  *732.76
        """.trimIndent()
        val bimRes = LocalDocumentOcrParser.parseReceiptFromText(bim).getOrThrow()
        assertEquals(3, bimRes.lineItems.size)
        assertEquals(2.0, bimRes.lineItems[0].quantity, 0.001)
        assertEquals(20.0, bimRes.lineItems[0].vatRate, 0.01)
        assertEquals(20.0, bimRes.lineItems[1].vatRate, 0.01)
        assertEquals(0.645, bimRes.lineItems[2].quantity, 0.001)
        assertEquals("kg", bimRes.lineItems[2].unit)
        assertEquals(1.0, bimRes.lineItems[2].vatRate, 0.01)
    }

    @Test
    fun extractsCardLast4UnderSatisForHakmarAndSokReceipts() {
        val hakmar = """
            HAKMAR MAĞAZACILIK LTD. ŞTİ.
            TARİH:22/12/2026  SAAT:20:39
            FİŞ NO :0557
            0.250 KG x 89,95 TL/KG
            MEYVE AYVA KG FİYATI  %1  *22,49
            TOPKDV  *0,22
            TOPLAM  *22,49
            Kredi Kart Ent  *22,49
            SATIŞ
            45063480****1343
            *22,49 TL
            REF NO:635673261742
            ONAY KODU:824527
            İŞYERİ ID:9260081 SIRA NO:7904
            TERMINAL ID:02928462 BATCH NO:345082
            GARANTİ BBVA
        """.trimIndent()
        val hakmarRes = LocalDocumentOcrParser.parseReceiptFromText(hakmar).getOrThrow()
        assertEquals("1343", hakmarRes.cardLast4)
        assertEquals(22.49, hakmarRes.totalAmount, 0.01)
        assertEquals(0.22, hakmarRes.vatAmount, 0.01)

        val sok = """
            SOK MARKETLER T.A.S.
            TARIH:22/12/2026  SAAT:20:32
            FIŞ NO :0149
            ETI KARAM GURME GOFR  %1  *22,95
            EVIN KASE MARGARIN    %1  *33,00
            ELIT SEMSIYE SUTLU C  %1  *41,50
            ULKER DIDO NUT ANTEP  %1  *42,00
            TOPKDV  *1,38
            TOPLAM  *139,45
            #479620******8217  TEK POS  *139,45
            SATIŞ
            479620******8217
            *139,45 TL
            REF NO : 635673155063
            ONAY KODU : 602295
            GARANTI
        """.trimIndent()
        val sokRes = LocalDocumentOcrParser.parseReceiptFromText(sok).getOrThrow()
        assertEquals("8217", sokRes.cardLast4)
        assertEquals(139.45, sokRes.totalAmount, 0.01)
        assertEquals(1.38, sokRes.vatAmount, 0.01)

        // OCR-garbled mask right under SATIS (uppercase X, dots, or spaces instead of *)
        val garbled = """
            HAKMAR
            TOPLAM *50,00
            TOPKDV *0,50
            SAT1S
            45063480 XX.. 1343
            *50,00 TL
            REF NO: 635673269999
        """.trimIndent()
        val garbledRes = LocalDocumentOcrParser.parseReceiptFromText(garbled).getOrThrow()
        assertEquals("1343", garbledRes.cardLast4)
    }

    @Test
    fun parsesIskiWaterBillFromScreenshotAccurately() {
        val iskiOcr = """
            iSKİ  DAMLAYA
            DAMLAYA
            GELECEK
            OLUR!
            Su Protokolü'ne katıl, suyumuzu birlikte koruyalım!
            suprotokolu.iski.istanbul
            İSTANBUL BÜYÜKŞEHİR BELEDİYESİ
            Güzeltepe Mahallesi Osmanpaşa Caddesi No:7 PK:34060
            Eyüpsultan/İSTANBUL Gaziosmanpaşa V.D. 4810039491
            Belge Tarihi:
            07/12/2026
            Düzenleme Saati:
            15:28:02
            OKUMALI NORMAL
            MÜŞTERİ BİLGİLERİ
            Sözleşme Numarası  Fatura Numarası
            AL 65186284 9  3227283268
            HASAN KAYA
            ÖDENECEK TUTAR  SON ÖDEME TARİHİ
            471 TL  17/12/2026
            OKUMA BİLGİLERİ
            Okuma Tarihleri  İşaret / Durum  Sayaç Seri No  Okuyucu
            İlk Okuma  07/11/2026  488 / 11  19846557  261320
            Son Okuma  07/12/2026  495 / 11  19846557  261320
            TÜKETİM BİLGİLERİ
            Su Birim Fiyatı  44.7 TL  Dönem  202611
            Atık Su Birim Fiyatı  22.32 TL  Fatura Tarihi  07/12/2026
            Su Bedeli  312.9 TL  Ev/İş Yeri  1 0
            Atık Su Bedeli  156.24 TL  Gün Sayısı  30
            Su KDV(%1)  3.13 TL  Toplam M3  7
            Atık Su KDV(%10)  15.62 TL  Günlük M3  0.23
            ÇTV  28 TL  Ek M3  0
            Ön Küsürat  0.7 TL  Fark M3  0
            İnsani Su Hakkı İnd.  44.7 TL  ÇTV M3  7
            Dönem Tutarı  471 TL
            ÖDEME BİLGİLERİ
            Geçmiş Dönem Borcu  0 TL
            Teminat Bedeli  0 TL
        """.trimIndent()

        val result = LocalDocumentOcrParser.parseReceiptFromText(iskiOcr).getOrThrow()
        assertEquals("Su", result.category)
        assertEquals("İSKİ", result.utilityProvider)
        assertEquals("İSKİ Su", result.merchant)
        assertEquals("TRY", result.currency)
        assertEquals(471.00, result.totalAmount, 0.01)
        assertEquals(18.75, result.vatAmount, 0.01)
        assertEquals(4.15, result.vatRate, 0.02)
        assertEquals("3227283268", result.invoiceNo)
        assertEquals("AL 65186284 9", result.contractNo)
        assertEquals("19846557", result.installationNo)
        assertEquals(7.0, result.consumptionAmount ?: 0.0, 0.01)
        assertEquals("m³", result.consumptionUnit)
        assertEquals(30, result.readingDays)
        assertEquals("07.12.2026", result.dateText)
        assertEquals("15:28", result.timeText)
        assertTrue(result.isRegular)

        // Standalone VAT row must never appear as a product item
        assertFalse(result.lineItems.any { it.name.contains("KDV", ignoreCase = true) })
        assertTrue(result.lineItems.any { it.name.contains("Su Bedeli", ignoreCase = true) && it.totalPrice == 312.9 })
        assertTrue(result.lineItems.any { it.name.contains("Atık Su Bedeli", ignoreCase = true) && it.totalPrice == 156.24 })
        assertTrue(result.lineItems.any { it.name.contains("ÇTV", ignoreCase = true) && it.totalPrice == 28.0 })
        assertTrue(result.lineItems.any { it.isDiscount && it.totalPrice == -44.7 })
    }

    @Test
    fun parsesGasAndElectricUtilityBillsAccurately() {
        val igdasOcr = """
            İGDAŞ İstanbul Gaz Dağıtım A.Ş.
            Fatura Tarihi: 10.12.2026
            Fatura No: IGD2026000456123
            Tüketim: 112.5 sm3
            Gün Sayısı: 31
            Tüketim Bedeli 1.250 TL
            Hesaplanan KDV 208,33 TL
            Ödenecek Tutar 1.250 TL
        """.trimIndent()
        val igdas = LocalDocumentOcrParser.parseReceiptFromText(igdasOcr).getOrThrow()
        assertEquals("Doğalgaz", igdas.category)
        assertEquals("İGDAŞ", igdas.utilityProvider)
        assertEquals(1250.0, igdas.totalAmount, 0.01)
        assertEquals(208.33, igdas.vatAmount, 0.01)
        assertEquals("IGD2026000456123", igdas.invoiceNo)
        assertEquals(112.5, igdas.consumptionAmount ?: 0.0, 0.01)
        assertTrue(igdas.isRegular)

        val enerjisaOcr = """
            ENERJİSA İSTANBUL ANADOLU YAKASI ELEKTRİK PERAKENDE SATIŞ A.Ş.
            Fatura Tarihi: 05/12/2026
            Fatura No: ENR2026998877665
            Toplam Tüketim: 215 kWh
            Enerji Tüketim Bedeli 640,50 TL
            Dağıtım Bedeli 180,00 TL
            KDV %10  74,59 TL
            Ödenecek Tutar  820,50 TL
        """.trimIndent()
        val elec = LocalDocumentOcrParser.parseReceiptFromText(enerjisaOcr).getOrThrow()
        assertEquals("Elektrik", elec.category)
        assertEquals("Enerjisa", elec.utilityProvider)
        assertEquals(820.50, elec.totalAmount, 0.01)
        assertEquals(74.59, elec.vatAmount, 0.01)
        assertEquals(215.0, elec.consumptionAmount ?: 0.0, 0.01)
        assertEquals("kWh", elec.consumptionUnit)
        assertTrue(elec.isRegular)
    }
}
