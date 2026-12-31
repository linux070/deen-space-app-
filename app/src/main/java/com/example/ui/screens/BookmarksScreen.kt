package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookmarkedAyah
import com.example.ui.components.AppTopBar
import com.example.ui.components.ArabicText
import com.example.ui.components.EmptyPlaceholder
import com.example.ui.components.HairlineDivider
import com.example.ui.components.SegmentedSwitch
import com.example.ui.theme.DeenTheme
import com.example.ui.viewmodel.DeenViewModel

@Composable
fun BookmarksScreen(
    viewModel: DeenViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = DeenTheme.colors
    var selectedTab by remember { mutableIntStateOf(0) }
    val bookmarkedAyahs by viewModel.bookmarkedAyahs.collectAsState()
    val favoriteDuaIds by viewModel.favoriteDuaIds.collectAsState()
    val allDuas = viewModel.duas.value
    val arabicSize by viewModel.arabicFontSize.collectAsState()
    val translationSize by viewModel.translationFontSize.collectAsState()
    val showTranslation by viewModel.showTranslation.collectAsState()
    val showTransliteration by viewModel.showTransliteration.collectAsState()
    val duaCounts by viewModel.duaCounts.collectAsState()
    val hapticEnabled by viewModel.hapticFeedback.collectAsState()

    val favoriteDuas = remember(allDuas, favoriteDuaIds) {
        allDuas.filter { favoriteDuaIds.contains(it.id) }
    }

    BackHandler { viewModel.navigateBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("bookmarks_screen_content")
    ) {
        AppTopBar(
            title = "Saved",
            showBack = true,
            onBack = { viewModel.navigateBack() }
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 12.dp)
        ) {
            SegmentedSwitch(
                options = listOf(
                    "Verses (${bookmarkedAyahs.size})",
                    "Duas (${favoriteDuas.size})"
                ),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
                testTagPrefix = "saved_tab"
            )
        }

        HairlineDivider()

        if (selectedTab == 0) {
            if (bookmarkedAyahs.isEmpty()) {
                EmptyPlaceholder(
                    icon = Icons.Outlined.BookmarkBorder,
                    title = "No saved verses",
                    message = "Bookmark any verse while reading to keep it here."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp)
                ) {
                    itemsIndexed(
                        bookmarkedAyahs,
                        key = { _, it -> "${it.surahNumber}_${it.ayahNumber}" }
                    ) { index, ayah ->
                        SavedAyahRow(
                            ayah = ayah,
                            arabicSize = arabicSize,
                            onOpen = { viewModel.openSurah(ayah.surahNumber, ayah.ayahNumber) },
                            onCopy = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = "${ayah.arabicText}\n\n${ayah.translation}\n(${ayah.surahName} ${ayah.surahNumber}:${ayah.ayahNumber})"
                                clipboard.setPrimaryClip(ClipData.newPlainText("Verse", clip))
                                Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                            },
                            onRemove = {
                                viewModel.toggleAyahBookmark(ayah)
                                Toast.makeText(context, "Removed", Toast.LENGTH_SHORT).show()
                            }
                        )
                        if (index < bookmarkedAyahs.lastIndex) {
                            HairlineDivider(startIndent = 20.dp, endIndent = 20.dp)
                        }
                    }
                }
            }
        } else {
            if (favoriteDuas.isEmpty()) {
                EmptyPlaceholder(
                    icon = Icons.Outlined.FavoriteBorder,
                    title = "No saved duas",
                    message = "Save any supplication to access it quickly here."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp)
                ) {
                    itemsIndexed(favoriteDuas, key = { _, it -> it.id }) { index, dua ->
                        val currentDuaCount = duaCounts[dua.id] ?: 0
                        DuaEntryRow(
                            dua = dua,
                            arabicSize = arabicSize,
                            translationSize = translationSize,
                            showTranslation = showTranslation,
                            showTransliteration = showTransliteration,
                            isFavorite = true,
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
                        if (index < favoriteDuas.lastIndex) {
                            HairlineDivider(startIndent = 20.dp, endIndent = 20.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedAyahRow(
    ayah: BookmarkedAyah,
    arabicSize: Float,
    onOpen: () -> Unit,
    onCopy: () -> Unit,
    onRemove: () -> Unit
) {
    val colors = DeenTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${ayah.surahName} ${ayah.surahNumber}:${ayah.ayahNumber}",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = colors.accent
            )

            Row {
                IconButton(onClick = onCopy) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Copy",
                        tint = colors.textTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onRemove) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Remove",
                        tint = colors.textTertiary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        ArabicText(
            text = ayah.arabicText,
            fontSize = (arabicSize * 0.92f).sp,
            color = colors.textPrimary,
            modifier = Modifier.padding(end = 8.dp)
        )

        if (ayah.translation.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = ayah.translation,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                color = colors.textSecondary,
                modifier = Modifier.padding(end = 8.dp)
            )
        }
    }
}
