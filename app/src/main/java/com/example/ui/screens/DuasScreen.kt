package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.DuaItem
import com.example.ui.components.AppSearchBar
import com.example.ui.components.AppTopBar
import com.example.ui.components.ArabicText
import com.example.ui.components.EmptyPlaceholder
import com.example.ui.components.GroupedContainer
import com.example.ui.components.HairlineDivider
import com.example.ui.components.NativeListRow
import com.example.ui.components.ReaderTypographySheet
import com.example.ui.components.SectionHeader
import com.example.ui.components.VerseOrnamentDivider
import com.example.ui.components.performDeenHaptic
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.DeenTheme
import com.example.ui.viewmodel.DeenViewModel
import com.example.ui.viewmodel.Screen
import java.util.Calendar

private data class DuaCategoryMeta(
    val id: String,
    val title: String,
    val icon: ImageVector,
    val drawableRes: Int,
    val cropScale: Float = 1.04f,
    val extraCategoryIds: List<String> = emptyList(),
    val subtitle: String? = null
) {
    val allCategoryIds: List<String>
        get() = listOf(id) + extraCategoryIds

    val routeCategoryId: String
        get() = allCategoryIds.joinToString(",")
}

private data class TimeGuidanceRecommendation(
    val categoryId: String,
    val title: String,
    val subtitle: String,
    val periodLabel: String,
    val icon: ImageVector
)

private fun currentTimeGuidance(hour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): TimeGuidanceRecommendation {
    return when (hour) {
        in 4..11 -> TimeGuidanceRecommendation(
            categoryId = "morning",
            title = "Morning Adhkar",
            subtitle = "After Fajr until sunrise",
            periodLabel = "Morning",
            icon = Icons.Outlined.WbSunny
        )
        in 12..15 -> TimeGuidanceRecommendation(
            categoryId = "after-salah",
            title = "Afternoon & Salah",
            subtitle = "Remembrance for midday hours",
            periodLabel = "Afternoon",
            icon = Icons.Outlined.SelfImprovement
        )
        in 16..19 -> TimeGuidanceRecommendation(
            categoryId = "evening",
            title = "Evening Adhkar",
            subtitle = "After Asr into sunset",
            periodLabel = "Evening",
            icon = Icons.Outlined.NightsStay
        )
        else -> TimeGuidanceRecommendation(
            categoryId = "sleeping",
            title = "Before Sleep",
            subtitle = "Calm remembrance at night",
            periodLabel = "Night",
            icon = Icons.Outlined.Bedtime
        )
    }
}

private val duaGroups: List<Pair<String, List<DuaCategoryMeta>>> = listOf(
    "Prayer & Dhikr" to listOf(
        DuaCategoryMeta("salah", "During Salah", Icons.Outlined.SelfImprovement, R.drawable.dua_salah_1798815725827, 1.04f),
        DuaCategoryMeta("after-salah", "After Salah", Icons.Outlined.SelfImprovement, R.drawable.dua_after_salah_1798815727085, 1.08f),
        DuaCategoryMeta("remembrance", "Remembrance", Icons.Outlined.AutoAwesome, R.drawable.dua_remembrance_1798815727080, 1.14f),
        DuaCategoryMeta("salawat", "Salawat", Icons.Outlined.StarOutline, R.drawable.dua_salawat_1798815726428, 1.14f),
        DuaCategoryMeta("dhikr", "General Dhikr", Icons.Outlined.Spa, R.drawable.dua_dhikr_1798815744972, 1.04f)
    ),
    "Collections" to listOf(
        DuaCategoryMeta("robbana", "40 Rabbana", Icons.AutoMirrored.Outlined.MenuBook, R.drawable.dua_rabbana_1798815746887, 1.04f),
        DuaCategoryMeta("prophetic", "Prophetic Duas", Icons.AutoMirrored.Outlined.MenuBook, R.drawable.dua_prophetic_1798815746342, 1.16f),
        DuaCategoryMeta("emotions", "Heart & Emotions", Icons.Outlined.FavoriteBorder, R.drawable.dua_emotions_1798815747205, 1.04f),
        DuaCategoryMeta("istikhara", "Istikhara", Icons.Outlined.AutoAwesome, R.drawable.dua_istikhara_flat_1798815786805, 1.04f),
        DuaCategoryMeta("ramadan", "Ramadan", Icons.Outlined.NightsStay, R.drawable.dua_ramadan_1798815765928, 1.18f)
    ),
    "Everyday Life" to listOf(
        DuaCategoryMeta("waking", "Waking Up", Icons.Outlined.WbTwilight, R.drawable.dua_waking_1798815767144, 1.04f),
        DuaCategoryMeta("sleeping", "Before Sleep", Icons.Outlined.Bedtime, R.drawable.dua_sleeping_1798815767305, 1.04f),
        DuaCategoryMeta("eating", "Food & Drink", Icons.Outlined.Restaurant, R.drawable.dua_eating_1798815767621, 1.04f),
        DuaCategoryMeta("home", "Home", Icons.Outlined.Home, R.drawable.dua_home_1798815787167, 1.04f),
        DuaCategoryMeta("travel", "Travel", Icons.Outlined.Flight, R.drawable.dua_travel_1798815787344, 1.04f),
        DuaCategoryMeta("illness", "Healing", Icons.Outlined.Healing, R.drawable.dua_healing_1798815787309, 1.04f),
        DuaCategoryMeta("dressing", "Clothing & Manners", Icons.Outlined.Spa, R.drawable.dua_manners_1798815788579, 1.04f, extraCategoryIds = listOf("etiquette")),
        DuaCategoryMeta("animals", "Nature & Daily", Icons.Outlined.StarOutline, R.drawable.dua_nature_1798815806824, 1.04f, extraCategoryIds = listOf("toilet"))
    )
)

@Composable
fun DuasScreen(
    viewModel: DeenViewModel,
    modifier: Modifier = Modifier
) {
    val colors = DeenTheme.colors
    val duas = viewModel.duas.value
    val searchQuery = viewModel.duaSearchQuery.value
    val favoriteIds by viewModel.favoriteDuaIds.collectAsState()
    val arabicSize by viewModel.arabicFontSize.collectAsState()
    val translationSize by viewModel.translationFontSize.collectAsState()
    val showTranslation by viewModel.showTranslation.collectAsState()
    val showTransliteration by viewModel.showTransliteration.collectAsState()
    val duaCounts by viewModel.duaCounts.collectAsState()
    val hapticEnabled by viewModel.hapticFeedback.collectAsState()

    val lifecycleOwner = LocalLifecycleOwner.current
    var currentHour by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val timeGuidance = remember(currentHour) { currentTimeGuidance(currentHour) }

    val flatCategories = remember { duaGroups.flatMap { it.second } }

    val matchingCategories = remember(searchQuery, flatCategories) {
        if (searchQuery.isBlank()) emptyList() else {
            flatCategories.filter { meta ->
                meta.title.contains(searchQuery, ignoreCase = true) ||
                    meta.allCategoryIds.any { it.contains(searchQuery, ignoreCase = true) }
            }
        }
    }

    val searchResults = remember(duas, searchQuery) {
        if (searchQuery.isBlank()) emptyList() else {
            duas.filter { item ->
                item.arabicText.contains(searchQuery) ||
                    item.transliteration.contains(searchQuery, ignoreCase = true) ||
                    item.translation.contains(searchQuery, ignoreCase = true) ||
                    item.reference.contains(searchQuery, ignoreCase = true) ||
                    item.category.contains(searchQuery, ignoreCase = true) ||
                    item.tags.any { it.contains(searchQuery, ignoreCase = true) }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(if (searchQuery.isBlank()) colors.groupedBackground else colors.background)
            .testTag("duas_screen_content")
    ) {
        AppTopBar(
            title = "Duas",
            largeTitle = true,
            containerColor = if (searchQuery.isBlank()) colors.groupedBackground else colors.background
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (searchQuery.isBlank()) colors.groupedBackground else colors.background)
                .padding(horizontal = 16.dp)
                .padding(bottom = 12.dp)
        ) {
            AppSearchBar(
                query = searchQuery,
                onQueryChange = { viewModel.setDuaSearch(it) },
                placeholder = "Search duas or collections"
            )
        }

        if (searchQuery.isNotBlank()) {
            HairlineDivider()
            if (matchingCategories.isEmpty() && searchResults.isEmpty()) {
                EmptyPlaceholder(
                    icon = Icons.Outlined.SearchOff,
                    title = "No results",
                    message = "Try a different keyword, collection, or emotion."
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("duas_search_results_list"),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp)
                ) {
                    if (matchingCategories.isNotEmpty()) {
                        item(key = "search_categories_header") {
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                                SectionHeader(text = "Collections")
                                GroupedContainer {
                                    matchingCategories.forEachIndexed { idx, meta ->
                                        NativeListRow(
                                            title = meta.title,
                                            leadingIcon = meta.icon,
                                            leadingTint = colors.accent,
                                            onClick = { viewModel.openDuaCategory(meta.routeCategoryId, meta.title) },
                                            testTag = "search_dua_cat_${meta.id}"
                                        )
                                        if (idx < matchingCategories.lastIndex) {
                                            HairlineDivider(startIndent = 62.dp)
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                    }

                    if (searchResults.isNotEmpty()) {
                        item(key = "search_duas_header") {
                            SectionHeader(
                                text = "Duas (${searchResults.size})",
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                            )
                        }
                        itemsIndexed(searchResults, key = { _, it -> it.id }) { index, dua ->
                            val categoryMeta = flatCategories.find {
                                it.id.equals(dua.category, ignoreCase = true)
                            }
                            val catTitle = categoryMeta?.title
                                ?: dua.category.replaceFirstChar { it.uppercase() }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.openDuaCategory(
                                            categoryId = dua.category,
                                            title = catTitle,
                                            targetDuaId = dua.id
                                        )
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 20.dp, end = 20.dp, top = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = colors.accentSoft,
                                        modifier = Modifier.testTag("search_dua_open_cat_${dua.id}")
                                    ) {
                                        Text(
                                            text = "Open in $catTitle",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = colors.accent,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                val currentDuaCount = duaCounts[dua.id] ?: 0
                                DuaEntryRow(
                                    dua = dua,
                                    arabicSize = arabicSize,
                                    translationSize = translationSize,
                                    showTranslation = showTranslation,
                                    showTransliteration = showTransliteration,
                                    isFavorite = favoriteIds.contains(dua.id),
                                    onToggleFavorite = { viewModel.toggleFavoriteDua(dua.id) },
                                    count = currentDuaCount,
                                    onIncrement = {
                                        if (dua.repeatTarget > 1 && currentDuaCount < dua.repeatTarget) {
                                            viewModel.setDuaCount(dua.id, currentDuaCount + 1)
                                        }
                                    },
                                    onReset = { viewModel.setDuaCount(dua.id, 0) },
                                    hapticEnabled = hapticEnabled
                                )
                            }
                            if (index < searchResults.lastIndex) {
                                HairlineDivider(startIndent = 20.dp, endIndent = 20.dp)
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("duas_category_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Atmospheric Daily Adhkar Morning & Evening card pair (clean, no counters)
                item(key = "daily_guidance_tracker") {
                    DailyAdhkarCardsSection(
                        activePeriod = timeGuidance.periodLabel,
                        onOpenMorning = { viewModel.openDuaCategory("morning", "Morning") },
                        onOpenEvening = { viewModel.openDuaCategory("evening", "Evening") }
                    )
                }

                duaGroups.forEach { (groupTitle, items) ->
                    item(key = groupTitle) {
                        val boxes = buildList {
                            items.forEach { meta ->
                                add(
                                    DuaBoxItem(
                                        title = meta.title,
                                        subtitle = meta.subtitle,
                                        icon = meta.icon,
                                        drawableRes = meta.drawableRes,
                                        cropScale = meta.cropScale,
                                        onClick = { viewModel.openDuaCategory(meta.routeCategoryId, meta.title) },
                                        testTag = "dua_cat_${meta.id}"
                                    )
                                )
                            }
                            if (groupTitle == "Prayer & Dhikr") {
                                add(
                                    DuaBoxItem(
                                        title = "99 Names",
                                        subtitle = "Asma ul-Husna",
                                        icon = Icons.Outlined.AutoAwesome,
                                        drawableRes = R.drawable.dua_names_1798815745716,
                                        cropScale = 1.04f,
                                        onClick = { viewModel.navigateTo(Screen.Names) },
                                        testTag = "duas_explore_names"
                                    )
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            CollectionBannerCard(groupTitle = groupTitle)
                            DuaBoxGrid(items = boxes)
                        }
                    }
                }
            }
        }
    }
}

private data class DuaBoxItem(
    val title: String,
    val subtitle: String? = null,
    val icon: ImageVector,
    val drawableRes: Int,
    val cropScale: Float = 1.04f,
    val onClick: () -> Unit,
    val testTag: String
)

@Composable
private fun DuaBoxGrid(items: List<DuaBoxItem>) {
    val rows = remember(items) { items.chunked(2) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { rowItems ->
            if (rowItems.size == 1) {
                DuaCategoryBox(
                    item = rowItems.first(),
                    fullWidth = true,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { item ->
                        DuaCategoryBox(
                            item = item,
                            fullWidth = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DuaCategoryBox(
    item: DuaBoxItem,
    fullWidth: Boolean = false,
    modifier: Modifier = Modifier
) {
    val dotGold = Color(0xFFE5BE72)
    val previewPainter = if (LocalInspectionMode.current) painterResource(item.drawableRes) else null
    val scrimColors = listOf(
        Color(0xFF0A1614).copy(alpha = 0.42f),
        Color(0xFF0C1816).copy(alpha = 0.36f),
        Color(0xFF081210).copy(alpha = 0.85f)
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF152521),
        border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.14f)),
        modifier = modifier
            .height(if (fullWidth) 114.dp else 120.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = item.onClick)
            .testTag(item.testTag)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = item.drawableRes,
                contentDescription = null,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = item.cropScale
                        scaleY = item.cropScale
                    }
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(colors = scrimColors))
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = Color(0xFF0A1412).copy(alpha = 0.62f),
                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.24f)),
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = Color(0xFFFFE5A6),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            letterSpacing = (-0.1).sp
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!item.subtitle.isNullOrBlank()) {
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium
                            ),
                            color = Color.White.copy(alpha = 0.80f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionBannerCard(
    groupTitle: String,
    modifier: Modifier = Modifier
) {
    val dotGold = Color(0xFFE5BE72)

    val drawableRes: Int
    val arabicTitle: String
    val subtitle: String
    val icon: ImageVector
    val cropScale: Float
    val fallbackBg: Color
    val gradientColors: List<Color>

    when (groupTitle) {
        "Prayer & Dhikr" -> {
            drawableRes = R.drawable.img_dua_prayer_dhikr_1798814350615
            arabicTitle = "الصَّلَاةُ وَالذِّكْرُ"
            subtitle = "Salah, remembrance & 99 Names"
            icon = Icons.Outlined.SelfImprovement
            cropScale = 1.12f
            fallbackBg = Color(0xFF1D332D)
            gradientColors = listOf(
                Color(0xFF162823).copy(alpha = 0.80f),
                Color(0xFF1B302A).copy(alpha = 0.50f),
                Color(0xFF10201B).copy(alpha = 0.78f)
            )
        }
        "Collections" -> {
            drawableRes = R.drawable.img_dua_collections_1798814349559
            arabicTitle = "الْأَدْعِيَةُ الْمَأْثُورَةُ"
            subtitle = "Prophetic & Qur'anic supplications"
            icon = Icons.AutoMirrored.Outlined.MenuBook
            cropScale = 1.04f
            fallbackBg = Color(0xFF13222A)
            gradientColors = listOf(
                Color(0xFF0E1B22).copy(alpha = 0.82f),
                Color(0xFF14242C).copy(alpha = 0.48f),
                Color(0xFF0A141A).copy(alpha = 0.80f)
            )
        }
        else -> {
            drawableRes = R.drawable.dua_everyday_banner_1798815725910
            arabicTitle = "أَدْعِيَةُ الْيَوْمِ"
            subtitle = "Waking, sleep, home & daily moments"
            icon = Icons.Outlined.WbTwilight
            cropScale = 1.06f
            fallbackBg = Color(0xFF28251C)
            gradientColors = listOf(
                Color(0xFF222017).copy(alpha = 0.80f),
                Color(0xFF272219).copy(alpha = 0.46f),
                Color(0xFF161510).copy(alpha = 0.76f)
            )
        }
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(drawableRes)
    } else {
        null
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = fallbackBg,
        border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.12f)),
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(20.dp))
            .testTag("dua_banner_${groupTitle.lowercase().replace(" ", "_").replace("&", "and")}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = drawableRes,
                contentDescription = null,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = cropScale
                        scaleY = cropScale
                    }
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.horizontalGradient(colors = gradientColors))
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = arabicTitle,
                        fontFamily = DeenTheme.arabicFont,
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        color = dotGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = groupTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp
                        ),
                        color = Color.White,
                        maxLines = 1
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = Color(0xFF0A1412).copy(alpha = 0.62f),
                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.24f)),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = Color(0xFFFFE5A6),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyAdhkarCardsSection(
    activePeriod: String,
    onOpenMorning: () -> Unit,
    onOpenEvening: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("duas_daily_guidance_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SectionHeader(
            text = "Daily Adhkar",
            modifier = Modifier.padding(horizontal = 2.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("duas_time_guidance_row"),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AtmosphericAdhkarCard(
                title = "Morning",
                arabicTitle = "أَذْكَارُ الصَّبَاحِ",
                icon = Icons.Outlined.WbSunny,
                drawableRes = R.drawable.img_adhkar_morning_1798797263578,
                isMorning = true,
                isHighlighted = activePeriod.equals("Morning", ignoreCase = true),
                onClick = onOpenMorning,
                modifier = Modifier
                    .weight(1f)
                    .testTag("adhkar_card_morning")
            )

            AtmosphericAdhkarCard(
                title = "Evening",
                arabicTitle = "أَذْكَارُ الْمَسَاءِ",
                icon = Icons.Outlined.NightsStay,
                drawableRes = R.drawable.img_adhkar_evening_1798797263940,
                isMorning = false,
                isHighlighted = activePeriod.equals("Evening", ignoreCase = true) ||
                    activePeriod.equals("Night", ignoreCase = true),
                onClick = onOpenEvening,
                modifier = Modifier
                    .weight(1f)
                    .testTag("adhkar_card_evening")
            )
        }
    }
}

@Composable
private fun AtmosphericAdhkarCard(
    title: String,
    arabicTitle: String,
    icon: ImageVector,
    drawableRes: Int,
    isMorning: Boolean,
    isHighlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dotGold = Color(0xFFE5BE72)
    val scrimColors = if (isMorning) {
        listOf(
            Color(0xFF1F352E).copy(alpha = 0.42f),
            Color(0xFF192823).copy(alpha = 0.36f),
            Color(0xFF13201C).copy(alpha = 0.78f)
        )
    } else {
        listOf(
            Color(0xFF0A141A).copy(alpha = 0.40f),
            Color(0xFF0B181F).copy(alpha = 0.36f),
            Color(0xFF070F14).copy(alpha = 0.84f)
        )
    }
    val previewPainter = if (LocalInspectionMode.current) painterResource(drawableRes) else null

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isMorning) Color(0xFF28423A) else Color(0xFF0D1C23),
        border = BorderStroke(
            width = if (isHighlighted) 1.dp else 0.6.dp,
            color = if (isHighlighted) dotGold.copy(alpha = 0.68f) else Color.White.copy(alpha = 0.14f)
        ),
        modifier = modifier
            .height(120.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = drawableRes,
                contentDescription = null,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val s = if (isMorning) 1.04f else 1.16f
                        scaleX = s
                        scaleY = s
                    }
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(colors = scrimColors))
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = Color(0xFF0A1412).copy(alpha = 0.62f),
                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.24f)),
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = Color(0xFFFFE5A6),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = arabicTitle,
                        fontFamily = DeenTheme.arabicFont,
                        fontSize = 16.sp,
                        lineHeight = 20.sp,
                        color = dotGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            letterSpacing = (-0.1).sp
                        ),
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun DuaCategoryScreen(
    categoryId: String,
    title: String,
    viewModel: DeenViewModel,
    targetDuaId: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val colors = DeenTheme.colors
    val duas = viewModel.duas.value
    val favoriteIds by viewModel.favoriteDuaIds.collectAsState()
    val arabicSize by viewModel.arabicFontSize.collectAsState()
    val translationSize by viewModel.translationFontSize.collectAsState()
    val showTranslation by viewModel.showTranslation.collectAsState()
    val showTransliteration by viewModel.showTransliteration.collectAsState()
    val preferPager by viewModel.preferDuaPager.collectAsState()
    val keepScreenOn by viewModel.keepScreenOn.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val hapticEnabled by viewModel.hapticFeedback.collectAsState()

    var showReaderSettings by remember { mutableStateOf(false) }

    DisposableEffect(view, keepScreenOn) {
        val prev = view.keepScreenOn
        if (keepScreenOn) view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = prev
        }
    }

    BackHandler { viewModel.navigateBack() }

    val categoryKeys = remember(categoryId) {
        categoryId.split(",")
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .toSet()
    }
    val items = remember(duas, categoryKeys) {
        duas.filter { item ->
            item.category.lowercase() in categoryKeys ||
                item.tags.any { it.lowercase() in categoryKeys }
        }
    }

    val duaCounts by viewModel.duaCounts.collectAsState()

    fun triggerHaptic(isComplete: Boolean) {
        performDeenHaptic(context, view, hapticEnabled, isComplete)
    }

    fun incrementDua(dua: DuaItem, fireHaptic: Boolean = true) {
        if (dua.repeatTarget <= 1) return
        val current = duaCounts[dua.id] ?: 0
        if (current >= dua.repeatTarget) return
        val next = current + 1
        viewModel.setDuaCount(dua.id, next)
        if (fireHaptic) triggerHaptic(next >= dua.repeatTarget)
    }

    fun resetDua(dua: DuaItem) {
        viewModel.setDuaCount(dua.id, 0)
    }

    val bg = if (preferPager && items.isNotEmpty()) colors.groupedBackground else colors.background

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
            .testTag("dua_category_screen")
    ) {
        AppTopBar(
            title = title,
            showBack = true,
            showDivider = !preferPager || items.isEmpty(),
            containerColor = bg,
            onBack = { viewModel.navigateBack() },
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (items.isNotEmpty()) {
                        IconButton(
                            onClick = { viewModel.toggleDuaViewMode() },
                            modifier = Modifier.testTag("dua_view_mode_toggle")
                        ) {
                            Icon(
                                imageVector = if (preferPager) {
                                    Icons.AutoMirrored.Outlined.ViewList
                                } else {
                                    Icons.Outlined.ViewCarousel
                                },
                                contentDescription = if (preferPager) "Switch to list view" else "Switch to swipe view",
                                tint = colors.accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = { showReaderSettings = true },
                        modifier = Modifier.testTag("dua_reader_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "Reading preferences",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        )

        if (items.isEmpty()) {
            EmptyPlaceholder(
                icon = Icons.AutoMirrored.Outlined.MenuBook,
                title = "Nothing here yet",
                message = "No supplications found in this section."
            )
        } else if (preferPager) {
            val initialPage = remember(items, targetDuaId) {
                if (targetDuaId == null) 0
                else items.indexOfFirst { it.id == targetDuaId }.coerceAtLeast(0)
            }
            val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { items.size })
            val currentIdx = pagerState.currentPage
            val progress = ((currentIdx + 1).toFloat() / items.size.toFloat()).coerceIn(0.03f, 1f)
            val activeDua = items.getOrNull(currentIdx)
            val activeCount = activeDua?.let { duaCounts[it.id] ?: 0 } ?: 0
            val activeIsDone = activeDua != null && activeDua.repeatTarget > 1 && activeCount >= activeDua.repeatTarget

            val latestActiveDua by rememberUpdatedState(activeDua)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures {
                            latestActiveDua?.let { incrementDua(it) }
                        }
                    }
                    .testTag("dua_pager_view")
            ) {
                // Quiet progress strip (aligned on 20dp page margin)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${currentIdx + 1} / ${items.size}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.accent,
                        modifier = Modifier.testTag("dua_pager_indicator")
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(colors.tonalFill)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(colors.accent)
                        )
                    }
                }

                // Balanced, uniform Dua card aligned cleanly with top/bottom page edges
                HorizontalPager(
                    state = pagerState,
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 4.dp),
                    pageSpacing = 24.dp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("dua_horizontal_pager")
                ) { pageIndex ->
                    val dua = items[pageIndex]

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val cardHeight = (maxHeight * 0.72f).coerceIn(280.dp, 460.dp)
                        DuaPagerCard(
                            dua = dua,
                            arabicSize = arabicSize,
                            translationSize = translationSize,
                            showTranslation = showTranslation,
                            showTransliteration = showTransliteration,
                            isFavorite = favoriteIds.contains(dua.id),
                            cardHeight = cardHeight,
                            onIncrementCount = { incrementDua(dua) },
                            onToggleFavorite = { viewModel.toggleFavoriteDua(dua.id) }
                        )
                    }
                }

                // Glued bottom bar aligned on same 20dp page margin
                if (activeDua != null && activeDua.repeatTarget > 1) {
                    HairlineDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.groupedBackground)
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                            .testTag("dua_bottom_bar"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (activeIsDone) {
                                "Tap ↺ to reset"
                            } else {
                                "Tap anywhere to count"
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = colors.textTertiary,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                                .testTag("dua_bottom_hint")
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (activeCount > 0) {
                                IconButton(
                                    onClick = { resetDua(activeDua) },
                                    modifier = Modifier.testTag("pager_counter_reset_${activeDua.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Refresh,
                                        contentDescription = "Reset dua counter",
                                        tint = colors.textTertiary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { incrementDua(activeDua) }
                                    )
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                                    .testTag("pager_counter_button_${activeDua.id}")
                            ) {
                                Text(
                                    text = "$activeCount / ${activeDua.repeatTarget}",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 18.sp,
                                        fontWeight = if (activeIsDone) FontWeight.Bold else FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (activeIsDone) colors.accent else colors.textPrimary
                                )
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("dua_list_view"),
                contentPadding = PaddingValues(bottom = 36.dp)
            ) {
                itemsIndexed(items, key = { _, it -> it.id }) { index, dua ->
                    DuaEntryRow(
                        dua = dua,
                        arabicSize = arabicSize,
                        translationSize = translationSize,
                        showTranslation = showTranslation,
                        showTransliteration = showTransliteration,
                        isFavorite = favoriteIds.contains(dua.id),
                        onToggleFavorite = { viewModel.toggleFavoriteDua(dua.id) },
                        count = duaCounts[dua.id] ?: 0,
                        onIncrement = { incrementDua(dua, fireHaptic = false) },
                        onReset = { resetDua(dua) },
                        hapticEnabled = hapticEnabled
                    )
                    if (index < items.lastIndex) {
                        HairlineDivider(startIndent = 20.dp, endIndent = 20.dp)
                    }
                }
            }
        }
    }

    if (showReaderSettings) {
        ReaderTypographySheet(
            onDismiss = { showReaderSettings = false },
            themeMode = themeMode,
            onSelectTheme = { viewModel.setThemeMode(it) },
            arabicSize = arabicSize,
            onArabicSizeChange = { viewModel.setArabicFontSize(it) },
            translationSize = translationSize,
            onTranslationSizeChange = { viewModel.setTranslationFontSize(it) },
            showTransliteration = showTransliteration,
            onShowTransliterationChange = { viewModel.setShowTransliteration(it) },
            showTranslation = showTranslation,
            onShowTranslationChange = { viewModel.setShowTranslation(it) }
        )
    }
}

@Composable
private fun DuaPagerCard(
    dua: DuaItem,
    arabicSize: Float,
    translationSize: Float,
    showTranslation: Boolean,
    showTransliteration: Boolean,
    isFavorite: Boolean,
    cardHeight: Dp,
    onIncrementCount: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val context = LocalContext.current
    val colors = DeenTheme.colors

    val effectiveArabicSize = arabicSize.coerceIn(22f, 36f)
    val effectiveTranslationSize = translationSize.coerceIn(13.5f, 22f)

    GroupedContainer(
        cornerRadius = 22.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(cardHeight)
            .testTag("dua_pager_card_${dua.id}")
    ) {
        // Top header inside container: Repeat badge (left) + Save / Copy / Share (right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (dua.repeatTarget > 1) {
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = colors.accentSoft
                ) {
                    Text(
                        text = "Repeat ${dua.repeatTarget}×",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(1.dp))
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        onToggleFavorite()
                        Toast.makeText(
                            context,
                            if (isFavorite) "Removed" else "Saved",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    modifier = Modifier.testTag("pager_fav_${dua.id}")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remove saved" else "Save",
                        tint = if (isFavorite) colors.accent else colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = "${dua.arabicText}\n\n${dua.translation}\n(${dua.reference})"
                        clipboard.setPrimaryClip(ClipData.newPlainText("Dua", clip))
                        Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.testTag("pager_copy_${dua.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Copy",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "${dua.arabicText}\n\n${dua.translation}\n(${dua.reference})"
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share"))
                    },
                    modifier = Modifier.testTag("pager_share_${dua.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        // Uniform, balanced card body: vertically centered when concise, scrollable from top when extra long
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(
                    if (dua.repeatTarget > 1) {
                        Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onIncrementCount
                            )
                            .testTag("pager_tap_surface_${dua.id}")
                    } else Modifier
                )
        ) {
            val viewportHeight = maxHeight
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = viewportHeight)
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ArabicText(
                    text = dua.arabicText,
                    fontSize = effectiveArabicSize.sp,
                    lineHeightMultiplier = 1.56f,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))
                VerseOrnamentDivider()

                if (showTransliteration && dua.transliteration.isNotBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = dua.transliteration,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 15.sp,
                            fontStyle = FontStyle.Italic,
                            lineHeight = 22.sp
                        ),
                        color = colors.accent,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (showTranslation && dua.translation.isNotBlank()) {
                    Spacer(modifier = Modifier.height(if (showTransliteration && dua.transliteration.isNotBlank()) 16.dp else 14.dp))
                    Text(
                        text = dua.translation,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = effectiveTranslationSize.sp,
                            lineHeight = (effectiveTranslationSize * 1.52f).sp
                        ),
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Source reference placed cleanly inside the bottom part of every card
        if (dua.reference.isNotBlank()) {
            HairlineDivider(startIndent = 20.dp, endIndent = 20.dp)
            Text(
                text = dua.reference,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = colors.textTertiary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 11.dp)
                    .testTag("dua_card_reference_${dua.id}")
            )
        } else {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
fun DuaEntryRow(
    dua: DuaItem,
    arabicSize: Float,
    translationSize: Float,
    showTranslation: Boolean,
    showTransliteration: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    count: Int? = null,
    onIncrement: (() -> Unit)? = null,
    onReset: (() -> Unit)? = null,
    hapticEnabled: Boolean = true
) {
    val context = LocalContext.current
    val view = LocalView.current
    val colors = DeenTheme.colors
    var localCount by remember(dua.id) { mutableIntStateOf(0) }
    val effectiveCount = count ?: localCount
    val isDone = dua.repeatTarget > 1 && effectiveCount >= dua.repeatTarget

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 12.dp)
            .testTag("dua_card_${dua.id}")
    ) {
        ArabicText(
            text = dua.arabicText,
            fontSize = arabicSize.sp,
            color = colors.textPrimary
        )

        if (showTransliteration && dua.transliteration.isNotBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = dua.transliteration,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 15.sp,
                    fontStyle = FontStyle.Italic,
                    lineHeight = 22.sp
                ),
                color = colors.accent
            )
        }

        if (showTranslation && dua.translation.isNotBlank()) {
            Spacer(modifier = Modifier.height(if (showTransliteration && dua.transliteration.isNotBlank()) 12.dp else 8.dp))
            Text(
                text = dua.translation,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = translationSize.sp,
                    lineHeight = (translationSize * 1.55f).sp
                ),
                color = colors.textSecondary
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = dua.reference,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = colors.textSecondary,
                modifier = Modifier.weight(1f)
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (dua.repeatTarget > 1) {
                    if (effectiveCount > 0) {
                        IconButton(
                            onClick = {
                                if (onReset != null) onReset() else localCount = 0
                            },
                            modifier = Modifier.testTag("counter_reset_${dua.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Reset dua counter",
                                tint = colors.textTertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    if (onIncrement != null) {
                                        if (effectiveCount < dua.repeatTarget) {
                                            onIncrement()
                                            performDeenHaptic(
                                                context,
                                                view,
                                                enabled = hapticEnabled,
                                                isComplete = (effectiveCount + 1) >= dua.repeatTarget
                                            )
                                        }
                                    } else if (localCount < dua.repeatTarget) {
                                        localCount += 1
                                        performDeenHaptic(
                                            context,
                                            view,
                                            enabled = hapticEnabled,
                                            isComplete = localCount >= dua.repeatTarget
                                        )
                                    }
                                }
                            )
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("counter_button_${dua.id}")
                    ) {
                        Text(
                            text = "$effectiveCount / ${dua.repeatTarget}",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.5.sp,
                                fontWeight = if (isDone) FontWeight.Bold else FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (isDone) colors.accent else colors.textPrimary
                        )
                    }
                }

                IconButton(
                    onClick = {
                        onToggleFavorite()
                        Toast.makeText(
                            context,
                            if (isFavorite) "Removed" else "Saved",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    modifier = Modifier.testTag("fav_${dua.id}")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remove saved" else "Save",
                        tint = if (isFavorite) colors.accent else colors.textTertiary,
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = "${dua.arabicText}\n\n${dua.translation}\n(${dua.reference})"
                        clipboard.setPrimaryClip(ClipData.newPlainText("Dua", clip))
                        Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.testTag("copy_${dua.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Copy",
                        tint = colors.textTertiary,
                        modifier = Modifier.size(17.dp)
                    )
                }

                IconButton(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "${dua.arabicText}\n\n${dua.translation}\n(${dua.reference})"
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share"))
                    },
                    modifier = Modifier.testTag("share_${dua.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share",
                        tint = colors.textTertiary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}
