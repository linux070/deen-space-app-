package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.util.CalendarDayCell
import com.example.data.util.IslamicDateHelper
import com.example.ui.components.AppTopBar
import com.example.ui.components.GroupedContainer
import com.example.ui.components.HairlineDivider
import com.example.ui.components.SectionHeader
import com.example.ui.theme.DeenTheme
import com.example.ui.viewmodel.DeenViewModel
import kotlinx.coroutines.launch
import java.util.Calendar

private val dayHeaders = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
private const val CALENDAR_PAGE_COUNT = 2401
private const val CALENDAR_CENTER_PAGE = CALENDAR_PAGE_COUNT / 2

private fun yearMonthForOffset(baseYear: Int, baseMonth: Int, monthDelta: Int): Pair<Int, Int> {
    val cal = Calendar.getInstance().apply {
        set(baseYear, baseMonth, 1, 12, 0, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.MONTH, monthDelta)
    }
    return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
}

@Composable
fun IslamicCalendarScreen(
    viewModel: DeenViewModel,
    modifier: Modifier = Modifier
) {
    val colors = DeenTheme.colors
    val locale = LocalLocale.current.platformLocale
    val scope = rememberCoroutineScope()
    val hijriOffset by viewModel.hijriDayOffset.collectAsState()

    val now = remember { Calendar.getInstance() }
    val baseYear = remember { now.get(Calendar.YEAR) }
    val baseMonth = remember { now.get(Calendar.MONTH) }

    val pagerState = rememberPagerState(
        initialPage = CALENDAR_CENTER_PAGE,
        pageCount = { CALENDAR_PAGE_COUNT }
    )

    val (displayYear, displayMonth) = remember(pagerState.currentPage, baseYear, baseMonth) {
        yearMonthForOffset(baseYear, baseMonth, pagerState.currentPage - CALENDAR_CENTER_PAGE)
    }

    val activeGrid = remember(displayYear, displayMonth, hijriOffset) {
        IslamicDateHelper.getMonthGrid(displayYear, displayMonth, dayOffset = hijriOffset)
    }
    val monthTitle = remember(displayYear, displayMonth, locale) {
        IslamicDateHelper.formatGregorianMonth(displayYear, displayMonth, locale)
    }
    val hijriSpan = remember(displayYear, displayMonth, hijriOffset) {
        IslamicDateHelper.getHijriMonthSpanLabel(displayYear, displayMonth, dayOffset = hijriOffset)
    }

    var selectedCell by remember(hijriOffset) {
        val todayGrid = IslamicDateHelper.getMonthGrid(baseYear, baseMonth, dayOffset = hijriOffset)
        mutableStateOf(todayGrid.firstOrNull { it.isToday } ?: todayGrid.first { it.isCurrentMonth })
    }

    val monthObservances = remember(activeGrid) {
        activeGrid.filter { it.isCurrentMonth && it.observance != null }
    }

    val isCurrentMonthShown = pagerState.currentPage == CALENDAR_CENTER_PAGE

    BackHandler { viewModel.navigateBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.groupedBackground)
            .testTag("islamic_calendar_screen")
    ) {
        AppTopBar(
            title = "Islamic Calendar",
            containerColor = colors.groupedBackground,
            showBack = true,
            showDivider = true,
            onBack = { viewModel.navigateBack() },
            trailing = {}
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Swipeable Month Grid Container
            item {
                GroupedContainer(cornerRadius = 22.dp) {
                    Column(modifier = Modifier.padding(top = 14.dp, bottom = 14.dp)) {
                        // Header row with animated month & Hijri span + arrows
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = {
                                    if (pagerState.currentPage > 0) {
                                        scope.launch {
                                            pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("calendar_prev_month")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Previous month",
                                    tint = colors.textPrimary
                                )
                            }

                            AnimatedContent(
                                targetState = monthTitle to hijriSpan,
                                transitionSpec = {
                                    fadeIn(tween(140)) togetherWith fadeOut(tween(110))
                                },
                                label = "calendar_month_title"
                            ) { (title, span) ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = colors.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = span,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = colors.accent
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    if (pagerState.currentPage < CALENDAR_PAGE_COUNT - 1) {
                                        scope.launch {
                                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("calendar_next_month")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Next month",
                                    tint = colors.textPrimary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Weekday labels with gentle accent on Friday
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                        ) {
                            dayHeaders.forEachIndexed { idx, label ->
                                Text(
                                    text = label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        letterSpacing = 0.4.sp,
                                        fontWeight = if (idx == 5) FontWeight.Bold else FontWeight.SemiBold
                                    ),
                                    color = if (idx == 5) colors.accent else colors.textTertiary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Swipeable month grid pages
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("calendar_month_pager")
                        ) { page ->
                            val (pageYear, pageMonth) = remember(page, baseYear, baseMonth) {
                                yearMonthForOffset(baseYear, baseMonth, page - CALENDAR_CENTER_PAGE)
                            }
                            val pageGrid = remember(pageYear, pageMonth, hijriOffset) {
                                IslamicDateHelper.getMonthGrid(pageYear, pageMonth, dayOffset = hijriOffset)
                            }
                            val rows = remember(pageGrid) { pageGrid.chunked(7) }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                rows.forEach { week ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        week.forEach { cell ->
                                            val isSelected = selectedCell.year == cell.year &&
                                                selectedCell.month == cell.month &&
                                                selectedCell.dayOfMonth == cell.dayOfMonth
                                            CalendarDayTile(
                                                cell = cell,
                                                isSelected = isSelected,
                                                onClick = { selectedCell = cell },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Swipe left or right to change month",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Selected Date Detail Card
            item {
                Column {
                    SectionHeader(text = "Selected Date")
                    GroupedContainer(cornerRadius = 18.dp) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.accentSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CalendarToday,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${selectedCell.hijri.day} ${selectedCell.hijri.monthName} ${selectedCell.hijri.year} AH",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = colors.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = IslamicDateHelper.formatGregorianDate(
                                            selectedCell.year,
                                            selectedCell.month,
                                            selectedCell.dayOfMonth,
                                            locale
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                                if (selectedCell.isToday) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = colors.accent
                                    ) {
                                        Text(
                                            text = "Today",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = colors.onAccent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            selectedCell.observance?.let { event ->
                                Spacer(modifier = Modifier.height(14.dp))
                                HairlineDivider()
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AutoAwesome,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = event,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = colors.accent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Key Islamic observances in this month
            if (monthObservances.isNotEmpty()) {
                item {
                    Column {
                        SectionHeader(text = "Notable Dates")
                        GroupedContainer(cornerRadius = 18.dp) {
                            monthObservances.forEachIndexed { idx, cell ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedCell = cell }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cell.observance.orEmpty(),
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontWeight = FontWeight.Medium
                                            ),
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = "${cell.hijri.day} ${cell.hijri.monthName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = colors.accentSoft
                                    ) {
                                        Text(
                                            text = "${cell.dayOfMonth}",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = colors.accent,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                if (idx < monthObservances.lastIndex) {
                                    HairlineDivider(startIndent = 16.dp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayTile(
    cell: CalendarDayCell,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DeenTheme.colors
    val bg = when {
        cell.isToday -> colors.accent
        isSelected -> colors.accentSoft
        else -> Color.Transparent
    }
    val borderMod = if (isSelected && !cell.isToday) {
        Modifier.border(1.dp, colors.accent.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
    } else Modifier
    val primaryColor = when {
        cell.isToday -> colors.onAccent
        !cell.isCurrentMonth -> colors.textTertiary.copy(alpha = 0.42f)
        else -> colors.textPrimary
    }
    val hijriColor = when {
        cell.isToday -> colors.onAccent.copy(alpha = 0.85f)
        !cell.isCurrentMonth -> colors.textTertiary.copy(alpha = 0.34f)
        cell.observance != null -> colors.accent
        else -> colors.textTertiary
    }

    Box(
        modifier = modifier
            .aspectRatio(0.92f)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .then(borderMod)
            .clickable(onClick = onClick)
            .testTag(if (cell.isToday) "calendar_today_cell" else "calendar_cell_${cell.month}_${cell.dayOfMonth}"),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${cell.dayOfMonth}",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (cell.isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                    fontFeatureSettings = "tnum"
                ),
                color = primaryColor,
                maxLines = 1
            )
            Text(
                text = "${cell.hijri.day}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    fontFeatureSettings = "tnum",
                    lineHeight = 11.sp
                ),
                color = hijriColor,
                maxLines = 1
            )
            if (cell.observance != null && !cell.isToday) {
                Spacer(modifier = Modifier.height(1.dp))
                Box(
                    modifier = Modifier
                        .size(3.5.dp)
                        .clip(CircleShape)
                        .background(colors.accent)
                )
            }
        }
    }
}
