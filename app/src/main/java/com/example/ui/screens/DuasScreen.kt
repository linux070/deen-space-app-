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
    val icon: ImageVector
)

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
    "Daily" to listOf(
        DuaCategoryMeta("morning", "Morning", Icons.Outlined.WbSunny),
        DuaCategoryMeta("evening", "Evening", Icons.Outlined.NightsStay),
        DuaCategoryMeta("waking", "Waking Up", Icons.Outlined.WbTwilight),
        DuaCategoryMeta("sleeping", "Before Sleep", Icons.Outlined.Bedtime)
    ),
    "Prayer & Dhikr" to listOf(
        DuaCategoryMeta("salah", "During Salah", Icons.Outlined.SelfImprovement),
        DuaCategoryMeta("after-salah", "After Salah", Icons.Outlined.SelfImprovement),
        DuaCategoryMeta("remembrance", "Remembrance", Icons.Outlined.AutoAwesome),
        DuaCategoryMeta("salawat", "Salawat", Icons.Outlined.StarOutline),
        DuaCategoryMeta("dhikr", "General Dhikr", Icons.Outlined.Spa)
    ),
    "Collections" to listOf(
        DuaCategoryMeta("robbana", "40 Rabbana", Icons.AutoMirrored.Outlined.MenuBook),
        DuaCategoryMeta("prophetic", "Prophetic Duas", Icons.AutoMirrored.Outlined.MenuBook),
        DuaCategoryMeta("emotions", "Heart & Emotions", Icons.Outlined.FavoriteBorder),
        DuaCategoryMeta("istikhara", "Istikhara", Icons.Outlined.AutoAwesome),
        DuaCategoryMeta("ramadan", "Ramadan", Icons.Outlined.NightsStay)
    ),
    "Everyday Life" to listOf(
        DuaCategoryMeta("eating", "Food & Drink", Icons.Outlined.Restaurant),
        DuaCategoryMeta("home", "Home", Icons.Outlined.Home),
        DuaCategoryMeta("travel", "Travel", Icons.Outlined.Flight),
        DuaCategoryMeta("illness", "Healing & Illness", Icons.Outlined.Healing),
        DuaCategoryMeta("dressing", "Clothing", Icons.Outlined.Spa),
        DuaCategoryMeta("etiquette", "Etiquette", Icons.Outlined.StarOutline),
        DuaCategoryMeta("toilet", "Restroom", Icons.Outlined.Home),
        DuaCategoryMeta("animals", "Nature & Animals", Icons.Outlined.Spa)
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
    val completedToday by viewModel.completedAdhkarToday.collectAsState()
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

    val completedGuidanceCount = remember(completedToday) {
        allDailyGuidanceTasks.count { completedToday.contains(it.storageKey) }
    }
    val totalGuidanceCount = allDailyGuidanceTasks.size
    val timeGuidance = remember(currentHour) { currentTimeGuidance(currentHour) }

    val morningDuas = remember(duas) { duas.filter { it.category.equals("morning", ignoreCase = true) } }
    val eveningDuas = remember(duas) { duas.filter { it.category.equals("evening", ignoreCase = true) } }
    val morningCompleted = remember(morningDuas, duaCounts) {
        morningDuas.count { (duaCounts[it.id] ?: 0) >= it.repeatTarget.coerceAtLeast(1) }
    }
    val eveningCompleted = remember(eveningDuas, duaCounts) {
        eveningDuas.count { (duaCounts[it.id] ?: 0) >= it.repeatTarget.coerceAtLeast(1) }
    }

    val countsByCategory = remember(duas) {
        duas.groupingBy { it.category.lowercase() }.eachCount()
    }

    val flatCategories = remember { duaGroups.flatMap { it.second } }

    val matchingCategories = remember(searchQuery, flatCategories, countsByCategory) {
        if (searchQuery.isBlank()) emptyList() else {
            flatCategories.filter {
                it.title.contains(searchQuery, ignoreCase = true) ||
                    it.id.contains(searchQuery, ignoreCase = true)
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
                                        val count = countsByCategory[meta.id] ?: 0
                                        NativeListRow(
                                            title = meta.title,
                                            leadingIcon = meta.icon,
                                            leadingTint = colors.accent,
                                            trailingText = if (count > 0) "$count" else null,
                                            onClick = { viewModel.openDuaCategory(meta.id, meta.title) },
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
                // Atmospheric Daily Adhkar Morning & Evening card pair
                item(key = "daily_guidance_tracker") {
                    DailyAdhkarCardsSection(
                        morningCompleted = morningCompleted,
                        morningTotal = morningDuas.size,
                        eveningCompleted = eveningCompleted,
                        eveningTotal = eveningDuas.size,
                        checklistCompleted = completedGuidanceCount,
                        checklistTotal = totalGuidanceCount,
                        activePeriod = timeGuidance.periodLabel,
                        onOpenMorning = { viewModel.openDuaCategory("morning", "Morning") },
                        onOpenEvening = { viewModel.openDuaCategory("evening", "Evening") },
                        onOpenChecklist = { viewModel.navigateTo(Screen.DailyGuidance) }
                    )
                }

                duaGroups.forEach { (groupTitle, items) ->
                    item(key = groupTitle) {
                        Column {
                            SectionHeader(text = groupTitle)
                            GroupedContainer {
                                items.forEachIndexed { index, meta ->
                                    val count = countsByCategory[meta.id] ?: 0
                                    NativeListRow(
                                        title = meta.title,
                                        leadingIcon = meta.icon,
                                        leadingTint = colors.accent,
                                        trailingText = if (count > 0) "$count" else null,
                                        onClick = { viewModel.openDuaCategory(meta.id, meta.title) },
                                        testTag = "dua_cat_${meta.id}"
                                    )
                                    if (index < items.lastIndex || groupTitle == "Prayer & Dhikr") {
                                        HairlineDivider(startIndent = 62.dp)
                                    }
                                }
                                if (groupTitle == "Prayer & Dhikr") {
                                    NativeListRow(
                                        title = "99 Names",
                                        subtitle = "Asma ul-Husna",
                                        leadingIcon = Icons.Outlined.AutoAwesome,
                                        leadingTint = colors.accent,
                                        trailingText = "99",
                                        onClick = { viewModel.navigateTo(Screen.Names) },
                                        testTag = "duas_explore_names"
                                    )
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
private fun DailyAdhkarCardsSection(
    morningCompleted: Int,
    morningTotal: Int,
    eveningCompleted: Int,
    eveningTotal: Int,
    checklistCompleted: Int,
    checklistTotal: Int,
    activePeriod: String,
    onOpenMorning: () -> Unit,
    onOpenEvening: () -> Unit,
    onOpenChecklist: () -> Unit
) {
    val colors = DeenTheme.colors
    val safeChecklistTotal = checklistTotal.coerceAtLeast(1)
    val safeChecklistDone = checklistCompleted.coerceIn(0, safeChecklistTotal)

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
                completed = morningCompleted,
                total = morningTotal,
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
                completed = eveningCompleted,
                total = eveningTotal,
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

        // Compact Daily Checklist entry row below the atmospheric cards
        GroupedContainer(cornerRadius = 14.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenChecklist)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("duas_explore_daily_guidance"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Daily Checklist",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Medium
                    ),
                    color = colors.textPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "$safeChecklistDone / $safeChecklistTotal",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.textSecondary
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Open daily checklist",
                        tint = colors.textTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AtmosphericAdhkarCard(
    title: String,
    arabicTitle: String,
    completed: Int,
    total: Int,
    icon: ImageVector,
    drawableRes: Int,
    isMorning: Boolean,
    isHighlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeTotal = total.coerceAtLeast(1)
    val safeCompleted = completed.coerceIn(0, safeTotal)
    val progress = (safeCompleted.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)
    val dotGold = Color(0xFFE5BE72)
    val scrimColors = if (isMorning) {
        listOf(
            Color(0xFF1F352E).copy(alpha = 0.56f),
            Color(0xFF192823).copy(alpha = 0.42f),
            Color(0xFF13201C).copy(alpha = 0.78f)
        )
    } else {
        listOf(
            Color(0xFF0A141A).copy(alpha = 0.46f),
            Color(0xFF0B181F).copy(alpha = 0.40f),
            Color(0xFF070F14).copy(alpha = 0.84f)
        )
    }
    val previewPainter = if (LocalInspectionMode.current) painterResource(drawableRes) else null

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isMorning) Color(0xFF28423A) else Color(0xFF0D1C23),
        border = BorderStroke(
            width = if (isHighlighted) 1.dp else 0.6.dp,
            color = if (isHighlighted) dotGold.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.12f)
        ),
        modifier = modifier
            .height(152.dp)
            .clip(RoundedCornerShape(20.dp))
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
                        // Crop slightly tighter on the evening watercolor illustration to hide paper edges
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
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = if (isMorning) Color(0xFFFFE5A6) else Color(0xFFF3E4B8),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "$safeCompleted/$total",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = arabicTitle,
                        fontFamily = DeenTheme.arabicFont,
                        fontSize = 18.sp,
                        lineHeight = 24.sp,
                        color = dotGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp
                        ),
                        color = Color.White,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    // Slim bottom progress track with active dot indicator
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.5.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.30f))
                        )
                        if (progress > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress.coerceAtLeast(0.06f))
                                    .height(3.5.dp)
                                    .clip(CircleShape)
                                    .background(dotGold)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(dotGold)
                        )
                    }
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

    val items = remember(duas, categoryId) {
        duas.filter { item ->
            item.category.equals(categoryId, ignoreCase = true) ||
                item.tags.any { it.equals(categoryId, ignoreCase = true) }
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
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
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
                            .padding(top = 6.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        val cardHeight = (maxHeight * 0.90f).coerceAtLeast(260.dp)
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
