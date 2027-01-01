package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.BookmarkedAyah
import com.example.data.model.DailyVerse
import com.example.data.model.LastReadSurah
import com.example.data.repository.AppThemeMode
import com.example.data.util.HijriDateInfo
import com.example.data.util.IslamicDateHelper
import com.example.data.util.WeekDayItem
import com.example.ui.components.ArabicText
import com.example.ui.components.ContinueRecitingCard
import com.example.ui.components.GroupedContainer
import com.example.ui.components.HairlineDivider
import com.example.ui.components.VerseOrnamentDivider
import com.example.ui.theme.DeenTheme
import com.example.ui.viewmodel.DeenViewModel
import com.example.ui.viewmodel.Screen
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class HomeReminderItem(
    val key: String,
    val badge: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val action: () -> Unit
)

@Composable
fun HomeScreen(
    viewModel: DeenViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = DeenTheme.colors
    val locale = LocalLocale.current.platformLocale

    val themeMode by viewModel.themeMode.collectAsState()
    val lastReadState by viewModel.lastReadSurah.collectAsState()
    val bookmarkedAyahs by viewModel.bookmarkedAyahs.collectAsState()
    val hijriOffset by viewModel.hijriDayOffset.collectAsState()
    val dismissedReminderKey by viewModel.dismissedHomeReminderKey.collectAsState()
    val duas = viewModel.duas.value
    val duaCounts by viewModel.duaCounts.collectAsState()

    val verse = viewModel.todayVerse
    val isVerseBookmarked = remember(bookmarkedAyahs, verse) {
        bookmarkedAyahs.any {
            it.surahNumber == verse.surahNumber && it.ayahNumber == verse.ayahNumber
        }
    }

    val hijri = remember(hijriOffset) { IslamicDateHelper.getTodayHijri(dayOffset = hijriOffset) }
    val gregorian = remember(locale) { IslamicDateHelper.getFormattedGregorian(locale) }
    val weekDays = remember { IslamicDateHelper.getCurrentWeek() }

    val homeReminder = remember(duas, duaCounts, dismissedReminderKey) {
        val cal = Calendar.getInstance()
        val dayKey = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        val isFriday = cal.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
        val hour = cal.get(Calendar.HOUR_OF_DAY)

        val candidate = when {
            isFriday -> HomeReminderItem(
                key = "${dayKey}_kahf",
                badge = "JUMU'AH REMINDER",
                title = "Recite Surah Al-Kahf",
                subtitle = "Today is Friday · tap to begin Surah 18",
                icon = Icons.Outlined.MenuBook,
                action = { viewModel.openSurah(18, 1) }
            )
            hour in 4..11 -> {
                val morningDuas = duas.filter { it.category.equals("morning", ignoreCase = true) }
                val done = morningDuas.isNotEmpty() &&
                    morningDuas.all { (duaCounts[it.id] ?: 0) >= it.repeatTarget.coerceAtLeast(1) }
                if (!done) HomeReminderItem(
                    key = "${dayKey}_morning",
                    badge = "DAILY ADHKAR",
                    title = "Morning Remembrance",
                    subtitle = "Start your morning with quiet Adhkar",
                    icon = Icons.Outlined.WbSunny,
                    action = { viewModel.openDuaCategory("morning", "Morning") }
                ) else null
            }
            hour in 16..21 -> {
                val eveningDuas = duas.filter { it.category.equals("evening", ignoreCase = true) }
                val done = eveningDuas.isNotEmpty() &&
                    eveningDuas.all { (duaCounts[it.id] ?: 0) >= it.repeatTarget.coerceAtLeast(1) }
                if (!done) HomeReminderItem(
                    key = "${dayKey}_evening",
                    badge = "DAILY ADHKAR",
                    title = "Evening Remembrance",
                    subtitle = "Take a calm moment for evening Adhkar",
                    icon = Icons.Outlined.NightsStay,
                    action = { viewModel.openDuaCategory("evening", "Evening") }
                ) else null
            }
            else -> null
        }
        candidate?.takeIf { it.key != dismissedReminderKey }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.groupedBackground)
            .testTag("home_screen_content"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header: Minimal geometric mark + Deen Space on left, Theme switcher pill on right
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_deen_space_logo),
                        contentDescription = "Deen Space",
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Deen Space",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.3).sp
                        ),
                        color = colors.textPrimary
                    )
                }

                ThemeToggleButton(
                    themeMode = themeMode,
                    onClick = { viewModel.cycleThemeMode() }
                )
            }
        }

        // Contextual reminder banner (Friday Surah Al-Kahf or Morning/Evening Adhkar)
        homeReminder?.let { reminder ->
            item(key = "home_contextual_reminder") {
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    HomeReminderBanner(
                        item = reminder,
                        onDismiss = { viewModel.dismissHomeReminderToday(reminder.key) }
                    )
                }
            }
        }

        // Container 1: Continue Reciting (shown only once the user has started reading a Surah)
        lastReadState?.let { continueItem ->
            item(key = "home_continue_reciting") {
                ContinueRecitingCard(
                    item = continueItem,
                    onClick = {
                        viewModel.openSurah(continueItem.surahNumber, continueItem.lastAyah)
                    }
                )
            }
        }

        // Container 2: Islamic Calendar (Hijri + Gregorian + Sunday-Saturday strip)
        item {
            IslamicCalendarCard(
                hijri = hijri,
                gregorianDate = gregorian,
                weekDays = weekDays,
                onClick = { viewModel.navigateTo(Screen.IslamicCalendar) }
            )
        }

        // Container 3: Explore (Dua Library, Daily Guidance, 40 Robbana, 99 Names)
        item {
            ExploreCard(
                onDuaLibrary = { viewModel.selectTab(Screen.Duas) },
                onDailyGuidance = { viewModel.navigateTo(Screen.DailyGuidance) },
                onRobbana = { viewModel.openDuaCategory("robbana", "40 Rabbana") },
                onNames = { viewModel.navigateTo(Screen.Names) }
            )
        }

        // Container 4: Verse of the Day
        item {
            VerseOfTheDayCard(
                verse = verse,
                isBookmarked = isVerseBookmarked,
                onCopy = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val text = "${verse.arabic}\n\n${verse.translation}\n— ${verse.reference}"
                    clipboard.setPrimaryClip(ClipData.newPlainText("Verse of the Day", text))
                    Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                },
                onToggleBookmark = {
                    viewModel.toggleAyahBookmark(
                        BookmarkedAyah(
                            surahNumber = verse.surahNumber,
                            surahName = verse.surahName,
                            ayahNumber = verse.ayahNumber,
                            arabicText = verse.arabic,
                            translation = verse.translation
                        )
                    )
                    Toast.makeText(
                        context,
                        if (isVerseBookmarked) "Removed from Saved" else "Saved verse",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                onReadInSurah = {
                    viewModel.openSurah(verse.surahNumber, verse.ayahNumber)
                }
            )
        }
    }
}

@Composable
private fun ThemeToggleButton(
    themeMode: AppThemeMode,
    onClick: () -> Unit
) {
    val colors = DeenTheme.colors
    val icon = when (themeMode) {
        AppThemeMode.LIGHT -> Icons.Outlined.LightMode
        AppThemeMode.SEPIA -> Icons.Outlined.Palette
        AppThemeMode.DARK -> Icons.Outlined.DarkMode
    }
    val nextLabel = when (themeMode) {
        AppThemeMode.LIGHT -> "Sepia"
        AppThemeMode.SEPIA -> "Dark"
        AppThemeMode.DARK -> "Light"
    }

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = colors.card,
        border = if (colors.isSepia) BorderStroke(0.5.dp, colors.hairline.copy(alpha = 0.55f)) else null,
        shadowElevation = 0.dp,
        modifier = Modifier
            .size(48.dp)
            .testTag("home_theme_toggle")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = "Theme: ${themeMode.label}. Tap to switch to $nextLabel",
                tint = colors.accent,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun HomeContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    GroupedContainer(
        cornerRadius = 20.dp,
        modifier = modifier
    ) {
        content()
    }
}

@Composable
private fun IslamicCalendarCard(
    hijri: HijriDateInfo,
    gregorianDate: String,
    weekDays: List<WeekDayItem>,
    onClick: () -> Unit
) {
    val colors = DeenTheme.colors

    HomeContainer(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("islamic_calendar_card")
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ISLAMIC CALENDAR",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.9.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.textSecondary
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open full Islamic calendar",
                    tint = colors.textTertiary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${hijri.day} ${hijri.monthName}",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.textPrimary
                )
                Text(
                    text = "${hijri.year} ${hijri.suffix}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Normal,
                        fontFeatureSettings = "tnum"
                    ),
                    color = colors.textTertiary,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = gregorianDate,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Sunday to Saturday week strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                weekDays.forEach { day ->
                    val bg = if (day.isToday) colors.accent else colors.tonalFill.copy(alpha = 0.45f)
                    val labelColor = if (day.isToday) colors.onAccent.copy(alpha = 0.9f) else colors.textTertiary
                    val numColor = if (day.isToday) colors.onAccent else colors.textPrimary

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(bg)
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = day.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.3.sp
                            ),
                            color = labelColor,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${day.dateNumber}",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = numColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreCard(
    onDuaLibrary: () -> Unit,
    onDailyGuidance: () -> Unit,
    onRobbana: () -> Unit,
    onNames: () -> Unit
) {
    val colors = DeenTheme.colors

    HomeContainer(
        modifier = Modifier.testTag("explore_card")
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "EXPLORE",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 0.9.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = colors.textSecondary
            )

            Spacer(modifier = Modifier.height(12.dp))
            HairlineDivider()
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                ExploreTile(
                    line1 = "Dua",
                    line2 = "Library",
                    drawableRes = R.drawable.ic_dua_hands_outlined,
                    onClick = onDuaLibrary,
                    testTag = "explore_dua_library",
                    modifier = Modifier.weight(1f)
                )
                ExploreTile(
                    line1 = "Daily",
                    line2 = "Guidance",
                    icon = Icons.Outlined.WbTwilight,
                    onClick = onDailyGuidance,
                    testTag = "explore_daily_guidance",
                    modifier = Modifier.weight(1f)
                )
                ExploreTile(
                    line1 = "40",
                    line2 = "Robbana",
                    icon = Icons.AutoMirrored.Outlined.MenuBook,
                    onClick = onRobbana,
                    testTag = "explore_robbana",
                    modifier = Modifier.weight(1f)
                )
                ExploreTile(
                    line1 = "99",
                    line2 = "Names",
                    icon = Icons.Outlined.AutoAwesome,
                    onClick = onNames,
                    testTag = "explore_names",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ExploreTile(
    line1: String,
    line2: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    drawableRes: Int? = null
) {
    val colors = DeenTheme.colors

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.tonalFill),
            contentAlignment = Alignment.Center
        ) {
            if (drawableRes != null) {
                Icon(
                    painter = painterResource(id = drawableRes),
                    contentDescription = "$line1 $line2",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(22.dp)
                )
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = "$line1 $line2",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = line1,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Medium,
                lineHeight = 14.sp
            ),
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
        Text(
            text = line2,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Medium,
                lineHeight = 14.sp
            ),
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
private fun VerseOfTheDayCard(
    verse: DailyVerse,
    isBookmarked: Boolean,
    onCopy: () -> Unit,
    onToggleBookmark: () -> Unit,
    onReadInSurah: () -> Unit
) {
    val colors = DeenTheme.colors

    HomeContainer(
        modifier = Modifier.testTag("verse_of_the_day_card")
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(colors.accentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MenuBook,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "VERSE OF THE DAY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.9.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.accent
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.testTag("copy_verse_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "Copy verse",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier.testTag("bookmark_daily_verse_button")
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark verse",
                            tint = if (isBookmarked) colors.accent else colors.textSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            HairlineDivider(modifier = Modifier.padding(vertical = 8.dp))

            // Centered Arabic calligraphy
            ArabicText(
                text = verse.arabic,
                fontSize = 27.sp,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp, bottom = 10.dp)
            )

            VerseOrnamentDivider(modifier = Modifier.padding(vertical = 8.dp))

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = verse.transliteration,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.5.sp,
                    fontStyle = FontStyle.Italic,
                    lineHeight = 21.sp
                ),
                color = colors.accent,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "\"${verse.translation}\"",
                style = MaterialTheme.typography.bodyLarge.copy(
                    lineHeight = 23.sp
                ),
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
            )

            Spacer(modifier = Modifier.height(18.dp))
            HairlineDivider()
            Spacer(modifier = Modifier.height(12.dp))

            // Footer: Reference chip + Read in Surah deep-link button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.tonalFill
                ) {
                    Text(
                        text = verse.reference,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }

                Surface(
                    onClick = onReadInSurah,
                    shape = RoundedCornerShape(10.dp),
                    color = colors.accentSoft,
                    modifier = Modifier.testTag("open_daily_verse_surah")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "Read in Surah",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = colors.accent
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeReminderBanner(
    item: HomeReminderItem,
    onDismiss: () -> Unit
) {
    val colors = DeenTheme.colors
    GroupedContainer(
        cornerRadius = 18.dp,
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .testTag("home_reminder_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = item.action)
                .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.accentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.badge,
                    tint = colors.accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.badge,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp
                    ),
                    color = colors.accent,
                    maxLines = 1
                )
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("home_reminder_dismiss")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss reminder",
                    tint = colors.textTertiary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

