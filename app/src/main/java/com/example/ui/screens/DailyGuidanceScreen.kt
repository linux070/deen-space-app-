package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Brightness4
import androidx.compose.material.icons.outlined.Brightness5
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.AppTopBar
import com.example.ui.components.GroupedContainer
import com.example.ui.components.HairlineDivider
import com.example.ui.components.SectionHeader
import com.example.ui.components.performDeenHaptic
import com.example.ui.theme.DeenTheme
import com.example.ui.viewmodel.DeenViewModel

internal data class DailyGuidanceTask(
    val id: String,
    val storageKey: String,
    val shortTitle: String,
    val title: String,
    val timingHint: String,
    val icon: ImageVector,
    val duaCategoryId: String? = null
)

internal val dailyPrayerTasks = listOf(
    DailyGuidanceTask(
        id = "fajr",
        storageKey = "prayer_fajr",
        shortTitle = "Fajr",
        title = "Fajr Prayer",
        timingHint = "Dawn before sunrise",
        icon = Icons.Outlined.WbTwilight
    ),
    DailyGuidanceTask(
        id = "dhuhr",
        storageKey = "prayer_dhuhr",
        shortTitle = "Dhuhr",
        title = "Dhuhr Prayer",
        timingHint = "Midday prayer",
        icon = Icons.Outlined.WbSunny
    ),
    DailyGuidanceTask(
        id = "asr",
        storageKey = "prayer_asr",
        shortTitle = "Asr",
        title = "Asr Prayer",
        timingHint = "Late afternoon prayer",
        icon = Icons.Outlined.Brightness5
    ),
    DailyGuidanceTask(
        id = "maghrib",
        storageKey = "prayer_maghrib",
        shortTitle = "Maghrib",
        title = "Maghrib Prayer",
        timingHint = "Just after sunset",
        icon = Icons.Outlined.Brightness4
    ),
    DailyGuidanceTask(
        id = "isha",
        storageKey = "prayer_isha",
        shortTitle = "Isha",
        title = "Isha Prayer",
        timingHint = "Night obligatory prayer",
        icon = Icons.Outlined.NightsStay
    )
)

internal val dailyAdhkarTasks = listOf(
    DailyGuidanceTask(
        id = "morning",
        storageKey = "routine_morning",
        shortTitle = "Morning",
        title = "Morning Adhkar",
        timingHint = "After Fajr until sunrise",
        icon = Icons.Outlined.WbSunny,
        duaCategoryId = "morning"
    ),
    DailyGuidanceTask(
        id = "after-salah",
        storageKey = "routine_after-salah",
        shortTitle = "After Salah",
        title = "After Salah",
        timingHint = "Following obligatory prayers",
        icon = Icons.Outlined.SelfImprovement,
        duaCategoryId = "after-salah"
    ),
    DailyGuidanceTask(
        id = "evening",
        storageKey = "routine_evening",
        shortTitle = "Evening",
        title = "Evening Adhkar",
        timingHint = "After Asr until dusk",
        icon = Icons.Outlined.NightsStay,
        duaCategoryId = "evening"
    ),
    DailyGuidanceTask(
        id = "sleeping",
        storageKey = "routine_sleeping",
        shortTitle = "Sleep",
        title = "Before Sleep",
        timingHint = "Calm remembrance at night",
        icon = Icons.Outlined.Bedtime,
        duaCategoryId = "sleeping"
    ),
    DailyGuidanceTask(
        id = "waking",
        storageKey = "routine_waking",
        shortTitle = "Waking",
        title = "Waking Up",
        timingHint = "Begin the day with gratitude",
        icon = Icons.Outlined.WbTwilight,
        duaCategoryId = "waking"
    )
)

internal val allDailyGuidanceTasks: List<DailyGuidanceTask> = dailyPrayerTasks + dailyAdhkarTasks

@Composable
fun DailyGuidanceScreen(
    viewModel: DeenViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val colors = DeenTheme.colors
    val duas = viewModel.duas.value
    val completedToday by viewModel.completedAdhkarToday.collectAsState()
    val hapticEnabled by viewModel.hapticFeedback.collectAsState()

    BackHandler { viewModel.navigateBack() }

    val countsByCategory = remember(duas) {
        duas.groupingBy { it.category.lowercase() }.eachCount()
    }
    val completedCount = remember(completedToday) {
        allDailyGuidanceTasks.count { completedToday.contains(it.storageKey) }
    }
    val totalCount = allDailyGuidanceTasks.size
    val targetProgress = (completedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "daily_guidance_progress"
    )
    val percent = ((completedCount * 100f) / totalCount.toFloat()).toInt().coerceIn(0, 100)

    fun toggleTask(task: DailyGuidanceTask) {
        val wasDone = completedToday.contains(task.storageKey)
        val nextCompleted = if (wasDone) completedCount - 1 else completedCount + 1
        viewModel.toggleAdhkarCompleted(task.storageKey)
        performDeenHaptic(context, view, hapticEnabled, nextCompleted >= totalCount)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.groupedBackground)
            .testTag("daily_guidance_screen")
    ) {
        AppTopBar(
            title = "Daily Guidance",
            containerColor = colors.groupedBackground,
            showBack = true,
            showDivider = true,
            onBack = { viewModel.navigateBack() }
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("daily_guidance_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Daily Progress Summary Card
            item {
                GroupedContainer(
                    modifier = Modifier.testTag("daily_guidance_progress_card")
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "DAILY PROGRESS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 0.9.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.accent
                            )
                            Text(
                                text = "$percent% · $completedCount / $totalCount",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = colors.textPrimary,
                                modifier = Modifier.testTag("daily_guidance_percent_text")
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = if (completedCount == totalCount) {
                                "MashaAllah — 100% of today's prayers and adhkar completed."
                            } else {
                                "Check off your 5 prayers and daily adhkar as you complete them."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(colors.tonalFill)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedProgress)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(colors.accent)
                            )
                        }
                    }
                }
            }

            // Five Daily Prayers Checklist
            item {
                Column {
                    SectionHeader(text = "Five Daily Prayers")
                    GroupedContainer {
                        dailyPrayerTasks.forEachIndexed { index, task ->
                            val isDone = completedToday.contains(task.storageKey)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { toggleTask(task) }
                                    .padding(start = 12.dp, end = 16.dp, top = 10.dp, bottom = 10.dp)
                                    .testTag("daily_prayer_${task.id}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(if (isDone) colors.accent else colors.accentSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isDone) Icons.Filled.Check else task.icon,
                                            contentDescription = if (isDone) {
                                                "Completed ${task.title}"
                                            } else {
                                                "Mark ${task.title} completed"
                                            },
                                            tint = if (isDone) colors.onAccent else colors.accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = if (isDone) colors.textSecondary else colors.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = task.timingHint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }

                                Text(
                                    text = if (isDone) "Done" else "+10%",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (isDone) colors.accent else colors.textTertiary
                                )
                            }
                            if (index < dailyPrayerTasks.lastIndex) {
                                HairlineDivider(startIndent = 66.dp)
                            }
                        }
                    }
                }
            }

            // Daily Duas & Adhkar Collections
            item {
                Column {
                    SectionHeader(text = "Daily Duas & Adhkar")
                    GroupedContainer {
                        dailyAdhkarTasks.forEachIndexed { index, routine ->
                            val isDone = completedToday.contains(routine.storageKey)
                            val count = routine.duaCategoryId?.let { countsByCategory[it] } ?: 0

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        routine.duaCategoryId?.let { catId ->
                                            viewModel.openDuaCategory(catId, routine.title)
                                        }
                                    }
                                    .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp)
                                    .testTag("daily_routine_${routine.id}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable { toggleTask(routine) }
                                        .testTag("daily_routine_check_${routine.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(if (isDone) colors.accent else colors.accentSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isDone) Icons.Filled.Check else routine.icon,
                                            contentDescription = if (isDone) {
                                                "Completed ${routine.title}"
                                            } else {
                                                "Mark ${routine.title} completed"
                                            },
                                            tint = if (isDone) colors.onAccent else colors.accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = routine.title,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = if (isDone) colors.textSecondary else colors.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = routine.timingHint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }

                                if (count > 0) {
                                    Text(
                                        text = "$count",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = colors.textTertiary
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }

                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = colors.textTertiary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            if (index < dailyAdhkarTasks.lastIndex) {
                                HairlineDivider(startIndent = 66.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}
