package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.AppSearchBar
import com.example.ui.components.AppTopBar
import com.example.ui.components.EmptyPlaceholder
import com.example.ui.components.HairlineDivider
import com.example.ui.theme.DeenTheme
import com.example.ui.viewmodel.DeenViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NamesScreen(
    viewModel: DeenViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = DeenTheme.colors
    val scope = rememberCoroutineScope()
    val names = viewModel.namesOfAllah.value
    val searchQuery = viewModel.namesSearchQuery.value
    val isGridView by viewModel.namesGridView.collectAsState()
    var selectedNameIndex by remember { mutableStateOf<Int?>(null) }

    BackHandler {
        if (selectedNameIndex != null) {
            selectedNameIndex = null
        } else {
            viewModel.navigateBack()
        }
    }

    val filteredNames = remember(names, searchQuery) {
        if (searchQuery.isBlank()) names else {
            names.filter {
                it.arabicName.contains(searchQuery) ||
                    it.transliteration.contains(searchQuery, ignoreCase = true) ||
                    it.meaning.contains(searchQuery, ignoreCase = true) ||
                    it.id.toString() == searchQuery.trim()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("names_screen_content")
    ) {
        AppTopBar(
            title = "99 Names",
            showBack = true,
            onBack = { viewModel.navigateBack() },
            trailing = {
                IconButton(
                    onClick = { viewModel.setNamesGridView(!isGridView) },
                    modifier = Modifier.testTag("names_view_mode_toggle")
                ) {
                    Icon(
                        imageVector = if (isGridView) {
                            Icons.AutoMirrored.Outlined.FormatListBulleted
                        } else {
                            Icons.Outlined.GridView
                        },
                        contentDescription = if (isGridView) "Switch to list view" else "Switch to grid view",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 14.dp)
        ) {
            AppSearchBar(
                query = searchQuery,
                onQueryChange = { viewModel.setNamesSearch(it) },
                placeholder = "Search by name or meaning"
            )
        }

        if (filteredNames.isEmpty() && names.isNotEmpty()) {
            EmptyPlaceholder(
                icon = Icons.Outlined.SearchOff,
                title = "No names found",
                message = "Try searching by meaning or transliteration."
            )
        } else {
            Crossfade(
                targetState = isGridView,
                animationSpec = tween(durationMillis = 180),
                label = "names_view_mode"
            ) { gridMode ->
                if (gridMode) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("names_grid_view"),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        gridItemsIndexed(filteredNames, key = { _, it -> it.id }) { index, item ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = colors.card,
                                border = BorderStroke(0.6.dp, colors.hairline.copy(alpha = if (colors.isDark) 0.7f else 0.85f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(152.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { selectedNameIndex = index }
                                    .testTag("name_card_${item.id}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(12.dp)
                                ) {
                                    // Top-left gold numbered badge
                                    Surface(
                                        shape = CircleShape,
                                        color = colors.accentSoft,
                                        modifier = Modifier.align(Alignment.TopStart)
                                    ) {
                                        Text(
                                            text = "${item.id}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = colors.accent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .align(Alignment.Center)
                                            .padding(top = 14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = item.arabicName,
                                            fontFamily = DeenTheme.arabicFont,
                                            fontSize = 27.sp,
                                            lineHeight = 36.sp,
                                            color = colors.accent,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = item.transliteration,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = colors.textPrimary,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.meaning,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("names_list_view"),
                        contentPadding = PaddingValues(bottom = 28.dp)
                    ) {
                        itemsIndexed(filteredNames, key = { _, it -> it.id }) { index, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedNameIndex = index }
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                                    .testTag("name_card_${item.id}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.tonalFill),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${item.id}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = colors.textSecondary
                                    )
                                }

                                Spacer(modifier = Modifier.width(14.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.transliteration,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = item.meaning,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Text(
                                    text = item.arabicName,
                                    fontFamily = DeenTheme.arabicFont,
                                    fontSize = 24.sp,
                                    color = colors.textPrimary
                                )
                            }

                            if (index < filteredNames.lastIndex) {
                                HairlineDivider(startIndent = 64.dp, endIndent = 16.dp)
                            }
                        }
                    }
                }
            }
        }
    }

    val startIndex = selectedNameIndex
    if (startIndex != null && filteredNames.isNotEmpty()) {
        val safeInitial = startIndex.coerceIn(0, filteredNames.lastIndex)
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val detailPagerState = key(safeInitial, filteredNames.size) {
            rememberPagerState(
                initialPage = safeInitial,
                pageCount = { filteredNames.size }
            )
        }
        val currentItem = filteredNames[detailPagerState.currentPage.coerceIn(0, filteredNames.lastIndex)]
        val sheetScrim = Color.Black.copy(alpha = if (colors.isDark) 0.66f else 0.42f)

        ModalBottomSheet(
            onDismissRequest = { selectedNameIndex = null },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = colors.card,
            contentColor = colors.textPrimary,
            tonalElevation = 0.dp,
            scrimColor = sheetScrim,
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 6.dp)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.hairline.copy(alpha = 0.9f))
                )
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header stepper row with live index pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = {
                            val prev = (detailPagerState.currentPage - 1).coerceAtLeast(0)
                            scope.launch { detailPagerState.animateScrollToPage(prev) }
                        },
                        enabled = detailPagerState.currentPage > 0,
                        modifier = Modifier.testTag("names_detail_prev")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous name",
                            tint = if (detailPagerState.currentPage > 0) colors.textSecondary else colors.textTertiary.copy(alpha = 0.35f),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.tonalFill
                    ) {
                        Text(
                            text = "${currentItem.id} / ${if (names.isNotEmpty()) names.size else 99}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = colors.textSecondary,
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                                .testTag("names_detail_counter")
                        )
                    }

                    IconButton(
                        onClick = {
                            val next = (detailPagerState.currentPage + 1).coerceAtMost(filteredNames.lastIndex)
                            scope.launch { detailPagerState.animateScrollToPage(next) }
                        },
                        enabled = detailPagerState.currentPage < filteredNames.lastIndex,
                        modifier = Modifier.testTag("names_detail_next")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next name",
                            tint = if (detailPagerState.currentPage < filteredNames.lastIndex) colors.textSecondary else colors.textTertiary.copy(alpha = 0.35f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                HorizontalPager(
                    state = detailPagerState,
                    beyondViewportPageCount = 1,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(248.dp)
                        .testTag("names_detail_pager")
                ) { pageIndex ->
                    val item = filteredNames[pageIndex]
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 28.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = item.arabicName,
                            fontFamily = DeenTheme.arabicFont,
                            fontSize = 46.sp,
                            lineHeight = 64.sp,
                            color = colors.accent,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = item.transliteration,
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.meaning,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )

                        if (item.benefit.isNotBlank()) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = item.benefit,
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                TextButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = "${currentItem.arabicName} — ${currentItem.transliteration} (${currentItem.meaning})\n${currentItem.benefit}"
                        clipboard.setPrimaryClip(ClipData.newPlainText("Name", clip))
                        Toast.makeText(context, "Copied ${currentItem.transliteration}", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.testTag("names_detail_copy")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy", color = colors.accent, fontWeight = FontWeight.SemiBold)
                }

                if (filteredNames.size > 1) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Swipe to browse",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary
                    )
                }
            }
        }
    }
}
