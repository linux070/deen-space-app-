package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SurahMeta
import com.example.ui.components.HairlineDivider
import com.example.ui.components.RubElHizbStarBadge
import com.example.ui.theme.DeenTheme
import com.example.ui.viewmodel.DeenViewModel
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/**
 * Clean, calm, full-screen Apple Music / Spotify-inspired Qur'an audio player
 * with an interactive 114-Surah queue sheet, reciter switcher, and offline toggle.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    viewModel: DeenViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = DeenTheme.colors

    val surahs = viewModel.surahs.value
    val selectedReciter by viewModel.selectedReciter.collectAsState()
    val playingSurahNumber by viewModel.playingSurahNumber.collectAsState()
    val isPlaying by viewModel.isSurahPlaying.collectAsState()
    val isPreparing by viewModel.isSurahPreparing.collectAsState()
    val positionMs by viewModel.surahPositionMs.collectAsState()
    val durationMs by viewModel.surahDurationMs.collectAsState()
    val downloadedSurahs by viewModel.downloadedSurahs.collectAsState()
    val downloadProgress by viewModel.surahDownloadProgress.collectAsState()
    val surahError by viewModel.surahAudioError.collectAsState()

    val activeSurahNumber = playingSurahNumber ?: 1
    val activeSurah = remember(surahs, activeSurahNumber) {
        surahs.find { it.number == activeSurahNumber }
    }
    val isOffline = activeSurahNumber in downloadedSurahs
    val activeDownloadProgress = downloadProgress[activeSurahNumber]

    var showQueueSheet by remember { mutableStateOf(false) }
    var showRemoveOfflineDialog by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val liveFraction = if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val sliderFraction = if (isDragging) dragFraction else liveFraction
    val displayPosMs = if (isDragging && durationMs > 0L) (dragFraction * durationMs).toLong() else positionMs

    LaunchedEffect(surahError) {
        surahError?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearSurahAudioError()
        }
    }

    BackHandler {
        if (showQueueSheet) {
            showQueueSheet = false
        } else {
            viewModel.navigateBack()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        colors.accentSoft.copy(alpha = if (colors.isDark) 0.36f else 0.48f),
                        colors.groupedBackground,
                        colors.background
                    )
                )
            )
            .testTag("full_player_screen")
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .align(Alignment.Center)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: dismiss chevron, status eyebrow, and 3-dot/list Surah queue button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { viewModel.navigateBack() },
                    modifier = Modifier.testTag("full_player_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Minimize player",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "NOW PLAYING",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.2.sp
                        ),
                        color = colors.textTertiary
                    )
                    Text(
                        text = if (isOffline) "Offline" else "Streaming",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = colors.accent
                    )
                }

                IconButton(
                    onClick = { showQueueSheet = true },
                    modifier = Modifier.testTag("full_player_queue_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                        contentDescription = "Open Surah list",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Centered Surah calligraphy artwork card (scales cleanly across phones & tablets)
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val cardMaxSize = minOf(maxWidth - 12.dp, maxHeight - 8.dp, 320.dp)
                SurahArtworkCard(
                    surahNumber = activeSurahNumber,
                    surah = activeSurah,
                    isPlaying = isPlaying,
                    modifier = Modifier
                        .size(cardMaxSize.coerceAtLeast(180.dp))
                        .aspectRatio(1f)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Track title, reciter subtitle & offline save icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = "$activeSurahNumber. ${activeSurah?.englishName ?: "Surah $activeSurahNumber"}",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("full_player_surah_title")
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = activeSurah?.englishNameTranslation ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = {
                        when {
                            activeDownloadProgress != null -> {
                                viewModel.cancelSurahDownload(activeSurahNumber)
                                Toast.makeText(
                                    context,
                                    "Cancelled download",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            isOffline -> {
                                showRemoveOfflineDialog = true
                            }
                            else -> {
                                viewModel.downloadSurahOffline(activeSurahNumber)
                            }
                        }
                    },
                    modifier = Modifier.testTag("full_player_download_button")
                ) {
                    when {
                        activeDownloadProgress != null -> {
                            Box(contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(
                                    progress = { activeDownloadProgress.coerceIn(0.05f, 1f) },
                                    color = colors.accent,
                                    trackColor = colors.tonalFill,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(24.dp)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Cancel download",
                                    tint = colors.accent,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                        isOffline -> {
                            Icon(
                                imageVector = Icons.Filled.OfflinePin,
                                contentDescription = "Saved offline",
                                tint = colors.accent,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        else -> {
                            Icon(
                                imageVector = Icons.Outlined.DownloadForOffline,
                                contentDescription = "Save Surah offline",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Clean dot-free seekbar
            CleanMediaSlider(
                value = sliderFraction,
                enabled = durationMs > 0L,
                onValueChange = {
                    isDragging = true
                    dragFraction = it
                },
                onValueChangeFinished = {
                    if (durationMs > 0L) {
                        viewModel.seekSurahAudio((dragFraction * durationMs).toLong())
                    }
                    isDragging = false
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("full_player_seekbar")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatFullDurationMs(displayPosMs),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = colors.textSecondary
                )
                Text(
                    text = if (durationMs > 0L) formatFullDurationMs(durationMs) else "--:--",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = colors.textSecondary
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Primary playback transport row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        val prev = (activeSurahNumber - 1).coerceAtLeast(1)
                        viewModel.playSurahAudio(prev)
                    },
                    enabled = activeSurahNumber > 1,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("full_player_prev_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous Surah",
                        tint = if (activeSurahNumber > 1) colors.textPrimary else colors.textTertiary.copy(alpha = 0.45f),
                        modifier = Modifier.size(38.dp)
                    )
                }

                Surface(
                    onClick = { viewModel.toggleSurahAudio(activeSurahNumber) },
                    shape = CircleShape,
                    color = colors.accent,
                    shadowElevation = if (colors.isDark) 0.dp else 6.dp,
                    modifier = Modifier
                        .size(72.dp)
                        .testTag("full_player_play_pause_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isPreparing) {
                            CircularProgressIndicator(
                                color = colors.onAccent,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(28.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = colors.onAccent,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = {
                        val next = (activeSurahNumber + 1).coerceAtMost(114)
                        viewModel.playSurahAudio(next)
                    },
                    enabled = activeSurahNumber < 114,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("full_player_next_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next Surah",
                        tint = if (activeSurahNumber < 114) colors.textPrimary else colors.textTertiary.copy(alpha = 0.45f),
                        modifier = Modifier.size(38.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Bottom utility row: Reciter picker + All Surahs queue button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ReciterPickerChip(
                    selectedReciter = selectedReciter,
                    onSelectReciter = { viewModel.setSelectedReciter(it) }
                )

                Surface(
                    onClick = { showQueueSheet = true },
                    shape = RoundedCornerShape(10.dp),
                    color = colors.card,
                    border = BorderStroke(0.6.dp, colors.hairline),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .testTag("full_player_all_surahs_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "All Surahs",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary
                        )
                    }
                }
            }
        }
    }

    if (showQueueSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            sheetState = sheetState,
            containerColor = colors.groupedBackground,
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            modifier = Modifier.testTag("full_player_queue_sheet")
        ) {
            SurahQueueSheetContent(
                surahs = surahs,
                activeSurahNumber = activeSurahNumber,
                isPlaying = isPlaying,
                downloadedSurahs = downloadedSurahs,
                onSelectSurah = { number ->
                    viewModel.playSurahAudio(number)
                    showQueueSheet = false
                }
            )
        }
    }

    if (showRemoveOfflineDialog) {
        val label = activeSurah?.englishName ?: "Surah $activeSurahNumber"
        AlertDialog(
            onDismissRequest = { showRemoveOfflineDialog = false },
            containerColor = colors.card,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text("Remove offline Surah?") },
            text = { Text("$label will be removed from offline storage on this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteOfflineSurah(activeSurahNumber)
                        showRemoveOfflineDialog = false
                        Toast.makeText(
                            context,
                            "Removed $label from offline storage",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    modifier = Modifier.testTag("full_player_confirm_delete_button")
                ) {
                    Text("Remove", color = colors.destructive, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveOfflineDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun SurahArtworkCard(
    surahNumber: Int,
    surah: SurahMeta?,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = DeenTheme.colors
    val arabicTitle = surah?.name?.replace("سُورَةُ ", "")?.trim() ?: ""

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = colors.card,
        border = BorderStroke(
            width = if (isPlaying) 1.2.dp else 0.9.dp,
            color = colors.accent.copy(alpha = if (isPlaying) 0.55f else 0.28f)
        ),
        shadowElevation = if (colors.isDark) 0.dp else 14.dp,
        modifier = modifier.testTag("full_player_artwork_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            colors.card,
                            colors.accentSoft.copy(alpha = if (colors.isDark) 0.65f else 0.85f),
                            colors.accentSoft
                        ),
                        start = Offset.Zero,
                        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                    )
                )
        ) {
            // Architectural Mushaf bookplate frame + layered 8-point Rub el Hizb medallion
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)

                // Soft central warm luminescence
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            colors.accent.copy(alpha = if (colors.isDark) 0.22f else 0.16f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = size.minDimension * 0.52f
                    ),
                    center = center,
                    radius = size.minDimension * 0.52f
                )

                // Outer concentric ring
                val ringRadius = size.minDimension * 0.34f
                drawCircle(
                    color = colors.accent.copy(alpha = 0.18f),
                    radius = ringRadius,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    color = colors.accent.copy(alpha = 0.10f),
                    radius = ringRadius * 0.82f,
                    center = center,
                    style = Stroke(width = 0.75.dp.toPx())
                )

                // Crisp 8-point Islamic geometric star (two rotated squares)
                val squareSide = ringRadius * 1.18f
                val squareTopLeft = Offset(center.x - squareSide / 2f, center.y - squareSide / 2f)
                val squareSize = Size(squareSide, squareSide)
                drawRoundRect(
                    color = colors.accent.copy(alpha = 0.14f),
                    topLeft = squareTopLeft,
                    size = squareSize,
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
                rotate(degrees = 45f, pivot = center) {
                    drawRoundRect(
                        color = colors.accent.copy(alpha = 0.14f),
                        topLeft = squareTopLeft,
                        size = squareSize,
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }

                // Inset double-hairline architectural frame
                val inset = 13.dp.toPx()
                drawRoundRect(
                    color = colors.accent.copy(alpha = 0.24f),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                    style = Stroke(width = 0.85.dp.toPx())
                )

                // Subtle corner anchor dots on the inner frame
                val dotOffset = inset + 9.dp.toPx()
                val dotRadius = 1.6.dp.toPx()
                val dotColor = colors.accent.copy(alpha = 0.45f)
                drawCircle(dotColor, dotRadius, Offset(dotOffset, dotOffset))
                drawCircle(dotColor, dotRadius, Offset(size.width - dotOffset, dotOffset))
                drawCircle(dotColor, dotRadius, Offset(dotOffset, size.height - dotOffset))
                drawCircle(dotColor, dotRadius, Offset(size.width - dotOffset, size.height - dotOffset))
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Surah index capsule
                Surface(
                    shape = CircleShape,
                    color = colors.card.copy(alpha = if (colors.isDark) 0.72f else 0.88f),
                    border = BorderStroke(0.7.dp, colors.accent.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "SURAH · ${surahNumber.toString().padStart(3, '0')}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.4.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.accent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                // Centerpiece Arabic calligraphy
                Text(
                    text = arabicTitle.ifEmpty { surah?.englishName ?: "Qur'an" },
                    fontFamily = DeenTheme.arabicFont,
                    fontSize = 46.sp,
                    lineHeight = 62.sp,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )

                // Bottom ornamental hairline + revelation & verse count
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .width(96.dp)
                            .height(6.dp)
                    ) {
                        val cy = size.height / 2f
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, colors.accent.copy(alpha = 0.55f), Color.Transparent)
                            ),
                            start = Offset(0f, cy),
                            end = Offset(size.width, cy),
                            strokeWidth = 1.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        val diamond = Path().apply {
                            val r = 2.6.dp.toPx()
                            moveTo(size.width / 2f, cy - r)
                            lineTo(size.width / 2f + r, cy)
                            lineTo(size.width / 2f, cy + r)
                            lineTo(size.width / 2f - r, cy)
                            close()
                        }
                        drawPath(path = diamond, color = colors.accent.copy(alpha = 0.75f))
                    }

                    if (surah != null) {
                        Text(
                            text = "${surah.revelationType} · ${surah.numberOfAyahs} verses",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum"
                            ),
                            color = colors.textSecondary
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean dot-free Slider matching Apple Music / Spotify seekbars (no trailing stop indicator dot).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CleanMediaSlider(
    value: Float,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
    trackHeightDp: Float = 4f
) {
    val colors = DeenTheme.colors
    val clamped = value.coerceIn(0f, 1f)

    Slider(
        value = clamped,
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        enabled = enabled,
        colors = SliderDefaults.colors(
            thumbColor = colors.accent,
            activeTrackColor = colors.accent,
            inactiveTrackColor = colors.tonalFill,
            disabledThumbColor = colors.hairline,
            disabledActiveTrackColor = colors.hairline,
            disabledInactiveTrackColor = colors.tonalFill
        ),
        thumb = {
            Box(
                modifier = Modifier
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(if (enabled) colors.accent else colors.hairline)
            )
        },
        track = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(trackHeightDp.dp)
                    .clip(CircleShape)
                    .background(colors.tonalFill)
            ) {
                if (clamped > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(clamped)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(if (enabled) colors.accent else colors.hairline)
                    )
                }
            }
        },
        modifier = modifier
    )
}

@Composable
private fun SurahQueueSheetContent(
    surahs: List<SurahMeta>,
    activeSurahNumber: Int,
    isPlaying: Boolean,
    downloadedSurahs: Set<Int>,
    onSelectSurah: (Int) -> Unit
) {
    val colors = DeenTheme.colors
    var showOfflineOnly by remember { mutableStateOf(false) }

    val listItems = remember(surahs, showOfflineOnly, downloadedSurahs) {
        if (showOfflineOnly) surahs.filter { it.number in downloadedSurahs } else surahs
    }
    val activeIndex = remember(listItems, activeSurahNumber) {
        listItems.indexOfFirst { it.number == activeSurahNumber }.coerceAtLeast(0)
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = activeIndex)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 560.dp)
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "All Surahs",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary
                )
                Text(
                    text = "${surahs.size} Surahs · ${downloadedSurahs.size} offline",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = colors.textSecondary
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                QueueFilterChip(
                    label = "All",
                    selected = !showOfflineOnly,
                    onClick = { showOfflineOnly = false },
                    testTag = "queue_filter_all"
                )
                QueueFilterChip(
                    label = "Offline",
                    selected = showOfflineOnly,
                    onClick = { showOfflineOnly = true },
                    testTag = "queue_filter_offline"
                )
            }
        }

        if (listItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 48.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No Surahs saved offline yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.card)
                    .border(0.6.dp, colors.hairline.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
            ) {
                itemsIndexed(listItems, key = { _, item -> item.number }) { index, surah ->
                    val isActive = surah.number == activeSurahNumber
                    val isSaved = surah.number in downloadedSurahs

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isActive) colors.accentSoft.copy(alpha = 0.4f) else Color.Transparent)
                            .clickable { onSelectSurah(surah.number) }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("queue_surah_${surah.number}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RubElHizbStarBadge(number = surah.number, badgeSize = 34.dp)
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
                                text = if (isSaved) "Offline · ${surah.numberOfAyahs} verses" else "${surah.revelationType} · ${surah.numberOfAyahs} verses",
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = if (isSaved) colors.accent.copy(alpha = 0.9f) else colors.textSecondary,
                                maxLines = 1
                            )
                        }
                        if (isSaved) {
                            Icon(
                                imageVector = Icons.Filled.OfflinePin,
                                contentDescription = "Offline",
                                tint = colors.accent,
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .size(18.dp)
                            )
                        }
                        if (isActive) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Playing" else "Paused",
                                tint = colors.accent,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Text(
                                text = surah.name.replace("سُورَةُ ", "").trim(),
                                fontFamily = DeenTheme.arabicFont,
                                fontSize = 16.sp,
                                color = colors.textSecondary
                            )
                        }
                    }

                    if (index < listItems.lastIndex) {
                        HairlineDivider(startIndent = 60.dp, endIndent = 14.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = DeenTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) colors.accentSoft else colors.card,
        border = BorderStroke(
            width = if (selected) 0.9.dp else 0.6.dp,
            color = if (selected) colors.accent.copy(alpha = 0.5f) else colors.hairline.copy(alpha = 0.6f)
        ),
        modifier = Modifier
            .heightIn(min = 36.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (selected) colors.accent else colors.textSecondary
            )
        }
    }
}

private fun formatFullDurationMs(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}
