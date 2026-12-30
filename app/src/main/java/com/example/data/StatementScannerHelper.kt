package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.InputStreamReader
import java.util.zip.ZipInputStream

data class StatementPayload(
    val fileName: String,
    val rawText: String,
    val bitmaps: List<Bitmap>
)

object StatementScannerHelper {

    suspend fun extractStatementPayload(
        context: Context,
        uri: Uri,
        maxPages: Int = 4
    ): Result<StatementPayload> =
        withContext(Dispatchers.IO) {
            try {
                val fileName = resolveFileName(context, uri)
                val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
                val lowerName = fileName.lowercase()

                if (mime.contains("pdf") || lowerName.endsWith(".pdf")) {
                    val bitmaps = DeviceBridge.renderPdfPagesToBitmaps(context, uri, maxPages = maxPages)
                    if (bitmaps.isEmpty()) {
                        return@withContext Result.failure(IllegalStateException("PDF ekstre sayfaları okunamadı."))
                    }
                    return@withContext Result.success(
                        StatementPayload(
                            fileName = fileName,
                            rawText = "Dosya Adı: $fileName (PDF Ekstre - ${bitmaps.size} sayfa)",
                            bitmaps = bitmaps
                        )
                    )
                }

                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: return@withContext Result.failure(IllegalStateException("Dosya içeriği okunamadı."))

                // Check for legacy binary OLE2 .xls (D0 CF 11 E0) which cannot be read as XML/text
                val isLegacyBinaryXls = bytes.size >= 4 &&
                    bytes[0] == 0xD0.toByte() && bytes[1] == 0xCF.toByte() &&
                    bytes[2] == 0x11.toByte() && bytes[3] == 0xE0.toByte()
                if (isLegacyBinaryXls) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            "Eski ikili Excel (.xls) biçimi doğrudan okunamıyor. Lütfen dosyayı Excel'de .xlsx, .csv veya PDF olarak kaydedip tekrar deneyin."
                        )
                    )
                }

                // Check for OOXML .xlsx (ZIP signature PK\x03\x04)
                val isZipXlsx = bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()
                val extractedText = if (isZipXlsx || lowerName.endsWith(".xlsx")) {
                    extractXlsxText(bytes).ifBlank { extractTextWithFallbackEncoding(bytes) }
                } else {
                    extractTextWithFallbackEncoding(bytes)
                }

                if (extractedText.isBlank()) {
                    return@withContext Result.failure(
                        IllegalStateException("Ekstre dosyasında okunabilir metin/satır bulunamadı.")
                    )
                }

                Result.success(
                    StatementPayload(
                        fileName = fileName,
                        rawText = "Dosya Adı: $fileName\n\n${extractedText.take(28_000)}",
                        bitmaps = emptyList()
                    )
                )
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun resolveFileName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val name = c.getString(0)
                if (!name.isNullOrBlank()) return name
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "ekstre"
    }

    private fun extractTextWithFallbackEncoding(bytes: ByteArray): String {
        val utf8 = bytes.toString(Charsets.UTF_8).removePrefix("\uFEFF")
        val decoded = if (utf8.contains('\uFFFD')) {
            runCatching { bytes.toString(charset("Windows-1254")).removePrefix("\uFEFF") }.getOrDefault(utf8)
        } else {
            utf8
        }
        // Strip XML/HTML tags neatly when reading SpreadsheetML (.xls XML) or HTML-exported bank .xls files
        return if (decoded.contains("<Row", ignoreCase = true) || decoded.contains("<tr", ignoreCase = true)) {
            decoded
                .replace(Regex("</(Row|row|tr|TR)>"), "\n")
                .replace(Regex("</(Cell|cell|td|TD|th|TH|Data|data)>"), " | ")
                .replace(Regex("<[^>]+>"), "")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&nbsp;", " ")
                .lines()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .joinToString("\n")
        } else {
            decoded
        }
    }

    private fun extractXlsxText(zipBytes: ByteArray): String {
        val sharedStrings = mutableListOf<String>()
        val sheets = linkedMapOf<String, ByteArray>()
        var stylesBytes: ByteArray? = null

        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val name = entry.name
                if (!entry.isDirectory) {
                    val data = zis.readBytes()
                    when {
                        name == "xl/sharedStrings.xml" -> parseSharedStrings(data, sharedStrings)
                        name == "xl/styles.xml" -> stylesBytes = data
                        name.startsWith("xl/worksheets/sheet") && name.endsWith(".xml") -> sheets[name] = data
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        if (sheets.isEmpty()) return ""
        val dateStyleIndices = stylesBytes?.let { parseDateStyleIndices(it) }.orEmpty()
        val sb = StringBuilder()
        sheets.entries.sortedBy { it.key }.take(5).forEach { (_, xmlBytes) ->
            parseWorksheetRows(xmlBytes, sharedStrings, dateStyleIndices, sb)
        }
        return sb.toString()
    }

    private fun parseDateStyleIndices(stylesBytes: ByteArray): Set<Int> {
        val customDateFmtIds = mutableSetOf<Int>()
        val dateXfIndices = mutableSetOf<Int>()
        val builtInDateFmtIds = setOf(14, 15, 16, 17, 18, 19, 20, 21, 22, 27, 28, 29, 30, 31, 36, 45, 46, 47, 50, 51, 57, 58)
        runCatching {
            val parser = Xml.newPullParser()
            parser.setInput(InputStreamReader(ByteArrayInputStream(stylesBytes), Charsets.UTF_8))
            var event = parser.eventType
            var insideCellXfs = false
            var xfIdx = 0
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> when (parser.name) {
                        "numFmt" -> {
                            val id = parser.getAttributeValue(null, "numFmtId")?.toIntOrNull()
                            val code = parser.getAttributeValue(null, "formatCode").orEmpty().lowercase()
                            val stripped = code.replace(Regex("\"[^\"]*\"|\\[[^\\]]*\\]"), "")
                            if (id != null && (stripped.contains('y') || stripped.contains('d') || (stripped.contains('m') && !stripped.contains("0.0")))) {
                                customDateFmtIds += id
                            }
                        }
                        "cellXfs" -> {
                            insideCellXfs = true
                            xfIdx = 0
                        }
                        "xf" -> if (insideCellXfs) {
                            val fmtId = parser.getAttributeValue(null, "numFmtId")?.toIntOrNull()
                            if (fmtId != null && (fmtId in builtInDateFmtIds || fmtId in customDateFmtIds)) {
                                dateXfIndices += xfIdx
                            }
                            xfIdx++
                        }
                    }
                    XmlPullParser.END_TAG -> if (parser.name == "cellXfs") insideCellXfs = false
                }
                event = parser.next()
            }
        }
        return dateXfIndices
    }

    private fun formatExcelSerialDate(raw: String): String? {
        val serial = raw.toDoubleOrNull() ?: return null
        if (!serial.isFinite() || serial < 36526.0 || serial > 73050.0) return null // ~2000..2100
        val wholeDays = serial.toLong()
        val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Europe/Istanbul")).apply {
            clear()
            set(1899, java.util.Calendar.DECEMBER, 30, 12, 0, 0)
            add(java.util.Calendar.DAY_OF_YEAR, wholeDays.toInt())
        }
        val d = cal.get(java.util.Calendar.DAY_OF_MONTH)
        val m = cal.get(java.util.Calendar.MONTH) + 1
        val y = cal.get(java.util.Calendar.YEAR)
        return "%02d/%02d/%04d".format(d, m, y)
    }

    private fun parseSharedStrings(xmlBytes: ByteArray, out: MutableList<String>) {
        runCatching {
            val parser = Xml.newPullParser()
            parser.setInput(InputStreamReader(ByteArrayInputStream(xmlBytes), Charsets.UTF_8))
            var event = parser.eventType
            var insideSi = false
            val current = StringBuilder()
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        if (parser.name == "si") {
                            insideSi = true
                            current.clear()
                        }
                    }
                    XmlPullParser.TEXT -> {
                        if (insideSi) current.append(parser.text)
                    }
                    XmlPullParser.END_TAG -> {
                        if (parser.name == "si") {
                            out.add(current.toString().trim())
                            insideSi = false
                        }
                    }
                }
                event = parser.next()
            }
        }
    }

    private fun parseWorksheetRows(
        xmlBytes: ByteArray,
        sharedStrings: List<String>,
        dateStyleIndices: Set<Int>,
        out: StringBuilder
    ) {
        runCatching {
            val parser = Xml.newPullParser()
            parser.setInput(InputStreamReader(ByteArrayInputStream(xmlBytes), Charsets.UTF_8))
            var event = parser.eventType
            var cellType: String? = null
            var cellStyleIdx: Int? = null
            var inValueTag = false
            val rowCells = mutableListOf<String>()
            val valueBuf = StringBuilder()

            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> when (parser.name) {
                        "row" -> rowCells.clear()
                        "c" -> {
                            cellType = parser.getAttributeValue(null, "t")
                            cellStyleIdx = parser.getAttributeValue(null, "s")?.toIntOrNull()
                        }
                        "v", "t" -> {
                            inValueTag = true
                            valueBuf.clear()
                        }
                    }
                    XmlPullParser.TEXT -> if (inValueTag) valueBuf.append(parser.text)
                    XmlPullParser.END_TAG -> when (parser.name) {
                        "v", "t" -> {
                            if (inValueTag) {
                                val raw = valueBuf.toString().trim()
                                val textVal = when {
                                    cellType == "s" -> raw.toIntOrNull()?.let { idx -> sharedStrings.getOrNull(idx) } ?: raw
                                    (cellType == null || cellType == "n") && cellStyleIdx != null && cellStyleIdx in dateStyleIndices ->
                                        formatExcelSerialDate(raw) ?: raw
                                    else -> raw
                                }
                                if (textVal.isNotBlank()) rowCells.add(textVal)
                                inValueTag = false
                            }
                        }
                        "c" -> {
                            cellType = null
                            cellStyleIdx = null
                        }
                        "row" -> {
                            if (rowCells.isNotEmpty()) {
                                out.appendLine(rowCells.joinToString(" | "))
                            }
                        }
                    }
                }
                event = parser.next()
            }
        }
    }
}
