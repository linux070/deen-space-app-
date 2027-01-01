package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DarkAccent
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkTextPrimary
import com.example.ui.theme.DarkTextSecondary
import com.example.ui.theme.DeenTheme
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.viewmodel.DeenViewModel
import kotlinx.coroutines.launch

private data class ShowcaseSlideSpec(
    val stepTag: String,
    val title: String,
    val subtitle: String,
    val screenSpecLabel: String
)

private val showcaseSlides = listOf(
    ShowcaseSlideSpec(
        stepTag = "SLIDE 1 OF 4",
        title = "Your daily calm.",
        subtitle = "Track Hijri dates and pick up your Surah effortlessly.",
        screenSpecLabel = "HOME · 360×800"
    ),
    ShowcaseSlideSpec(
        stepTag = "SLIDE 2 OF 4",
        title = "Read your way.",
        subtitle = "Verse-by-verse study or classic Mushaf in 3 calm themes.",
        screenSpecLabel = "READER · SEPIA"
    ),
    ShowcaseSlideSpec(
        stepTag = "SLIDE 3 OF 4",
        title = "Listen offline.",
        subtitle = "114 Surahs and 9 reciters ready anywhere, no internet needed.",
        screenSpecLabel = "AUDIO · OFFLINE"
    ),
    ShowcaseSlideSpec(
        stepTag = "SLIDE 4 OF 4",
        title = "Duas & Tasbih.",
        subtitle = "Daily remembrance, 99 Names, and a peaceful tap counter.",
        screenSpecLabel = "DUAS + TASBIH"
    )
)

/**
 * Interactive 4-slide live showcase & Android wireframe viewer launched from Settings.
 * Supports toggling between polished Play Store preview cards and architectural wireframe mode,
 * plus a clean fullscreen mode for taking spotless screenshots.
 */
@Composable
fun WireframeSlidesScreen(
    viewModel: DeenViewModel,
    modifier: Modifier = Modifier
) {
    val colors = DeenTheme.colors
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { showcaseSlides.size })
    var isWireframe by remember { mutableStateOf(false) }
    var isFullscreen by remember { mutableStateOf(false) }

    BackHandler {
        if (isFullscreen) {
            isFullscreen = false
        } else {
            viewModel.navigateBack()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.groupedBackground)
            .testTag("wireframe_slides_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!isFullscreen) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.navigateBack() },
                    modifier = Modifier.testTag("top_bar_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Live Wireframe",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Store walkthrough · ${pagerState.currentPage + 1} / ${showcaseSlides.size}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = colors.textSecondary,
                        modifier = Modifier.testTag("wireframe_slide_counter")
                    )
                }

                IconButton(
                    onClick = { isFullscreen = true },
                    modifier = Modifier.testTag("wireframe_fullscreen_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Fullscreen,
                        contentDescription = "Fullscreen preview",
                        tint = colors.textPrimary
                    )
                }
            }

            // Compact Preview | Wireframe segmented toggle
            Row(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.card)
                    .border(0.7.dp, colors.hairline, RoundedCornerShape(10.dp))
                    .padding(3.dp)
            ) {
                listOf("Preview" to false, "Wireframe" to true).forEach { (label, modeFlag) ->
                    val selected = isWireframe == modeFlag
                    val tag = if (modeFlag) "wireframe_mode_blueprint" else "wireframe_mode_preview"
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) colors.accent else Color.Transparent)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { isWireframe = modeFlag }
                            .testTag(tag),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = if (selected) colors.onAccent else colors.textSecondary
                        )
                    }
                }
            }
        }

        // Swipeable 4-slide pager
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = if (isFullscreen) 10.dp else 20.dp),
                pageSpacing = 14.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("wireframe_pager")
            ) { page ->
                val spec = showcaseSlides[page]
                ShowcaseSlideCard(
                    slideIndex = page,
                    spec = spec,
                    isWireframe = isWireframe,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = if (isFullscreen) 8.dp else 4.dp)
                        .testTag("wireframe_slide_$page")
                )
            }

            if (isFullscreen) {
                Surface(
                    onClick = { isFullscreen = false },
                    shape = CircleShape,
                    color = colors.card.copy(alpha = 0.88f),
                    border = BorderStroke(0.7.dp, colors.hairline),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .size(48.dp)
                        .testTag("wireframe_exit_fullscreen")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.FullscreenExit,
                            contentDescription = "Exit fullscreen",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        if (!isFullscreen) {
            // Bottom pager controls
            Row(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        if (pagerState.currentPage > 0) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        }
                    },
                    enabled = pagerState.currentPage > 0,
                    modifier = Modifier.testTag("wireframe_prev_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous slide",
                        tint = if (pagerState.currentPage > 0) colors.textPrimary else colors.textTertiary.copy(alpha = 0.4f),
                        modifier = Modifier.size(26.dp)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(showcaseSlides.size) { index ->
                        val active = index == pagerState.currentPage
                        val dotColor by animateColorAsState(
                            targetValue = if (active) colors.accent else colors.hairline,
                            animationSpec = tween(180),
                            label = "wireframe_dot_$index"
                        )
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (active) 22.dp else 6.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }

                IconButton(
                    onClick = {
                        if (pagerState.currentPage < showcaseSlides.lastIndex) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    },
                    enabled = pagerState.currentPage < showcaseSlides.lastIndex,
                    modifier = Modifier.testTag("wireframe_next_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Next slide",
                        tint = if (pagerState.currentPage < showcaseSlides.lastIndex) colors.textPrimary else colors.textTertiary.copy(alpha = 0.4f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ShowcaseSlideCard(
    slideIndex: Int,
    spec: ShowcaseSlideSpec,
    isWireframe: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = DeenTheme.colors
    val canvasBg = if (isWireframe) colors.card else DarkSurface
    val headlineColor = if (isWireframe) colors.textPrimary else DarkTextPrimary
    val subtitleColor = if (isWireframe) colors.textSecondary else DarkTextSecondary
    val accentColor = if (isWireframe) colors.accent else DarkAccent

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(canvasBg)
            .border(
                width = if (isWireframe) 1.dp else 0.8.dp,
                color = if (isWireframe) colors.accent.copy(alpha = 0.35f) else DarkAccent.copy(alpha = 0.16f),
                shape = RoundedCornerShape(24.dp)
            )
    ) {
        // Ambient radial glow in Preview mode, subtle blueprint dot-grid in Wireframe mode
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (isWireframe) {
                val spacing = 18.dp.toPx()
                val dotColor = colors.hairline.copy(alpha = 0.6f)
                var y = spacing
                while (y < size.height) {
                    var x = spacing
                    while (x < size.width) {
                        drawCircle(color = dotColor, radius = 1.dp.toPx(), center = Offset(x, y))
                        x += spacing
                    }
                    y += spacing
                }
            } else {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            DarkAccent.copy(alpha = 0.22f),
                            Color.Transparent
                        ),
                        center = Offset(size.width / 2f, size.height * 0.58f),
                        radius = size.minDimension * 0.68f
                    ),
                    center = Offset(size.width / 2f, size.height * 0.58f),
                    radius = size.minDimension * 0.68f
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Subtle eyebrow label
            Text(
                text = if (isWireframe) spec.screenSpecLabel else spec.stepTag,
                fontFamily = if (isWireframe) JetBrainsMonoFont else MaterialTheme.typography.labelSmall.fontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp,
                color = accentColor
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = spec.title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp
                ),
                color = headlineColor,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = spec.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = subtitleColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 270.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val frameModifier = Modifier.heightIn(max = maxHeight)
                when (slideIndex) {
                    0 -> HomeShowcaseMockup(isWireframe = isWireframe, modifier = frameModifier)
                    1 -> QuranReaderShowcaseMockup(isWireframe = isWireframe, modifier = frameModifier)
                    2 -> OfflineAudioShowcaseMockup(isWireframe = isWireframe, modifier = frameModifier)
                    else -> DuasTasbihShowcaseMockup(isWireframe = isWireframe, modifier = frameModifier)
                }
            }
        }
    }
}
