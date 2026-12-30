package com.example.data

import android.Manifest
import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.model.ContactEntry
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.io.File
import java.util.TimeZone
import kotlin.math.sqrt

data class PermissionStatusSnapshot(
    val cameraGranted: Boolean,
    val contactsGranted: Boolean,
    val calendarGranted: Boolean,
    val notificationsGranted: Boolean,
    val storageAccessGranted: Boolean
)

object DeviceBridge {

    fun requiredInitialPermissions(): Array<String> {
        val list = mutableListOf(
            Manifest.permission.CAMERA,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.READ_CALENDAR,
            Manifest.permission.WRITE_CALENDAR
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            list.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        return list.toTypedArray()
    }

    fun checkPermissions(context: Context, storageTreeGranted: Boolean): PermissionStatusSnapshot {
        fun granted(perm: String): Boolean =
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED

        val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            granted(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            true
        }
        val persistedSaf = context.contentResolver.persistedUriPermissions.any {
            it.isReadPermission || it.isWritePermission
        }
        return PermissionStatusSnapshot(
            cameraGranted = granted(Manifest.permission.CAMERA),
            contactsGranted = granted(Manifest.permission.READ_CONTACTS),
            calendarGranted = granted(Manifest.permission.READ_CALENDAR) && granted(Manifest.permission.WRITE_CALENDAR),
            notificationsGranted = notifGranted,
            storageAccessGranted = persistedSaf && storageTreeGranted || persistedSaf
        )
    }

    fun defaultDocumentsInitialUri(): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                Uri.parse("content://com.android.externalstorage.documents/document/primary%3ADocuments")
            }.getOrNull()
        } else {
            null
        }
    }

    fun persistSafTreePermission(context: Context, treeUri: Uri): Result<String> {
        return try {
            val cr = context.contentResolver
            val rwFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            try {
                cr.takePersistableUriPermission(treeUri, rwFlags)
            } catch (_: SecurityException) {
                cr.takePersistableUriPermission(treeUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val persisted = cr.persistedUriPermissions.any {
                it.uri == treeUri && (it.isReadPermission || it.isWritePermission)
            }
            if (!persisted) {
                return Result.failure(
                    IllegalStateException("Bu klasör için kalıcı erişim izni alınamadı. Lütfen Belgeler (Documents) içinde bir klasör seçin.")
                )
            }
            Result.success(formatSafFolderName(treeUri))
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    "Bu sistem klasörü seçilemiyor. Lütfen Belgeler (Documents) içinde farklı bir klasör seçin."
                )
            )
        }
    }

    fun formatSafFolderName(uri: Uri): String {
        val raw = Uri.decode(uri.toString())
        val afterTree = raw.substringAfter("/tree/", raw)
        val afterColon = afterTree.substringAfter(":", afterTree)
        return afterColon.ifBlank { "Seçili Klasör" }
    }

    fun openAppSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun createCameraOutputUri(context: Context): Uri {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "receipt_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun readContacts(context: Context): List<ContactEntry> {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return emptyList()
        }
        val result = mutableListOf<ContactEntry>()
        val seenKeys = mutableSetOf<String>()
        val cr: ContentResolver = context.contentResolver
        val cursor = cr.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),
            null,
            null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
        )
        cursor?.use { c ->
            val nameIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val phoneIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (c.moveToNext() && result.size < 500) {
                val name = if (nameIdx >= 0) c.getString(nameIdx).orEmpty().trim() else ""
                val phone = if (phoneIdx >= 0) c.getString(phoneIdx).orEmpty().trim() else ""
                val digitsOnly = phone.filter { it.isDigit() }
                val normPhone = if (digitsOnly.length >= 10) digitsOnly.takeLast(10) else digitsOnly
                val key = "${name.lowercase()}|$normPhone"
                if (name.isNotBlank() && seenKeys.add(key)) {
                    result.add(ContactEntry(name, phone))
                }
            }
        }
        return result
    }

    fun addCalendarReminder(
        context: Context,
        title: String,
        description: String,
        dueEpochMillis: Long
    ): Boolean {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return try {
            val calCursor = context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                arrayOf(CalendarContract.Calendars._ID),
                null,
                null,
                null
            )
            var calendarId: Long? = null
            calCursor?.use {
                if (it.moveToFirst()) calendarId = it.getLong(0)
            }
            val targetCalId = calendarId ?: return false
            val values = ContentValues().apply {
                put(CalendarContract.Events.DTSTART, dueEpochMillis)
                put(CalendarContract.Events.DTEND, dueEpochMillis + 3_600_000L)
                put(CalendarContract.Events.TITLE, "Cebimde Hesap: $title")
                put(CalendarContract.Events.DESCRIPTION, description)
                put(CalendarContract.Events.CALENDAR_ID, targetCalId)
                put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
            }
            context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values) != null
        } catch (_: Exception) {
            false
        }
    }

    fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int = 1280): Bitmap? {
        return try {
            // Verify URI is readable and non-empty (prevents silent empty camera captures)
            val hasBytes = runCatching {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                    afd.length == android.content.res.AssetFileDescriptor.UNKNOWN_LENGTH || afd.length > 0L
                } ?: false
            }.getOrDefault(true)
            if (!hasBytes) return null

            val rawBitmap: Bitmap? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                runCatching {
                    val source = android.graphics.ImageDecoder.createSource(context.contentResolver, uri)
                    android.graphics.ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                        decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
                        decoder.isMutableRequired = false
                        val w = info.size.width
                        val h = info.size.height
                        if (w > maxDim || h > maxDim) {
                            val scale = maxDim.toFloat() / maxOf(w, h).toFloat()
                            decoder.setTargetSize(
                                (w * scale).toInt().coerceAtLeast(1),
                                (h * scale).toInt().coerceAtLeast(1)
                            )
                        }
                    }
                }.getOrNull()
            } else {
                null
            }

            val decoded = rawBitmap ?: run {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, boundsOpts)
                }
                if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null
                var sample = 1
                while (boundsOpts.outWidth / sample > maxDim * 2 || boundsOpts.outHeight / sample > maxDim * 2) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val bmp = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                } ?: return null

                val angle = runCatching {
                    context.contentResolver.openInputStream(uri)?.use { exStream ->
                        val exif = android.media.ExifInterface(exStream)
                        when (exif.getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, android.media.ExifInterface.ORIENTATION_NORMAL)) {
                            android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                            android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                            android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                            else -> 0f
                        }
                    } ?: 0f
                }.getOrDefault(0f)

                if (angle != 0f) {
                    val m = android.graphics.Matrix().apply { postRotate(angle) }
                    val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
                    if (rotated !== bmp) bmp.recycle()
                    rotated
                } else {
                    bmp
                }
            }

            val softwareBmp = if (decoded.config != Bitmap.Config.ARGB_8888) {
                val copy = decoded.copy(Bitmap.Config.ARGB_8888, false)
                if (copy != null && copy !== decoded) decoded.recycle()
                copy ?: decoded
            } else {
                decoded
            }
            if (softwareBmp.width > maxDim || softwareBmp.height > maxDim) {
                val ratio = maxDim.toFloat() / maxOf(softwareBmp.width, softwareBmp.height).toFloat()
                val scaled = Bitmap.createScaledBitmap(
                    softwareBmp,
                    (softwareBmp.width * ratio).toInt().coerceAtLeast(1),
                    (softwareBmp.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
                if (scaled !== softwareBmp) softwareBmp.recycle()
                scaled
            } else {
                softwareBmp
            }
        } catch (_: OutOfMemoryError) {
            // Retry with smaller resolution if device memory is tight
            if (maxDim > 768) decodeScaledBitmap(context, uri, maxDim = 768) else null
        } catch (_: Exception) {
            null
        }
    }

    fun renderPdfPagesToBitmaps(context: Context, uri: Uri, maxPages: Int = 2): List<Bitmap> {
        val out = mutableListOf<Bitmap>()
        try {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val count = renderer.pageCount.coerceAtMost(maxPages)
                    for (i in 0 until count) {
                        renderer.openPage(i).use { page ->
                            val scale = minOf(
                                2.2f,
                                1800f / page.width.coerceAtLeast(1),
                                2400f / page.height.coerceAtLeast(1)
                            ).coerceAtLeast(1f)
                            val bmp = Bitmap.createBitmap(
                                (page.width * scale).toInt().coerceAtLeast(1),
                                (page.height * scale).toInt().coerceAtLeast(1),
                                Bitmap.Config.ARGB_8888
                            )
                            bmp.eraseColor(android.graphics.Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            out.add(bmp)
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Ignored
        }
        return out
    }

    fun readPdfBytes(context: Context, uri: Uri, maxBytes: Int = 12 * 1024 * 1024): ByteArray? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val buffer = java.io.ByteArrayOutputStream()
                val chunk = ByteArray(16 * 1024)
                var total = 0
                while (total < maxBytes) {
                    val read = input.read(chunk, 0, minOf(chunk.size, maxBytes - total))
                    if (read <= 0) break
                    buffer.write(chunk, 0, read)
                    total += read
                }
                buffer.toByteArray().takeIf { it.isNotEmpty() }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun getDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(
                uri,
                arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx)?.takeIf { it.isNotBlank() } else null
                } else null
            } ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Safely reads an HTML/HTM e-invoice file as plain structured text without WebView or JS execution.
     * Supports UTF-8, ISO-8859-9, and Windows-1254 (common for Turkish e-Arşiv/e-Fatura files).
     */
    fun readHtmlInvoiceText(
        context: Context,
        uri: Uri,
        maxBytes: Int = 1024 * 1024,
        maxChars: Int = 24_000
    ): String? {
        return try {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { input ->
                val buffer = java.io.ByteArrayOutputStream()
                val chunk = ByteArray(8192)
                var total = 0
                while (total < maxBytes) {
                    val read = input.read(chunk, 0, minOf(chunk.size, maxBytes - total))
                    if (read <= 0) break
                    buffer.write(chunk, 0, read)
                    total += read
                }
                buffer.toByteArray()
            } ?: return null

            if (rawBytes.isEmpty()) return null
            val charset = detectHtmlCharset(rawBytes)
            val rawHtml = String(rawBytes, charset)
            val stripped = rawHtml
                .replace(Regex("<!--[\\s\\S]*?-->"), " ")
                .replace(Regex("<script\\b[^>]*>[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("<style\\b[^>]*>[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("<svg\\b[^>]*>[\\s\\S]*?</svg>", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("<head\\b[^>]*>[\\s\\S]*?</head>", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
                .replace(Regex("</(tr|p|div|li|h[1-6]|table|section|article)>", RegexOption.IGNORE_CASE), "\n")
                .replace(Regex("</(td|th)>", RegexOption.IGNORE_CASE), " | ")
                .replace(Regex("<[^>]+>"), " ")

            val decoded = decodeHtmlEntities(stripped)
            val cleaned = decoded
                .lineSequence()
                .map { line ->
                    line.replace(Regex("[\\t\\r\\u00A0 ]+"), " ")
                        .replace(Regex("(\\|\\s*){2,}"), "| ")
                        .trim()
                        .trim('|')
                        .trim()
                }
                .filter { it.isNotBlank() }
                .joinToString("\n")

            if (cleaned.isBlank()) null else cleaned.take(maxChars)
        } catch (_: Exception) {
            null
        }
    }

    private fun detectHtmlCharset(bytes: ByteArray): java.nio.charset.Charset {
        if (bytes.size >= 3 &&
            bytes[0] == 0xEF.toByte() &&
            bytes[1] == 0xBB.toByte() &&
            bytes[2] == 0xBF.toByte()
        ) {
            return Charsets.UTF_8
        }
        val headAscii = String(bytes, 0, minOf(bytes.size, 4096), Charsets.ISO_8859_1)
        val match = Regex("charset\\s*=\\s*[\"']?([a-zA-Z0-9_\\-]+)", RegexOption.IGNORE_CASE)
            .find(headAscii)
            ?.groupValues
            ?.getOrNull(1)
            ?.lowercase()
        return try {
            when (match) {
                "windows-1254", "cp1254" -> java.nio.charset.Charset.forName("windows-1254")
                "iso-8859-9", "latin5" -> java.nio.charset.Charset.forName("ISO-8859-9")
                "iso-8859-1", "latin1" -> Charsets.ISO_8859_1
                "utf-16", "utf-16le", "utf-16be" -> java.nio.charset.Charset.forName(match)
                null, "utf-8", "utf8" -> Charsets.UTF_8
                else -> java.nio.charset.Charset.forName(match)
            }
        } catch (_: Exception) {
            Charsets.UTF_8
        }
    }

    private fun decodeHtmlEntities(input: String): String {
        val numericReplaced = Regex("&#(x?[0-9a-fA-F]+);").replace(input) { match ->
            val code = match.groupValues[1]
            val codePoint = if (code.startsWith("x", ignoreCase = true)) {
                code.drop(1).toIntOrNull(16)
            } else {
                code.toIntOrNull(10)
            }
            if (codePoint != null && codePoint in 1..0x10FFFF) {
                String(Character.toChars(codePoint))
            } else {
                match.value
            }
        }
        return numericReplaced
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&ccedil;", "ç")
            .replace("&Ccedil;", "Ç")
            .replace("&ouml;", "ö")
            .replace("&Ouml;", "Ö")
            .replace("&uuml;", "ü")
            .replace("&Uuml;", "Ü")
            .replace("&euro;", "€")
            .replace("&pound;", "£")
            .replace("&ndash;", "-")
            .replace("&mdash;", "-")
            .replace("&rsquo;", "'")
            .replace("&lsquo;", "'")
            .replace("&rdquo;", "\"")
            .replace("&ldquo;", "\"")
    }

    /**
     * Real Android Accelerometer shake flow. Emits Unit when device experiences a crisp shake gesture.
     */
    fun shakeEvents(context: Context, thresholdG: Float = 2.3f): Flow<Unit> = callbackFlow {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensorManager == null || accelerometer == null) {
            awaitClose { }
            return@callbackFlow
        }
        var lastShakeMs = 0L
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val gx = event.values[0] / SensorManager.GRAVITY_EARTH
                val gy = event.values[1] / SensorManager.GRAVITY_EARTH
                val gz = event.values[2] / SensorManager.GRAVITY_EARTH
                val gForce = sqrt(gx * gx + gy * gy + gz * gz)
                if (gForce > thresholdG) {
                    val now = System.currentTimeMillis()
                    if (now - lastShakeMs > 1800L) {
                        lastShakeMs = now
                        trySend(Unit)
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
        awaitClose { sensorManager.unregisterListener(listener) }
    }
}
