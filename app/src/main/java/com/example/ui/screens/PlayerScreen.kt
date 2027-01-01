package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupProperties
import com.example.audio.QuranReciter
import com.example.data.model.SurahMeta
import com.example.ui.components.AppSearchBar
import com.example.ui.components.AppTopBar
import com.example.ui.components.GroupedContainer
import com.example.ui.components.HairlineDivider
import com.example.ui.components.RubElHizbStarBadge
import com.example.ui.theme.DeenTheme
import com.example.ui.viewmodel.DeenViewModel
import com.example.ui.viewmodel.Screen
import java.util.Locale

private enum class PlayerFilter {
    ALL,
    OFFLINE
}

@Composable
fun ReciterPickerChip(
    selectedReciter: QuranReciter,
    onSelectReciter: (QuranReciter) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DeenTheme.colors
    var showReciterMenu by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = colors.card,
            border = BorderStroke(0.6.dp, colors.hairline),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .heightIn(min = 36.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { showReciterMenu = true }
                .testTag("player_reciter_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                    contentDescription = "Select reciter",
                    tint = colors.accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = selectedReciter.displayName,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = Icons.Filled.ArrowDropDown,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        DropdownMenu(
            expanded = showReciterMenu,
            onDismissRequest = { showReciterMenu = false },
            properties = PopupProperties(
                focusable = true,
                dismissOnBackPress = true,
                dismissOnClickOutside = true
            ),
            containerColor = colors.card,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(0.5.dp, colors.hairline.copy(alpha = 0.6f)),
            modifier = Modifier
                .width(264.dp)
                .testTag("player_reciter_dropdown")
        ) {
            Text(
                text = "Reciter",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = colors.textTertiary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
            HairlineDivider(startIndent = 12.dp, endIndent = 12.dp)
            QuranReciter.entries.forEach { reciter ->
                val isSelected = reciter == selectedReciter
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(
                                text = reciter.displayName,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (isSelected) colors.accent else colors.textPrimary
                            )
                            Text(
                                text = reciter.styleLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textTertiary
                            )
                        }
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                            contentDescription = null,
                            tint = if (isSelected) colors.accent else colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Selected",
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    onClick = {
                        showReciterMenu = false
                        onSelectReciter(reciter)
                    },
                    modifier = Modifier.testTag("player_reciter_option_${reciter.id}")
                )
            }
        }
    }
}

@Composable
fun PlayerScreen(
    viewModel: DeenViewModel,
    modifier: Modifier = Modifier,
    embedded: Boolean = false,
    externalSearchQuery: String? = null
) {
    val context = LocalContext.current
    val colors = DeenTheme.colors
    val surahs = viewModel.surahs.value
    val selectedReciter by viewModel.selectedReciter.collectAsState()
    val playingSurahNumber by viewModel.playingSurahNumber.collectAsState()
    val isPlaying by viewModel.isSurahPlaying.collectAsState()
    val isPreparing by viewModel.isSurahPreparing.collectAsState()
    val downloadedSurahs by viewModel.downloadedSurahs.collectAsState()
    val downloadProgress by viewModel.surahDownloadProgress.collectAsState()
    val isBatchDownloading by viewModel.isBatchDownloadingSurahs.collectAsState()
    val offlineAudioBytes by viewModel.offlineAudioBytes.collectAsState()
    val surahError by viewModel.surahAudioError.collectAsState()

    var localSearchQuery by remember { mutableStateOf("") }
    val effectiveSearchQuery = externalSearchQuery ?: localSearchQuery
    var activeFilter by remember { mutableStateOf(PlayerFilter.ALL) }
    var pendingDeleteSurah by remember { mutableStateOf<SurahMeta?>(null) }
    var askedNotificationPermission by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> /* Audio still plays normally regardless of notification permission. */ }

    val requestNotificationPermissionIfNeeded = {
        if (!askedNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                askedNotificationPermission = true
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(surahError) {
        surahError?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearSurahAudioError()
        }
    }

    val filteredSurahs = remember(surahs, effectiveSearchQuery, activeFilter, downloadedSurahs) {
        val base = if (activeFilter == PlayerFilter.OFFLINE) {
            surahs.filter { it.number in downloadedSurahs }
        } else {
            surahs
        }
        val q = effectiveSearchQuery.trim()
        if (q.isEmpty()) base else base.filter {
            it.englishName.contains(q, ignoreCase = true) ||
                it.englishNameTranslation.contains(q, ignoreCase = true) ||
                it.name.contains(q) ||
                it.number.toString() == q
        }
    }

    val activeSurahMeta = remember(surahs, playingSurahNumber) {
        surahs.find { it.number == playingSurahNumber }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.groupedBackground)
            .testTag("player_screen_content")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (!embedded) {
                AppTopBar(
                    title = "Recitation",
                    largeTitle = true,
                    containerColor = colors.groupedBackground,
                    trailing = {
                        ReciterPickerChip(
                            selectedReciter = selectedReciter,
                            onSelectReciter = { viewModel.setSelectedReciter(it) }
                        )
                    }
                )
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("player_surah_list"),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 6.dp,
                    bottom = if (playingSurahNumber != null) 148.dp else 28.dp
                )
            ) {
                item(key = "offline_bundle_summary") {
                    Column {
                        OfflineAudioBundleCard(
                        reciter = selectedReciter,
                        downloadedCount = downloadedSurahs.size,
                        totalBytes = offlineAudioBytes,
                        isBatchDownloading = isBatchDownloading,
                        activeFilter = activeFilter,
                        onSelectFilter = { activeFilter = it },
                        onToggleDownloadAll = {
                            if (isBatchDownloading) {
                                viewModel.cancelSurahBatchDownload()
                            } else {
                                viewModel.downloadAllSurahsOffline()
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    }
                }

                if (!embedded) {
                    item(key = "player_search") {
                        Column {
                            AppSearchBar(
                                query = localSearchQuery,
                                onQueryChange = { localSearchQuery = it },
                                placeholder = "Search surah name or number"
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }

                if (filteredSurahs.isEmpty()) {
                    item(key = "player_empty") {
                        GroupedContainer {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (activeFilter == PlayerFilter.OFFLINE) {
                                        "No offline Surahs saved yet for ${selectedReciter.displayName}"
                                    } else {
                                        "No matching Surahs"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "Play any Surah or tap Download to keep it available offline.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                } else {
                    val lastIdx = filteredSurahs.lastIndex
                    val sepiaBorderColor = colors.hairline.copy(alpha = 0.45f)
                    itemsIndexed(
                        items = filteredSurahs,
                        key = { _, surah -> "player_${surah.number}" }
                    ) { idx, surah ->
                        val isFirst = idx == 0
                        val isLast = idx == lastIdx
                        val shape = when {
                            isFirst && isLast -> RoundedCornerShape(18.dp)
                            isFirst -> RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
                            isLast -> RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp)
                            else -> RectangleShape
                        }
                        val isThisPlaying = playingSurahNumber == surah.number && isPlaying
                        val isThisPreparing = playingSurahNumber == surah.number && isPreparing
                        val isSavedOffline = surah.number in downloadedSurahs
                        val progress = downloadProgress[surah.number]

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(colors.card)
                                .drawBehind {
                                    if (colors.isSepia) {
                                        val stroke = 0.5.dp.toPx()
                                        drawLine(sepiaBorderColor, Offset(0f, 0f), Offset(0f, size.height), stroke)
                                        drawLine(sepiaBorderColor, Offset(size.width, 0f), Offset(size.width, size.height), stroke)
                                        if (isFirst) {
                                            drawLine(sepiaBorderColor, Offset(0f, 0f), Offset(size.width, 0f), stroke)
                                        }
                                        if (isLast) {
                                            drawLine(sepiaBorderColor, Offset(0f, size.height), Offset(size.width, size.height), stroke)
                                        }
                                    }
                                }
                        ) {
                            PlayerSurahRow(
                                surah = surah,
                                isActive = playingSurahNumber == surah.number,
                                isPlaying = isThisPlaying,
                                isPreparing = isThisPreparing,
                                isSavedOffline = isSavedOffline,
                                downloadProgress = progress,
                                onPlayClick = {
                                    requestNotificationPermissionIfNeeded()
                                    viewModel.toggleSurahAudio(surah.number)
                                },
                                onDownloadClick = {
                                    when {
                                        progress != null -> {
                                            viewModel.cancelSurahDownload(surah.number)
                                            Toast.makeText(
                                                context,
                                                "Cancelled ${surah.englishName} download",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                        isSavedOffline -> {
                                            pendingDeleteSurah = surah
                                        }
                                        else -> {
                                            viewModel.downloadSurahOffline(surah.number)
                                        }
                                    }
                                }
                            )
                            if (idx < lastIdx) {
                                HairlineDivider(startIndent = 64.dp, endIndent = 14.dp)
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = playingSurahNumber != null,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            val activeNum = playingSurahNumber ?: 1
            val isOfflineActive = activeNum in downloadedSurahs
            val positionMs by viewModel.surahPositionMs.collectAsState()
            val durationMs by viewModel.surahDurationMs.collectAsState()
            NowPlayingSurahBar(
                surahNumber = activeNum,
                surahName = activeSurahMeta?.englishName ?: "Surah $activeNum",
                isOffline = isOfflineActive,
                isPlaying = isPlaying,
                isPreparing = isPreparing,
                positionMs = positionMs,
                durationMs = durationMs,
                onExpand = { viewModel.navigateTo(Screen.NowPlaying) },
                onSeek = { viewModel.seekSurahAudio(it) },
                onPrevious = {
                    val prev = (activeNum - 1).coerceAtLeast(1)
                    viewModel.playSurahAudio(prev)
                },
                onTogglePlayPause = { viewModel.toggleSurahAudio(activeNum) },
                onNext = {
                    val next = (activeNum + 1).coerceAtMost(114)
                    viewModel.playSurahAudio(next)
                },
                onStop = { viewModel.stopSurahAudio() }
            )
        }
    }

    pendingDeleteSurah?.let { surah ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSurah = null },
            containerColor = colors.card,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text("Remove offline Surah?") },
            text = { Text("${surah.englishName} will be removed from offline storage on this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteOfflineSurah(surah.number)
                        pendingDeleteSurah = null
                        Toast.makeText(
                            context,
                            "Removed ${surah.englishName} from offline storage",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    modifier = Modifier.testTag("player_confirm_delete_button")
                ) {
                    Text("Remove", color = colors.destructive, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteSurah = null }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun OfflineAudioBundleCard(
    reciter: QuranReciter,
    downloadedCount: Int,
    totalBytes: Long,
    isBatchDownloading: Boolean,
    activeFilter: PlayerFilter,
    onSelectFilter: (PlayerFilter) -> Unit,
    onToggleDownloadAll: () -> Unit
) {
    val colors = DeenTheme.colors
    GroupedContainer(modifier = Modifier.testTag("player_offline_card")) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Offline",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$downloadedCount / 114 · ${formatOfflineSize(totalBytes)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = colors.textSecondary,
                    maxLines = 1
                )
            }

            if (isBatchDownloading || downloadedCount > 0) {
                val fillFraction = (downloadedCount / 114f).coerceIn(if (isBatchDownloading) 0.02f else 0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.tonalFill)
                        .testTag("player_offline_progress_bar")
                ) {
                    if (fillFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fillFraction)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(colors.accent)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BoxedFilterChip(
                        label = "All (114)",
                        selected = activeFilter == PlayerFilter.ALL,
                        onClick = { onSelectFilter(PlayerFilter.ALL) },
                        testTag = "player_filter_all"
                    )
                    BoxedFilterChip(
                        label = "Offline ($downloadedCount)",
                        selected = activeFilter == PlayerFilter.OFFLINE,
                        onClick = { onSelectFilter(PlayerFilter.OFFLINE) },
                        testTag = "player_filter_offline"
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onToggleDownloadAll)
                        .testTag("player_download_all_button")
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isBatchDownloading) colors.destructive.copy(alpha = 0.14f) else colors.accent
                    ) {
                        Text(
                            text = when {
                                isBatchDownloading -> "Stop"
                                downloadedCount >= 114 -> "All Saved"
                                else -> "Download All"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isBatchDownloading) colors.destructive else colors.onAccent,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BoxedFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = DeenTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (selected) colors.accentSoft else colors.tonalFill.copy(alpha = 0.7f),
            border = BorderStroke(
                width = if (selected) 0.9.dp else 0.6.dp,
                color = if (selected) colors.accent.copy(alpha = 0.5f) else colors.hairline.copy(alpha = 0.5f)
            )
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    fontFeatureSettings = "tnum"
                ),
                color = if (selected) colors.accent else colors.textSecondary,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
            )
        }
    }
}

@Composable
private fun PlayerSurahRow(
    surah: SurahMeta,
    isActive: Boolean,
    isPlaying: Boolean,
    isPreparing: Boolean,
    isSavedOffline: Boolean,
    downloadProgress: Float?,
    onPlayClick: () -> Unit,
    onDownloadClick: () -> Unit
) {
    val colors = DeenTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isActive) colors.accentSoft.copy(alpha = 0.35f) else colors.card)
            .clickable(onClick = onPlayClick)
            .padding(start = 14.dp, end = 6.dp, top = 11.dp, bottom = 11.dp)
            .testTag("player_surah_${surah.number}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RubElHizbStarBadge(number = surah.number, badgeSize = 36.dp)

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = surah.englishName,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (isActive) colors.accent else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${surah.revelationType} · ${surah.numberOfAyahs} verses",
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = colors.textSecondary,
                maxLines = 1
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        Text(
            text = surah.name.replace("سُورَةُ ", "").trim(),
            fontFamily = DeenTheme.arabicFont,
            fontSize = 18.sp,
            color = if (isActive) colors.accent else colors.textSecondary
        )

        IconButton(
            onClick = onDownloadClick,
            modifier = Modifier.testTag("player_download_${surah.number}")
        ) {
            when {
                downloadProgress != null -> {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { downloadProgress.coerceIn(0.05f, 1f) },
                            color = colors.accent,
                            trackColor = colors.tonalFill,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp)
                        )
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cancel ${surah.englishName} download",
                            tint = colors.accent,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
                isSavedOffline -> {
                    Icon(
                        imageVector = Icons.Filled.OfflinePin,
                        contentDescription = "Saved offline (tap to remove)",
                        tint = colors.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                else -> {
                    Icon(
                        imageVector = Icons.Outlined.DownloadForOffline,
                        contentDescription = "Download ${surah.englishName} offline",
                        tint = colors.textTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        IconButton(
            onClick = onPlayClick,
            modifier = Modifier.testTag("player_play_${surah.number}")
        ) {
            if (isPreparing) {
                CircularProgressIndicator(
                    color = colors.accent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(19.dp)
                )
            } else {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) "Pause ${surah.englishName}" else "Play ${surah.englishName}",
                    tint = if (isActive) colors.accent else colors.textPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun NowPlayingSurahBar(
    surahNumber: Int,
    surahName: String,
    isOffline: Boolean,
    isPlaying: Boolean,
    isPreparing: Boolean,
    positionMs: Long,
    durationMs: Long,
    onExpand: () -> Unit,
    onSeek: (Long) -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onStop: () -> Unit
) {
    val colors = DeenTheme.colors
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val liveFraction = if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val sliderFraction = if (isDragging) dragFraction else liveFraction
    val displayPosMs = if (isDragging && durationMs > 0L) (dragFraction * durationMs).toLong() else positionMs

    Surface(
        onClick = onExpand,
        shape = RoundedCornerShape(18.dp),
        color = colors.card,
        border = BorderStroke(0.8.dp, colors.accent.copy(alpha = 0.35f)),
        shadowElevation = if (!colors.isDark) 8.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("player_now_playing_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$surahNumber. $surahName",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isOffline) "Offline" else "Streaming",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accent,
                        maxLines = 1,
                        modifier = Modifier.testTag("player_mini_status_label")
                    )
                }

                IconButton(
                    onClick = onPrevious,
                    enabled = surahNumber > 1,
                    modifier = Modifier.testTag("player_prev_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipPrevious,
                        contentDescription = "Previous surah",
                        tint = if (surahNumber > 1) colors.textPrimary else colors.textTertiary,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = colors.accent,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onTogglePlayPause)
                        .testTag("player_main_play_pause")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isPreparing) {
                            CircularProgressIndicator(
                                color = colors.onAccent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = colors.onAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onNext,
                    enabled = surahNumber < 114,
                    modifier = Modifier.testTag("player_next_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = "Next surah",
                        tint = if (surahNumber < 114) colors.textPrimary else colors.textTertiary,
                        modifier = Modifier.size(21.dp)
                    )
                }

                IconButton(
                    onClick = onStop,
                    modifier = Modifier.testTag("player_stop_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Collapse player",
                        tint = colors.textTertiary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            if (durationMs > 0L) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatDurationMs(displayPosMs),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = colors.textTertiary
                    )
                    CleanMediaSlider(
                        value = sliderFraction,
                        enabled = true,
                        onValueChange = {
                            isDragging = true
                            dragFraction = it
                        },
                        onValueChangeFinished = {
                            onSeek((dragFraction * durationMs).toLong())
                            isDragging = false
                        },
                        trackHeightDp = 3.5f,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp)
                            .height(26.dp)
                            .testTag("player_mini_seekbar")
                    )
                    Text(
                        text = formatDurationMs(durationMs),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = colors.textTertiary
                    )
                }
            }
        }
    }
}

fun formatOfflineSize(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb < 0.1) {
        val kb = (bytes / 1024.0).coerceAtLeast(1.0)
        "${kb.toInt()} KB"
    } else {
        String.format(Locale.US, "%.1f MB", mb)
    }
}

private fun formatDurationMs(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}
