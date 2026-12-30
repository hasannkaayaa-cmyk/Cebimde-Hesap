package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import java.math.BigDecimal
import java.math.RoundingMode

val LocalAutoGroupNumbers = compositionLocalOf { true }

/**
 * Sanitizes user decimal input for backing TextField state:
 * - Keeps digits and at most one ',' decimal separator (accepts '.' as decimal if no ',' exists and only 1 '.' is present).
 * - Strips thousands '.' separators if multiple dots exist or if ',' is also present.
 * - Limits fractional digits to [maxDecimals].
 */
fun sanitizeDecimalInput(input: String, maxDecimals: Int = 2): String {
    if (input.isEmpty()) return ""
    val filtered = buildString {
        input.forEachIndexed { idx, ch ->
            when {
                ch.isDigit() -> append(ch)
                ch == ',' || ch == '.' -> append(ch)
                ch == '-' && idx == 0 -> append(ch)
            }
        }
    }
    if (filtered.isEmpty()) return ""

    val dotCount = filtered.count { it == '.' }
    val hasComma = filtered.contains(',')
    val normalized = when {
        hasComma -> filtered.replace(".", "")
        dotCount > 1 -> filtered.replace(".", "")
        dotCount == 1 -> filtered.replace('.', ',')
        else -> filtered
    }

    val isNegative = normalized.startsWith('-')
    val body = if (isNegative) normalized.drop(1) else normalized
    val commaIdx = body.indexOf(',')
    val cleanBody = if (commaIdx >= 0) {
        val rawInt = body.substring(0, commaIdx).filter { it.isDigit() }
        val intPart = if (rawInt.isEmpty()) "0" else rawInt
        val decPart = body.substring(commaIdx + 1).filter { it.isDigit() }.take(maxDecimals)
        "$intPart,$decPart"
    } else {
        body.filter { it.isDigit() }
    }

    return if (isNegative && cleanBody.isNotEmpty()) "-$cleanBody" else cleanBody
}

/**
 * Parses either raw normalized ("1000000,50") or grouped ("1.000.000,50") or US-decimal ("1000.50") strings safely.
 */
fun parseLocalizedDouble(raw: String): Double? {
    val trimmed = raw.trim().replace(" ", "")
    if (trimmed.isEmpty()) return null
    val hasComma = trimmed.contains(',')
    val dotCount = trimmed.count { it == '.' }
    val canonical = when {
        hasComma -> trimmed.replace(".", "").replace(',', '.')
        dotCount > 1 -> trimmed.replace(".", "")
        else -> trimmed
    }
    return canonical.toDoubleOrNull()
}

/**
 * Formats a numeric Double into an editable plain decimal string using ',' without scientific notation.
 */
fun formatEditableDecimal(value: Double, maxDecimals: Int = 2): String {
    if (!value.isFinite() || value == 0.0) return ""
    val bd = BigDecimal.valueOf(value)
        .setScale(maxDecimals, RoundingMode.HALF_UP)
        .stripTrailingZeros()
    val plain = bd.toPlainString()
    return plain.replace('.', ',')
}

/**
 * Formats an already-sanitized or plain numeric string with Turkish '.' thousands grouping for display.
 */
fun formatGroupedNumberDisplay(raw: String, grouped: Boolean): String {
    if (!grouped || raw.isEmpty()) return raw
    val clean = sanitizeDecimalInput(raw, maxDecimals = 6)
    if (clean.isEmpty()) return raw
    val isNegative = clean.startsWith('-')
    val body = if (isNegative) clean.drop(1) else clean
    val commaIdx = body.indexOf(',')
    val intPart = if (commaIdx >= 0) body.substring(0, commaIdx) else body
    val decPart = if (commaIdx >= 0) body.substring(commaIdx) else ""
    val groupedInt = groupDigitsWithDots(intPart)
    return (if (isNegative) "-" else "") + groupedInt + decPart
}

private fun groupDigitsWithDots(digits: String): String {
    if (digits.length <= 3) return digits
    return buildString {
        val len = digits.length
        for (i in 0 until len) {
            append(digits[i])
            val rem = len - 1 - i
            if (rem > 0 && rem % 3 == 0) {
                append('.')
            }
        }
    }
}

class TurkishNumberVisualTransformation(
    private val enabled: Boolean
) : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val original = text.text
        if (!enabled || original.isEmpty()) {
            return TransformedText(text, OffsetMapping.Identity)
        }

        val commaIdx = original.indexOf(',')
        val prefixSign = if (original.startsWith('-')) "-" else ""
        val signLen = prefixSign.length
        val intEnd = if (commaIdx >= 0) commaIdx else original.length
        val intDigits = if (intEnd > signLen) original.substring(signLen, intEnd) else ""

        // If non-digits exist in integer section (edge case), skip grouping to stay safe
        if (intDigits.any { !it.isDigit() } || intDigits.length <= 3) {
            return TransformedText(text, OffsetMapping.Identity)
        }

        val transformedBuilder = StringBuilder()
        val origToTrans = IntArray(original.length + 1)
        val transToOrigList = mutableListOf<Int>()

        // Sign if present
        if (signLen > 0) {
            origToTrans[0] = 0
            transformedBuilder.append('-')
            transToOrigList.add(0)
        }

        // Integer digits + '.' thousands separators
        val n = intDigits.length
        for (i in 0 until n) {
            val origIdx = signLen + i
            origToTrans[origIdx] = transformedBuilder.length
            transformedBuilder.append(intDigits[i])
            transToOrigList.add(origIdx)

            val rem = n - 1 - i
            if (rem > 0 && rem % 3 == 0) {
                transformedBuilder.append('.')
                // Mapping a dot back to original points right after the current digit
                transToOrigList.add(origIdx + 1)
            }
        }

        // Remainder (comma + fractional digits)
        for (origIdx in intEnd until original.length) {
            origToTrans[origIdx] = transformedBuilder.length
            transformedBuilder.append(original[origIdx])
            transToOrigList.add(origIdx)
        }

        origToTrans[original.length] = transformedBuilder.length
        transToOrigList.add(original.length)

        val transformedStr = transformedBuilder.toString()
        val transToOrig = transToOrigList.toIntArray()

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                origToTrans[offset.coerceIn(0, original.length)]

            override fun transformedToOriginal(offset: Int): Int =
                transToOrig[offset.coerceIn(0, transformedStr.length)]
        }

        return TransformedText(AnnotatedString(transformedStr), offsetMapping)
    }
}

@Composable
fun rememberTurkishNumberVisualTransformation(
    enabled: Boolean = LocalAutoGroupNumbers.current
): VisualTransformation = androidx.compose.runtime.remember(enabled) {
    TurkishNumberVisualTransformation(enabled)
}
