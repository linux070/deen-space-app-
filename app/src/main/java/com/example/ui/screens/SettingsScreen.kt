package com.example.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.audio.QuranReciter
import com.example.data.repository.AppThemeMode
import com.example.data.update.AppUpdateState
import com.example.data.update.GitHubUpdateManager
import com.example.ui.components.AppTopBar
import com.example.ui.components.ArabicText
import com.example.ui.components.CleanSlider
import com.example.ui.components.CompactDropdownOption
import com.example.ui.components.CompactDropdownRow
import com.example.ui.components.GroupedContainer
import com.example.ui.components.HairlineDivider
import com.example.ui.components.NativeListRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.TelegramToggleSwitch
import com.example.ui.theme.AppFontFamily
import com.example.ui.theme.ArabicLineSpacing
import com.example.ui.theme.ArabicScriptFont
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
import com.example.ui.viewmodel.Screen
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: DeenViewModel,
    modifier: Modifier = Modifier
) {
    val colors = DeenTheme.colors
    val context = LocalContext.current
    val themeMode by viewModel.themeMode.collectAsState()
    val selectedFont by viewModel.appFontFamily.collectAsState()
    val arabicScriptFont by viewModel.arabicScriptFont.collectAsState()
    val arabicLineSpacing by viewModel.arabicLineSpacing.collectAsState()
    val arabicSize by viewModel.arabicFontSize.collectAsState()
    val translationSize by viewModel.translationFontSize.collectAsState()
    val showTranslation by viewModel.showTranslation.collectAsState()
    val showTransliteration by viewModel.showTransliteration.collectAsState()
    val keepScreenOn by viewModel.keepScreenOn.collectAsState()
    val autoTrackReading by viewModel.autoTrackReading.collectAsState()
    val hijriDayOffset by viewModel.hijriDayOffset.collectAsState()
    val bookmarkedAyahs by viewModel.bookmarkedAyahs.collectAsState()
    val favoriteDuaIds by viewModel.favoriteDuaIds.collectAsState()
    val selectedReciter by viewModel.selectedReciter.collectAsState()
    val downloadedSurahs by viewModel.downloadedSurahs.collectAsState()
    val offlineAudioBytes by viewModel.offlineAudioBytes.collectAsState()
    val reciterStorageBreakdown by viewModel.reciterStorageBreakdown.collectAsState()
    val autoCheckUpdates by viewModel.autoCheckUpdates.collectAsState()
    val wifiOnlyUpdates by viewModel.wifiOnlyUpdates.collectAsState()
    val latestReleaseNotes by viewModel.latestReleaseNotes.collectAsState()
    val latestReleaseTag by viewModel.latestReleaseTag.collectAsState()
    val morningEnabled by viewModel.morningReminderEnabled.collectAsState()
    val morningHour by viewModel.morningReminderHour.collectAsState()
    val morningMinute by viewModel.morningReminderMinute.collectAsState()
    val eveningEnabled by viewModel.eveningReminderEnabled.collectAsState()
    val eveningHour by viewModel.eveningReminderHour.collectAsState()
    val eveningMinute by viewModel.eveningReminderMinute.collectAsState()
    val kahfEnabled by viewModel.kahfReminderEnabled.collectAsState()
    val kahfHour by viewModel.kahfReminderHour.collectAsState()
    val kahfMinute by viewModel.kahfReminderMinute.collectAsState()
    val savedCount = bookmarkedAyahs.size + favoriteDuaIds.size

    var showResetDialog by remember { mutableStateOf(false) }
    var showClearAudioDialog by remember { mutableStateOf(false) }
    var showAudioSheet by remember { mutableStateOf(false) }
    var showUpdatePrefsSheet by remember { mutableStateOf(false) }
    var showWhatsNewDialog by remember { mutableStateOf(false) }
    var pendingClearReciter by remember { mutableStateOf<com.example.audio.ReciterStorageInfo?>(null) }
    var pendingReminderAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val appUpdateState by viewModel.appUpdateState.collectAsState()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingReminderAction
        pendingReminderAction = null
        if (granted) {
            action?.invoke()
        } else {
            Toast.makeText(context, "Notification permission is needed for reminders.", Toast.LENGTH_SHORT).show()
        }
    }

    val runWithNotificationPermission: (() -> Unit) -> Unit = { action ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                action()
            } else {
                pendingReminderAction = action
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            action()
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val json = viewModel.exportBackupJson()
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Could not open destination file.")
        }.onSuccess {
            Toast.makeText(context, "Backup saved", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, "Could not save backup", Toast.LENGTH_SHORT).show()
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val json = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            } ?: error("Could not read file.")
            viewModel.importBackupJson(json).getOrThrow()
        }.onSuccess { summary ->
            Toast.makeText(context, summary, Toast.LENGTH_LONG).show()
        }.onFailure { err ->
            Toast.makeText(context, err.message ?: "Invalid backup file", Toast.LENGTH_LONG).show()
        }
    }

    val isCheckingUpdate = appUpdateState is AppUpdateState.Checking
    val availableUpdateRelease = when (val state = appUpdateState) {
        is AppUpdateState.UpdateAvailable -> state.release
        is AppUpdateState.Downloading -> state.release
        is AppUpdateState.Downloaded -> state.release
        else -> null
    }
    val updateStatusText = when (val state = appUpdateState) {
        is AppUpdateState.Checking -> "Checking for updates..."
        is AppUpdateState.UpToDate -> "You're on the latest update"
        is AppUpdateState.UpdateAvailable -> "New update ready · tap to install"
        is AppUpdateState.Downloading -> "Updating · ${(state.progress * 100f).toInt()}%"
        is AppUpdateState.Downloaded -> "Ready to install"
        is AppUpdateState.Error -> state.message
        AppUpdateState.Idle -> "Tap to check for updates"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.groupedBackground)
            .testTag("settings_screen_content")
    ) {
        AppTopBar(
            title = "Settings",
            largeTitle = true,
            containerColor = colors.groupedBackground
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("settings_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Appearance: Theme segmented switch + compact Telegram-style Font dropdown
            item {
                Column {
                    SectionHeader(text = "Appearance")
                    GroupedContainer {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp)
                        ) {
                            ThemePreviewSwatchRow(
                                selectedMode = themeMode,
                                onSelect = { mode -> viewModel.setThemeMode(mode) }
                            )
                        }

                        HairlineDivider(startIndent = 16.dp)

                        CompactDropdownRow(
                            label = "Font",
                            selectedText = selectedFont.displayName,
                            selectedTextFontFamily = selectedFont.fontFamily,
                            options = AppFontFamily.entries.map { font ->
                                CompactDropdownOption(
                                    value = font,
                                    title = font.displayName,
                                    subtitle = font.styleTag,
                                    titleFontFamily = font.fontFamily,
                                    testTag = "font_option_${font.name.lowercase()}"
                                )
                            },
                            selectedValue = selectedFont,
                            onSelect = { font -> viewModel.setAppFontFamily(font) },
                            contentDescription = "Select font",
                            menuWidth = 248.dp,
                            triggerTestTag = "font_dropdown_trigger",
                            menuTestTag = "font_dropdown_menu",
                            selectedIconTagProvider = { font -> "font_selected_${font.name.lowercase()}" }
                        )
                    }
                }
            }

            // Reading & Typography preview + sliders
            item {
                Column {
                    SectionHeader(text = "Reading")
                    GroupedContainer {
                        // Quiet live reading preview
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 18.dp)
                        ) {
                            ArabicText(
                                text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ",
                                fontSize = arabicSize.sp,
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center
                            )
                            if (showTranslation) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "In the name of Allah, the Entirely Merciful, the Especially Merciful.",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = translationSize.sp,
                                        lineHeight = (translationSize * 1.48f).sp
                                    ),
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        HairlineDivider(startIndent = 16.dp)

                        // 1. Arabic text size slider
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Arabic text size",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "${arabicSize.toInt()}",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = colors.textSecondary
                                )
                            }
                            CleanSlider(
                                value = arabicSize,
                                onValueChange = { viewModel.setArabicFontSize(it) },
                                valueRange = 20f..40f,
                                modifier = Modifier.testTag("arabic_size_slider")
                            )
                        }

                        HairlineDivider(startIndent = 16.dp)

                        // 2. Translation text size slider
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Translation text size",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "${translationSize.toInt()}",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = colors.textSecondary
                                )
                            }
                            CleanSlider(
                                value = translationSize,
                                onValueChange = { viewModel.setTranslationFontSize(it) },
                                valueRange = 13f..22f,
                                modifier = Modifier.testTag("translation_size_slider")
                            )
                        }

                        HairlineDivider(startIndent = 16.dp)

                        // 3. Script selector
                        CompactDropdownRow(
                            label = "Script",
                            selectedText = arabicScriptFont.displayName,
                            options = ArabicScriptFont.entries.map { script ->
                                CompactDropdownOption(
                                    value = script,
                                    title = script.displayName,
                                    subtitle = script.styleTag,
                                    trailingPreview = script.sampleArabic,
                                    trailingPreviewFont = script.fontFamily,
                                    testTag = "arabic_font_option_${script.name.lowercase()}"
                                )
                            },
                            selectedValue = arabicScriptFont,
                            onSelect = { script -> viewModel.setArabicScriptFont(script) },
                            contentDescription = "Select script",
                            menuWidth = 256.dp,
                            triggerTestTag = "arabic_font_dropdown_trigger",
                            menuTestTag = "arabic_font_dropdown_menu"
                        )

                        HairlineDivider(startIndent = 16.dp)

                        // 4. Line spacing selector
                        CompactDropdownRow(
                            label = "Line spacing",
                            selectedText = arabicLineSpacing.label,
                            options = ArabicLineSpacing.entries.map { spacing ->
                                CompactDropdownOption(
                                    value = spacing,
                                    title = spacing.label,
                                    subtitle = spacing.styleTag,
                                    testTag = "settings_line_spacing_option_${spacing.name.lowercase()}"
                                )
                            },
                            selectedValue = arabicLineSpacing,
                            onSelect = { spacing -> viewModel.setArabicLineSpacing(spacing) },
                            contentDescription = "Select line spacing",
                            menuWidth = 220.dp,
                            triggerTestTag = "settings_line_spacing_trigger",
                            menuTestTag = "settings_line_spacing_menu"
                        )

                        HairlineDivider(startIndent = 16.dp)

                        SettingToggleRow(
                            title = "Show translation",
                            checked = showTranslation,
                            onCheckedChange = { viewModel.setShowTranslation(it) },
                            testTag = "toggle_translation"
                        )

                        HairlineDivider(startIndent = 16.dp)

                        SettingToggleRow(
                            title = "Show transliteration",
                            checked = showTransliteration,
                            onCheckedChange = { viewModel.setShowTransliteration(it) },
                            testTag = "toggle_transliteration"
                        )

                        HairlineDivider(startIndent = 16.dp)

                        SettingToggleRow(
                            title = "Auto-save reading position",
                            subtitle = "Remember your latest verse as you read",
                            checked = autoTrackReading,
                            onCheckedChange = { viewModel.setAutoTrackReading(it) },
                            testTag = "settings_auto_track_switch"
                        )

                        HairlineDivider(startIndent = 16.dp)

                        SettingToggleRow(
                            title = "Keep screen on",
                            subtitle = "Stay awake in Quran, Duas & Tasbih",
                            checked = keepScreenOn,
                            onCheckedChange = { viewModel.setKeepScreenOn(it) },
                            testTag = "settings_keep_screen_on_switch"
                        )

                        HairlineDivider(startIndent = 16.dp)

                        NativeListRow(
                            title = "Reset reading defaults",
                            subtitle = "Restore font sizes, script & display toggles",
                            leadingIcon = Icons.Outlined.RestartAlt,
                            leadingTint = colors.textSecondary,
                            showChevron = false,
                            onClick = { showResetDialog = true },
                            testTag = "settings_reset_reading_row"
                        )
                    }
                }
            }

            // Local Daily & Friday Reminders (immediately after Reading)
            item {
                Column {
                    SectionHeader(text = "Reminders")
                    GroupedContainer {
                        ReminderScheduleRow(
                            title = "Morning Adhkar",
                            subtitle = "Daily at ${formatReminderTime(morningHour, morningMinute)}",
                            checked = morningEnabled,
                            onToggle = { enabled ->
                                if (enabled) {
                                    runWithNotificationPermission { viewModel.setMorningReminder(true) }
                                } else {
                                    viewModel.setMorningReminder(false)
                                }
                            },
                            onPickTime = {
                                TimePickerDialog(
                                    context,
                                    { _, h, m -> viewModel.setMorningReminder(morningEnabled, h, m) },
                                    morningHour,
                                    morningMinute,
                                    false
                                ).show()
                            },
                            testTag = "settings_reminder_morning"
                        )
                        HairlineDivider(startIndent = 16.dp)
                        ReminderScheduleRow(
                            title = "Evening Adhkar",
                            subtitle = "Daily at ${formatReminderTime(eveningHour, eveningMinute)}",
                            checked = eveningEnabled,
                            onToggle = { enabled ->
                                if (enabled) {
                                    runWithNotificationPermission { viewModel.setEveningReminder(true) }
                                } else {
                                    viewModel.setEveningReminder(false)
                                }
                            },
                            onPickTime = {
                                TimePickerDialog(
                                    context,
                                    { _, h, m -> viewModel.setEveningReminder(eveningEnabled, h, m) },
                                    eveningHour,
                                    eveningMinute,
                                    false
                                ).show()
                            },
                            testTag = "settings_reminder_evening"
                        )
                        HairlineDivider(startIndent = 16.dp)
                        ReminderScheduleRow(
                            title = "Friday · Surah Al-Kahf",
                            subtitle = "Every Friday at ${formatReminderTime(kahfHour, kahfMinute)}",
                            checked = kahfEnabled,
                            onToggle = { enabled ->
                                if (enabled) {
                                    runWithNotificationPermission { viewModel.setKahfReminder(true) }
                                } else {
                                    viewModel.setKahfReminder(false)
                                }
                            },
                            onPickTime = {
                                TimePickerDialog(
                                    context,
                                    { _, h, m -> viewModel.setKahfReminder(kahfEnabled, h, m) },
                                    kahfHour,
                                    kahfMinute,
                                    false
                                ).show()
                            },
                            testTag = "settings_reminder_kahf"
                        )
                    }
                }
            }

            // Audio & Offline: explicit Reciter selector + Offline audio management row
            item {
                Column {
                    SectionHeader(text = "Audio & Offline")
                    GroupedContainer {
                        CompactDropdownRow(
                            label = "Reciter",
                            selectedText = selectedReciter.displayName,
                            options = QuranReciter.entries.map { reciter ->
                                CompactDropdownOption(
                                    value = reciter,
                                    title = reciter.displayName,
                                    subtitle = reciter.styleLabel,
                                    testTag = "settings_reciter_option_${reciter.id}"
                                )
                            },
                            selectedValue = selectedReciter,
                            onSelect = { reciter -> viewModel.setSelectedReciter(reciter) },
                            contentDescription = "Select reciter",
                            menuWidth = 268.dp,
                            triggerTestTag = "settings_reciter_trigger",
                            menuTestTag = "settings_reciter_menu"
                        )

                        HairlineDivider(startIndent = 16.dp)

                        NativeListRow(
                            title = "Offline audio",
                            subtitle = "${downloadedSurahs.size}/114 Surahs saved · ${formatOfflineSize(offlineAudioBytes)}",
                            leadingIcon = Icons.Outlined.Headphones,
                            leadingTint = colors.accent,
                            trailingText = "Manage",
                            onClick = { showAudioSheet = true },
                            testTag = "settings_audio_compact_row"
                        )
                    }
                }
            }

            // Library / Saved tucked cleanly below Audio & Offline
            item {
                Column {
                    SectionHeader(text = "Library")
                    GroupedContainer {
                        NativeListRow(
                            title = "Calendar",
                            subtitle = "Full Hijri & Gregorian month view",
                            leadingIcon = Icons.Outlined.CalendarMonth,
                            leadingTint = colors.accent,
                            onClick = { viewModel.navigateTo(Screen.IslamicCalendar) },
                            testTag = "settings_calendar_row"
                        )
                        HairlineDivider(startIndent = 62.dp)
                        HijriOffsetStepperRow(
                            offset = hijriDayOffset,
                            onOffsetChange = { viewModel.setHijriDayOffset(it) }
                        )
                        HairlineDivider(startIndent = 62.dp)
                        NativeListRow(
                            title = "Saved",
                            subtitle = if (savedCount == 0) {
                                "Bookmarks and saved duas"
                            } else {
                                "${bookmarkedAyahs.size} verses · ${favoriteDuaIds.size} duas"
                            },
                            leadingIcon = Icons.Outlined.BookmarkBorder,
                            leadingTint = colors.accent,
                            trailingText = if (savedCount > 0) "$savedCount" else null,
                            onClick = { viewModel.navigateTo(Screen.Bookmarks) },
                            testTag = "settings_saved_row"
                        )
                    }
                }
            }

            // Local Backup & Restore via Android Storage Access Framework
            item {
                Column {
                    SectionHeader(text = "Backup & Restore")
                    GroupedContainer {
                        NativeListRow(
                            title = "Back up saved data",
                            subtitle = "Export bookmarks, saved duas & progress",
                            leadingIcon = Icons.Outlined.FileUpload,
                            leadingTint = colors.accent,
                            onClick = { exportBackupLauncher.launch("deen-space-backup.json") },
                            testTag = "settings_backup_export_row"
                        )
                        HairlineDivider(startIndent = 62.dp)
                        NativeListRow(
                            title = "Restore from backup",
                            subtitle = "Import a saved Deen Space backup file",
                            leadingIcon = Icons.Outlined.FileDownload,
                            leadingTint = colors.textSecondary,
                            onClick = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                            testTag = "settings_backup_import_row"
                        )
                    }
                }
            }

            // Minimal About section: strictly Version, Update, and What's New
            item {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader(text = "About")
                        IconButton(
                            onClick = { showUpdatePrefsSheet = true },
                            modifier = Modifier.testTag("settings_update_prefs_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "Update preferences",
                                tint = colors.textTertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    GroupedContainer {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("settings_version_row"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Version",
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textPrimary
                            )
                            Text(
                                text = BuildConfig.VERSION_NAME,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = colors.textSecondary,
                                modifier = Modifier.testTag("settings_version_value")
                            )
                        }

                        HairlineDivider(startIndent = 16.dp)

                        NativeListRow(
                            title = "What's New",
                            subtitle = "Release notes for v${BuildConfig.VERSION_NAME} & latest",
                            leadingIcon = Icons.Outlined.NewReleases,
                            leadingTint = colors.accent,
                            onClick = { showWhatsNewDialog = true },
                            testTag = "settings_whats_new_row"
                        )

                        HairlineDivider(startIndent = 16.dp)

                        NativeListRow(
                            title = if (availableUpdateRelease != null) "Update available" else "Check for updates",
                            subtitle = updateStatusText,
                            leadingIcon = Icons.Outlined.SystemUpdate,
                            leadingTint = colors.accent,
                            trailingContent = when {
                                isCheckingUpdate -> {
                                    {
                                        CircularProgressIndicator(
                                            color = colors.accent,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                availableUpdateRelease != null -> {
                                    {
                                        Surface(
                                            shape = CircleShape,
                                            color = colors.accentSoft,
                                            modifier = Modifier.testTag("settings_update_badge")
                                        ) {
                                            Text(
                                                text = "v${availableUpdateRelease.versionName}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = colors.accent,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                                else -> null
                            },
                            onClick = {
                                if (availableUpdateRelease != null || appUpdateState is AppUpdateState.Downloading) {
                                    viewModel.openUpdateSheet()
                                } else {
                                    viewModel.checkForAppUpdates(userInitiated = true)
                                }
                            },
                            testTag = "settings_check_updates_row"
                        )
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = colors.card,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text("Reset reading defaults?") },
            text = { Text("Script, line spacing, text sizes, and display options will return to their defaults.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.resetReadingPreferences()
                        showResetDialog = false
                    },
                    modifier = Modifier.testTag("settings_reset_confirm")
                ) {
                    Text("Reset", color = colors.accent, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    if (showClearAudioDialog) {
        AlertDialog(
            onDismissRequest = { showClearAudioDialog = false },
            containerColor = colors.card,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text("Clear offline audio?") },
            text = { Text("All downloaded verse and Surah recitations (${formatOfflineSize(offlineAudioBytes)}) will be removed from this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearAllOfflineAudio()
                        showClearAudioDialog = false
                        Toast.makeText(context, "Offline audio cleared", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.testTag("settings_clear_audio_confirm")
                ) {
                    Text("Clear", color = colors.accent, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAudioDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    pendingClearReciter?.let { info ->
        AlertDialog(
            onDismissRequest = { pendingClearReciter = null },
            containerColor = colors.card,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text("Clear ${info.reciter.displayName}?") },
            text = { Text("${formatOfflineSize(info.bytes)} of saved audio for ${info.reciter.displayName} will be removed from this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearReciterOfflineAudio(info.reciter)
                        pendingClearReciter = null
                        Toast.makeText(context, "Cleared ${info.reciter.displayName}", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.testTag("settings_clear_reciter_confirm")
                ) {
                    Text("Clear", color = colors.destructive, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingClearReciter = null }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    if (showAudioSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAudioSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = colors.card,
            contentColor = colors.textPrimary,
            tonalElevation = 0.dp,
            modifier = Modifier.testTag("settings_audio_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Audio & Offline",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary
                )

                GroupedContainer {
                    NativeListRow(
                        title = "Offline Qur'an audio",
                        subtitle = "${downloadedSurahs.size} of 114 Surahs saved · ${formatOfflineSize(offlineAudioBytes)}",
                        leadingIcon = Icons.Outlined.Headphones,
                        leadingTint = colors.accent,
                        onClick = {
                            showAudioSheet = false
                            viewModel.openQuranRecitation()
                        },
                        testTag = "settings_player_row"
                    )

                    reciterStorageBreakdown.forEach { info ->
                        HairlineDivider(startIndent = 62.dp)
                        val subtitleText = if (info.savedSurahs > 0) {
                            "${info.savedSurahs} Surahs · ${formatOfflineSize(info.bytes)}"
                        } else {
                            "Saved verses · ${formatOfflineSize(info.bytes)}"
                        }
                        NativeListRow(
                            title = info.reciter.displayName,
                            subtitle = subtitleText,
                            leadingIcon = Icons.Outlined.DeleteOutline,
                            leadingTint = colors.textSecondary,
                            trailingText = "Clear",
                            showChevron = false,
                            onClick = { pendingClearReciter = info },
                            testTag = "settings_clear_reciter_${info.reciter.id}"
                        )
                    }

                    if (offlineAudioBytes > 0L) {
                        HairlineDivider(startIndent = 62.dp)
                        NativeListRow(
                            title = if (reciterStorageBreakdown.size > 1) "Clear all offline audio" else "Clear offline audio",
                            subtitle = "Free ${formatOfflineSize(offlineAudioBytes)} of downloaded audio",
                            leadingIcon = Icons.Outlined.DeleteOutline,
                            leadingTint = colors.destructive,
                            showChevron = false,
                            onClick = { showClearAudioDialog = true },
                            testTag = "settings_clear_audio_row"
                        )
                    }
                }
            }
        }
    }

    if (showUpdatePrefsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showUpdatePrefsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = colors.card,
            contentColor = colors.textPrimary,
            tonalElevation = 0.dp,
            modifier = Modifier.testTag("settings_update_prefs_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Update preferences",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary
                )
                GroupedContainer {
                    SettingToggleRow(
                        title = "Auto-check for updates",
                        subtitle = "Check quietly when opening the app",
                        checked = autoCheckUpdates,
                        onCheckedChange = { viewModel.setAutoCheckUpdates(it) },
                        testTag = "settings_auto_update_switch"
                    )
                    HairlineDivider(startIndent = 16.dp)
                    SettingToggleRow(
                        title = "Wi-Fi only downloads",
                        subtitle = "Avoid downloading updates on mobile data",
                        checked = wifiOnlyUpdates,
                        onCheckedChange = { viewModel.setWifiOnlyUpdates(it) },
                        testTag = "settings_wifi_only_update_switch"
                    )
                }
            }
        }
    }

    if (showWhatsNewDialog) {
        LaunchedEffect(Unit) {
            viewModel.refreshWhatsNewNotes()
        }
        val notes = listOf(
            "Audio keeps playing in the background and on your lock screen.",
            "Duas cards now have unique artwork with clutter and counters removed.",
            "Tasbih pauses on Completed, with haptics moved to the top menu.",
            "Friday Surah Al-Kahf reminders arrive automatically as phone notifications.",
            "Settings moves Reminders under Reading, with Reciter and Offline audio clearer.",
            "Update pop-up and release notes are shorter and simpler to read."
        )
        val remoteNotes = latestReleaseNotes?.takeIf { it.isNotBlank() }
        val remoteIsStrictlyNewer = remoteNotes != null &&
            !latestReleaseTag.isNullOrBlank() &&
            GitHubUpdateManager.isNewerVersion(latestReleaseTag!!, BuildConfig.VERSION_NAME)

        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showWhatsNewDialog = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.card,
                    border = BorderStroke(
                        0.6.dp,
                        if (colors.isDark) Color.White.copy(alpha = 0.10f) else colors.hairline.copy(alpha = 0.7f)
                    ),
                    shadowElevation = if (colors.isDark) 0.dp else 16.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_whats_new_dialog")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 8.dp, top = 10.dp, bottom = 18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "What's New",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 17.5.sp
                                    ),
                                    color = colors.textPrimary
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = colors.accentSoft
                                ) {
                                    Text(
                                        text = "v${BuildConfig.VERSION_NAME}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = colors.accent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showWhatsNewDialog = false },
                                modifier = Modifier.testTag("settings_whats_new_close")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close",
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 10.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            notes.forEach { line ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 7.dp)
                                            .size(4.5.dp)
                                            .clip(CircleShape)
                                            .background(colors.accent)
                                    )
                                    Text(
                                        text = line,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 13.5.sp,
                                            lineHeight = 19.sp
                                        ),
                                        color = colors.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            if (remoteIsStrictlyNewer && remoteNotes != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                HairlineDivider()
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Update available · v${GitHubUpdateManager.normalizeVersion(latestReleaseTag!!)}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = colors.accent
                                )
                                Text(
                                    text = remoteNotes,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 12.5.sp,
                                        lineHeight = 18.sp
                                    ),
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatReminderTime(hour24: Int, minute: Int): String {
    val amPm = if (hour24 < 12) "AM" else "PM"
    val h12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return String.format(Locale.US, "%d:%02d %s", h12, minute, amPm)
}

@Composable
private fun ReminderScheduleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
    onPickTime: () -> Unit,
    testTag: String
) {
    val colors = DeenTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clickable(onClick = onPickTime)
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (checked) colors.accent else colors.textTertiary
            )
        }
        TelegramToggleSwitch(
            checked = checked,
            onCheckedChange = onToggle,
            testTag = "${testTag}_switch"
        )
    }
}

@Composable
private fun ThemePreviewSwatchRow(
    selectedMode: AppThemeMode,
    onSelect: (AppThemeMode) -> Unit
) {
    val colors = DeenTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AppThemeMode.entries.forEachIndexed { idx, mode ->
            val selected = mode == selectedMode
            val (canvasBg, cardBg, lineColor, accentColor) = when (mode) {
                AppThemeMode.LIGHT -> ThemeSwatchPalette(
                    LightSurface, LightSurfaceRaised, LightTextPrimary.copy(alpha = 0.22f), LightAccent
                )
                AppThemeMode.SEPIA -> ThemeSwatchPalette(
                    SepiaSurface, SepiaSurfaceRaised, SepiaTextPrimary.copy(alpha = 0.24f), SepiaAccent
                )
                AppThemeMode.DARK -> ThemeSwatchPalette(
                    DarkSurface, DarkSurfaceRaised, DarkTextPrimary.copy(alpha = 0.26f), DarkAccent
                )
            }

            val borderColor by animateColorAsState(
                targetValue = if (selected) colors.accent else colors.hairline.copy(alpha = 0.65f),
                animationSpec = tween(durationMillis = 160),
                label = "swatch_border_${mode.name}"
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(mode) }
                    .testTag("theme_option_$idx"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = canvasBg,
                    border = BorderStroke(if (selected) 2.dp else 0.75.dp, borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Mini header dot row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 22.dp, height = 4.dp)
                                        .clip(CircleShape)
                                        .background(lineColor)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(accentColor)
                                )
                            }

                            // Mini grouped card
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(cardBg)
                                    .padding(horizontal = 7.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.SpaceEvenly
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.72f)
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(accentColor.copy(alpha = 0.85f))
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.95f)
                                        .height(3.5.dp)
                                        .clip(CircleShape)
                                        .background(lineColor)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.55f)
                                        .height(3.5.dp)
                                        .clip(CircleShape)
                                        .background(lineColor.copy(alpha = 0.65f))
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(7.dp))

                Text(
                    text = mode.label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = if (selected) colors.accent else colors.textSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

private data class ThemeSwatchPalette(
    val canvas: Color,
    val card: Color,
    val line: Color,
    val accent: Color
)

@Composable
private fun SettingToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    subtitle: String? = null
) {
    val colors = DeenTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary
                )
            }
        }
        TelegramToggleSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            testTag = testTag
        )
    }
}

@Composable
private fun HijriOffsetStepperRow(
    offset: Int,
    onOffsetChange: (Int) -> Unit
) {
    val colors = DeenTheme.colors
    val label = when {
        offset == 0 -> "Auto"
        offset > 0 -> "+$offset d"
        else -> "$offset d"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
            .testTag("settings_hijri_offset_row"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = "Hijri date correction",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary
            )
            Text(
                text = "Adjust moonsighting (-2 to +2 days)",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { if (offset > -2) onOffsetChange(offset - 1) },
                enabled = offset > -2,
                modifier = Modifier.testTag("hijri_offset_minus")
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.tonalFill,
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = "Decrease Hijri day offset",
                            tint = if (offset > -2) colors.textPrimary else colors.textTertiary.copy(alpha = 0.4f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = if (offset == 0) colors.textSecondary else colors.accent,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .width(46.dp)
                    .testTag("hijri_offset_value")
            )

            IconButton(
                onClick = { if (offset < 2) onOffsetChange(offset + 1) },
                enabled = offset < 2,
                modifier = Modifier.testTag("hijri_offset_plus")
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.tonalFill,
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Increase Hijri day offset",
                            tint = if (offset < 2) colors.textPrimary else colors.textTertiary.copy(alpha = 0.4f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
