package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.content.FileProvider
import com.example.model.BankAccount
import com.example.model.DebtRecord
import com.example.model.ExportFormat
import com.example.model.ExportScope
import com.example.model.FinanceFormatters
import com.example.model.FinanceTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object ExportManager {

    suspend fun generateAndShare(
        context: Context,
        scope: ExportScope,
        format: ExportFormat,
        transactions: List<FinanceTransaction>,
        debts: List<DebtRecord>,
        accounts: List<BankAccount>,
        storageTreeUri: String = ""
    ): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val timestamp = System.currentTimeMillis()
            val fileName = "CebimdeHesap_${scope.name.lowercase()}_$timestamp.${format.ext}"
            val outFile = File(exportDir, fileName)

            when (format) {
                ExportFormat.PDF -> writePdfReport(outFile, scope, transactions, debts, accounts)
                ExportFormat.EXCEL -> writeExcelXmlReport(outFile, scope, transactions, debts, accounts)
            }

            // If user granted a persistent SAF folder with write permission, save a copy there too
            if (storageTreeUri.isNotBlank()) {
                runCatching {
                    val treeUri = Uri.parse(storageTreeUri)
                    val hasWrite = context.contentResolver.persistedUriPermissions.any {
                        it.uri == treeUri && it.isWritePermission
                    }
                    if (hasWrite) {
                        val docId = DocumentsContract.getTreeDocumentId(treeUri)
                        val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        val createdUri = DocumentsContract.createDocument(
                            context.contentResolver,
                            parentUri,
                            format.mime,
                            fileName
                        )
                        if (createdUri != null) {
                            context.contentResolver.openOutputStream(createdUri)?.use { out ->
                                FileInputStream(outFile).use { input ->
                                    input.copyTo(out)
                                }
                            }
                        }
                    }
                }
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun launchShareIntent(context: Context, uri: Uri, format: ExportFormat, scope: ExportScope) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = format.mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Cebimde Hesap - ${scope.label}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "${scope.label} Dışa Aktar")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    private fun writePdfReport(
        file: File,
        scope: ExportScope,
        transactions: List<FinanceTransaction>,
        debts: List<DebtRecord>,
        accounts: List<BankAccount>
    ) {
        val pdf = PdfDocument()
        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
        var canvas = page.canvas

        val headerPaint = Paint().apply {
            color = Color.parseColor("#0B6E4F")
            style = Paint.Style.FILL
        }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#D2F7E5")
            textSize = 10.5f
            isAntiAlias = true
        }
        val sectionPaint = Paint().apply {
            color = Color.parseColor("#0F2119")
            textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#1E293B")
            textSize = 9.5f
            isAntiAlias = true
        }
        val mutedPaint = Paint().apply {
            color = Color.parseColor("#64748B")
            textSize = 8.5f
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 0.8f
        }

        // Page 1 Header Banner
        canvas.drawRect(0f, 0f, 595f, 82f, headerPaint)
        canvas.drawText("CEBİMDE HESAP - ${scope.label.uppercase()}", 32f, 38f, titlePaint)
        canvas.drawText(
            "Oluşturulma Tarihi: ${FinanceFormatters.formatDate(System.currentTimeMillis())}",
            32f,
            60f,
            subtitlePaint
        )

        val activeTx = transactions.filter { !it.deleted && !it.archived && !it.hidden }
        val activeDebts = debts.filter { !it.deleted && !it.archived && !it.hidden }
        val activeAcc = accounts.filter { !it.deleted && !it.archived }

        val incomeSum = activeTx.filter { it.kind == "INCOME" }.sumOf { it.amountTry }
        val expenseSum = activeTx.filter { it.kind == "EXPENSE" }.sumOf { it.amountTry }
        val vatSum = activeTx.filter { it.kind == "EXPENSE" }.sumOf { it.vatAmount }
        val debtSum = activeDebts.filter { it.direction != "LENT" }.sumOf { it.remainingAmount * it.rateAtBorrowDate }
        val cardDebtSum = activeAcc.filter { it.accountType == "KREDI_KARTI" }.sumOf { it.currentDebt }

        var y = 108f
        canvas.drawText("1. Özet Çubuk Grafiği (TL)", 32f, y, sectionPaint)
        y += 14f

        val maxVal = listOf(incomeSum, expenseSum, debtSum, cardDebtSum, 1.0).max()
        val bars = listOf(
            Triple("Gelir", incomeSum, Color.parseColor("#16A34A")),
            Triple("Gider", expenseSum, Color.parseColor("#DC2626")),
            Triple("Borç", debtSum, Color.parseColor("#D97706")),
            Triple("K.Kartı", cardDebtSum, Color.parseColor("#2563EB"))
        )
        val barPaint = Paint().apply { isAntiAlias = true }
        bars.forEachIndexed { idx, (label, value, colorInt) ->
            val top = y + idx * 22f
            canvas.drawText(label, 32f, top + 11f, bodyPaint)
            val barWidth = ((value / maxVal) * 300.0).toFloat().coerceAtLeast(4f)
            barPaint.color = Color.parseColor("#E2E8F0")
            canvas.drawRoundRect(RectF(96f, top, 396f, top + 13f), 4f, 4f, barPaint)
            barPaint.color = colorInt
            canvas.drawRoundRect(RectF(96f, top, 96f + barWidth, top + 13f), 4f, 4f, barPaint)
            canvas.drawText(FinanceFormatters.formatMoney(value), 410f, top + 11f, bodyPaint)
        }
        y += 100f
        canvas.drawText("Toplam KDV: ${FinanceFormatters.formatMoney(vatSum)}  •  Net Fark: ${FinanceFormatters.formatMoney(incomeSum - expenseSum)}", 32f, y, bodyPaint)
        y += 22f
        canvas.drawLine(32f, y, 563f, y, linePaint)
        y += 20f

        // 2. Pie / Donut Chart — Expense Breakdown by Category
        canvas.drawText("2. Kategoriye Göre Gider Pasta Grafiği", 32f, y, sectionPaint)
        y += 14f
        val categoryTotals = activeTx
            .filter { it.kind == "EXPENSE" && it.amountTry > 0.0 }
            .groupBy { it.category.ifBlank { "Diğer" } }
            .mapValues { (_, list) -> list.sumOf { it.amountTry } }
            .entries
            .sortedByDescending { it.value }
        val piePalette = listOf(
            Color.parseColor("#2563EB"),
            Color.parseColor("#DC2626"),
            Color.parseColor("#D97706"),
            Color.parseColor("#0D9488"),
            Color.parseColor("#7C3AED"),
            Color.parseColor("#64748B")
        )
        val slices: List<Pair<String, Double>> = if (categoryTotals.size <= 5) {
            categoryTotals.map { it.key to it.value }
        } else {
            val top = categoryTotals.take(5).map { it.key to it.value }
            val otherSum = categoryTotals.drop(5).sumOf { it.value }
            top + ("Diğer" to otherSum)
        }
        val sliceTotal = slices.sumOf { it.second }.coerceAtLeast(1.0)
        val pieRect = RectF(44f, y + 6f, 188f, y + 150f)
        val slicePaint = Paint().apply { isAntiAlias = true; style = Paint.Style.FILL }
        if (slices.isEmpty()) {
            slicePaint.color = Color.parseColor("#E2E8F0")
            canvas.drawArc(pieRect, 0f, 360f, true, slicePaint)
            canvas.drawText("Gider kaydı yok", 215f, y + 80f, mutedPaint)
        } else {
            var startAngle = -90f
            slices.forEachIndexed { idx, (label, value) ->
                val sweep = ((value / sliceTotal) * 360.0).toFloat()
                slicePaint.color = piePalette[idx % piePalette.size]
                canvas.drawArc(pieRect, startAngle, sweep, true, slicePaint)
                startAngle += sweep

                val legendY = y + 22f + idx * 22f
                canvas.drawRoundRect(RectF(216f, legendY - 9f, 228f, legendY + 3f), 3f, 3f, slicePaint)
                val pct = (value / sliceTotal) * 100.0
                canvas.drawText("${label.take(20)}  (%${"%.1f".format(pct)})", 236f, legendY + 1f, bodyPaint)
                canvas.drawText(FinanceFormatters.formatMoney(value), 430f, legendY + 1f, bodyPaint)
            }
            // Donut inner cutout for crisp modern look
            slicePaint.color = Color.WHITE
            canvas.drawCircle(pieRect.centerX(), pieRect.centerY(), 36f, slicePaint)
            val centerLabelPaint = Paint().apply {
                color = Color.parseColor("#0F172A")
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                isAntiAlias = true
            }
            canvas.drawText("Gider", pieRect.centerX(), pieRect.centerY() - 2f, centerLabelPaint)
            canvas.drawText(
                FinanceFormatters.formatCompactMoney(sliceTotal),
                pieRect.centerX(),
                pieRect.centerY() + 10f,
                Paint(mutedPaint).apply { textAlign = Paint.Align.CENTER }
            )
        }
        y += 168f
        canvas.drawLine(32f, y, 563f, y, linePaint)
        y += 20f

        // 3. Line Chart — Last 6 Months Income vs Expense Trend
        canvas.drawText("3. Aylık Gelir / Gider Çizgi Grafiği (Son 6 Ay)", 32f, y, sectionPaint)
        y += 16f
        val trLocale = java.util.Locale("tr", "TR")
        val monthLabelFmt = java.text.SimpleDateFormat("MMM", trLocale)
        val monthBuckets = (5 downTo 0).map { offset ->
            val cal = java.util.Calendar.getInstance().apply {
                add(java.util.Calendar.MONTH, -offset)
            }
            Triple(cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH), monthLabelFmt.format(cal.time))
        }
        val monthlyIncome = monthBuckets.map { (yr, mo, _) ->
            activeTx.filter {
                it.kind == "INCOME" && java.util.Calendar.getInstance().apply { timeInMillis = it.paymentDateEpoch }.let { c ->
                    c.get(java.util.Calendar.YEAR) == yr && c.get(java.util.Calendar.MONTH) == mo
                }
            }.sumOf { it.amountTry }
        }
        val monthlyExpense = monthBuckets.map { (yr, mo, _) ->
            activeTx.filter {
                it.kind == "EXPENSE" && java.util.Calendar.getInstance().apply { timeInMillis = it.paymentDateEpoch }.let { c ->
                    c.get(java.util.Calendar.YEAR) == yr && c.get(java.util.Calendar.MONTH) == mo
                }
            }.sumOf { it.amountTry }
        }
        val chartLeft = 86f
        val chartRight = 548f
        val chartTop = y + 8f
        val chartBottom = y + 148f
        val chartHeight = chartBottom - chartTop
        val lineMax = (monthlyIncome + monthlyExpense + listOf(1.0)).max()

        // Horizontal grid lines
        val gridPaint = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 0.8f
        }
        for (step in 0..4) {
            val gy = chartTop + (chartHeight * step / 4f)
            canvas.drawLine(chartLeft, gy, chartRight, gy, gridPaint)
            val tickVal = lineMax * (1.0 - step / 4.0)
            canvas.drawText(FinanceFormatters.formatCompactMoney(tickVal), 32f, gy + 3f, mutedPaint)
        }
        val xStep = if (monthBuckets.size > 1) (chartRight - chartLeft) / (monthBuckets.size - 1) else 0f
        fun drawSeries(values: List<Double>, seriesColor: Int) {
            val strokePaint = Paint().apply {
                color = seriesColor
                strokeWidth = 2.4f
                isAntiAlias = true
                style = Paint.Style.STROKE
            }
            val dotPaint = Paint().apply {
                color = seriesColor
                isAntiAlias = true
                style = Paint.Style.FILL
            }
            var prevX = 0f
            var prevY = 0f
            values.forEachIndexed { idx, v ->
                val cx = chartLeft + idx * xStep
                val cy = chartBottom - ((v / lineMax) * chartHeight).toFloat()
                if (idx > 0) canvas.drawLine(prevX, prevY, cx, cy, strokePaint)
                canvas.drawCircle(cx, cy, 3.5f, dotPaint)
                prevX = cx
                prevY = cy
            }
        }
        drawSeries(monthlyIncome, Color.parseColor("#16A34A"))
        drawSeries(monthlyExpense, Color.parseColor("#DC2626"))
        monthBuckets.forEachIndexed { idx, (_, _, lbl) ->
            val cx = chartLeft + idx * xStep
            canvas.drawText(lbl, cx - 10f, chartBottom + 14f, mutedPaint)
        }
        // Legend for line chart
        canvas.drawRoundRect(RectF(360f, y - 10f, 372f, y - 2f), 2f, 2f, Paint().apply { color = Color.parseColor("#16A34A") })
        canvas.drawText("Gelir", 376f, y - 2f, mutedPaint)
        canvas.drawRoundRect(RectF(428f, y - 10f, 440f, y - 2f), 2f, 2f, Paint().apply { color = Color.parseColor("#DC2626") })
        canvas.drawText("Gider", 444f, y - 2f, mutedPaint)

        // Start Page 2 for Detailed Record Table with clean pagination
        pdf.finishPage(page)
        pageNumber++
        page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
        canvas = page.canvas
        y = 48f
        canvas.drawText("Detaylı Kayıt Tablosu (Sayfa $pageNumber)", 32f, y, sectionPaint)
        y += 18f

        val rows: List<Triple<String, String, String>> = when (scope) {
            ExportScope.DEBTS -> activeDebts.map {
                Triple(it.title, "${it.personOrBank} (${it.currency})", FinanceFormatters.formatMoney(it.remainingAmount * it.rateAtBorrowDate))
            }
            ExportScope.INCOMES -> activeTx.filter { it.kind == "INCOME" }.map {
                Triple(it.title, "${it.category} • ${FinanceFormatters.formatDate(it.paymentDateEpoch)}", FinanceFormatters.formatMoney(it.amountTry))
            }
            ExportScope.EXPENSES -> activeTx.filter { it.kind == "EXPENSE" }.map {
                Triple(it.title, "${it.category} (KDV %${it.vatRate.toInt()})", FinanceFormatters.formatMoney(it.amountTry))
            }
            ExportScope.CARD_STATEMENT -> activeAcc.filter { it.accountType == "KREDI_KARTI" }.map {
                Triple("${it.bankName} *${it.last4Digits ?: "----"}", "Limit: ${FinanceFormatters.formatMoney(it.creditLimit)}", "Borç: ${FinanceFormatters.formatMoney(it.currentDebt)}")
            }
            ExportScope.ALL -> activeTx.map {
                Triple("${it.kindEnum.label}: ${it.title}", "${it.category} • ${FinanceFormatters.formatDate(it.paymentDateEpoch)}", FinanceFormatters.formatMoney(it.amountTry))
            }
        }

        if (rows.isEmpty()) {
            canvas.drawText("Seçili kapsamda görüntülenecek kayıt bulunmuyor.", 32f, y, bodyPaint)
        } else {
            rows.forEach { (col1, col2, col3) ->
                if (y > 798f) {
                    pdf.finishPage(page)
                    pageNumber++
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
                    canvas = page.canvas
                    y = 48f
                    canvas.drawText("Detaylı Kayıt Tablosu (Sayfa $pageNumber)", 32f, y, sectionPaint)
                    y += 18f
                }
                canvas.drawText(col1.take(28), 32f, y, bodyPaint)
                canvas.drawText(col2.take(32), 215f, y, bodyPaint)
                canvas.drawText(col3, 442f, y, bodyPaint)
                y += 18f
                canvas.drawLine(32f, y - 12f, 563f, y - 12f, linePaint)
            }
        }

        pdf.finishPage(page)
        FileOutputStream(file).use { out ->
            pdf.writeTo(out)
        }
        pdf.close()
    }

    private fun writeExcelXmlReport(
        file: File,
        scope: ExportScope,
        transactions: List<FinanceTransaction>,
        debts: List<DebtRecord>,
        accounts: List<BankAccount>
    ) {
        val activeTx = transactions.filter { !it.deleted && !it.archived && !it.hidden }
        val activeDebts = debts.filter { !it.deleted && !it.archived && !it.hidden }
        val activeAcc = accounts.filter { !it.deleted && !it.archived }

        val sb = StringBuilder()
        sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.appendLine("""<?mso-application progid="Excel.Sheet"?>""")
        sb.appendLine("""<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet" xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet">""")
        sb.appendLine("""<Worksheet ss:Name="${escapeXml(scope.label.take(28))}"><Table>""")

        fun addRow(vararg cells: String) {
            sb.append("<Row>")
            cells.forEach { c ->
                sb.append("""<Cell><Data ss:Type="String">${escapeXml(c)}</Data></Cell>""")
            }
            sb.appendLine("</Row>")
        }

        addRow("Başlık", "Kategori / Taraf", "Tarih", "Tutar (TRY)", "KDV / Kur Detayı")

        when (scope) {
            ExportScope.DEBTS -> activeDebts.forEach { d ->
                addRow(
                    d.title,
                    "${d.directionEnum.label} - ${d.personOrBank}",
                    FinanceFormatters.formatDate(d.borrowDateEpoch),
                    "%.2f".format(d.remainingAmount * d.rateAtBorrowDate),
                    "${d.remainingAmount} ${d.currency}"
                )
            }
            ExportScope.INCOMES -> activeTx.filter { it.kind == "INCOME" }.forEach { t ->
                addRow(t.title, t.category, FinanceFormatters.formatDate(t.paymentDateEpoch), "%.2f".format(t.amountTry), t.familyMember ?: "-")
            }
            ExportScope.EXPENSES -> activeTx.filter { it.kind == "EXPENSE" }.forEach { t ->
                addRow(t.title, t.category, FinanceFormatters.formatDate(t.paymentDateEpoch), "%.2f".format(t.amountTry), "KDV %${t.vatRate} (${"%.2f".format(t.vatAmount)} TL)")
            }
            ExportScope.CARD_STATEMENT -> activeAcc.filter { it.accountType == "KREDI_KARTI" }.forEach { a ->
                addRow("${a.bankName} - ${a.accountName}", "Son 4: ${a.last4Digits ?: "-"}", "Ekstre Günü: ${a.statementDay ?: "-"}", "%.2f".format(a.currentDebt), "Limit: ${"%.2f".format(a.creditLimit)}")
            }
            ExportScope.ALL -> activeTx.forEach { t ->
                addRow("${t.kindEnum.label}: ${t.title}", t.category, FinanceFormatters.formatDate(t.paymentDateEpoch), "%.2f".format(t.amountTry), "KDV: ${"%.2f".format(t.vatAmount)}")
            }
        }

        sb.appendLine("</Table></Worksheet></Workbook>")
        file.writeText(sb.toString(), Charsets.UTF_8)
    }

    suspend fun exportSalaryHistoryAndShare(
        context: Context,
        format: ExportFormat,
        rows: List<com.example.model.SalaryExportRow>,
        storageTreeUri: String = ""
    ): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val timestamp = System.currentTimeMillis()
            val fileName = "CebimdeHesap_maas_gecmisi_$timestamp.${format.ext}"
            val outFile = File(exportDir, fileName)

            when (format) {
                ExportFormat.PDF -> writeSalaryPdf(outFile, rows)
                ExportFormat.EXCEL -> writeSalaryExcel(outFile, rows)
            }

            if (storageTreeUri.isNotBlank()) {
                runCatching {
                    val treeUri = Uri.parse(storageTreeUri)
                    val hasWrite = context.contentResolver.persistedUriPermissions.any {
                        it.uri == treeUri && it.isWritePermission
                    }
                    if (hasWrite) {
                        val docId = DocumentsContract.getTreeDocumentId(treeUri)
                        val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        val createdUri = DocumentsContract.createDocument(
                            context.contentResolver,
                            parentUri,
                            format.mime,
                            fileName
                        )
                        if (createdUri != null) {
                            context.contentResolver.openOutputStream(createdUri)?.use { out ->
                                FileInputStream(outFile).use { input -> input.copyTo(out) }
                            }
                        }
                    }
                }
            }

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun writeSalaryPdf(file: File, rows: List<com.example.model.SalaryExportRow>) {
        val pdf = PdfDocument()
        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
        var canvas = page.canvas

        val headerPaint = Paint().apply { color = Color.parseColor("#0B6E4F"); style = Paint.Style.FILL }
        val titlePaint = Paint().apply {
            color = Color.WHITE; textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true
        }
        val subtitlePaint = Paint().apply { color = Color.parseColor("#D2F7E5"); textSize = 10f; isAntiAlias = true }
        val boldPaint = Paint().apply {
            color = Color.parseColor("#0F172A"); textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true
        }
        val bodyPaint = Paint().apply { color = Color.parseColor("#1E293B"); textSize = 9f; isAntiAlias = true }
        val mutedPaint = Paint().apply { color = Color.parseColor("#64748B"); textSize = 8.5f; isAntiAlias = true }
        val linePaint = Paint().apply { color = Color.parseColor("#CBD5E1"); strokeWidth = 0.6f }

        canvas.drawRect(0f, 0f, 595f, 72f, headerPaint)
        canvas.drawText("CEBİMDE HESAP - MAAŞ & ZAM GEÇMİŞİ", 28f, 34f, titlePaint)
        canvas.drawText(
            "Oluşturulma: ${FinanceFormatters.formatDate(System.currentTimeMillis())} • Ara aylar ve yatış günü USD kuru dahildir (${rows.size} ay)",
            28f, 54f, subtitlePaint
        )

        var y = 96f
        fun drawHeader() {
            canvas.drawText("Dönem", 28f, y, boldPaint)
            canvas.drawText("Yatış Tarihi", 128f, y, boldPaint)
            canvas.drawText("Net Maaş (TL)", 225f, y, boldPaint)
            canvas.drawText("USD Kuru", 345f, y, boldPaint)
            canvas.drawText("USD Değeri", 425f, y, boldPaint)
            canvas.drawText("Tip", 515f, y, boldPaint)
            y += 6f
            canvas.drawLine(28f, y, 567f, y, linePaint)
            y += 14f
        }
        drawHeader()

        rows.forEach { row ->
            if (y > 785f) {
                pdf.finishPage(page)
                pageNumber++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
                canvas = page.canvas
                y = 44f
                drawHeader()
            }
            val paint = if (row.isInterpolated) mutedPaint else bodyPaint
            canvas.drawText(row.periodLabel.take(16), 28f, y, paint)
            canvas.drawText(FinanceFormatters.formatDate(row.paydayEpoch), 128f, y, paint)
            canvas.drawText(FinanceFormatters.formatMoney(row.amountTry), 225f, y, paint)
            canvas.drawText("%.2f ₺".format(row.usdRate), 345f, y, paint)
            canvas.drawText("%.2f $".format(row.amountUsd), 425f, y, paint)
            canvas.drawText(if (row.isInterpolated) "Ara Ay" else "Zam/Kayıt", 515f, y, paint)
            y += 15f
            canvas.drawLine(28f, y - 10f, 567f, y - 10f, linePaint)
        }

        if (rows.isNotEmpty()) {
            val totalTry = rows.sumOf { it.amountTry }
            val totalUsd = rows.sumOf { it.amountUsd }
            y += 10f
            if (y > 800f) {
                pdf.finishPage(page)
                pageNumber++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
                canvas = page.canvas
                y = 48f
            }
            canvas.drawText(
                "TOPLAM (${rows.size} ay): ${FinanceFormatters.formatMoney(totalTry)}  •  ≈ ${"%,.2f".format(totalUsd)} USD",
                28f, y, boldPaint
            )
        }

        pdf.finishPage(page)
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
    }

    private fun writeSalaryExcel(file: File, rows: List<com.example.model.SalaryExportRow>) {
        val sb = StringBuilder()
        sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.appendLine("""<?mso-application progid="Excel.Sheet"?>""")
        sb.appendLine("""<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet" xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet">""")
        sb.appendLine("""<Worksheet ss:Name="Maas Gecmisi"><Table>""")

        fun addRow(vararg cells: String) {
            sb.append("<Row>")
            cells.forEach { c -> sb.append("""<Cell><Data ss:Type="String">${escapeXml(c)}</Data></Cell>""") }
            sb.appendLine("</Row>")
        }

        addRow("Dönem", "Yatış Tarihi", "Net Maaş (TRY)", "Yatış Günü USD Kuru", "USD Değeri ($)", "Kayıt Türü")
        rows.forEach { row ->
            addRow(
                row.periodLabel,
                FinanceFormatters.formatDate(row.paydayEpoch),
                "%.2f".format(row.amountTry),
                "%.4f".format(row.usdRate),
                "%.2f".format(row.amountUsd),
                if (row.isInterpolated) "Ara Ay" else "Zam / Kayıt"
            )
        }
        val totalTry = rows.sumOf { it.amountTry }
        val totalUsd = rows.sumOf { it.amountUsd }
        addRow("TOPLAM", "${rows.size} ay", "%.2f".format(totalTry), "-", "%.2f".format(totalUsd), "-")

        sb.appendLine("</Table></Worksheet></Workbook>")
        file.writeText(sb.toString(), Charsets.UTF_8)
    }

    private fun escapeXml(input: String): String =
        input.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
}
