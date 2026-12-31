package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LastReadSurah
import com.example.data.model.SurahMeta
import com.example.ui.components.AppSearchBar
import com.example.ui.components.AppTopBar
import com.example.ui.components.ContinueRecitingCard
import com.example.ui.components.EmptyPlaceholder
import com.example.ui.components.HairlineDivider
import com.example.ui.components.RubElHizbStarBadge
import com.example.ui.components.SegmentedSwitch
import com.example.ui.theme.DeenTheme
import com.example.ui.viewmodel.DeenViewModel
import kotlinx.coroutines.launch

@Composable
fun QuranScreen(
    viewModel: DeenViewModel,
    modifier: Modifier = Modifier
) {
    val colors = DeenTheme.colors
    val scope = rememberCoroutineScope()
    val surahs = viewModel.surahs.value
    val searchQuery = viewModel.quranSearchQuery.value
    val revelationFilter = viewModel.selectedRevelationFilter.value
    val lastRead by viewModel.lastReadSurah.collectAsState()
    val hubTabIndex by viewModel.quranHubTabIndex.collectAsState()
    val selectedReciter by viewModel.selectedReciter.collectAsState()

    val hubTabs = listOf("Read", "Recitation")
    val hubPagerState = rememberPagerState(initialPage = hubTabIndex.coerceIn(0, 1), pageCount = { 2 })

    LaunchedEffect(hubTabIndex) {
        if (hubPagerState.currentPage != hubTabIndex) {
            hubPagerState.scrollToPage(hubTabIndex.coerceIn(0, 1))
        }
    }

    LaunchedEffect(hubPagerState.currentPage) {
        if (viewModel.quranHubTabIndex.value != hubPagerState.currentPage) {
            viewModel.setQuranHubTabIndex(hubPagerState.currentPage)
        }
    }

    val filterOptions = listOf("All", "Meccan", "Medinan")
    val initialPage = when (revelationFilter) {
        "Meccan" -> 1
        "Medinan" -> 2
        else -> 0
    }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { 3 })

    LaunchedEffect(pagerState.currentPage) {
        val next = when (pagerState.currentPage) {
            1 -> "Meccan"
            2 -> "Medinan"
            else -> "all"
        }
        if (viewModel.selectedRevelationFilter.value != next) {
            viewModel.setRevelationFilter(next)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.groupedBackground)
            .testTag("quran_screen_content")
    ) {
        AppTopBar(
            title = "Qur'an",
            largeTitle = true,
            containerColor = colors.groupedBackground,
            trailing = if (hubPagerState.currentPage == 1) {
                {
                    ReciterPickerChip(
                        selectedReciter = selectedReciter,
                        onSelectReciter = { viewModel.setSelectedReciter(it) }
                    )
                }
            } else null
        )

        // Shared Surah search bar directly above the Read | Recitation mode toggle
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.groupedBackground)
                .padding(horizontal = 16.dp)
                .padding(bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AppSearchBar(
                query = searchQuery,
                onQueryChange = { viewModel.setQuranSearch(it) },
                placeholder = "Search surah name or number"
            )

            SegmentedSwitch(
                options = hubTabs,
                selectedIndex = hubTabIndex,
                onSelect = { idx ->
                    viewModel.setQuranHubTabIndex(idx)
                    scope.launch { hubPagerState.scrollToPage(idx) }
                },
                testTagPrefix = "quran_hub_tab"
            )
        }

        HorizontalPager(
            state = hubPagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("quran_hub_pager")
        ) { hubPage ->
            if (hubPage == 1) {
                PlayerScreen(
                    viewModel = viewModel,
                    embedded = true,
                    externalSearchQuery = searchQuery
                )
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    val activeFilterCount = remember(surahs, searchQuery, pagerState.currentPage) {
                        val activeFilter = when (pagerState.currentPage) {
                            1 -> "Meccan"
                            2 -> "Medinan"
                            else -> "all"
                        }
                        surahs.count { surah ->
                            val matchesFilter = when (activeFilter) {
                                "Meccan" -> surah.revelationType.equals("Meccan", ignoreCase = true)
                                "Medinan" -> surah.revelationType.equals("Medinan", ignoreCase = true)
                                else -> true
                            }
                            val matchesQuery = searchQuery.isBlank() ||
                                surah.englishName.contains(searchQuery, ignoreCase = true) ||
                                surah.englishNameTranslation.contains(searchQuery, ignoreCase = true) ||
                                surah.name.contains(searchQuery) ||
                                surah.number.toString() == searchQuery.trim()
                            matchesFilter && matchesQuery
                        }
                    }

                    // Compact boxed filter buttons matching the app's rounded-rectangle card style
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            filterOptions.forEachIndexed { idx, label ->
                                val selected = pagerState.currentPage == idx
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            scope.launch { pagerState.scrollToPage(idx) }
                                        }
                                        .testTag("filter_surah_$idx")
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (selected) colors.accentSoft else colors.card,
                                        border = BorderStroke(
                                            width = if (selected) 0.9.dp else 0.6.dp,
                                            color = if (selected) colors.accent.copy(alpha = 0.5f) else colors.hairline.copy(alpha = 0.55f)
                                        )
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                            ),
                                            color = if (selected) colors.accent else colors.textSecondary,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (surahs.isNotEmpty()) {
                            Text(
                                text = "$activeFilterCount",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = colors.textTertiary,
                                modifier = Modifier.padding(end = 4.dp)
                            )
                        }
                    }

                    // Swipeable All / Meccan / Medinan pages
                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("quran_filter_pager")
                    ) { pageIndex ->
                        val pageFilter = when (pageIndex) {
                            1 -> "Meccan"
                            2 -> "Medinan"
                            else -> "all"
                        }

                        val pageSurahs = remember(surahs, searchQuery, pageFilter) {
                            surahs.filter { surah ->
                                val matchesFilter = when (pageFilter) {
                                    "Meccan" -> surah.revelationType.equals("Meccan", ignoreCase = true)
                                    "Medinan" -> surah.revelationType.equals("Medinan", ignoreCase = true)
                                    else -> true
                                }
                                val matchesQuery = searchQuery.isBlank() ||
                                    surah.englishName.contains(searchQuery, ignoreCase = true) ||
                                    surah.englishNameTranslation.contains(searchQuery, ignoreCase = true) ||
                                    surah.name.contains(searchQuery) ||
                                    surah.number.toString() == searchQuery.trim()
                                matchesFilter && matchesQuery
                            }
                        }

                        if (pageSurahs.isEmpty() && surahs.isNotEmpty()) {
                            EmptyPlaceholder(
                                icon = Icons.Outlined.SearchOff,
                                title = "No surahs found",
                                message = "Try searching by name or number."
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("quran_surah_list_$pageFilter"),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp)
                            ) {
                                val savedLastRead = lastRead
                                if (pageIndex == 0 && searchQuery.isBlank() && savedLastRead != null) {
                                    item(key = "quran_quick_resume") {
                                        Column {
                                            ContinueRecitingCard(
                                                item = savedLastRead,
                                                onClick = {
                                                    viewModel.openSurah(savedLastRead.surahNumber, savedLastRead.lastAyah)
                                                },
                                                testTag = "quran_continue_pill"
                                            )
                                            Spacer(modifier = Modifier.height(14.dp))
                                        }
                                    }
                                }

                                if (pageSurahs.isNotEmpty()) {
                                    val lastIdx = pageSurahs.lastIndex
                                    itemsIndexed(
                                        items = pageSurahs,
                                        key = { _, surah -> "${pageFilter}_${surah.number}" }
                                    ) { index, surah ->
                                        val isFirst = index == 0
                                        val isLast = index == lastIdx
                                        val shape = when {
                                            isFirst && isLast -> RoundedCornerShape(18.dp)
                                            isFirst -> RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
                                            isLast -> RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp)
                                            else -> RectangleShape
                                        }
                                        val sepiaBorderColor = colors.hairline.copy(alpha = 0.45f)
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(shape)
                                                .background(colors.card)
                                                .drawBehind {
                                                    if (colors.isSepia) {
                                                        val stroke = 0.5.dp.toPx()
                                                        drawLine(
                                                            color = sepiaBorderColor,
                                                            start = Offset(0f, 0f),
                                                            end = Offset(0f, size.height),
                                                            strokeWidth = stroke
                                                        )
                                                        drawLine(
                                                            color = sepiaBorderColor,
                                                            start = Offset(size.width, 0f),
                                                            end = Offset(size.width, size.height),
                                                            strokeWidth = stroke
                                                        )
                                                        if (isFirst) {
                                                            drawLine(
                                                                color = sepiaBorderColor,
                                                                start = Offset(0f, 0f),
                                                                end = Offset(size.width, 0f),
                                                                strokeWidth = stroke
                                                            )
                                                        }
                                                        if (isLast) {
                                                            drawLine(
                                                                color = sepiaBorderColor,
                                                                start = Offset(0f, size.height),
                                                                end = Offset(size.width, size.height),
                                                                strokeWidth = stroke
                                                            )
                                                        }
                                                    }
                                                }
                                        ) {
                                            SurahRow(
                                                surah = surah,
                                                showRevelationType = pageFilter == "all",
                                                onClick = { viewModel.openSurah(surah.number) }
                                            )
                                            if (!isLast) {
                                                HairlineDivider(startIndent = 72.dp, endIndent = 16.dp)
                                            }
                                        }
                                    }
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
private fun SurahRow(
    surah: SurahMeta,
    showRevelationType: Boolean,
    onClick: () -> Unit
) {
    val colors = DeenTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp)
            .testTag("surah_card_${surah.number}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RubElHizbStarBadge(
            number = surah.number,
            badgeSize = 42.dp
        )

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = surah.englishName,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (showRevelationType) {
                    "${surah.englishNameTranslation} · ${surah.revelationType}"
                } else {
                    surah.englishNameTranslation
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = surah.name.replace("سُورَةُ ", "").trim(),
                fontFamily = DeenTheme.arabicFont,
                fontSize = 21.sp,
                lineHeight = 28.sp,
                color = colors.textPrimary,
                textAlign = TextAlign.End
            )
            Text(
                text = "${surah.numberOfAyahs} verses",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFeatureSettings = "tnum"
                ),
                color = colors.textTertiary,
                maxLines = 1
            )
        }
    }
}
