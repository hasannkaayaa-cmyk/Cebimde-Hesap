package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.model.AppLanguage
import com.example.model.BugNoteEntry
import com.example.model.FinanceFormatters
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.sheets.copyPlainTextToClipboard
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.WarningAmber
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val BugAccentOrange = Color(0xFFEA580C)

private enum class BugFilterTab { ALL, OPEN, BUG, IDEA, NOTE, WITH_IMAGE, RESOLVED, ARCHIVED }

private val AppScreenSectionOptionsTr = listOf(
    "Özet",
    "Gider / Borç",
    "Gelir / Bütçe",
    "Banka & Kart",
    "Aile",
    "Rapor / YZ",
    "Hesap & Ayarlar",
    "Bildirimler",
    "Döviz & Emtia",
    "Hızlı Ekle",
    "Fiş Tarama",
    "Yüzen Buton",
    "Diğer"
)

private val AppScreenSectionOptionsEn = listOf(
    "Summary",
    "Expense / Debt",
    "Income / Budget",
    "Bank & Cards",
    "Family",
    "Report / AI",
    "Account & Settings",
    "Notifications",
    "FX & Commodity",
    "Quick Add",
    "Receipt Scanner",
    "Floating Hub",
    "Other"
)

private fun categoryColor(cat: String): Color = when (cat.uppercase()) {
    "ONERI" -> InfoBlue
    "NOT" -> IncomeGreen
    else -> BugAccentOrange
}

private fun categoryLabel(cat: String, isEn: Boolean): String = when (cat.uppercase()) {
    "ONERI" -> if (isEn) "Idea" else "Öneri"
    "NOT" -> if (isEn) "Note" else "Not"
    else -> if (isEn) "Bug" else "Hata"
}

private fun categoryIcon(cat: String) = when (cat.uppercase()) {
    "ONERI" -> Icons.Rounded.Lightbulb
    "NOT" -> Icons.Rounded.NoteAlt
    else -> Icons.Rounded.BugReport
}

/**
 * Copies an image chosen from the zero-permission Android Photo Picker into
 * app-private filesDir/bug_screenshots/ so it stays accessible after restarts.
 */
private suspend fun persistScreenshotToAppStorage(context: Context, sourceUri: Uri): String? =
    withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "bug_screenshots").apply { if (!exists()) mkdirs() }
            val dest = File(dir, "bug_${UUID.randomUUID()}.jpg")
            val rawBytes = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
                ?: return@withContext null
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, opts)
            var sample = 1
            val maxDim = 1600
            while (opts.outWidth / sample > maxDim || opts.outHeight / sample > maxDim) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            if (decoded != null) {
                FileOutputStream(dest).use { out ->
                    decoded.compress(Bitmap.CompressFormat.JPEG, 82, out)
                }
                decoded.recycle()
            } else {
                dest.writeBytes(rawBytes)
            }
            dest.absolutePath
        }.getOrNull()
    }

private fun decodeScaledBitmap(path: String, maxDim: Int = 900): Bitmap? = runCatching {
    val file = File(path)
    if (!file.exists()) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    var sample = 1
    while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
        sample *= 2
    }
    BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
}.getOrNull()

private fun formatSingleBugEntry(entry: BugNoteEntry, isEn: Boolean): String = buildString {
    val status = if (entry.resolved) (if (isEn) "Resolved" else "Çözüldü") else (if (isEn) "Open" else "Açık")
    append("[${categoryLabel(entry.category, isEn)} • $status] ")
    append(FinanceFormatters.formatDate(entry.createdAtEpoch))
    if (entry.screenName.isNotBlank()) {
        append(" • ${entry.screenName}")
    }
    append("\n")
    append(entry.text)
    if (entry.errorMessage.isNotBlank()) {
        append("\n${if (isEn) "Error" else "Hata Mesajı"}: ${entry.errorMessage}")
    }
    if (!entry.screenshotPath.isNullOrBlank()) {
        append("\n(${if (isEn) "Screenshot attached" else "Ekran görüntüsü ekli"})")
    }
}

private fun formatBugEntriesForExport(entries: List<BugNoteEntry>, isEn: Boolean): String =
    entries.mapIndexed { idx, e -> "${idx + 1}. ${formatSingleBugEntry(e, isEn)}" }.joinToString("\n\n")

private fun shareBugEntryWithScreenshot(context: Context, entry: BugNoteEntry, isEn: Boolean) {
    val text = formatSingleBugEntry(entry, isEn)
    val file = entry.screenshotPath?.let { File(it) }?.takeIf { it.exists() }
    val sendIntent = if (file != null) {
        val uri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull()
        if (uri != null) {
            Intent(Intent.ACTION_SEND).apply {
                type = "image/*"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, text)
                putExtra(Intent.EXTRA_SUBJECT, "Cebimde Hesap - Hata Bildirimi")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
                putExtra(Intent.EXTRA_SUBJECT, "Cebimde Hesap - Hata Bildirimi")
            }
        }
    } else {
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            putExtra(Intent.EXTRA_SUBJECT, "Cebimde Hesap - Hata Bildirimi")
        }
    }
    runCatching {
        context.startActivity(
            Intent.createChooser(sendIntent, if (isEn) "Share report" else "Hata bildirimini paylaş")
        )
    }
}

private fun shareAllBugEntries(context: Context, entries: List<BugNoteEntry>, isEn: Boolean) {
    val text = formatBugEntriesForExport(entries, isEn)
    val uris = ArrayList<Uri>()
    entries.forEach { e ->
        val file = e.screenshotPath?.let { File(it) }?.takeIf { it.exists() } ?: return@forEach
        runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull()?.let { uris.add(it) }
    }
    val intent = if (uris.isNotEmpty()) {
        Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            putExtra(Intent.EXTRA_TEXT, text)
            putExtra(Intent.EXTRA_SUBJECT, "Cebimde Hesap - Hata & Not Listesi (${entries.size})")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    } else {
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            putExtra(Intent.EXTRA_SUBJECT, "Cebimde Hesap - Hata & Not Listesi (${entries.size})")
        }
    }
    runCatching {
        context.startActivity(
            Intent.createChooser(intent, if (isEn) "Share bug list" else "Hata listesini paylaş")
        )
    }
}

private suspend fun exportPendingBugNotesToPdf(
    context: Context,
    entries: List<BugNoteEntry>,
    isEn: Boolean
): Result<File> = withContext(Dispatchers.IO) {
    runCatching {
        val pageWidth = 595 // A4 width in pt
        val pageHeight = 842 // A4 height in pt
        val margin = 36f
        val contentWidth = (pageWidth - margin * 2).toInt()
        val maxY = pageHeight - margin

        val pdf = PdfDocument()
        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas: Canvas = page.canvas
        var y = margin

        fun newPage() {
            pdf.finishPage(page)
            pageNumber++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page.canvas
            y = margin
        }

        fun drawWrappedText(text: String, paint: TextPaint, width: Int, x: Float, lineSpacing: Float = 1.2f): Float {
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, lineSpacing)
                .build()
            if (y + layout.height > maxY && y > margin + 20f) {
                newPage()
            }
            canvas.save()
            canvas.translate(x, y)
            layout.draw(canvas)
            canvas.restore()
            return layout.height.toFloat()
        }

        val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.rgb(22, 58, 138)
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.rgb(219, 234, 254)
            textSize = 10.5f
        }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = AndroidColor.rgb(203, 213, 225)
        }
        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = AndroidColor.rgb(15, 23, 42)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 11f
            color = AndroidColor.rgb(30, 41, 59)
        }
        val errorPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 9.5f
            color = AndroidColor.rgb(185, 28, 28)
            typeface = Typeface.MONOSPACE
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 9f
            color = AndroidColor.rgb(100, 116, 139)
        }

        // Cover header bar
        val headerRect = RectF(margin, y, pageWidth - margin, y + 66f)
        canvas.drawRoundRect(headerRect, 10f, 10f, headerBgPaint)
        canvas.drawText(
            if (isEn) "Cebimde Hesap — Open Bugs & Notes" else "Cebimde Hesap — Açık Hata & Öneriler",
            margin + 16f,
            y + 28f,
            titlePaint
        )
        val imageTotal = entries.count { !it.screenshotPath.isNullOrBlank() }
        val dateStr = FinanceFormatters.formatDate(System.currentTimeMillis())
        canvas.drawText(
            if (isEn) {
                "$dateStr • ${entries.size} pending item(s) • $imageTotal screenshot(s)"
            } else {
                "$dateStr • ${entries.size} bekleyen kayıt • $imageTotal ekran görüntüsü"
            },
            margin + 16f,
            y + 49f,
            subtitlePaint
        )
        y += 82f

        entries.forEachIndexed { idx, entry ->
            val headerLine = buildString {
                append("${idx + 1}. [${categoryLabel(entry.category, isEn)}]")
                if (entry.screenName.isNotBlank()) append(" • ${entry.screenName}")
                append(" • ${FinanceFormatters.formatDate(entry.createdAtEpoch)}")
            }
            val bitmap = entry.screenshotPath?.let { path ->
                decodeScaledBitmap(path, maxDim = 1100)
            }

            // Start a fresh page if remaining space is too small for the item header + first lines
            if (y > maxY - 120f) {
                newPage()
            }

            val topCardY = y
            val innerPad = 12f
            val innerW = contentWidth - (innerPad * 2).toInt()
            y += innerPad

            // Accent left stripe color
            val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = when (entry.category.uppercase()) {
                    "ONERI" -> AndroidColor.rgb(37, 99, 235)
                    "NOT" -> AndroidColor.rgb(22, 163, 74)
                    else -> AndroidColor.rgb(234, 88, 12)
                }
            }

            val headerH = drawWrappedText(headerLine, badgeTextPaint, innerW, margin + innerPad, 1.15f)
            y += headerH + 6f

            if (entry.text.isNotBlank()) {
                val bodyH = drawWrappedText(entry.text, bodyPaint, innerW, margin + innerPad, 1.25f)
                y += bodyH + 6f
            }

            if (entry.errorMessage.isNotBlank()) {
                val errPrefix = if (isEn) "Error: " else "Hata: "
                val errH = drawWrappedText(errPrefix + entry.errorMessage, errorPaint, innerW, margin + innerPad, 1.2f)
                y += errH + 6f
            }

            if (bitmap != null) {
                val maxImgW = innerW.toFloat()
                val maxImgH = 380f
                val ratio = minOf(maxImgW / bitmap.width.toFloat(), maxImgH / bitmap.height.toFloat(), 1f)
                val drawW = bitmap.width * ratio
                val drawH = bitmap.height * ratio

                if (y + drawH + 22f > maxY) {
                    // Close current card frame cleanly before moving image to next page
                    canvas.drawRoundRect(RectF(margin, topCardY, pageWidth - margin, y + 6f), 8f, 8f, cardBorderPaint)
                    canvas.drawRect(margin, topCardY + 4f, margin + 4f, y + 2f, stripePaint)
                    newPage()
                    val contLabel = if (isEn) {
                        "${idx + 1}. Screenshot (${categoryLabel(entry.category, isEn)})"
                    } else {
                        "${idx + 1}. Ekran Görüntüsü (${categoryLabel(entry.category, isEn)})"
                    }
                    val contH = drawWrappedText(contLabel, metaPaint, innerW, margin + innerPad, 1.15f)
                    y += contH + 6f
                }

                val imgLeft = margin + innerPad + (innerW - drawW) / 2f
                val destRect = RectF(imgLeft, y, imgLeft + drawW, y + drawH)
                canvas.drawBitmap(bitmap, null, destRect, Paint(Paint.FILTER_BITMAP_FLAG))
                canvas.drawRect(destRect, cardBorderPaint)
                y += drawH + 10f
                bitmap.recycle()
            } else if (!entry.screenshotPath.isNullOrBlank()) {
                val missingH = drawWrappedText(
                    if (isEn) "(Screenshot file missing)" else "(Ekran görüntüsü dosyası bulunamadı)",
                    metaPaint,
                    innerW,
                    margin + innerPad,
                    1.15f
                )
                y += missingH + 6f
            }

            y += 6f
            if (y > topCardY + innerPad + 8f) {
                canvas.drawRoundRect(RectF(margin, topCardY, pageWidth - margin, y), 8f, 8f, cardBorderPaint)
                canvas.drawRect(margin, topCardY + 4f, margin + 4f, y - 4f, stripePaint)
            }
            y += 14f
        }

        pdf.finishPage(page)

        val exportsDir = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }
        val fileName = "cebimde_hesap_acik_bildirimler_${System.currentTimeMillis()}.pdf"
        val outFile = File(exportsDir, fileName)
        FileOutputStream(outFile).use { fos ->
            pdf.writeTo(fos)
        }
        pdf.close()
        outFile
    }
}

private fun sharePdfFile(context: Context, file: File, count: Int, isEn: Boolean) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(
            Intent.EXTRA_SUBJECT,
            if (isEn) "Cebimde Hesap - Open Bugs & Notes ($count)"
            else "Cebimde Hesap - Açık Hata & Notlar ($count)"
        )
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        context.startActivity(
            Intent.createChooser(intent, if (isEn) "Share PDF" else "PDF'i paylaş")
        )
    }
}

@Composable
fun BugNotesStandalonePage(
    bugNotes: List<BugNoteEntry>,
    initialScreenName: String = "",
    initialErrorMessage: String = "",
    lastCapturedError: String? = null,
    pinnedIds: List<String> = emptyList(),
    lockedIds: Set<String> = emptySet(),
    onTogglePin: (String) -> Unit = {},
    onToggleLock: (String) -> Unit = {},
    onSetPinnedBulk: (List<String>, Boolean) -> Unit = { _, _ -> },
    onSetLockedBulk: (List<String>, Boolean) -> Unit = { _, _ -> },
    onAddNote: (text: String, category: String, screenName: String, errorMessage: String, screenshotPath: String?) -> Unit,
    onToggleResolved: (String) -> Unit,
    onToggleArchive: (id: String, archived: Boolean) -> Unit = { _, _ -> },
    onUpdateNote: (id: String, text: String, category: String, screenName: String, errorMessage: String) -> Unit = { _, _, _, _, _ -> },
    onRemoveNote: (String) -> Unit,
    onClearNotes: () -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isEn = LocalAppLanguage.current == AppLanguage.EN

    var composerExpanded by remember { mutableStateOf(true) }
    var selectedCategory by remember { mutableStateOf(if (initialErrorMessage.isNotBlank()) "HATA" else "HATA") }
    var screenField by remember(initialScreenName) { mutableStateOf(initialScreenName) }
    var noteText by remember { mutableStateOf("") }
    var errorField by remember(initialErrorMessage) { mutableStateOf(initialErrorMessage) }
    var pendingScreenshotPath by remember { mutableStateOf<String?>(null) }
    var isSavingImage by remember { mutableStateOf(false) }
    var isExportingPdf by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(BugFilterTab.ALL) }
    var previewImagePath by remember { mutableStateOf<String?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<BugNoteEntry?>(null) }
    var multiSelectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(listOf<String>()) }

    // If user arrives directly from an error snackbar, ensure composer is open
    LaunchedEffect(initialErrorMessage) {
        if (initialErrorMessage.isNotBlank()) {
            composerExpanded = true
            selectedCategory = "HATA"
            errorField = initialErrorMessage
        }
    }

    // Zero-permission Android Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            isSavingImage = true
            scope.launch {
                val saved = persistScreenshotToAppStorage(context, uri)
                pendingScreenshotPath?.let { old -> runCatching { File(old).delete() } }
                pendingScreenshotPath = saved
                isSavingImage = false
                if (saved == null) {
                    onShowMessage(if (isEn) "Could not attach image." else "Ekran görüntüsü eklenemedi.")
                }
            }
        }
    }

    val pendingBitmap = remember(pendingScreenshotPath) {
        pendingScreenshotPath?.let { decodeScaledBitmap(it, maxDim = 720) }
    }

    val activeNotes = remember(bugNotes) { bugNotes.filter { !it.archived } }
    val archivedNotes = remember(bugNotes) { bugNotes.filter { it.archived } }
    val openCount = remember(activeNotes) { activeNotes.count { !it.resolved } }
    val resolvedCount = remember(activeNotes) { activeNotes.count { it.resolved } }
    val imageCount = remember(activeNotes) { activeNotes.count { !it.screenshotPath.isNullOrBlank() } }
    val archivedCount = archivedNotes.size

    val filteredNotes = remember(bugNotes, searchQuery, activeFilter, pinnedIds) {
        val q = searchQuery.trim().lowercase()
        bugNotes.filter { entry ->
            val filterOk = when (activeFilter) {
                BugFilterTab.ALL -> !entry.archived
                BugFilterTab.OPEN -> !entry.archived && !entry.resolved
                BugFilterTab.BUG -> !entry.archived && entry.category.equals("HATA", ignoreCase = true)
                BugFilterTab.IDEA -> !entry.archived && entry.category.equals("ONERI", ignoreCase = true)
                BugFilterTab.NOTE -> !entry.archived && entry.category.equals("NOT", ignoreCase = true)
                BugFilterTab.WITH_IMAGE -> !entry.archived && !entry.screenshotPath.isNullOrBlank()
                BugFilterTab.RESOLVED -> !entry.archived && entry.resolved
                BugFilterTab.ARCHIVED -> entry.archived
            }
            if (!filterOk) return@filter false
            if (q.isEmpty()) return@filter true
            entry.text.lowercase().contains(q) ||
                entry.errorMessage.lowercase().contains(q) ||
                entry.screenName.lowercase().contains(q)
        }.sortedWith(
            compareBy<BugNoteEntry> {
                val pos = pinnedIds.indexOf(it.id)
                if (pos >= 0) pos else Int.MAX_VALUE
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Integrated Top Header (switches to multi-select action bar when rows are selected)
        Surface(
            color = if (multiSelectMode && selectedIds.isNotEmpty()) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (multiSelectMode && selectedIds.isNotEmpty()) {
                val allPinned = selectedIds.all { it in pinnedIds }
                val allLocked = selectedIds.all { it in lockedIds }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = {
                            multiSelectMode = false
                            selectedIds = emptyList()
                        },
                        modifier = Modifier.testTag("bug_multiselect_close")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = if (isEn) "Cancel" else "İptal")
                    }
                    Text(
                        text = if (isEn) "${selectedIds.size} selected" else "${selectedIds.size} seçili",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            onSetPinnedBulk(selectedIds, !allPinned)
                            multiSelectMode = false
                            selectedIds = emptyList()
                        },
                        modifier = Modifier.testTag("bug_multiselect_pin")
                    ) {
                        Icon(
                            Icons.Rounded.PushPin,
                            contentDescription = if (allPinned) (if (isEn) "Unpin" else "Sabitlemeyi kaldır") else (if (isEn) "Pin to Top" else "En başa sabitle")
                        )
                    }
                    IconButton(
                        onClick = {
                            onSetLockedBulk(selectedIds, !allLocked)
                            multiSelectMode = false
                            selectedIds = emptyList()
                        },
                        modifier = Modifier.testTag("bug_multiselect_lock")
                    ) {
                        Icon(
                            if (allLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                            contentDescription = if (allLocked) (if (isEn) "Unlock" else "Kilidi kaldır") else (if (isEn) "Lock" else "Kilitle")
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("bug_screen_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = if (isEn) "Back" else "Geri"
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (isEn) "Bug & Note List" else "Hata & Not Listesi",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                if (isEn) {
                                    append("$openCount open • $resolvedCount resolved")
                                    if (imageCount > 0) append(" • $imageCount image(s)")
                                    if (archivedCount > 0) append(" • $archivedCount archived")
                                } else {
                                    append("$openCount açık • $resolvedCount çözüldü")
                                    if (imageCount > 0) append(" • $imageCount görselli")
                                    if (archivedCount > 0) append(" • $archivedCount arşivde")
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (bugNotes.isNotEmpty()) {
                        val openEntries = activeNotes.filter { !it.resolved }.sortedWith(
                            compareBy<BugNoteEntry> {
                                val pos = pinnedIds.indexOf(it.id)
                                if (pos >= 0) pos else Int.MAX_VALUE
                            }
                        )
                        if (openEntries.isNotEmpty()) {
                            IconButton(
                                enabled = !isExportingPdf,
                                onClick = {
                                    isExportingPdf = true
                                    scope.launch {
                                        val res = exportPendingBugNotesToPdf(context, openEntries, isEn)
                                        isExportingPdf = false
                                        res.onSuccess { pdfFile ->
                                            sharePdfFile(context, pdfFile, openEntries.size, isEn)
                                        }.onFailure { err ->
                                            onShowMessage(
                                                if (isEn) "PDF export failed: ${err.localizedMessage ?: "Error"}"
                                                else "PDF oluşturulamadı: ${err.localizedMessage ?: "Hata"}"
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("bug_screen_export_pdf_button")
                            ) {
                                if (isExportingPdf) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        Icons.Rounded.PictureAsPdf,
                                        contentDescription = if (isEn) "Export open items as PDF" else "Bekleyenleri PDF olarak aktar"
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = {
                                copyPlainTextToClipboard(
                                    context = context,
                                    label = "Cebimde Hesap Hata Listesi",
                                    text = formatBugEntriesForExport(bugNotes, isEn)
                                )
                                onShowMessage(if (isEn) "All reports copied." else "Tüm bildirimler kopyalandı.")
                            },
                            modifier = Modifier.testTag("bug_screen_copy_all_button")
                        ) {
                            Icon(
                                Icons.Rounded.ContentCopy,
                                contentDescription = if (isEn) "Copy all" else "Tümünü kopyala"
                            )
                        }
                        IconButton(
                            onClick = { shareAllBugEntries(context, bugNotes, isEn) },
                            modifier = Modifier.testTag("bug_screen_share_all_button")
                        ) {
                            Icon(
                                Icons.Rounded.Share,
                                contentDescription = if (isEn) "Share all" else "Tümünü paylaş"
                            )
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthInMaxCentered(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Instant Report Composer
            item(key = "composer") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, BugAccentOrange.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { composerExpanded = !composerExpanded },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(BugAccentOrange.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.BugReport,
                                        contentDescription = null,
                                        tint = BugAccentOrange,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = if (isEn) "New Bug Report / Note" else "Yeni Hata / Not Ekle",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isEn) "Attach screenshot or error message"
                                        else "Ekran görüntüsü veya hata mesajı ekleyebilirsiniz",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            TextButton(onClick = { composerExpanded = !composerExpanded }) {
                                Text(
                                    if (composerExpanded) (if (isEn) "Hide" else "Gizle")
                                    else (if (isEn) "Open" else "Aç")
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = composerExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                // Type Selector Chips
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("HATA", "ONERI", "NOT").forEach { cat ->
                                        val selected = selectedCategory == cat
                                        val color = categoryColor(cat)
                                        FilterChip(
                                            selected = selected,
                                            onClick = { selectedCategory = cat },
                                            leadingIcon = {
                                                Icon(
                                                    categoryIcon(cat),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = { Text(categoryLabel(cat, isEn)) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = color.copy(alpha = 0.16f),
                                                selectedLabelColor = color,
                                                selectedLeadingIconColor = color
                                            ),
                                            modifier = Modifier.testTag("bug_category_chip_$cat")
                                        )
                                    }
                                }

                                // Screen / Section Name with dropdown picker + free text
                                var screenMenuExpanded by remember { mutableStateOf(false) }
                                val sectionOptions = if (isEn) AppScreenSectionOptionsEn else AppScreenSectionOptionsTr
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = screenField,
                                        onValueChange = { screenField = it },
                                        label = { Text(if (isEn) "Screen / Section (Optional)" else "Ekran / Bölüm (Opsiyonel)") },
                                        placeholder = { Text(if (isEn) "Select or type screen..." else "Bölüm seçin veya yazın...") },
                                        trailingIcon = {
                                            IconButton(
                                                onClick = { screenMenuExpanded = true },
                                                modifier = Modifier.testTag("bug_screen_dropdown_button")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.KeyboardArrowDown,
                                                    contentDescription = if (isEn) "Choose section" else "Bölüm seç"
                                                )
                                            }
                                        },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("bug_screen_name_input")
                                    )
                                    DropdownMenu(
                                        expanded = screenMenuExpanded,
                                        onDismissRequest = { screenMenuExpanded = false }
                                    ) {
                                        sectionOptions.forEach { sec ->
                                            DropdownMenuItem(
                                                text = { Text(sec) },
                                                onClick = {
                                                    screenField = sec
                                                    screenMenuExpanded = false
                                                }
                                            )
                                        }
                                        if (screenField.isNotBlank()) {
                                            HorizontalDivider()
                                            DropdownMenuItem(
                                                text = { Text(if (isEn) "Clear" else "Temizle", color = ExpenseRed) },
                                                onClick = {
                                                    screenField = ""
                                                    screenMenuExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }

                                // Main Description
                                OutlinedTextField(
                                    value = noteText,
                                    onValueChange = { noteText = it },
                                    label = { Text(if (isEn) "Description" else "Açıklama / Ne Oldu?") },
                                    placeholder = {
                                        Text(
                                            if (isEn) "Describe steps to reproduce or your idea..."
                                            else "Hatanın nasıl oluştuğunu veya notunuzu yazın..."
                                        )
                                    },
                                    minLines = 2,
                                    maxLines = 4,
                                    modifier = Modifier.fillMaxWidth().testTag("bug_description_input")
                                )

                                // Error Message Field + 1-tap attach last error
                                OutlinedTextField(
                                    value = errorField,
                                    onValueChange = { errorField = it },
                                    label = { Text(if (isEn) "Error Message / Code (Optional)" else "Hata Mesajı / Kodu (Opsiyonel)") },
                                    placeholder = { Text(if (isEn) "Paste error message here..." else "Varsa hata mesajını buraya yapıştırın...") },
                                    minLines = 1,
                                    maxLines = 3,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    modifier = Modifier.fillMaxWidth().testTag("bug_error_message_input")
                                )

                                if (!lastCapturedError.isNullOrBlank() && lastCapturedError != errorField) {
                                    Surface(
                                        onClick = {
                                            errorField = lastCapturedError
                                            selectedCategory = "HATA"
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = ExpenseRed.copy(alpha = 0.08f),
                                        border = BorderStroke(1.dp, ExpenseRed.copy(alpha = 0.30f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("bug_attach_last_error_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.ErrorOutline,
                                                contentDescription = null,
                                                tint = ExpenseRed,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    text = if (isEn) "Tap to attach last captured error" else "Son hatayı tek dokunuşla ekle",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = ExpenseRed
                                                )
                                                Text(
                                                    text = lastCapturedError,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }

                                // Attached Screenshot Preview
                                if (pendingBitmap != null) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(170.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                            .clickable { previewImagePath = pendingScreenshotPath }
                                    ) {
                                        Image(
                                            bitmap = pendingBitmap.asImageBitmap(),
                                            contentDescription = if (isEn) "Attached screenshot" else "Eklenen ekran görüntüsü",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.Black.copy(alpha = 0.65f),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(8.dp)
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    pendingScreenshotPath?.let { runCatching { File(it).delete() } }
                                                    pendingScreenshotPath = null
                                                },
                                                modifier = Modifier.testTag("bug_remove_screenshot_button")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Close,
                                                    contentDescription = if (isEn) "Remove screenshot" else "Ekran görüntüsünü kaldır",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Action Row: Attach Screenshot + Save
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        enabled = !isSavingImage,
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("bug_pick_screenshot_button")
                                    ) {
                                        Icon(
                                            Icons.Rounded.AddPhotoAlternate,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            if (isSavingImage) (if (isEn) "Loading..." else "Ekleniyor...")
                                            else if (pendingScreenshotPath != null) (if (isEn) "Change" else "Değiştir")
                                            else (if (isEn) "Screenshot" else "Görsel Ekle")
                                        )
                                    }

                                    Button(
                                        enabled = noteText.isNotBlank() || errorField.isNotBlank() || pendingScreenshotPath != null,
                                        onClick = {
                                            onAddNote(
                                                noteText,
                                                selectedCategory,
                                                screenField,
                                                errorField,
                                                pendingScreenshotPath
                                            )
                                            noteText = ""
                                            screenField = ""
                                            errorField = ""
                                            pendingScreenshotPath = null
                                            onShowMessage(if (isEn) "Saved to Bug & Note List." else "Hata & Not Listesine kaydedildi.")
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = BugAccentOrange,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("bug_save_entry_button")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isEn) "Save Report" else "Kaydet")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Search & Filters
            item(key = "filters") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (bugNotes.isNotEmpty()) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = if (isEn) "Clear search" else "Aramayı temizle")
                                    }
                                }
                            },
                            placeholder = { Text(if (isEn) "Search notes, screens, errors..." else "Not, ekran veya hata mesajı ara...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("bug_search_input")
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val chips = listOf(
                            BugFilterTab.ALL to (if (isEn) "All (${activeNotes.size})" else "Tümü (${activeNotes.size})"),
                            BugFilterTab.OPEN to (if (isEn) "Open ($openCount)" else "Bekleyen ($openCount)"),
                            BugFilterTab.ARCHIVED to (if (isEn) "Archive ($archivedCount)" else "Arşiv ($archivedCount)"),
                            BugFilterTab.RESOLVED to (if (isEn) "Resolved ($resolvedCount)" else "Çözüldü ($resolvedCount)"),
                            BugFilterTab.BUG to (if (isEn) "Bugs" else "Hata"),
                            BugFilterTab.IDEA to (if (isEn) "Ideas" else "Öneri"),
                            BugFilterTab.NOTE to (if (isEn) "Notes" else "Not"),
                            BugFilterTab.WITH_IMAGE to (if (isEn) "Screenshots ($imageCount)" else "Görselli ($imageCount)")
                        )
                        chips.forEach { (tab, label) ->
                            FilterChip(
                                selected = activeFilter == tab,
                                onClick = { activeFilter = tab },
                                label = { Text(label) },
                                modifier = Modifier.testTag("bug_filter_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // 3. Empty State or List
            if (filteredNotes.isEmpty()) {
                item(key = "empty") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.BugReport,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = if (bugNotes.isEmpty()) {
                                    if (isEn) "No bug reports or notes yet." else "Henüz kayıtlı hata bildirimi veya not yok."
                                } else {
                                    if (isEn) "No items match this filter." else "Bu filtreyle eşleşen kayıt bulunamadı."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredNotes, key = { it.id }) { entry ->
                    val isPinned = entry.id in pinnedIds
                    val isLocked = entry.id in lockedIds
                    val isSelected = entry.id in selectedIds
                    BugNoteEntryCard(
                        entry = entry,
                        isEn = isEn,
                        isPinned = isPinned,
                        isLocked = isLocked,
                        isSelected = isSelected,
                        onCardClick = {
                            if (multiSelectMode) {
                                selectedIds = if (isSelected) selectedIds - entry.id else selectedIds + entry.id
                                if (selectedIds.isEmpty()) multiSelectMode = false
                            }
                        },
                        onStartMultiSelect = {
                            multiSelectMode = true
                            if (entry.id !in selectedIds) selectedIds = selectedIds + entry.id
                        },
                        onTogglePin = { onTogglePin(entry.id) },
                        onToggleLock = { onToggleLock(entry.id) },
                        onToggleResolved = { onToggleResolved(entry.id) },
                        onToggleArchive = {
                            val nextArch = !entry.archived
                            onToggleArchive(entry.id, nextArch)
                            onShowMessage(
                                if (nextArch) (if (isEn) "Moved to archive." else "Arşive taşındı.")
                                else (if (isEn) "Restored from archive." else "Arşivden geri alındı.")
                            )
                        },
                        onOpenImage = { path -> previewImagePath = path },
                        onCopy = {
                            copyPlainTextToClipboard(context, "Hata Bildirimi", formatSingleBugEntry(entry, isEn))
                            onShowMessage(if (isEn) "Report copied." else "Bildirim kopyalandı.")
                        },
                        onEdit = { editingEntry = entry },
                        onShare = { shareBugEntryWithScreenshot(context, entry, isEn) },
                        onDelete = { onRemoveNote(entry.id) }
                    )
                }

                item(key = "clear_footer") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = { showClearConfirm = true },
                            modifier = Modifier.testTag("bug_clear_all_button")
                        ) {
                            Text(if (isEn) "Clear All Reports" else "Tüm Listeyi Temizle", color = ExpenseRed)
                        }
                    }
                }
            }
        }
    }

    // Edit Bug/Note Entry Dialog
    editingEntry?.let { target ->
        var editCat by remember(target.id) { mutableStateOf(target.category) }
        var editScreen by remember(target.id) { mutableStateOf(target.screenName) }
        var editText by remember(target.id) { mutableStateOf(target.text) }
        var editError by remember(target.id) { mutableStateOf(target.errorMessage) }
        AlertDialog(
            onDismissRequest = { editingEntry = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(if (isEn) "Edit Report / Note" else "Bildirim / Not Düzenle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("HATA", "ONERI", "NOT").forEach { cat ->
                            FilterChip(
                                selected = editCat == cat,
                                onClick = { editCat = cat },
                                label = { Text(categoryLabel(cat, isEn)) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = editScreen,
                        onValueChange = { editScreen = it },
                        label = { Text(if (isEn) "Screen" else "Ekran") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editText,
                        onValueChange = { editText = it },
                        label = { Text(if (isEn) "Description" else "Açıklama / Not") },
                        minLines = 2,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth().testTag("bug_edit_text_input")
                    )
                    OutlinedTextField(
                        value = editError,
                        onValueChange = { editError = it },
                        label = { Text(if (isEn) "Error Message (Optional)" else "Hata Mesajı (Opsiyonel)") },
                        minLines = 1,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editText.isNotBlank()) {
                            onUpdateNote(target.id, editText.trim(), editCat, editScreen.trim(), editError.trim())
                            onShowMessage(if (isEn) "Entry updated." else "Kayıt güncellendi.")
                            editingEntry = null
                        }
                    },
                    modifier = Modifier.testTag("bug_edit_save_button")
                ) { Text(if (isEn) "Save" else "Kaydet") }
            },
            dismissButton = {
                TextButton(onClick = { editingEntry = null }) {
                    Text(if (isEn) "Cancel" else "Vazgeç")
                }
            }
        )
    }

    // Full-screen Screenshot Preview Dialog
    previewImagePath?.let { path ->
        val fullBmp = remember(path) { decodeScaledBitmap(path, maxDim = 1800) }
        if (fullBmp != null) {
            Dialog(
                onDismissRequest = { previewImagePath = null },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.94f))
                        .clickable { previewImagePath = null }
                ) {
                    Image(
                        bitmap = fullBmp.asImageBitmap(),
                        contentDescription = if (isEn) "Screenshot preview" else "Ekran görüntüsü önizleme",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    )
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(18.dp)
                    ) {
                        IconButton(onClick = { previewImagePath = null }) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = if (isEn) "Close" else "Kapat",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(if (isEn) "Clear Bug & Note List?" else "Liste Temizlensin mi?") },
            text = {
                Text(
                    if (isEn) "All saved reports and attached screenshots will be deleted."
                    else "Tüm kayıtlı hata bildirimleri ve ekli ekran görüntüleri silinecektir."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearNotes()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed)
                ) {
                    Text(if (isEn) "Clear All" else "Tümünü Sil")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(if (isEn) "Cancel" else "İptal")
                }
            }
        )
    }
}

private fun Modifier.widthInMaxCentered(): Modifier = this

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BugNoteEntryCard(
    entry: BugNoteEntry,
    isEn: Boolean,
    isPinned: Boolean = false,
    isLocked: Boolean = false,
    isSelected: Boolean = false,
    onCardClick: () -> Unit = {},
    onStartMultiSelect: () -> Unit = {},
    onTogglePin: () -> Unit = {},
    onToggleLock: () -> Unit = {},
    onToggleResolved: () -> Unit,
    onToggleArchive: () -> Unit = {},
    onOpenImage: (String) -> Unit,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = categoryColor(entry.category)
    val thumb = remember(entry.screenshotPath) {
        entry.screenshotPath?.let { decodeScaledBitmap(it, maxDim = 640) }
    }
    var menuOpen by remember(entry.id) { mutableStateOf(false) }

    val statusTint = if (entry.resolved) IncomeGreen else WarningAmber
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (entry.archived) {
                MaterialTheme.colorScheme.surfaceContainerLowest
            } else {
                statusTint.copy(alpha = if (entry.resolved) 0.11f else 0.13f)
            }
        ),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.2.dp,
            color = when {
                isSelected -> MaterialTheme.colorScheme.primary
                entry.archived -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                entry.resolved -> IncomeGreen.copy(alpha = 0.55f)
                else -> WarningAmber.copy(alpha = 0.60f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onCardClick,
                onLongClick = { menuOpen = true }
            )
            .testTag("bug_entry_card_${entry.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header row: Category pill + pin/lock badges + screen + date + PushPin + MoreVert menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isPinned) {
                    Icon(
                        Icons.Rounded.PushPin,
                        contentDescription = if (isEn) "Pinned" else "Sabitlendi",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                }
                if (isLocked) {
                    Icon(
                        Icons.Rounded.Lock,
                        contentDescription = if (isEn) "Locked" else "Kilitli",
                        tint = WarningAmber,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            categoryIcon(entry.category),
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = categoryLabel(entry.category, isEn),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }
                }
                if (entry.screenName.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = entry.screenName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = FinanceFormatters.formatDate(entry.createdAtEpoch),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                IconButton(
                    onClick = onTogglePin,
                    modifier = Modifier.testTag("bug_pin_${entry.id}")
                ) {
                    Icon(
                        Icons.Rounded.PushPin,
                        contentDescription = if (isPinned) (if (isEn) "Unpin" else "Sabitlemeyi kaldır") else (if (isEn) "Pin to Top" else "En başa sabitle"),
                        tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.size(16.dp)
                    )
                }
                Box {
                    IconButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier.testTag("bug_menu_${entry.id}")
                    ) {
                        Icon(
                            Icons.Rounded.MoreVert,
                            contentDescription = if (isEn) "Entry Actions" else "İşlem Seçenekleri",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (isPinned) (if (isEn) "Unpin" else "Sabitlemeyi Kaldır") else (if (isEn) "Pin to Top" else "En Başa Sabitle")) },
                            leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                            onClick = { menuOpen = false; onTogglePin() }
                        )
                        DropdownMenuItem(
                            text = { Text(if (isLocked) (if (isEn) "Unlock" else "Kilidi Kaldır") else (if (isEn) "Lock" else "Kilitle")) },
                            leadingIcon = { Icon(if (isLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock, contentDescription = null) },
                            onClick = { menuOpen = false; onToggleLock() }
                        )
                        DropdownMenuItem(
                            text = { Text(if (isEn) "Multi-Select" else "Çoklu Seçim") },
                            leadingIcon = { Icon(Icons.Rounded.Checklist, contentDescription = null) },
                            onClick = { menuOpen = false; onStartMultiSelect() }
                        )
                        DropdownMenuItem(
                            text = { Text(if (entry.resolved) (if (isEn) "Mark Open" else "Açık İşaretle") else (if (isEn) "Mark Resolved" else "Çözüldü İşaretle")) },
                            leadingIcon = { Icon(if (entry.resolved) Icons.Rounded.RadioButtonUnchecked else Icons.Rounded.CheckCircle, contentDescription = null) },
                            onClick = { menuOpen = false; onToggleResolved() }
                        )
                        DropdownMenuItem(
                            text = { Text(if (isEn) "Edit" else "Düzenle") },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                            onClick = { menuOpen = false; onEdit() }
                        )
                        DropdownMenuItem(
                            text = { Text(if (isEn) "Copy" else "Kopyala") },
                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                            onClick = { menuOpen = false; onCopy() }
                        )
                        DropdownMenuItem(
                            text = { Text(if (isEn) "Share" else "Paylaş") },
                            leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                            onClick = { menuOpen = false; onShare() }
                        )
                        DropdownMenuItem(
                            text = { Text(if (entry.archived) (if (isEn) "Restore from Archive" else "Arşivden Geri Al") else (if (isEn) "Archive" else "Arşivle")) },
                            leadingIcon = { Icon(if (entry.archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive, contentDescription = null) },
                            onClick = { menuOpen = false; onToggleArchive() }
                        )
                        DropdownMenuItem(
                            text = { Text(if (isEn) "Delete" else "Sil", color = ExpenseRed) },
                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = ExpenseRed) },
                            onClick = { menuOpen = false; onDelete() }
                        )
                    }
                }
            }

            // Body text
            Text(
                text = entry.text,
                style = MaterialTheme.typography.bodyMedium,
                textDecoration = if (entry.resolved) TextDecoration.LineThrough else TextDecoration.None,
                color = if (entry.resolved) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface
            )

            // Attached Error Message box
            if (entry.errorMessage.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ExpenseRed.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, ExpenseRed.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = ExpenseRed,
                            modifier = Modifier.size(16.dp).padding(top = 1.dp)
                        )
                        Text(
                            text = entry.errorMessage,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = ExpenseRed
                        )
                    }
                }
            }

            // Attached Screenshot thumbnail
            if (thumb != null && !entry.screenshotPath.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        .clickable { onOpenImage(entry.screenshotPath) }
                ) {
                    Image(
                        bitmap = thumb.asImageBitmap(),
                        contentDescription = if (isEn) "Tap to view screenshot" else "Ekran görüntüsünü büyütmek için dokunun",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.58f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = if (isEn) "Tap to enlarge" else "Büyüt",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            // Footer actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    onClick = onToggleResolved,
                    modifier = Modifier.testTag("bug_toggle_resolved_${entry.id}")
                ) {
                    Icon(
                        imageVector = if (entry.resolved) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (entry.resolved) IncomeGreen else WarningAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (entry.resolved) (if (isEn) "Resolved" else "Çözüldü")
                        else (if (isEn) "Mark Resolved" else "Çözüldü İşaretle"),
                        color = if (entry.resolved) IncomeGreen else MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("bug_edit_button_${entry.id}")
                    ) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = if (isEn) "Edit report" else "Düzenle",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onCopy) {
                        Icon(
                            Icons.Rounded.ContentCopy,
                            contentDescription = if (isEn) "Copy report" else "Kopyala",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onShare) {
                        Icon(
                            Icons.Rounded.Share,
                            contentDescription = if (isEn) "Share report" else "Paylaş",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleArchive,
                        modifier = Modifier.testTag("bug_archive_button_${entry.id}")
                    ) {
                        Icon(
                            if (entry.archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                            contentDescription = if (entry.archived) (if (isEn) "Restore" else "Geri Al") else (if (isEn) "Archive" else "Arşivle"),
                            tint = if (entry.archived) InfoBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = if (isEn) "Delete report" else "Sil",
                            tint = ExpenseRed,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
