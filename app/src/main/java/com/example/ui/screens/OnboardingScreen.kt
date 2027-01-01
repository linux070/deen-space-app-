package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.QuranReciter
import com.example.data.repository.AppThemeMode
import com.example.ui.components.GroupedContainer
import com.example.ui.components.HairlineDivider
import com.example.ui.theme.DarkAccent
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceRaised
import com.example.ui.theme.DarkTextPrimary
import com.example.ui.theme.DeenTheme
import com.example.ui.theme.LightAccent
import com.example.ui.theme.LightSurface
import com.example.ui.theme.LightSurfaceRaised
import com.example.ui.theme.LightTextPrimary
import com.example.ui.theme.SepiaAccent
import com.example.ui.theme.SepiaSurface
import com.example.ui.theme.SepiaSurfaceRaised
import com.example.ui.theme.SepiaTextPrimary
import com.example.ui.viewmodel.DeenViewModel
import kotlinx.coroutines.launch

/**
 * Simple, skippable 3-step first-launch setup: Theme, Qur'an layout, and default Reciter.
 * Toggle ENABLE_ONBOARDING in MainActivity to disable or comment out later.
 */
@Composable
fun OnboardingScreen(
    viewModel: DeenViewModel,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DeenTheme.colors
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })

    val themeMode by viewModel.themeMode.collectAsState()
    val preferMushafMode by viewModel.preferQuranMushafMode.collectAsState()
    val selectedReciter by viewModel.selectedReciter.collectAsState()

    BackHandler {
        if (pagerState.currentPage > 0) {
            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.groupedBackground)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("onboarding_screen")
    ) {
        // Minimal top row: Back (steps 2–3), 3-segment progress bar, Skip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                if (pagerState.currentPage > 0) {
                    IconButton(
                        onClick = {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        },
                        modifier = Modifier.testTag("onboarding_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Back",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(3) { step ->
                    val barColor by animateColorAsState(
                        targetValue = if (step <= pagerState.currentPage) colors.accent else colors.hairline.copy(alpha = 0.65f),
                        animationSpec = tween(180),
                        label = "onboarding_step_$step"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.5.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(barColor)
                    )
                }
            }

            TextButton(
                onClick = onFinish,
                modifier = Modifier.testTag("onboarding_skip_button")
            ) {
                Text(
                    text = "Skip",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = colors.textSecondary
                )
            }
        }

        // Swipeable 3-step setup body
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("onboarding_pager")
        ) { page ->
            when (page) {
                0 -> ThemeOnboardingStep(
                    selectedMode = themeMode,
                    onSelectTheme = { viewModel.setThemeMode(it) }
                )
                1 -> ReadingStyleOnboardingStep(
                    isMushafMode = preferMushafMode,
                    onSelectMushafMode = { viewModel.setPreferQuranMushafMode(it) }
                )
                else -> ReciterOnboardingStep(
                    selectedReciter = selectedReciter,
                    onSelectReciter = { viewModel.setSelectedReciter(it) }
                )
            }
        }

        // Sticky bottom button
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            val isLastStep = pagerState.currentPage == 2
            Button(
                onClick = {
                    if (isLastStep) {
                        onFinish()
                    } else {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    }
                },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("onboarding_continue_button")
            ) {
                Text(
                    text = if (isLastStep) "Get Started" else "Continue",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

@Composable
private fun OnboardingStepHeader(
    stepLabel: String,
    title: String,
    subtitle: String
) {
    val colors = DeenTheme.colors
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = stepLabel,
            style = MaterialTheme.typography.labelSmall.copy(
                letterSpacing = 1.0.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = colors.accent
        )
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary
        )
    }
}

@Composable
private fun ThemeOnboardingStep(
    selectedMode: AppThemeMode,
    onSelectTheme: (AppThemeMode) -> Unit
) {
    val colors = DeenTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        OnboardingStepHeader(
            stepLabel = "1 OF 3",
            title = "Choose a theme",
            subtitle = "You can switch anytime in Settings."
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val descriptions = mapOf(
                AppThemeMode.LIGHT to "Clean paper look for daytime reading",
                AppThemeMode.SEPIA to "Warm, gentle pages for long sessions",
                AppThemeMode.DARK to "Easy on the eyes at night"
            )
            AppThemeMode.entries.forEach { mode ->
                val selected = mode == selectedMode
                val (bg, card, ink, accent) = when (mode) {
                    AppThemeMode.LIGHT -> QuadColors(LightSurface, LightSurfaceRaised, LightTextPrimary, LightAccent)
                    AppThemeMode.SEPIA -> QuadColors(SepiaSurface, SepiaSurfaceRaised, SepiaTextPrimary, SepiaAccent)
                    AppThemeMode.DARK -> QuadColors(DarkSurface, DarkSurfaceRaised, DarkTextPrimary, DarkAccent)
                }

                Surface(
                    onClick = { onSelectTheme(mode) },
                    shape = RoundedCornerShape(16.dp),
                    color = colors.card,
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 0.6.dp,
                        color = if (selected) colors.accent else colors.hairline.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_theme_${mode.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Miniature theme preview swatch
                        Box(
                            modifier = Modifier
                                .size(width = 62.dp, height = 52.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bg)
                                .border(0.6.dp, ink.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                                .padding(7.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(card)
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.SpaceEvenly
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.68f)
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(CircleShape)
                                        .background(ink.copy(alpha = 0.25f))
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.55f)
                                        .height(3.dp)
                                        .clip(CircleShape)
                                        .background(ink.copy(alpha = 0.18f))
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = descriptions[mode].orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }

                        SelectionCheckCircle(selected = selected)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadingStyleOnboardingStep(
    isMushafMode: Boolean,
    onSelectMushafMode: (Boolean) -> Unit
) {
    val colors = DeenTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        OnboardingStepHeader(
            stepLabel = "2 OF 3",
            title = "Pick a reading layout",
            subtitle = "Switch anytime from the Qur'an reader menu."
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ReadingStyleOnboardingCard(
                title = "Verse by verse",
                subtitle = "Arabic text paired with transliteration and translation for focused study.",
                icon = Icons.Outlined.ViewAgenda,
                selected = !isMushafMode,
                isMushafPreview = false,
                onClick = { onSelectMushafMode(false) },
                testTag = "onboarding_style_verse"
            )
            ReadingStyleOnboardingCard(
                title = "Qur'an mode",
                subtitle = "Framed Mushaf pages with flowing Arabic text and tap-to-peek notes.",
                icon = Icons.Outlined.AutoStories,
                selected = isMushafMode,
                isMushafPreview = true,
                onClick = { onSelectMushafMode(true) },
                testTag = "onboarding_style_mushaf"
            )
        }
    }
}

@Composable
private fun ReadingStyleOnboardingCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    isMushafPreview: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = DeenTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = colors.card,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 0.6.dp,
            color = if (selected) colors.accent else colors.hairline.copy(alpha = 0.6f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) colors.accentSoft else colors.tonalFill),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) colors.accent else colors.textSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                }
                SelectionCheckCircle(selected = selected)
            }

            // Minimal layout preview block
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.groupedBackground)
                    .then(
                        if (isMushafPreview) {
                            Modifier.border(
                                width = 1.dp,
                                color = colors.accent.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(10.dp)
                            )
                        } else Modifier
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                if (isMushafPreview) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.92f)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(colors.textPrimary.copy(alpha = 0.28f))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.86f)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(colors.textPrimary.copy(alpha = 0.28f))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.62f)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(colors.accent.copy(alpha = 0.55f))
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(colors.textPrimary.copy(alpha = 0.32f))
                                .align(Alignment.End)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.88f)
                                .height(3.5.dp)
                                .clip(CircleShape)
                                .background(colors.accent.copy(alpha = 0.45f))
                        )
                        HairlineDivider()
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.64f)
                                .height(3.5.dp)
                                .clip(CircleShape)
                                .background(colors.textPrimary.copy(alpha = 0.18f))
                        )
                    }
                }
            }

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun ReciterOnboardingStep(
    selectedReciter: QuranReciter,
    onSelectReciter: (QuranReciter) -> Unit
) {
    val colors = DeenTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        OnboardingStepHeader(
            stepLabel = "3 OF 3",
            title = "Choose a reciter",
            subtitle = "Used for both verse playback and full-Surah audio."
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("onboarding_reciter_list"),
            contentPadding = PaddingValues(bottom = 10.dp)
        ) {
            item {
                GroupedContainer {
                    QuranReciter.entries.forEachIndexed { idx, reciter ->
                        val selected = reciter == selectedReciter
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectReciter(reciter) }
                                .padding(horizontal = 16.dp, vertical = 13.dp)
                                .testTag("onboarding_reciter_${reciter.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (selected) colors.accentSoft else colors.tonalFill),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                                    contentDescription = null,
                                    tint = if (selected) colors.accent else colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = reciter.displayName,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (selected) colors.accent else colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = reciter.styleLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textTertiary
                                )
                            }
                            SelectionCheckCircle(selected = selected)
                        }
                        if (idx < QuranReciter.entries.lastIndex) {
                            HairlineDivider(startIndent = 64.dp, endIndent = 16.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectionCheckCircle(selected: Boolean) {
    val colors = DeenTheme.colors
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(if (selected) colors.accent else Color.Transparent)
            .then(
                if (!selected) {
                    Modifier.border(1.2.dp, colors.hairline, CircleShape)
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Selected",
                tint = colors.onAccent,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

private data class QuadColors(
    val bg: Color,
    val card: Color,
    val ink: Color,
    val accent: Color
)
