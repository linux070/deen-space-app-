package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.QuranAudioPlayer
import com.example.audio.QuranReciter
import com.example.data.model.Ayah
import com.example.data.model.BookmarkedAyah
import com.example.data.model.SurahDetail
import com.example.data.model.SurahMeta
import com.example.ui.components.AppSearchBar
import com.example.ui.components.ArabicText
import com.example.ui.components.HairlineDivider
import com.example.ui.components.ReaderTypographySheet
import com.example.ui.components.RubElHizbStarBadge
import com.example.ui.theme.DeenTheme
import com.example.ui.viewmodel.DeenViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged

private val BISMILLAH_PREFIX_REGEX = Regex("^ب[\u0651\u0650]*سْمِ\\s+ٱللَّهِ\\s+ٱلرَّحْمَٰنِ\\s+ٱلرَّحِيمِ\\s*")

private fun cleanAyahDisplayText(surahNumber: Int, ayah: Ayah): String {
    val raw = ayah.text.trim()
    if (surahNumber != 1 && surahNumber != 9 && ayah.numberInSurah == 1) {
        val stripped = raw.replaceFirst(BISMILLAH_PREFIX_REGEX, "").trim()
        if (stripped.isNotEmpty()) return stripped
    }
    return raw
}

private data class MushafPage(
    val mushafPageNumber: Int,
    val juzNumber: Int,
    val ayahs: List<Ayah>
)

private fun paginateAyahsForMushaf(ayahs: List<Ayah>): List<MushafPage> {
    if (ayahs.isEmpty()) return emptyList()
    return ayahs.groupBy { it.page.coerceAtLeast(1) }
        .entries
        .sortedBy { it.key }
        .map { (pageNum, pageAyahs) ->
            MushafPage(
                mushafPageNumber = pageNum,
                juzNumber = pageAyahs.firstOrNull()?.juz ?: 1,
                ayahs = pageAyahs
            )
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurahReaderScreen(
    surahNumber: Int,
    viewModel: DeenViewModel,
    targetAyah: Int = 1,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val colors = DeenTheme.colors
    val detail = viewModel.currentSurahDetail.value
    val isLoading = viewModel.isLoadingSurah.value
    val allSurahs = viewModel.surahs.value
    val arabicSize by viewModel.arabicFontSize.collectAsState()
    val translationSize by viewModel.translationFontSize.collectAsState()
    val showTranslation by viewModel.showTranslation.collectAsState()
    val showTransliteration by viewModel.showTransliteration.collectAsState()
    val preferMushafMode by viewModel.preferQuranMushafMode.collectAsState()
    val keepScreenOn by viewModel.keepScreenOn.collectAsState()
    val autoTrackReading by viewModel.autoTrackReading.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val bookmarkedAyahs by viewModel.bookmarkedAyahs.collectAsState()
    val lastRead by viewModel.lastReadSurah.collectAsState()
    val playingAyahKey by viewModel.playingAyahKey.collectAsState()
    val isAudioBuffering by viewModel.isAudioBuffering.collectAsState()
    val isAudioPaused by viewModel.isAudioPaused.collectAsState()
    val isContinuousRecitation by viewModel.isContinuousRecitation.collectAsState()
    val audioPlaybackError by viewModel.audioPlaybackError.collectAsState()
    val selectedReciter by viewModel.selectedReciter.collectAsState()

    val playingAyahInSurah = remember(playingAyahKey, surahNumber) {
        playingAyahKey?.split(":")?.let { parts ->
            if (parts.getOrNull(0)?.toIntOrNull() == surahNumber) parts.getOrNull(1)?.toIntOrNull() else null
        }
    }

    var showReaderSettings by remember { mutableStateOf(false) }
    var showSurahPicker by remember { mutableStateOf(false) }
    var peekedMushafAyahNumber by remember(surahNumber, preferMushafMode) { mutableStateOf<Int?>(null) }
    var liveAyahNumber by remember(surahNumber, targetAyah) { mutableIntStateOf(targetAyah.coerceAtLeast(1)) }
    var livePageNumber by remember(surahNumber, targetAyah) { mutableIntStateOf(1) }
    var liveJuzNumber by remember(surahNumber, targetAyah) { mutableIntStateOf(1) }
    var currentMushafPageFirstAyah by remember(surahNumber, targetAyah) { mutableIntStateOf(targetAyah.coerceAtLeast(1)) }

    val mushafPages = remember(detail?.number, detail?.ayahs) {
        if (detail != null) paginateAyahsForMushaf(detail.ayahs) else emptyList()
    }

    LaunchedEffect(audioPlaybackError) {
        audioPlaybackError?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearAudioPlaybackError()
        }
    }

    DisposableEffect(surahNumber) {
        onDispose {
            viewModel.stopRecitation()
        }
    }

    LaunchedEffect(detail?.number, targetAyah) {
        val targetObj = detail?.ayahs?.find { it.numberInSurah == targetAyah.coerceAtLeast(1) }
            ?: detail?.ayahs?.firstOrNull()
        if (targetObj != null) {
            livePageNumber = targetObj.page.coerceAtLeast(1)
            liveJuzNumber = targetObj.juz.coerceAtLeast(1)
        }
    }

    DisposableEffect(view, keepScreenOn) {
        val prev = view.keepScreenOn
        if (keepScreenOn) view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = prev
        }
    }

    val screenBg = if (preferMushafMode) colors.groupedBackground else colors.background

    BackHandler {
        if (peekedMushafAyahNumber != null) {
            peekedMushafAyahNumber = null
        } else {
            viewModel.navigateBack()
        }
    }

    val progressFraction = detail?.let {
        (liveAyahNumber.toFloat() / it.numberOfAyahs.coerceAtLeast(1).toFloat()).coerceIn(0.02f, 1f)
    } ?: 0f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(screenBg)
            .testTag("surah_reader_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar with clickable Surah dropdown switcher
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(screenBg)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .padding(start = 4.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.navigateBack() },
                        modifier = Modifier.testTag("top_bar_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(2.dp))

                    // Clickable Surah title dropdown trigger
                    Surface(
                        onClick = { showSurahPicker = true },
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("reader_surah_dropdown_trigger")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = detail?.englishName ?: "Surah $surahNumber",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.ArrowDropDown,
                                        contentDescription = "Switch surah",
                                        tint = colors.accent,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                if (detail != null) {
                                    val savedForSurah = lastRead?.takeIf { it.surahNumber == detail.number }
                                    val subtitleLabel = if (preferMushafMode) {
                                        val trackedVerse = savedForSurah?.lastAyah ?: liveAyahNumber
                                        "Page $livePageNumber · Juz $liveJuzNumber · Verse $trackedVerse"
                                    } else {
                                        "Page $livePageNumber · Verse $liveAyahNumber of ${detail.numberOfAyahs}"
                                    }
                                    Text(
                                        text = subtitleLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = colors.textTertiary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    if (detail != null) {
                        val isContinuousActiveHere = isContinuousRecitation && playingAyahInSurah != null
                        val isContinuousActivelyPlaying = isContinuousActiveHere && !isAudioPaused && !isAudioBuffering
                        IconButton(
                            onClick = {
                                val startAyah = if (preferMushafMode) {
                                    peekedMushafAyahNumber ?: currentMushafPageFirstAyah
                                } else {
                                    liveAyahNumber
                                }.coerceIn(1, detail.numberOfAyahs)
                                viewModel.toggleContinuousRecitation(detail.number, startAyah)
                            },
                            modifier = Modifier.testTag("reader_play_page_button")
                        ) {
                            if (isContinuousActiveHere && isAudioBuffering) {
                                CircularProgressIndicator(
                                    color = colors.accent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = if (isContinuousActivelyPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = when {
                                        isContinuousActivelyPlaying -> "Pause continuous recitation"
                                        isContinuousActiveHere && isAudioPaused -> "Resume continuous recitation"
                                        else -> "Play from this page (${selectedReciter.displayName})"
                                    },
                                    tint = if (isContinuousActiveHere) colors.accent else colors.textPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { showReaderSettings = true },
                        modifier = Modifier.testTag("reader_more_menu")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "Reading options",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                // Slim reading progress bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .background(colors.tonalFill.copy(alpha = 0.7f))
                ) {
                    if (detail != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressFraction)
                                .height(2.5.dp)
                                .background(colors.accent)
                        )
                    }
                }
            }

            if (isLoading || detail == null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    CircularProgressIndicator(
                        color = colors.accent,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("surah_loading_indicator")
                    )
                }
            } else if (preferMushafMode) {
                val pages = mushafPages.ifEmpty { paginateAyahsForMushaf(detail.ayahs) }
                val mushafAnchorAyah = remember(detail.number, preferMushafMode) {
                    liveAyahNumber.coerceIn(1, detail.numberOfAyahs)
                }
                val initialPageIdx = remember(pages, mushafAnchorAyah) {
                    val found = pages.indexOfFirst { page ->
                        page.ayahs.any { it.numberInSurah == mushafAnchorAyah }
                    }
                    found.coerceAtLeast(0)
                }
                val pagerState = rememberPagerState(initialPage = initialPageIdx, pageCount = { pages.size })
                var hasUserFlippedPage by remember(detail.number, mushafAnchorAyah) { mutableStateOf(false) }

                LaunchedEffect(pagerState, detail.number, mushafAnchorAyah) {
                    snapshotFlow { pagerState.isScrollInProgress }
                        .collect { scrolling ->
                            if (scrolling) hasUserFlippedPage = true
                        }
                }

                // Update live page & Juz smoothly as pages turn without overwriting the tapped verse log
                LaunchedEffect(pagerState, pages, detail.number, mushafAnchorAyah) {
                    snapshotFlow { pagerState.currentPage }
                        .distinctUntilChanged()
                        .collect { pageIdx ->
                            val page = pages.getOrNull(pageIdx) ?: return@collect
                            livePageNumber = page.mushafPageNumber
                            liveJuzNumber = page.juzNumber
                            val firstAyahNum = page.ayahs.firstOrNull()?.numberInSurah ?: 1
                            currentMushafPageFirstAyah = firstAyahNum
                            if (!hasUserFlippedPage) {
                                liveAyahNumber = mushafAnchorAyah
                            } else {
                                liveAyahNumber = firstAyahNum
                            }
                        }
                }

                // Follow continuous recitation across verses and turn Mushaf pages automatically
                LaunchedEffect(playingAyahInSurah, isContinuousRecitation, pages, detail.number) {
                    val activeAyah = playingAyahInSurah ?: return@LaunchedEffect
                    if (!isContinuousRecitation) return@LaunchedEffect
                    val targetPageIdx = pages.indexOfFirst { page ->
                        page.ayahs.any { it.numberInSurah == activeAyah }
                    }
                    if (targetPageIdx >= 0 && targetPageIdx != pagerState.currentPage) {
                        pagerState.animateScrollToPage(targetPageIdx)
                    }
                    val activePage = pages.getOrNull(targetPageIdx.coerceAtLeast(0))
                    liveAyahNumber = activeAyah
                    if (activePage != null) {
                        livePageNumber = activePage.mushafPageNumber
                        liveJuzNumber = activePage.juzNumber
                        if (autoTrackReading) {
                            viewModel.updateLastReadAyah(
                                surah = detail,
                                ayahNumber = activeAyah,
                                pageNumber = activePage.mushafPageNumber,
                                totalPages = 604
                            )
                        }
                    }
                }

                val savedMarkerAyah = lastRead?.takeIf { it.surahNumber == detail.number }?.lastAyah

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("surah_mushaf_view")
                ) { pageIdx ->
                    val page = pages[pageIdx]
                    val isFirstPage = pageIdx == 0
                    MushafPageContent(
                        detail = detail,
                        mushafPage = page,
                        showSurahHeader = isFirstPage,
                        arabicSize = arabicSize,
                        selectedAyahNumber = peekedMushafAyahNumber,
                        savedAyahNumber = savedMarkerAyah,
                        playingAyahNumber = playingAyahInSurah,
                        onToggleAyahPeek = { ayahNum ->
                            val opening = peekedMushafAyahNumber != ayahNum
                            peekedMushafAyahNumber = if (opening) ayahNum else null
                            liveAyahNumber = ayahNum
                            livePageNumber = page.mushafPageNumber
                            liveJuzNumber = page.juzNumber
                            viewModel.updateLastReadAyah(
                                surah = detail,
                                ayahNumber = ayahNum,
                                pageNumber = page.mushafPageNumber,
                                totalPages = 604
                            )
                        }
                    )
                }
            } else {
                val listState = rememberLazyListState()
                val listAnchorAyah = remember(detail.number, preferMushafMode) {
                    liveAyahNumber.coerceIn(1, detail.numberOfAyahs)
                }
                var initialScrollDone by remember(detail.number, listAnchorAyah) { mutableStateOf(listAnchorAyah <= 1) }
                var hasUserScrolled by remember(detail.number, listAnchorAyah) { mutableStateOf(false) }

                LaunchedEffect(detail.number, listAnchorAyah) {
                    if (listAnchorAyah > 1) {
                        val idx = detail.ayahs.indexOfFirst { it.numberInSurah == listAnchorAyah }
                        if (idx >= 0) {
                            listState.scrollToItem(index = idx + 1)
                        }
                        initialScrollDone = true
                    }
                }

                LaunchedEffect(listState, detail.number, listAnchorAyah) {
                    snapshotFlow { listState.isScrollInProgress }
                        .collect { inProgress ->
                            if (initialScrollDone && inProgress) {
                                hasUserScrolled = true
                            }
                        }
                }

                // Divider-line precision tracking: when the separator line under verse N
                // scrolls across the top reading edge, immediately switch to verse N+1.
                val lineCrossingPx = remember(density) { with(density) { 18.dp.toPx() } }
                LaunchedEffect(listState, detail.number, listAnchorAyah, lineCrossingPx) {
                    snapshotFlow {
                        val visibleAyahs = listState.layoutInfo.visibleItemsInfo.filter { it.index >= 1 }
                        if (visibleAyahs.isEmpty()) {
                            null
                        } else {
                            val topItem = visibleAyahs.first()
                            val lineY = topItem.offset + topItem.size
                            val activeItem = if (visibleAyahs.size > 1 && lineY <= lineCrossingPx) {
                                visibleAyahs[1]
                            } else {
                                topItem
                            }
                            val idx = (activeItem.index - 1).coerceIn(0, detail.ayahs.lastIndex.coerceAtLeast(0))
                            detail.ayahs.getOrNull(idx)?.numberInSurah
                        }
                    }
                        .distinctUntilChanged()
                        .collect { visibleAyah ->
                            if (visibleAyah == null || !initialScrollDone) return@collect
                            if (!hasUserScrolled && listAnchorAyah > 1) return@collect
                            liveAyahNumber = visibleAyah
                            detail.ayahs.find { it.numberInSurah == visibleAyah }?.let { a ->
                                livePageNumber = a.page.coerceAtLeast(1)
                                liveJuzNumber = a.juz.coerceAtLeast(1)
                            }
                        }
                }

                // Persist active reading spot cleanly as user pauses scrolling, and flush immediately on exit
                LaunchedEffect(liveAyahNumber, detail.number, autoTrackReading, hasUserScrolled) {
                    if (!autoTrackReading || !hasUserScrolled) return@LaunchedEffect
                    delay(180)
                    viewModel.updateLastReadAyah(detail, liveAyahNumber)
                }

                DisposableEffect(detail.number, autoTrackReading) {
                    onDispose {
                        if (autoTrackReading && hasUserScrolled) {
                            viewModel.updateLastReadAyah(detail, liveAyahNumber)
                        }
                    }
                }

                val savedMarkerAyah = lastRead?.takeIf { it.surahNumber == detail.number && it.lastAyah > 1 }?.lastAyah

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("surah_verses_view"),
                    contentPadding = PaddingValues(bottom = 44.dp)
                ) {
                    item(key = "surah_header") {
                        SurahTitleAndBismillahHeader(
                            surahNumber = detail.number,
                            arabicName = detail.name,
                            englishTranslation = detail.englishNameTranslation,
                            revelationType = detail.revelationType,
                            numberOfAyahs = detail.numberOfAyahs,
                            showDividerBelow = true
                        )
                    }

                    itemsIndexed(detail.ayahs, key = { _, it -> it.numberInSurah }) { index, ayah ->
                        val isBookmarked = bookmarkedAyahs.any {
                            it.surahNumber == detail.number && it.ayahNumber == ayah.numberInSurah
                        }
                        val isMarkedHere = savedMarkerAyah == ayah.numberInSurah
                        val isPlayingThisAyah = playingAyahKey == QuranAudioPlayer.verseKey(detail.number, ayah.numberInSurah)

                        AyahRow(
                            surahNumber = detail.number,
                            ayah = ayah,
                            arabicSize = arabicSize,
                            translationSize = translationSize,
                            showTranslation = showTranslation,
                            showTransliteration = showTransliteration,
                            isBookmarked = isBookmarked,
                            isMarkedHere = isMarkedHere,
                            isHighlighted = targetAyah > 1 && ayah.numberInSurah == targetAyah,
                            isPlayingAudio = isPlayingThisAyah,
                            isAudioPaused = isPlayingThisAyah && isAudioPaused,
                            isAudioBuffering = isPlayingThisAyah && isAudioBuffering,
                            reciterName = selectedReciter.displayName,
                            onToggleAudio = {
                                viewModel.toggleVerseRecitation(detail.number, ayah.numberInSurah)
                            },
                            onMarkPlace = {
                                liveAyahNumber = ayah.numberInSurah
                                livePageNumber = ayah.page.coerceAtLeast(1)
                                liveJuzNumber = ayah.juz.coerceAtLeast(1)
                                viewModel.updateLastReadAyah(detail, ayah.numberInSurah)
                                Toast.makeText(
                                    context,
                                    "Saved spot: Page ${ayah.page}, Verse ${ayah.numberInSurah}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onToggleBookmark = {
                                viewModel.updateLastReadAyah(detail, ayah.numberInSurah)
                                viewModel.toggleAyahBookmark(
                                    BookmarkedAyah(
                                        surahNumber = detail.number,
                                        surahName = detail.englishName,
                                        ayahNumber = ayah.numberInSurah,
                                        arabicText = ayah.text,
                                        translation = ayah.translation
                                    )
                                )
                                Toast.makeText(
                                    context,
                                    if (isBookmarked) "Removed" else "Saved",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onCopy = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = "${ayah.text}\n\n${ayah.translation}\n(${detail.englishName} ${detail.number}:${ayah.numberInSurah})"
                                clipboard.setPrimaryClip(ClipData.newPlainText("Ayah", clip))
                                Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                            },
                            onShare = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "${ayah.text}\n\n${ayah.translation}\n(${detail.englishName} ${detail.number}:${ayah.numberInSurah})"
                                    )
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share verse"))
                            }
                        )

                        if (index < detail.ayahs.lastIndex) {
                            HairlineDivider(startIndent = 20.dp, endIndent = 20.dp)
                        }
                    }
                }
            }
        }

        // Collapsible verse peek card when a verse is tapped or long-pressed in Mushaf mode
        val peekAyah = remember(detail, peekedMushafAyahNumber) {
            detail?.ayahs?.find { it.numberInSurah == peekedMushafAyahNumber }
        }
        AnimatedVisibility(
            visible = preferMushafMode && detail != null && peekAyah != null,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            if (detail != null && peekAyah != null) {
                val isBookmarked = bookmarkedAyahs.any {
                    it.surahNumber == detail.number && it.ayahNumber == peekAyah.numberInSurah
                }
                val activePage = mushafPages.find { page ->
                    page.ayahs.any { it.numberInSurah == peekAyah.numberInSurah }
                }
                val activePageNum = activePage?.mushafPageNumber ?: peekAyah.page.coerceAtLeast(1)
                val isMarkedHere = lastRead?.let {
                    it.surahNumber == detail.number && it.lastAyah == peekAyah.numberInSurah
                } == true
                val isPlayingPeeked = playingAyahKey == QuranAudioPlayer.verseKey(detail.number, peekAyah.numberInSurah)
                MushafVersePeekCard(
                    surahNumber = detail.number,
                    surahName = detail.englishName,
                    ayah = peekAyah,
                    pageNumber = activePageNum,
                    translationSize = translationSize,
                    isBookmarked = isBookmarked,
                    isMarkedHere = isMarkedHere,
                    isPlayingAudio = isPlayingPeeked,
                    isAudioPaused = isPlayingPeeked && isAudioPaused,
                    isAudioBuffering = isPlayingPeeked && isAudioBuffering,
                    reciterName = selectedReciter.displayName,
                    onToggleAudio = {
                        viewModel.toggleVerseRecitation(detail.number, peekAyah.numberInSurah)
                    },
                    onToggleBookmark = {
                        viewModel.updateLastReadAyah(
                            surah = detail,
                            ayahNumber = peekAyah.numberInSurah,
                            pageNumber = activePageNum,
                            totalPages = 604
                        )
                        viewModel.toggleAyahBookmark(
                            BookmarkedAyah(
                                surahNumber = detail.number,
                                surahName = detail.englishName,
                                ayahNumber = peekAyah.numberInSurah,
                                arabicText = peekAyah.text,
                                translation = peekAyah.translation
                            )
                        )
                        Toast.makeText(
                            context,
                            if (isBookmarked) "Removed" else "Saved",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onCopy = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val parts = buildList {
                            add(peekAyah.text)
                            if (peekAyah.transliteration.isNotBlank()) add(peekAyah.transliteration)
                            if (peekAyah.translation.isNotBlank()) add(peekAyah.translation)
                            add("(${detail.englishName} ${detail.number}:${peekAyah.numberInSurah})")
                        }
                        clipboard.setPrimaryClip(ClipData.newPlainText("Ayah", parts.joinToString("\n\n")))
                        Toast.makeText(context, "Verse copied", Toast.LENGTH_SHORT).show()
                    },
                    onShare = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "${peekAyah.text}\n\n${peekAyah.translation}\n(${detail.englishName} ${detail.number}:${peekAyah.numberInSurah})"
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share verse"))
                    },
                    onDismiss = { peekedMushafAyahNumber = null }
                )
            }
        }
    }

    // Streamlined in-reader Reading sheet with subtle tracking tip & current location
    if (showReaderSettings) {
        val savedInCurrent = lastRead?.takeIf { it.surahNumber == surahNumber }
        val tipTitle = when {
            savedInCurrent != null && detail != null ->
                "Stopped at Page ${savedInCurrent.lastPage}, Verse ${savedInCurrent.lastAyah}"
            detail != null ->
                "Page $livePageNumber · Verse $liveAyahNumber"
            else -> "Reading Guide"
        }
        val tipBody = if (preferMushafMode) {
            "Tap any verse to read its translation, listen, or update where you stopped."
        } else {
            "Progress saves as you scroll past each verse, or tap the flag icon to mark a verse."
        }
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
            onShowTranslationChange = { viewModel.setShowTranslation(it) },
            isMushafMode = preferMushafMode,
            onSelectMushafMode = { viewModel.setPreferQuranMushafMode(it) },
            selectedReciter = selectedReciter,
            onSelectReciter = { viewModel.setSelectedReciter(it) },
            readingTipTitle = tipTitle,
            readingTipBody = tipBody
        )
    }

    // Quick searchable Surah switcher sheet from top bar dropdown
    if (showSurahPicker) {
        SurahSwitcherSheet(
            surahs = allSurahs,
            currentSurahNumber = surahNumber,
            onSelectSurah = { selected ->
                showSurahPicker = false
                if (selected.number != surahNumber) {
                    viewModel.jumpToSurah(selected.number, 1)
                }
            },
            onDismiss = { showSurahPicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SurahSwitcherSheet(
    surahs: List<SurahMeta>,
    currentSurahNumber: Int,
    onSelectSurah: (SurahMeta) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = DeenTheme.colors
    var query by remember { mutableStateOf("") }
    val filtered = remember(surahs, query) {
        if (query.isBlank()) surahs else surahs.filter {
            it.englishName.contains(query, ignoreCase = true) ||
                it.englishNameTranslation.contains(query, ignoreCase = true) ||
                it.name.contains(query) ||
                it.number.toString() == query.trim()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.card,
        contentColor = colors.textPrimary,
        modifier = Modifier.testTag("reader_surah_picker_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp)
        ) {
            Text(
                text = "Surah List",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                AppSearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Search surah name or number"
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                itemsIndexed(filtered, key = { _, it -> it.number }) { idx, surah ->
                    val isCurrent = surah.number == currentSurahNumber
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isCurrent) colors.accentSoft else Color.Transparent)
                            .clickable { onSelectSurah(surah) }
                            .padding(horizontal = 12.dp, vertical = 11.dp)
                            .testTag("switcher_surah_${surah.number}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RubElHizbStarBadge(number = surah.number, badgeSize = 36.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = surah.englishName,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (isCurrent) colors.accent else colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = surah.englishNameTranslation,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = surah.name.replace("سُورَةُ ", "").trim(),
                                fontFamily = DeenTheme.arabicFont,
                                fontSize = 18.sp,
                                color = if (isCurrent) colors.accent else colors.textPrimary
                            )
                            Text(
                                text = "${surah.numberOfAyahs} verses",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = colors.textTertiary
                            )
                        }
                    }
                    if (idx < filtered.lastIndex) {
                        HairlineDivider(startIndent = 60.dp, endIndent = 12.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun MushafPageContent(
    detail: SurahDetail,
    mushafPage: MushafPage,
    showSurahHeader: Boolean,
    arabicSize: Float,
    selectedAyahNumber: Int?,
    savedAyahNumber: Int?,
    playingAyahNumber: Int? = null,
    onToggleAyahPeek: (Int) -> Unit
) {
    val colors = DeenTheme.colors
    val arabicFont = DeenTheme.arabicFont
    val lineSpacing = DeenTheme.arabicLineSpacing
    val pageAyahs = mushafPage.ayahs
    var layoutResult by remember(detail.number, mushafPage.mushafPageNumber, arabicSize, arabicFont) {
        mutableStateOf<TextLayoutResult?>(null)
    }

    val isOpeningFramePage = detail.number == 1 || (detail.number == 2 && mushafPage.mushafPageNumber == 2)
    val isShortClosingBlock = !showSurahHeader && pageAyahs.size <= 3 && pageAyahs.sumOf { it.text.length } < 240
    // Use TextAlign.Start (flush-right RTL) on standard Mushaf pages so Android's RTL InlineTextContent
    // never suffers StaticLayout inter-word justification shifts or glyph-to-rosette collisions.
    val bodyTextAlign = if (isOpeningFramePage || isShortClosingBlock) TextAlign.Center else TextAlign.Start

    // Scale inline verse star dynamically with arabicSize and reserve generous symmetric space
    // inside the Placeholder so Arabic swashes/diacritics never touch the rosette at any font size.
    val starDiameterSp = (arabicSize * 0.90f).coerceIn(19f, 38f)

    val inlineStarContent = remember(detail.number, pageAyahs, selectedAyahNumber, savedAyahNumber, playingAyahNumber, starDiameterSp, colors.accent, colors.accentSoft, colors.textPrimary) {
        pageAyahs.associate { ayah ->
            val isHighlighted = ayah.numberInSurah == selectedAyahNumber ||
                ayah.numberInSurah == savedAyahNumber ||
                ayah.numberInSurah == playingAyahNumber
            "star_${ayah.numberInSurah}" to InlineTextContent(
                placeholder = Placeholder(
                    width = (starDiameterSp * 1.68f).sp,
                    height = (starDiameterSp * 1.12f).sp,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.Center
                )
            ) {
                InlineRubElHizbVerseNumber(
                    number = ayah.numberInSurah,
                    starDiameterSp = starDiameterSp,
                    isSelected = isHighlighted
                )
            }
        }
    }

    val pageMushafText = remember(
        detail.number,
        pageAyahs,
        selectedAyahNumber,
        savedAyahNumber,
        playingAyahNumber,
        colors.textPrimary,
        colors.accentSoft
    ) {
        buildAnnotatedString {
            pageAyahs.forEachIndexed { idx, ayah ->
                val isSelected = ayah.numberInSurah == selectedAyahNumber
                val isPlayingThis = ayah.numberInSurah == playingAyahNumber
                val isSaved = ayah.numberInSurah == savedAyahNumber
                val ayahText = cleanAyahDisplayText(detail.number, ayah)
                pushStringAnnotation(tag = "ayah", annotation = ayah.numberInSurah.toString())
                withStyle(
                    SpanStyle(
                        color = colors.textPrimary,
                        background = when {
                            isPlayingThis || isSelected -> colors.accentSoft
                            isSaved -> colors.accentSoft.copy(alpha = 0.55f)
                            else -> Color.Transparent
                        }
                    )
                ) {
                    append(ayahText)
                }
                append("\u2009\u00A0")
                appendInlineContent("star_${ayah.numberInSurah}", "﴿${toArabicIndicDigits(ayah.numberInSurah)}﴾")
                pop()
                if (idx < pageAyahs.lastIndex) append(" ")
            }
        }
    }

    // Theme-calibrated Mushaf paper gradient + ornate geometric frame
    val pageCenterColor = when {
        colors.isDark -> lerp(colors.card, colors.background, 0.2f)
        colors.isSepia -> lerp(colors.card, colors.accentSoft, 0.14f)
        else -> lerp(colors.card, colors.accentSoft, 0.18f)
    }
    val pageEdgeColor = when {
        colors.isDark -> lerp(colors.card, colors.groupedBackground, 0.55f)
        colors.isSepia -> lerp(colors.card, colors.tonalFill, 0.52f)
        else -> lerp(colors.card, colors.accentSoft, 0.54f)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.card,
            shadowElevation = if (colors.isDark) 0.dp else 2.dp,
            modifier = Modifier
                .fillMaxSize()
                .testTag("mushaf_page_frame")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(pageCenterColor, pageEdgeColor)
                        )
                    )
            ) {
                // Illuminated double-ruled Islamic manuscript border, corner rosettes, top finial & subtle center watermark
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val accent = colors.accent
                    val outerStrokeAlpha = if (colors.isDark) 0.52f else if (colors.isSepia) 0.62f else 0.58f
                    val innerStrokeAlpha = if (colors.isDark) 0.34f else if (colors.isSepia) 0.44f else 0.40f
                    val channelAlpha = if (colors.isDark) 0.08f else if (colors.isSepia) 0.09f else 0.07f
                    val watermarkAlpha = if (colors.isDark) 0.055f else if (colors.isSepia) 0.06f else 0.045f

                    val outerInset = 4.dp.toPx()
                    val innerInset = 11.dp.toPx()
                    val cornerRadius = 12.dp.toPx()
                    val innerRadius = 7.dp.toPx()

                    // Soft illuminated frame channel between outer and inner rules
                    drawRoundRect(
                        color = accent.copy(alpha = channelAlpha),
                        topLeft = Offset(outerInset, outerInset),
                        size = Size(size.width - outerInset * 2f, size.height - outerInset * 2f),
                        cornerRadius = CornerRadius(cornerRadius, cornerRadius)
                    )
                    drawRoundRect(
                        color = pageCenterColor,
                        topLeft = Offset(innerInset, innerInset),
                        size = Size(size.width - innerInset * 2f, size.height - innerInset * 2f),
                        cornerRadius = CornerRadius(innerRadius, innerRadius)
                    )

                    // Outer & dashed middle & inner rules
                    drawRoundRect(
                        color = accent.copy(alpha = outerStrokeAlpha),
                        topLeft = Offset(outerInset, outerInset),
                        size = Size(size.width - outerInset * 2f, size.height - outerInset * 2f),
                        cornerRadius = CornerRadius(cornerRadius, cornerRadius),
                        style = Stroke(width = 1.35.dp.toPx())
                    )
                    val midInset = (outerInset + innerInset) / 2f
                    val midRadius = (cornerRadius + innerRadius) / 2f
                    drawRoundRect(
                        color = accent.copy(alpha = innerStrokeAlpha * 0.85f),
                        topLeft = Offset(midInset, midInset),
                        size = Size(size.width - midInset * 2f, size.height - midInset * 2f),
                        cornerRadius = CornerRadius(midRadius, midRadius),
                        style = Stroke(
                            width = 0.7.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(3.dp.toPx(), 3.dp.toPx()),
                                0f
                            )
                        )
                    )
                    drawRoundRect(
                        color = accent.copy(alpha = innerStrokeAlpha),
                        topLeft = Offset(innerInset, innerInset),
                        size = Size(size.width - innerInset * 2f, size.height - innerInset * 2f),
                        cornerRadius = CornerRadius(innerRadius, innerRadius),
                        style = Stroke(width = 1.dp.toPx())
                    )

                    // Subtle central geometric 8-point Rub-el-Hizb mandala watermark
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val mandalaHalf = (size.minDimension * 0.25f)
                    val mandalaDiag = mandalaHalf * 1.4142f
                    val squareA = Path().apply {
                        moveTo(cx - mandalaHalf, cy - mandalaHalf)
                        lineTo(cx + mandalaHalf, cy - mandalaHalf)
                        lineTo(cx + mandalaHalf, cy + mandalaHalf)
                        lineTo(cx - mandalaHalf, cy + mandalaHalf)
                        close()
                    }
                    val squareB = Path().apply {
                        moveTo(cx, cy - mandalaDiag)
                        lineTo(cx + mandalaDiag, cy)
                        lineTo(cx, cy + mandalaDiag)
                        lineTo(cx - mandalaDiag, cy)
                        close()
                    }
                    drawPath(squareA, color = accent.copy(alpha = watermarkAlpha), style = Stroke(width = 0.9.dp.toPx()))
                    drawPath(squareB, color = accent.copy(alpha = watermarkAlpha), style = Stroke(width = 0.9.dp.toPx()))
                    drawCircle(
                        color = accent.copy(alpha = watermarkAlpha),
                        radius = mandalaHalf * 0.62f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 0.75.dp.toPx())
                    )

                    // Top center illuminated diamond finial connecting into upper frame
                    val finialTop = outerInset - 1.5.dp.toPx()
                    val finialR = 4.dp.toPx()
                    val finialCenterY = innerInset
                    val finialPath = Path().apply {
                        moveTo(cx, finialTop)
                        lineTo(cx + finialR * 1.45f, finialCenterY)
                        lineTo(cx, finialCenterY + finialR)
                        lineTo(cx - finialR * 1.45f, finialCenterY)
                        close()
                    }
                    drawPath(finialPath, color = pageCenterColor)
                    drawPath(
                        finialPath,
                        color = accent.copy(alpha = outerStrokeAlpha),
                        style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round)
                    )

                    // 4 Illuminated geometric corner spandrels & rosettes inside the inner reading frame
                    val spandrelSize = 15.dp.toPx()
                    val rosetteOffset = innerInset + 8.dp.toPx()
                    val rosetteRadius = 4.2.dp.toPx()
                    val cornerCenters = listOf(
                        Offset(rosetteOffset, rosetteOffset),
                        Offset(size.width - rosetteOffset, rosetteOffset),
                        Offset(rosetteOffset, size.height - rosetteOffset),
                        Offset(size.width - rosetteOffset, size.height - rosetteOffset)
                    )
                    val bracketOrigins = listOf(
                        Triple(Offset(innerInset, innerInset), 1f, 1f),
                        Triple(Offset(size.width - innerInset, innerInset), -1f, 1f),
                        Triple(Offset(innerInset, size.height - innerInset), 1f, -1f),
                        Triple(Offset(size.width - innerInset, size.height - innerInset), -1f, -1f)
                    )
                    bracketOrigins.forEach { (origin, sx, sy) ->
                        val stepPath = Path().apply {
                            moveTo(origin.x + sx * spandrelSize, origin.y)
                            lineTo(origin.x + sx * spandrelSize, origin.y + sy * 4.5.dp.toPx())
                            lineTo(origin.x + sx * 4.5.dp.toPx(), origin.y + sy * spandrelSize)
                            lineTo(origin.x, origin.y + sy * spandrelSize)
                        }
                        drawPath(
                            path = stepPath,
                            color = accent.copy(alpha = innerStrokeAlpha * 0.9f),
                            style = Stroke(width = 0.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                    cornerCenters.forEach { center ->
                        val cornerStar = Path().apply {
                            InlineRubElHizbVertices.forEachIndexed { idx, (vx, vy) ->
                                val px = center.x + ((vx - 18f) / 15.5f) * rosetteRadius
                                val py = center.y + ((vy - 18f) / 15.5f) * rosetteRadius
                                if (idx == 0) moveTo(px, py) else lineTo(px, py)
                            }
                            close()
                        }
                        drawPath(cornerStar, color = accent.copy(alpha = channelAlpha * 1.9f))
                        drawPath(
                            cornerStar,
                            color = accent.copy(alpha = outerStrokeAlpha * 0.85f),
                            style = Stroke(width = 0.85.dp.toPx(), join = StrokeJoin.Round)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Full-height Mushaf page body
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = if (isOpeningFramePage) Arrangement.Center else Arrangement.Top
                    ) {
                        if (showSurahHeader) {
                            SurahTitleAndBismillahHeader(
                                surahNumber = detail.number,
                                arabicName = detail.name,
                                englishTranslation = detail.englishNameTranslation,
                                revelationType = detail.revelationType,
                                numberOfAyahs = detail.numberOfAyahs,
                                showDividerBelow = false,
                                compact = true
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                        }

                        Text(
                            text = pageMushafText,
                            inlineContent = inlineStarContent,
                            fontFamily = arabicFont,
                            fontSize = arabicSize.sp,
                            lineHeight = maxOf(arabicSize * (lineSpacing + 0.24f), arabicSize * 1.88f).sp,
                            textAlign = bodyTextAlign,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                textDirection = TextDirection.Rtl,
                                lineBreak = LineBreak.Paragraph
                            ),
                            onTextLayout = { layoutResult = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(pageMushafText) {
                                    detectTapGestures(
                                        onTap = { pos ->
                                            layoutResult?.let { res ->
                                                val offset = res.getOffsetForPosition(pos)
                                                pageMushafText.getStringAnnotations("ayah", offset, offset)
                                                    .firstOrNull()?.item?.toIntOrNull()?.let(onToggleAyahPeek)
                                            }
                                        },
                                        onLongPress = { pos ->
                                            layoutResult?.let { res ->
                                                val offset = res.getOffsetForPosition(pos)
                                                pageMushafText.getStringAnnotations("ayah", offset, offset)
                                                    .firstOrNull()?.item?.toIntOrNull()?.let(onToggleAyahPeek)
                                            }
                                        }
                                    )
                                }
                                .testTag("mushaf_continuous_text")
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Printed Mushaf cartouche page number footer
                    Row(
                        modifier = Modifier.fillMaxWidth(0.62f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(0.8.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color.Transparent, colors.accent.copy(alpha = 0.5f))
                                    )
                                )
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.accentSoft.copy(alpha = if (colors.isDark) 0.55f else 0.72f),
                            border = BorderStroke(0.75.dp, colors.accent.copy(alpha = 0.45f)),
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            Text(
                                text = "${mushafPage.mushafPageNumber}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = colors.accent,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(0.8.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(colors.accent.copy(alpha = 0.5f), Color.Transparent)
                                    )
                                )
                        )
                    }
                }
            }
        }
    }
}

private val InlineRubElHizbVertices = listOf(
    18f to 2.5f,
    22.54f to 7.04f,
    28.96f to 7.04f,
    28.96f to 13.46f,
    33.5f to 18f,
    28.96f to 22.54f,
    28.96f to 28.96f,
    22.54f to 28.96f,
    18f to 33.5f,
    13.46f to 28.96f,
    7.04f to 28.96f,
    7.04f to 22.54f,
    2.5f to 18f,
    7.04f to 13.46f,
    7.04f to 7.04f,
    13.46f to 7.04f
)

@Composable
private fun InlineRubElHizbVerseNumber(
    number: Int,
    starDiameterSp: Float,
    isSelected: Boolean
) {
    val colors = DeenTheme.colors
    val arabicDigits = remember(number) { toArabicIndicDigits(number) }
    val digitFontSize = when {
        number >= 100 -> (starDiameterSp * 0.28f).sp
        number >= 10 -> (starDiameterSp * 0.33f).sp
        else -> (starDiameterSp * 0.38f).sp
    }
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val badgeSide = size.minDimension * 0.88f
            val leftOffset = (size.width - badgeSide) / 2f
            val topOffset = (size.height - badgeSide) / 2f
            val scale = badgeSide / 36f
            val path = Path().apply {
                InlineRubElHizbVertices.forEachIndexed { index, (vx, vy) ->
                    val px = leftOffset + vx * scale
                    val py = topOffset + vy * scale
                    if (index == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            drawPath(
                path = path,
                color = if (isSelected) colors.accent else colors.accentSoft
            )
            drawPath(
                path = path,
                color = colors.accent,
                style = Stroke(
                    width = 1.45f * scale,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
            drawCircle(
                color = if (isSelected) colors.onAccent.copy(alpha = 0.4f) else colors.accent.copy(alpha = 0.35f),
                radius = 9.2f * scale,
                center = Offset(leftOffset + 18f * scale, topOffset + 18f * scale),
                style = Stroke(
                    width = 0.7f * scale,
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(1.8f * scale, 1.5f * scale),
                        0f
                    )
                )
            )
        }
        Text(
            text = arabicDigits,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = digitFontSize,
                fontWeight = FontWeight.Bold,
                lineHeight = digitFontSize
            ),
            color = if (isSelected) colors.onAccent else colors.textPrimary,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MushafVersePeekCard(
    surahNumber: Int,
    surahName: String,
    ayah: Ayah,
    pageNumber: Int,
    translationSize: Float,
    isBookmarked: Boolean,
    isMarkedHere: Boolean,
    isPlayingAudio: Boolean,
    isAudioPaused: Boolean = false,
    isAudioBuffering: Boolean,
    reciterName: String,
    onToggleAudio: () -> Unit,
    onToggleBookmark: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = DeenTheme.colors
    val transliterationSize = (translationSize - 0.5f).coerceIn(14.5f, 19f)
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.card,
        border = BorderStroke(
            width = 0.75.dp,
            color = colors.accent.copy(alpha = if (colors.isDark) 0.36f else 0.32f)
        ),
        shadowElevation = if (!colors.isDark) 6.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mushaf_verse_peek")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$surahName ${surahNumber}:${ayah.numberInSurah}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = colors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("mushaf_peek_close")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Collapse verse notes",
                        tint = colors.textTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 156.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (ayah.transliteration.isNotBlank()) {
                    Text(
                        text = ayah.transliteration,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = transliterationSize.sp,
                            fontStyle = FontStyle.Italic,
                            lineHeight = (transliterationSize * 1.48f).sp
                        ),
                        color = colors.accent
                    )
                }
                if (ayah.translation.isNotBlank()) {
                    Text(
                        text = ayah.translation,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = translationSize.sp,
                            lineHeight = (translationSize * 1.48f).sp
                        ),
                        color = colors.textPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            HairlineDivider(startIndent = 0.dp, endIndent = 8.dp)
            Spacer(modifier = Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Clean borderless Play icon matching Bookmark, Copy, and Share styling (turns yellow/gold when active)
                IconButton(
                    onClick = onToggleAudio,
                    modifier = Modifier.testTag("mushaf_audio_button")
                ) {
                    if (isAudioBuffering) {
                        CircularProgressIndicator(
                            color = colors.accent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(17.dp)
                        )
                    } else {
                        val isActivelyPlaying = isPlayingAudio && !isAudioPaused
                        Icon(
                            imageVector = if (isActivelyPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = when {
                                isActivelyPlaying -> "Pause verse recitation ($reciterName)"
                                isPlayingAudio && isAudioPaused -> "Resume verse recitation ($reciterName)"
                                else -> "Play verse ($reciterName)"
                            },
                            tint = if (isPlayingAudio) colors.accent else colors.textSecondary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                // Tightly grouped Bookmark, Copy, and Share buttons
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier.testTag("mushaf_peek_bookmark")
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark",
                            tint = if (isBookmarked) colors.accent else colors.textSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.testTag("mushaf_peek_copy")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "Copy",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.testTag("mushaf_peek_share")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Share",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SurahTitleAndBismillahHeader(
    surahNumber: Int,
    arabicName: String,
    englishTranslation: String,
    revelationType: String,
    numberOfAyahs: Int,
    showDividerBelow: Boolean,
    compact: Boolean = false
) {
    val colors = DeenTheme.colors
    val arabicFont = DeenTheme.arabicFont
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (compact) 4.dp else 20.dp,
                vertical = if (compact) 4.dp else 18.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.accentSoft.copy(alpha = if (colors.isDark) 0.55f else 0.65f),
            border = BorderStroke(0.85.dp, colors.accent.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp)
                    .border(
                        width = 0.5.dp,
                        color = colors.accent.copy(alpha = 0.28f),
                        shape = RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OrnamentDiamond(color = colors.accent.copy(alpha = 0.65f))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = arabicName,
                            fontFamily = arabicFont,
                            fontSize = 31.sp,
                            lineHeight = 42.sp,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$englishTranslation · $revelationType · $numberOfAyahs verses",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum"
                            ),
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                    OrnamentDiamond(color = colors.accent.copy(alpha = 0.65f))
                }
            }
        }

        if (surahNumber != 9 && surahNumber != 1) {
            Spacer(modifier = Modifier.height(18.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bismillah_banner"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ",
                    fontFamily = arabicFont,
                    fontSize = 27.sp,
                    letterSpacing = 0.5.sp,
                    lineHeight = 44.sp,
                    color = colors.accent,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(0.75f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(0.6.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color.Transparent, colors.accent.copy(alpha = 0.45f))
                                )
                            )
                    )
                    Text(
                        text = "۞",
                        color = colors.accent.copy(alpha = 0.78f),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(0.6.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(colors.accent.copy(alpha = 0.45f), Color.Transparent)
                                )
                            )
                    )
                }
            }
        }
    }
    if (showDividerBelow) {
        HairlineDivider(startIndent = 20.dp, endIndent = 20.dp)
    }
}

@Composable
private fun OrnamentDiamond(color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .rotate(45f)
                .background(color.copy(alpha = 0.25f))
                .border(0.8.dp, color)
        )
    }
}

private fun toArabicIndicDigits(number: Int): String {
    val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return number.toString().map { ch ->
        if (ch in '0'..'9') arabicDigits[ch - '0'] else ch
    }.joinToString("")
}

@Composable
private fun AyahRow(
    surahNumber: Int,
    ayah: Ayah,
    arabicSize: Float,
    translationSize: Float,
    showTranslation: Boolean,
    showTransliteration: Boolean,
    isBookmarked: Boolean,
    isMarkedHere: Boolean = false,
    isHighlighted: Boolean = false,
    isPlayingAudio: Boolean = false,
    isAudioPaused: Boolean = false,
    isAudioBuffering: Boolean = false,
    reciterName: String = QuranReciter.ABDUL_BASIT.displayName,
    onToggleAudio: () -> Unit,
    onMarkPlace: () -> Unit,
    onToggleBookmark: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    val colors = DeenTheme.colors
    val displayArabicText = remember(surahNumber, ayah) {
        cleanAyahDisplayText(surahNumber, ayah)
    }
    val transliterationSize = (translationSize - 0.5f).coerceIn(14.5f, 19f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isHighlighted || isMarkedHere) Modifier.background(colors.accentSoft.copy(alpha = 0.45f))
                else Modifier
            )
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 12.dp)
            .testTag("ayah_card_${ayah.numberInSurah}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RubElHizbStarBadge(
                    number = ayah.numberInSurah,
                    badgeSize = 36.dp
                )
                if (isMarkedHere) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.accentSoft
                    ) {
                        Text(
                            text = "Stopped here · p.${ayah.page}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = colors.accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleAudio,
                    modifier = Modifier.testTag("ayah_${ayah.numberInSurah}_audio")
                ) {
                    if (isAudioBuffering) {
                        CircularProgressIndicator(
                            color = colors.accent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        val isActivelyPlaying = isPlayingAudio && !isAudioPaused
                        Icon(
                            imageVector = if (isActivelyPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = when {
                                isActivelyPlaying -> "Pause $reciterName recitation"
                                isPlayingAudio && isAudioPaused -> "Resume $reciterName recitation"
                                else -> "Play $reciterName recitation"
                            },
                            tint = if (isPlayingAudio) colors.accent else colors.textTertiary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onMarkPlace,
                    modifier = Modifier.testTag("ayah_${ayah.numberInSurah}_mark")
                ) {
                    Icon(
                        imageVector = if (isMarkedHere) Icons.Filled.Flag else Icons.Outlined.Flag,
                        contentDescription = "Mark stopping place",
                        tint = if (isMarkedHere) colors.accent else colors.textTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier.testTag("ayah_${ayah.numberInSurah}_bookmark")
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark",
                        tint = if (isBookmarked) colors.accent else colors.textTertiary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.testTag("ayah_${ayah.numberInSurah}_copy")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Copy",
                        tint = colors.textTertiary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(
                    onClick = onShare,
                    modifier = Modifier.testTag("ayah_${ayah.numberInSurah}_share")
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

        Spacer(modifier = Modifier.height(10.dp))

        ArabicText(
            text = displayArabicText,
            fontSize = arabicSize.sp,
            color = colors.textPrimary
        )

        if (showTransliteration && ayah.transliteration.isNotBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = ayah.transliteration,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = transliterationSize.sp,
                    fontStyle = FontStyle.Italic,
                    lineHeight = (transliterationSize * 1.48f).sp
                ),
                color = colors.accent
            )
        }

        if (showTranslation && ayah.translation.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = ayah.translation,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = translationSize.sp,
                    lineHeight = (translationSize * 1.55f).sp
                ),
                color = colors.textSecondary
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
    }
}
