package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.insights.BookStudyTimeItem
import com.example.data.insights.ReadingInsightsCalculator
import com.example.data.insights.ReadingInsightsSummary
import com.example.ui.theme.LocalLumoraColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingInsightsScreen(
    summary: ReadingInsightsSummary,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = LocalLumoraColors.current

    val initialCal = remember { Calendar.getInstance() }
    var displayedYear by remember { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
    var displayedMonth by remember { mutableIntStateOf(initialCal.get(Calendar.MONTH)) } // 0-based
    var selectedDateKey by remember {
        mutableStateOf(ReadingInsightsCalculator.formatCalendarKey(initialCal))
    }

    val monthTitle = remember(displayedYear, displayedMonth) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, displayedYear)
            set(Calendar.MONTH, displayedMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        SimpleDateFormat("MMMM yyyy", Locale.US).format(cal.time)
    }

    val selectedDaySeconds = summary.dailyActivitySeconds[selectedDateKey] ?: 0L
    val selectedDayLabel = remember(selectedDateKey) {
        runCatching {
            val parts = selectedDateKey.split("-")
            val cal = Calendar.getInstance().apply {
                set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt())
            }
            SimpleDateFormat("EEE, MMM d, yyyy", Locale.US).format(cal.time)
        }.getOrDefault(selectedDateKey)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("reading_insights_screen")
    ) {
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = "LUMORA Reading Insights",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Every page counts. Every moment matters.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.goldAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("reading_insights_back"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
            ),
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Hero card: Lifetime Reading Time
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("insights_lifetime_card"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AccessTime,
                                    contentDescription = null,
                                    tint = extras.goldAccent,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "LIFETIME READING TIME",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extras.goldAccent,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = ReadingInsightsCalculator.formatDuration(summary.lifetimeSeconds),
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("insights_lifetime_value"),
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (summary.totalSessions == 0) {
                                    "Your active reading time will appear here as you read."
                                } else {
                                    "${summary.totalSessions} reading ${if (summary.totalSessions == 1) "session" else "sessions"} recorded"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                // Period breakdown grid (Today / This Week / This Month / This Year)
                item {
                    SectionHeading("Time Overview")
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            InsightStatTile(
                                label = "Today",
                                value = ReadingInsightsCalculator.formatDuration(summary.todaySeconds),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("insights_today"),
                            )
                            InsightStatTile(
                                label = "This Week",
                                value = ReadingInsightsCalculator.formatDuration(summary.weekSeconds),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("insights_week"),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            InsightStatTile(
                                label = "This Month",
                                value = ReadingInsightsCalculator.formatDuration(summary.monthSeconds),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("insights_month"),
                            )
                            InsightStatTile(
                                label = "This Year",
                                value = ReadingInsightsCalculator.formatDuration(summary.yearSeconds),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("insights_year"),
                            )
                        }
                    }
                }

                // Detailed metrics grid
                item {
                    SectionHeading("Reading Milestones")
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            InsightStatTile(
                                label = "Total Sessions",
                                value = summary.totalSessions.toString(),
                                icon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Timer,
                                        contentDescription = null,
                                        tint = extras.goldAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("insights_sessions"),
                            )
                            InsightStatTile(
                                label = "Longest Session",
                                value = ReadingInsightsCalculator.formatDurationDetailed(summary.longestSessionSeconds),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("insights_longest"),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            InsightStatTile(
                                label = "Books Opened",
                                value = summary.booksOpened.toString(),
                                icon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                        contentDescription = null,
                                        tint = extras.goldAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("insights_books_opened"),
                            )
                            InsightStatTile(
                                label = "Books Completed",
                                value = summary.booksCompleted.toString(),
                                icon = {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = extras.goldAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("insights_books_completed"),
                            )
                        }
                        InsightStatTile(
                            label = "Total Chapters Read",
                            value = summary.totalChaptersRead.toString(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("insights_chapters_read"),
                        )
                    }
                }

                // Monthly activity calendar
                item {
                    SectionHeading("Monthly Activity")
                    Spacer(Modifier.height(10.dp))
                    MonthlyActivityCalendarCard(
                        year = displayedYear,
                        monthZeroBased = displayedMonth,
                        monthTitle = monthTitle,
                        dailyActivitySeconds = summary.dailyActivitySeconds,
                        selectedDateKey = selectedDateKey,
                        selectedDayLabel = selectedDayLabel,
                        selectedDaySeconds = selectedDaySeconds,
                        onPreviousMonth = {
                            if (displayedMonth == 0) {
                                displayedMonth = 11
                                displayedYear -= 1
                            } else {
                                displayedMonth -= 1
                            }
                        },
                        onNextMonth = {
                            if (displayedMonth == 11) {
                                displayedMonth = 0
                                displayedYear += 1
                            } else {
                                displayedMonth += 1
                            }
                        },
                        onSelectDate = { selectedDateKey = it },
                    )
                }

                // Book-wise breakdown
                item {
                    SectionHeading("Reading Time by Book")
                }

                if (summary.bookBreakdown.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(26.dp),
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "No reading activity recorded yet.",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Open any book or scripture to begin tracking active study time.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                } else {
                    val maxSeconds = summary.bookBreakdown.maxOf { it.totalSeconds }.coerceAtLeast(1L)
                    items(
                        items = summary.bookBreakdown,
                        key = { "${it.contentType}:${it.contentId}" },
                    ) { item ->
                        BookBreakdownRow(
                            item = item,
                            fraction = (item.totalSeconds.toFloat() / maxSeconds.toFloat()).coerceIn(0.05f, 1f),
                        )
                    }
                }

                // Local storage privacy notice
                item {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(15.dp),
                        )
                        Text(
                            text = "Stored locally on this device only. Time pauses automatically when you leave the reader, lock your screen, or stay inactive.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
private fun SectionHeading(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif),
        color = MaterialTheme.colorScheme.onBackground,
    )
}

@Composable
private fun InsightStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
) {
    val extras = LocalLumoraColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (icon != null) icon()
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MonthlyActivityCalendarCard(
    year: Int,
    monthZeroBased: Int,
    monthTitle: String,
    dailyActivitySeconds: Map<String, Long>,
    selectedDateKey: String,
    selectedDayLabel: String,
    selectedDaySeconds: Long,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (String) -> Unit,
) {
    val extras = LocalLumoraColors.current
    val dayHeaders = remember { listOf("M", "T", "W", "T", "F", "S", "S") }

    val calendarCells = remember(year, monthZeroBased) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        // Map Calendar.DAY_OF_WEEK (Sun=1..Sat=7) -> Monday=0..Sunday=6
        val firstDayOffset = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val list = mutableListOf<Pair<Int, String>?>()
        repeat(firstDayOffset) { list.add(null) }
        for (day in 1..daysInMonth) {
            cal.set(Calendar.DAY_OF_MONTH, day)
            list.add(day to ReadingInsightsCalculator.formatCalendarKey(cal))
        }
        while (list.size % 7 != 0) list.add(null)
        list
    }

    val maxInMonth = remember(calendarCells, dailyActivitySeconds) {
        calendarCells
            .filterNotNull()
            .maxOfOrNull { dailyActivitySeconds[it.second] ?: 0L }
            ?.coerceAtLeast(1L) ?: 1L
    }

    val todayKey = remember { ReadingInsightsCalculator.formatDateKey(System.currentTimeMillis()) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("insights_calendar_card"),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = onPreviousMonth,
                    modifier = Modifier.testTag("calendar_prev_month"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous month",
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = extras.goldAccent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = monthTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Serif),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                IconButton(
                    onClick = onNextMonth,
                    modifier = Modifier.testTag("calendar_next_month"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next month",
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                dayHeaders.forEach { h ->
                    Text(
                        text = h,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            calendarCells.chunked(7).forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    week.forEach { cell ->
                        if (cell == null) {
                            Spacer(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f),
                            )
                        } else {
                            val (dayNum, dateKey) = cell
                            val seconds = dailyActivitySeconds[dateKey] ?: 0L
                            val hasActivity = seconds > 0L
                            val intensity = if (hasActivity) {
                                (0.18f + 0.52f * (seconds.toFloat() / maxInMonth.toFloat())).coerceIn(0.18f, 0.70f)
                            } else {
                                0f
                            }
                            val isSelected = dateKey == selectedDateKey
                            val isToday = dateKey == todayKey

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .padding(1.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (hasActivity) extras.goldAccent.copy(alpha = intensity)
                                        else MaterialTheme.colorScheme.surface
                                    )
                                    .then(
                                        when {
                                            isSelected -> Modifier.border(
                                                width = 1.5.dp,
                                                color = extras.goldAccent,
                                                shape = RoundedCornerShape(10.dp),
                                            )
                                            isToday -> Modifier.border(
                                                width = 1.dp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                                shape = RoundedCornerShape(10.dp),
                                            )
                                            else -> Modifier
                                        }
                                    )
                                    .clickable { onSelectDate(dateKey) },
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = dayNum.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (hasActivity && intensity > 0.45f) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                                    )
                                    if (hasActivity) {
                                        Box(
                                            modifier = Modifier
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (intensity > 0.45f) MaterialTheme.colorScheme.onPrimary
                                                    else extras.goldAccent
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = selectedDayLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = if (selectedDaySeconds > 0L) {
                        ReadingInsightsCalculator.formatDurationDetailed(selectedDaySeconds)
                    } else {
                        "No reading logged"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selectedDaySeconds > 0L) extras.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun BookBreakdownRow(
    item: BookStudyTimeItem,
    fraction: Float,
) {
    val extras = LocalLumoraColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("insights_book_${item.contentId}"),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildString {
                            append(if (item.contentType == "SCRIPTURE") "Scripture" else "Book")
                            append(" · ")
                            append("${item.sessionCount} ${if (item.sessionCount == 1) "session" else "sessions"}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = ReadingInsightsCalculator.formatDurationDetailed(item.totalSeconds),
                    style = MaterialTheme.typography.labelLarge,
                    color = extras.goldAccent,
                )
            }
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.outlineVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(extras.goldAccent)
                )
            }
        }
    }
}
