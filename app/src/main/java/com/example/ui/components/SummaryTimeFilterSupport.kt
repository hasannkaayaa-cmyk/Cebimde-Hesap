package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SummaryBoxTimeSelection
import com.example.data.SummaryTimeFilter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class SummaryPeriodOption(
    val label: String,
    val shortLabel: String,
    val selection: SummaryBoxTimeSelection
)

private fun normalizedStartOfDayCalendar(
    epochMillis: Long,
    timeZoneId: String
): Calendar {
    val tz = TimeZone.getTimeZone(timeZoneId.ifBlank { "Europe/Istanbul" })
    return Calendar.getInstance(tz).apply {
        timeInMillis = epochMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
}

private fun normalizedStartOfWeekCalendar(
    epochMillis: Long,
    timeZoneId: String,
    firstDayOfWeek: Int
): Calendar {
    val cal = normalizedStartOfDayCalendar(epochMillis, timeZoneId)
    val normalizedFirst = if (firstDayOfWeek in Calendar.SUNDAY..Calendar.SATURDAY) {
        firstDayOfWeek
    } else {
        Calendar.MONDAY
    }
    val currentDow = cal.get(Calendar.DAY_OF_WEEK)
    val diff = (currentDow - normalizedFirst + 7) % 7
    cal.add(Calendar.DAY_OF_YEAR, -diff)
    return cal
}

fun defaultSelectionForFilter(
    filter: SummaryTimeFilter,
    timeZoneId: String,
    firstDayOfWeek: Int,
    nowMillis: Long = System.currentTimeMillis()
): SummaryBoxTimeSelection {
    val today = normalizedStartOfDayCalendar(nowMillis, timeZoneId)
    return when (filter) {
        SummaryTimeFilter.ALL -> SummaryBoxTimeSelection(filter = SummaryTimeFilter.ALL)
        SummaryTimeFilter.DAY -> SummaryBoxTimeSelection(
            filter = SummaryTimeFilter.DAY,
            anchorEpoch = today.timeInMillis
        )
        SummaryTimeFilter.WEEK -> SummaryBoxTimeSelection(
            filter = SummaryTimeFilter.WEEK,
            anchorEpoch = normalizedStartOfWeekCalendar(nowMillis, timeZoneId, firstDayOfWeek).timeInMillis
        )
        SummaryTimeFilter.MONTH -> SummaryBoxTimeSelection(
            filter = SummaryTimeFilter.MONTH,
            year = today.get(Calendar.YEAR),
            month = today.get(Calendar.MONTH)
        )
        SummaryTimeFilter.YEAR -> SummaryBoxTimeSelection(
            filter = SummaryTimeFilter.YEAR,
            year = today.get(Calendar.YEAR)
        )
    }
}

fun summarySelectionRangeBounds(
    selection: SummaryBoxTimeSelection,
    timeZoneId: String,
    firstDayOfWeek: Int,
    nowMillis: Long = System.currentTimeMillis()
): Pair<Long, Long>? {
    if (selection.filter == SummaryTimeFilter.ALL) return null
    val tz = TimeZone.getTimeZone(timeZoneId.ifBlank { "Europe/Istanbul" })
    val today = normalizedStartOfDayCalendar(nowMillis, timeZoneId)
    val cal = Calendar.getInstance(tz)
    val start: Long
    val end: Long
    when (selection.filter) {
        SummaryTimeFilter.DAY -> {
            val anchor = selection.anchorEpoch ?: today.timeInMillis
            cal.timeInMillis = normalizedStartOfDayCalendar(anchor, timeZoneId).timeInMillis
            start = cal.timeInMillis
            cal.add(Calendar.DAY_OF_YEAR, 1)
            end = cal.timeInMillis
        }
        SummaryTimeFilter.WEEK -> {
            val anchor = selection.anchorEpoch ?: nowMillis
            cal.timeInMillis = normalizedStartOfWeekCalendar(anchor, timeZoneId, firstDayOfWeek).timeInMillis
            start = cal.timeInMillis
            cal.add(Calendar.DAY_OF_YEAR, 7)
            end = cal.timeInMillis
        }
        SummaryTimeFilter.MONTH -> {
            val year = selection.year ?: today.get(Calendar.YEAR)
            val month = (selection.month ?: today.get(Calendar.MONTH)).coerceIn(0, 11)
            cal.clear()
            cal.timeZone = tz
            cal.set(year, month, 1, 0, 0, 0)
            cal.set(Calendar.MILLISECOND, 0)
            start = cal.timeInMillis
            cal.add(Calendar.MONTH, 1)
            end = cal.timeInMillis
        }
        SummaryTimeFilter.YEAR -> {
            val year = selection.year ?: today.get(Calendar.YEAR)
            cal.clear()
            cal.timeZone = tz
            cal.set(year, Calendar.JANUARY, 1, 0, 0, 0)
            cal.set(Calendar.MILLISECOND, 0)
            start = cal.timeInMillis
            cal.add(Calendar.YEAR, 1)
            end = cal.timeInMillis
        }
        SummaryTimeFilter.ALL -> return null
    }
    return start to end
}

fun summarySelectionShortLabel(
    selection: SummaryBoxTimeSelection,
    isEn: Boolean,
    timeZoneId: String,
    firstDayOfWeek: Int,
    nowMillis: Long = System.currentTimeMillis()
): String {
    val locale = if (isEn) Locale.ENGLISH else Locale("tr", "TR")
    val tz = TimeZone.getTimeZone(timeZoneId.ifBlank { "Europe/Istanbul" })
    val today = normalizedStartOfDayCalendar(nowMillis, timeZoneId)
    return when (selection.filter) {
        SummaryTimeFilter.ALL -> if (isEn) "All" else "Tümü"
        SummaryTimeFilter.YEAR -> (selection.year ?: today.get(Calendar.YEAR)).toString()
        SummaryTimeFilter.MONTH -> {
            val year = selection.year ?: today.get(Calendar.YEAR)
            val month = (selection.month ?: today.get(Calendar.MONTH)).coerceIn(0, 11)
            val cal = Calendar.getInstance(tz).apply {
                clear()
                this.timeZone = tz
                set(year, month, 1)
            }
            val fmt = SimpleDateFormat("MMM yy", locale).apply { timeZone = tz }
            fmt.format(cal.time)
        }
        SummaryTimeFilter.WEEK -> {
            val thisWeekStart = normalizedStartOfWeekCalendar(nowMillis, timeZoneId, firstDayOfWeek)
            val selectedStart = normalizedStartOfWeekCalendar(
                selection.anchorEpoch ?: nowMillis,
                timeZoneId,
                firstDayOfWeek
            )
            val weekDiff = ((thisWeekStart.timeInMillis - selectedStart.timeInMillis) / (7L * 86_400_000L)).toInt()
            when (weekDiff) {
                0 -> if (isEn) "This wk" else "Bu Hf"
                1 -> if (isEn) "Last wk" else "Geçen"
                else -> {
                    val endCal = (selectedStart.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 6) }
                    val dayFmt = SimpleDateFormat("d", locale).apply { timeZone = tz }
                    val endFmt = SimpleDateFormat("d MMM", locale).apply { timeZone = tz }
                    "${dayFmt.format(selectedStart.time)}-${endFmt.format(endCal.time)}"
                }
            }
        }
        SummaryTimeFilter.DAY -> {
            val selectedDay = normalizedStartOfDayCalendar(selection.anchorEpoch ?: nowMillis, timeZoneId)
            val dayDiff = ((today.timeInMillis - selectedDay.timeInMillis) / 86_400_000L).toInt()
            when (dayDiff) {
                0 -> if (isEn) "Today" else "Bugün"
                1 -> if (isEn) "Yest." else "Dün"
                else -> {
                    val fmt = SimpleDateFormat("d MMM", locale).apply { timeZone = tz }
                    fmt.format(selectedDay.time)
                }
            }
        }
    }
}

fun summarySelectionFullLabel(
    selection: SummaryBoxTimeSelection,
    isEn: Boolean,
    timeZoneId: String,
    firstDayOfWeek: Int,
    nowMillis: Long = System.currentTimeMillis()
): String {
    val locale = if (isEn) Locale.ENGLISH else Locale("tr", "TR")
    val tz = TimeZone.getTimeZone(timeZoneId.ifBlank { "Europe/Istanbul" })
    val today = normalizedStartOfDayCalendar(nowMillis, timeZoneId)
    return when (selection.filter) {
        SummaryTimeFilter.ALL -> if (isEn) "All Time" else "Tümü"
        SummaryTimeFilter.YEAR -> (selection.year ?: today.get(Calendar.YEAR)).toString()
        SummaryTimeFilter.MONTH -> {
            val year = selection.year ?: today.get(Calendar.YEAR)
            val month = (selection.month ?: today.get(Calendar.MONTH)).coerceIn(0, 11)
            val cal = Calendar.getInstance(tz).apply {
                clear()
                this.timeZone = tz
                set(year, month, 1)
            }
            val fmt = SimpleDateFormat("MMMM yyyy", locale).apply { timeZone = tz }
            fmt.format(cal.time)
        }
        SummaryTimeFilter.WEEK -> {
            val selectedStart = normalizedStartOfWeekCalendar(
                selection.anchorEpoch ?: nowMillis,
                timeZoneId,
                firstDayOfWeek
            )
            val endCal = (selectedStart.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 6) }
            val startFmt = SimpleDateFormat("d MMM", locale).apply { timeZone = tz }
            val endFmt = SimpleDateFormat("d MMM yyyy", locale).apply { timeZone = tz }
            "${startFmt.format(selectedStart.time)} – ${endFmt.format(endCal.time)}"
        }
        SummaryTimeFilter.DAY -> {
            val selectedDay = normalizedStartOfDayCalendar(selection.anchorEpoch ?: nowMillis, timeZoneId)
            val fmt = SimpleDateFormat("d MMMM yyyy", locale).apply { timeZone = tz }
            fmt.format(selectedDay.time)
        }
    }
}

fun buildPeriodOptionsForFilter(
    selection: SummaryBoxTimeSelection,
    dataEpochs: List<Long>,
    isEn: Boolean,
    timeZoneId: String,
    firstDayOfWeek: Int,
    nowMillis: Long = System.currentTimeMillis()
): List<SummaryPeriodOption> {
    val locale = if (isEn) Locale.ENGLISH else Locale("tr", "TR")
    val tz = TimeZone.getTimeZone(timeZoneId.ifBlank { "Europe/Istanbul" })
    val today = normalizedStartOfDayCalendar(nowMillis, timeZoneId)
    val currentYear = today.get(Calendar.YEAR)

    return when (selection.filter) {
        SummaryTimeFilter.ALL -> emptyList()
        SummaryTimeFilter.YEAR -> {
            val years = mutableSetOf<Int>()
            for (offset in 0..4) years.add(currentYear - offset)
            selection.year?.let { years.add(it) }
            dataEpochs.forEach { ep ->
                if (ep > 0L) {
                    val cal = Calendar.getInstance(tz).apply { timeInMillis = ep }
                    val y = cal.get(Calendar.YEAR)
                    if (y in 2000..2100) years.add(y)
                }
            }
            years.sortedDescending().map { year ->
                SummaryPeriodOption(
                    label = year.toString(),
                    shortLabel = year.toString(),
                    selection = SummaryBoxTimeSelection(filter = SummaryTimeFilter.YEAR, year = year)
                )
            }
        }
        SummaryTimeFilter.MONTH -> {
            val monthPairs = linkedSetOf<Pair<Int, Int>>()
            val cursor = Calendar.getInstance(tz).apply {
                timeInMillis = today.timeInMillis
                set(Calendar.DAY_OF_MONTH, 1)
            }
            repeat(18) {
                monthPairs.add(cursor.get(Calendar.YEAR) to cursor.get(Calendar.MONTH))
                cursor.add(Calendar.MONTH, -1)
            }
            if (selection.year != null && selection.month != null) {
                monthPairs.add(selection.year to selection.month.coerceIn(0, 11))
            }
            dataEpochs.forEach { ep ->
                if (ep > 0L) {
                    val cal = Calendar.getInstance(tz).apply { timeInMillis = ep }
                    val y = cal.get(Calendar.YEAR)
                    val m = cal.get(Calendar.MONTH)
                    if (y in 2000..2100) monthPairs.add(y to m)
                }
            }
            val fullFmt = SimpleDateFormat("MMMM yyyy", locale).apply { timeZone = tz }
            val shortFmt = SimpleDateFormat("MMM yy", locale).apply { timeZone = tz }
            monthPairs
                .sortedWith(compareByDescending<Pair<Int, Int>> { it.first }.thenByDescending { it.second })
                .take(48)
                .map { (y, m) ->
                    val cal = Calendar.getInstance(tz).apply {
                        clear()
                        this.timeZone = tz
                        set(y, m, 1)
                    }
                    SummaryPeriodOption(
                        label = fullFmt.format(cal.time),
                        shortLabel = shortFmt.format(cal.time),
                        selection = SummaryBoxTimeSelection(
                            filter = SummaryTimeFilter.MONTH,
                            year = y,
                            month = m
                        )
                    )
                }
        }
        SummaryTimeFilter.WEEK -> {
            val thisWeekStart = normalizedStartOfWeekCalendar(nowMillis, timeZoneId, firstDayOfWeek)
            val startFmt = SimpleDateFormat("d MMM", locale).apply { timeZone = tz }
            val endFmt = SimpleDateFormat("d MMM yyyy", locale).apply { timeZone = tz }
            val dayFmt = SimpleDateFormat("d", locale).apply { timeZone = tz }
            val weekStarts = linkedSetOf<Long>()
            repeat(10) { offset ->
                val cal = (thisWeekStart.clone() as Calendar).apply { add(Calendar.WEEK_OF_YEAR, -offset) }
                weekStarts.add(cal.timeInMillis)
            }
            selection.anchorEpoch?.let {
                weekStarts.add(normalizedStartOfWeekCalendar(it, timeZoneId, firstDayOfWeek).timeInMillis)
            }
            weekStarts.sortedDescending().map { startEpoch ->
                val sCal = normalizedStartOfDayCalendar(startEpoch, timeZoneId)
                val eCal = (sCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 6) }
                val weekDiff = ((thisWeekStart.timeInMillis - sCal.timeInMillis) / (7L * 86_400_000L)).toInt()
                val rangeLabel = "${startFmt.format(sCal.time)} – ${endFmt.format(eCal.time)}"
                val label = when (weekDiff) {
                    0 -> if (isEn) "This Week ($rangeLabel)" else "Bu Hafta ($rangeLabel)"
                    1 -> if (isEn) "Last Week ($rangeLabel)" else "Geçen Hafta ($rangeLabel)"
                    else -> rangeLabel
                }
                val shortLabel = when (weekDiff) {
                    0 -> if (isEn) "This wk" else "Bu Hf"
                    1 -> if (isEn) "Last wk" else "Geçen"
                    else -> "${dayFmt.format(sCal.time)}-${startFmt.format(eCal.time)}"
                }
                SummaryPeriodOption(
                    label = label,
                    shortLabel = shortLabel,
                    selection = SummaryBoxTimeSelection(
                        filter = SummaryTimeFilter.WEEK,
                        anchorEpoch = startEpoch
                    )
                )
            }
        }
        SummaryTimeFilter.DAY -> {
            val fullFmt = SimpleDateFormat("d MMM EEE", locale).apply { timeZone = tz }
            val shortFmt = SimpleDateFormat("d MMM", locale).apply { timeZone = tz }
            val dayStarts = linkedSetOf<Long>()
            repeat(14) { offset ->
                val cal = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
                dayStarts.add(cal.timeInMillis)
            }
            selection.anchorEpoch?.let {
                dayStarts.add(normalizedStartOfDayCalendar(it, timeZoneId).timeInMillis)
            }
            dayStarts.sortedDescending().map { startEpoch ->
                val dCal = normalizedStartOfDayCalendar(startEpoch, timeZoneId)
                val dayDiff = ((today.timeInMillis - dCal.timeInMillis) / 86_400_000L).toInt()
                val baseDate = fullFmt.format(dCal.time)
                val label = when (dayDiff) {
                    0 -> if (isEn) "Today ($baseDate)" else "Bugün ($baseDate)"
                    1 -> if (isEn) "Yesterday ($baseDate)" else "Dün ($baseDate)"
                    else -> baseDate
                }
                val shortLabel = when (dayDiff) {
                    0 -> if (isEn) "Today" else "Bugün"
                    1 -> if (isEn) "Yest." else "Dün"
                    else -> shortFmt.format(dCal.time)
                }
                SummaryPeriodOption(
                    label = label,
                    shortLabel = shortLabel,
                    selection = SummaryBoxTimeSelection(
                        filter = SummaryTimeFilter.DAY,
                        anchorEpoch = startEpoch
                    )
                )
            }
        }
    }
}

private fun isSameSummarySelection(
    selected: SummaryBoxTimeSelection,
    candidate: SummaryBoxTimeSelection,
    timeZoneId: String,
    firstDayOfWeek: Int
): Boolean {
    if (selected.filter != candidate.filter) return false
    val boundsA = summarySelectionRangeBounds(selected, timeZoneId, firstDayOfWeek)
    val boundsB = summarySelectionRangeBounds(candidate, timeZoneId, firstDayOfWeek)
    return boundsA == boundsB
}

@Composable
fun SummaryCardTimeFilterBar(
    boxKey: String,
    selection: SummaryBoxTimeSelection,
    dataEpochs: List<Long>,
    accentColor: Color,
    isHidden: Boolean,
    isEn: Boolean,
    timeZoneId: String,
    firstDayOfWeek: Int,
    onSelect: (SummaryBoxTimeSelection) -> Unit
) {
    var primaryExpanded by remember(boxKey) { mutableStateOf(false) }
    var periodExpanded by remember(boxKey) { mutableStateOf(false) }
    val contentAlpha = if (isHidden) 0.52f else 1f

    val periodOptions = remember(selection.filter, selection.year, selection.month, selection.anchorEpoch, dataEpochs, isEn, timeZoneId, firstDayOfWeek) {
        buildPeriodOptionsForFilter(
            selection = selection,
            dataEpochs = dataEpochs,
            isEn = isEn,
            timeZoneId = timeZoneId,
            firstDayOfWeek = firstDayOfWeek
        )
    }
    val periodShortLabel = remember(selection, isEn, timeZoneId, firstDayOfWeek) {
        summarySelectionShortLabel(selection, isEn, timeZoneId, firstDayOfWeek)
    }

    val pillBg = if (isHidden) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    } else {
        accentColor.copy(alpha = 0.13f)
    }
    val pillBorder = BorderStroke(
        1.dp,
        if (isHidden) {
            MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
        } else {
            accentColor.copy(alpha = 0.40f)
        }
    )
    val secondaryPillBg = if (isHidden) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    } else {
        accentColor.copy(alpha = 0.08f)
    }
    val secondaryPillBorder = BorderStroke(
        1.dp,
        if (isHidden) {
            MaterialTheme.colorScheme.outline.copy(alpha = 0.20f)
        } else {
            accentColor.copy(alpha = 0.28f)
        }
    )
    val tint = if (isHidden) MaterialTheme.colorScheme.onSurfaceVariant else accentColor

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .alpha(contentAlpha),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Primary filter selector pill (Gün / Hafta / Ay / Yıl / Tümü)
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clickable(enabled = !isHidden) { primaryExpanded = true }
                .testTag("summary_filter_$boxKey"),
            contentAlignment = Alignment.CenterStart
        ) {
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = pillBg,
                border = pillBorder,
                modifier = Modifier.widthIn(min = 48.dp)
            ) {
                Row(
                    modifier = Modifier.padding(start = 7.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = selection.filter.label(isEn),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.Rounded.ArrowDropDown,
                        contentDescription = if (isEn) "Select time filter" else "Zaman filtresi seç",
                        tint = tint,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            DropdownMenu(
                expanded = primaryExpanded,
                onDismissRequest = { primaryExpanded = false }
            ) {
                SummaryTimeFilter.entries.forEach { option ->
                    val isSelected = option == selection.filter
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = option.label(isEn),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        trailingIcon = if (isSelected) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        onClick = {
                            primaryExpanded = false
                            if (option != selection.filter) {
                                onSelect(defaultSelectionForFilter(option, timeZoneId, firstDayOfWeek))
                            }
                        },
                        modifier = Modifier.testTag("summary_filter_opt_${boxKey}_${option.key}")
                    )
                }
            }
        }

        // Secondary contextual period selector (which month / year / week / day)
        AnimatedVisibility(
            visible = selection.filter != SummaryTimeFilter.ALL && periodOptions.isNotEmpty(),
            enter = fadeIn() + expandHorizontally(expandFrom = Alignment.Start),
            exit = fadeOut() + shrinkHorizontally(shrinkTowards = Alignment.Start)
        ) {
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clickable(enabled = !isHidden) { periodExpanded = true }
                    .testTag("summary_period_$boxKey"),
                contentAlignment = Alignment.CenterStart
            ) {
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = secondaryPillBg,
                    border = secondaryPillBorder,
                    modifier = Modifier.widthIn(min = 52.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(start = 7.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = periodShortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = tint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Rounded.ArrowDropDown,
                            contentDescription = if (isEn) "Select specific period" else "Dönem seç",
                            tint = tint,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = periodExpanded,
                    onDismissRequest = { periodExpanded = false },
                    modifier = Modifier.heightIn(max = 320.dp)
                ) {
                    periodOptions.forEachIndexed { idx, opt ->
                        val isSelected = isSameSummarySelection(selection, opt.selection, timeZoneId, firstDayOfWeek)
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = opt.label,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            trailingIcon = if (isSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            onClick = {
                                periodExpanded = false
                                onSelect(opt.selection)
                            },
                            modifier = Modifier.testTag("summary_period_opt_${boxKey}_$idx")
                        )
                    }
                }
            }
        }
    }
}
