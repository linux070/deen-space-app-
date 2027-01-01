package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.audio.QuranReciter
import com.example.data.model.BookmarkedAyah
import com.example.data.model.LastReadSurah
import com.example.data.model.TasbihPreset
import com.example.ui.theme.AppFontFamily
import com.example.ui.theme.ArabicLineSpacing
import com.example.ui.theme.ArabicScriptFont
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AppThemeMode(val label: String) {
    LIGHT("Light"),
    SEPIA("Sepia"),
    DARK("Dark")
}

class UserPreferencesRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("deen_space_prefs", Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(getStoredTheme())
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    private val _appFontFamily = MutableStateFlow(getStoredFontFamily())
    val appFontFamily: StateFlow<AppFontFamily> = _appFontFamily.asStateFlow()

    private val _arabicScriptFont = MutableStateFlow(getStoredArabicScriptFont())
    val arabicScriptFont: StateFlow<ArabicScriptFont> = _arabicScriptFont.asStateFlow()

    private val _arabicLineSpacing = MutableStateFlow(getStoredArabicLineSpacing())
    val arabicLineSpacing: StateFlow<ArabicLineSpacing> = _arabicLineSpacing.asStateFlow()

    private val _arabicFontSize = MutableStateFlow(prefs.getFloat("arabic_font_size", 26f))
    val arabicFontSize: StateFlow<Float> = _arabicFontSize.asStateFlow()

    private val _translationFontSize = MutableStateFlow(prefs.getFloat("translation_font_size", 15f))
    val translationFontSize: StateFlow<Float> = _translationFontSize.asStateFlow()

    private val _showTransliteration = MutableStateFlow(prefs.getBoolean("show_transliteration", true))
    val showTransliteration: StateFlow<Boolean> = _showTransliteration.asStateFlow()

    private val _showTranslation = MutableStateFlow(prefs.getBoolean("show_translation", true))
    val showTranslation: StateFlow<Boolean> = _showTranslation.asStateFlow()

    private val _hapticFeedback = MutableStateFlow(prefs.getBoolean("haptic_feedback", true))
    val hapticFeedback: StateFlow<Boolean> = _hapticFeedback.asStateFlow()

    private val _favoriteDuaIds = MutableStateFlow(getStoredFavoriteDuas())
    val favoriteDuaIds: StateFlow<Set<String>> = _favoriteDuaIds.asStateFlow()

    private val _bookmarkedAyahs = MutableStateFlow(getStoredBookmarkedAyahs())
    val bookmarkedAyahs: StateFlow<List<BookmarkedAyah>> = _bookmarkedAyahs.asStateFlow()

    private val _completedAdhkarToday = MutableStateFlow(getStoredCompletedAdhkar())
    val completedAdhkarToday: StateFlow<Set<String>> = _completedAdhkarToday.asStateFlow()

    private val _duaCounts = MutableStateFlow(getStoredDuaCounts())
    val duaCounts: StateFlow<Map<String, Int>> = _duaCounts.asStateFlow()

    private val _lastReadSurah = MutableStateFlow(getStoredLastReadSurah())
    val lastReadSurah: StateFlow<LastReadSurah?> = _lastReadSurah.asStateFlow()

    private val _customTasbihPresets = MutableStateFlow(getStoredCustomTasbihPresets())
    val customTasbihPresets: StateFlow<List<TasbihPreset>> = _customTasbihPresets.asStateFlow()

    private val _preferDuaPager = MutableStateFlow(prefs.getBoolean("prefer_dua_pager", true))
    val preferDuaPager: StateFlow<Boolean> = _preferDuaPager.asStateFlow()

    private val _preferQuranMushafMode = MutableStateFlow(prefs.getBoolean("prefer_quran_mushaf_mode", false))
    val preferQuranMushafMode: StateFlow<Boolean> = _preferQuranMushafMode.asStateFlow()

    private val _keepScreenOn = MutableStateFlow(prefs.getBoolean("keep_screen_on", true))
    val keepScreenOn: StateFlow<Boolean> = _keepScreenOn.asStateFlow()

    private val _autoTrackReading = MutableStateFlow(prefs.getBoolean("auto_track_reading", true))
    val autoTrackReading: StateFlow<Boolean> = _autoTrackReading.asStateFlow()

    private val _hijriDayOffset = MutableStateFlow(prefs.getInt("hijri_day_offset", 0).coerceIn(-2, 2))
    val hijriDayOffset: StateFlow<Int> = _hijriDayOffset.asStateFlow()

    private val _selectedReciter = MutableStateFlow(
        QuranReciter.fromId(prefs.getString("selected_reciter_id", QuranReciter.ABDUL_BASIT.id))
    )
    val selectedReciter: StateFlow<QuranReciter> = _selectedReciter.asStateFlow()

    private val _hasCompletedOnboarding = MutableStateFlow(
        prefs.getBoolean("has_completed_onboarding", false)
    )
    val hasCompletedOnboarding: StateFlow<Boolean> = _hasCompletedOnboarding.asStateFlow()

    private val _dismissedUpdateTag = MutableStateFlow(
        prefs.getString("dismissed_update_tag", null)
    )
    val dismissedUpdateTag: StateFlow<String?> = _dismissedUpdateTag.asStateFlow()

    private val _autoCheckUpdates = MutableStateFlow(prefs.getBoolean("auto_check_updates", true))
    val autoCheckUpdates: StateFlow<Boolean> = _autoCheckUpdates.asStateFlow()

    private val _wifiOnlyUpdates = MutableStateFlow(prefs.getBoolean("wifi_only_updates", false))
    val wifiOnlyUpdates: StateFlow<Boolean> = _wifiOnlyUpdates.asStateFlow()

    private val _namesGridView = MutableStateFlow(prefs.getBoolean("names_grid_view", true))
    val namesGridView: StateFlow<Boolean> = _namesGridView.asStateFlow()

    private val _latestReleaseNotes = MutableStateFlow(prefs.getString("latest_release_notes", null))
    val latestReleaseNotes: StateFlow<String?> = _latestReleaseNotes.asStateFlow()

    private val _dismissedHomeReminderKey = MutableStateFlow(
        prefs.getString("dismissed_home_reminder_key", null)
    )
    val dismissedHomeReminderKey: StateFlow<String?> = _dismissedHomeReminderKey.asStateFlow()

    private val _kahfReadDateKey = MutableStateFlow(prefs.getString("kahf_read_date_key", null))
    val kahfReadDateKey: StateFlow<String?> = _kahfReadDateKey.asStateFlow()

    private val _kahfDismissedDateKey = MutableStateFlow(prefs.getString("kahf_dismissed_date_key", null))
    val kahfDismissedDateKey: StateFlow<String?> = _kahfDismissedDateKey.asStateFlow()

    // Local Reminder Preferences
    private val _morningReminderEnabled = MutableStateFlow(prefs.getBoolean("reminder_morning_enabled", false))
    val morningReminderEnabled: StateFlow<Boolean> = _morningReminderEnabled.asStateFlow()
    private val _morningReminderHour = MutableStateFlow(prefs.getInt("reminder_morning_hour", 6).coerceIn(0, 23))
    val morningReminderHour: StateFlow<Int> = _morningReminderHour.asStateFlow()
    private val _morningReminderMinute = MutableStateFlow(prefs.getInt("reminder_morning_minute", 0).coerceIn(0, 59))
    val morningReminderMinute: StateFlow<Int> = _morningReminderMinute.asStateFlow()

    private val _eveningReminderEnabled = MutableStateFlow(prefs.getBoolean("reminder_evening_enabled", false))
    val eveningReminderEnabled: StateFlow<Boolean> = _eveningReminderEnabled.asStateFlow()
    private val _eveningReminderHour = MutableStateFlow(prefs.getInt("reminder_evening_hour", 17).coerceIn(0, 23))
    val eveningReminderHour: StateFlow<Int> = _eveningReminderHour.asStateFlow()
    private val _eveningReminderMinute = MutableStateFlow(prefs.getInt("reminder_evening_minute", 30).coerceIn(0, 59))
    val eveningReminderMinute: StateFlow<Int> = _eveningReminderMinute.asStateFlow()

    private val _kahfReminderEnabled = MutableStateFlow(prefs.getBoolean("reminder_kahf_enabled", true))
    val kahfReminderEnabled: StateFlow<Boolean> = _kahfReminderEnabled.asStateFlow()
    private val _kahfReminderHour = MutableStateFlow(prefs.getInt("reminder_kahf_hour", 9).coerceIn(0, 23))
    val kahfReminderHour: StateFlow<Int> = _kahfReminderHour.asStateFlow()
    private val _kahfReminderMinute = MutableStateFlow(prefs.getInt("reminder_kahf_minute", 0).coerceIn(0, 59))
    val kahfReminderMinute: StateFlow<Int> = _kahfReminderMinute.asStateFlow()

    // Persisted Tasbih State
    fun getTasbihPresetId(): String = prefs.getString("tasbih_preset_id", "subhanallah") ?: "subhanallah"
    fun getTasbihCount(): Int = prefs.getInt("tasbih_count", 0)
    fun getTasbihTarget(): Int = prefs.getInt("tasbih_target", 33)
    fun getTasbihLaps(): Int = prefs.getInt("tasbih_laps", 0)
    fun getTasbihTotal(): Int = prefs.getInt("tasbih_total", 0)

    fun saveTasbihState(presetId: String, count: Int, target: Int, laps: Int, total: Int) {
        prefs.edit()
            .putString("tasbih_preset_id", presetId)
            .putInt("tasbih_count", count)
            .putInt("tasbih_target", target)
            .putInt("tasbih_laps", laps)
            .putInt("tasbih_total", total)
            .apply()
    }

    private fun getStoredTheme(): AppThemeMode {
        val raw = prefs.getString("theme_mode", AppThemeMode.DARK.name) ?: AppThemeMode.DARK.name
        return try {
            AppThemeMode.valueOf(raw)
        } catch (_: Exception) {
            AppThemeMode.DARK
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString("theme_mode", mode.name).commit()
        _themeMode.value = mode
    }

    private fun getStoredFontFamily(): AppFontFamily {
        val raw = prefs.getString("app_font_family", AppFontFamily.PLUS_JAKARTA_SANS.name)
            ?: AppFontFamily.PLUS_JAKARTA_SANS.name
        return try {
            AppFontFamily.valueOf(raw)
        } catch (_: Exception) {
            AppFontFamily.PLUS_JAKARTA_SANS
        }
    }

    fun setAppFontFamily(fontFamily: AppFontFamily) {
        prefs.edit().putString("app_font_family", fontFamily.name).commit()
        _appFontFamily.value = fontFamily
    }

    private fun getStoredArabicScriptFont(): ArabicScriptFont {
        val raw = prefs.getString("arabic_script_font", ArabicScriptFont.AMIRI.name)
            ?: ArabicScriptFont.AMIRI.name
        return try {
            ArabicScriptFont.valueOf(raw)
        } catch (_: Exception) {
            ArabicScriptFont.AMIRI
        }
    }

    fun setArabicScriptFont(font: ArabicScriptFont) {
        prefs.edit().putString("arabic_script_font", font.name).commit()
        _arabicScriptFont.value = font
    }

    private fun getStoredArabicLineSpacing(): ArabicLineSpacing {
        val raw = prefs.getString("arabic_line_spacing", ArabicLineSpacing.NORMAL.name)
            ?: ArabicLineSpacing.NORMAL.name
        return try {
            ArabicLineSpacing.valueOf(raw)
        } catch (_: Exception) {
            ArabicLineSpacing.NORMAL
        }
    }

    fun setArabicLineSpacing(spacing: ArabicLineSpacing) {
        prefs.edit().putString("arabic_line_spacing", spacing.name).commit()
        _arabicLineSpacing.value = spacing
    }

    fun resetReadingPreferences() {
        prefs.edit()
            .putString("arabic_script_font", ArabicScriptFont.AMIRI.name)
            .putString("arabic_line_spacing", ArabicLineSpacing.NORMAL.name)
            .putFloat("arabic_font_size", 26f)
            .putFloat("translation_font_size", 15f)
            .putBoolean("show_transliteration", true)
            .putBoolean("show_translation", true)
            .putBoolean("prefer_quran_mushaf_mode", false)
            .putBoolean("prefer_dua_pager", true)
            .putBoolean("keep_screen_on", true)
            .putBoolean("auto_track_reading", true)
            .commit()
        _arabicScriptFont.value = ArabicScriptFont.AMIRI
        _arabicLineSpacing.value = ArabicLineSpacing.NORMAL
        _arabicFontSize.value = 26f
        _translationFontSize.value = 15f
        _showTransliteration.value = true
        _showTranslation.value = true
        _preferQuranMushafMode.value = false
        _preferDuaPager.value = true
        _keepScreenOn.value = true
        _autoTrackReading.value = true
    }

    fun setArabicFontSize(size: Float) {
        prefs.edit().putFloat("arabic_font_size", size).apply()
        _arabicFontSize.value = size
    }

    fun setTranslationFontSize(size: Float) {
        prefs.edit().putFloat("translation_font_size", size).apply()
        _translationFontSize.value = size
    }

    fun setShowTransliteration(show: Boolean) {
        prefs.edit().putBoolean("show_transliteration", show).apply()
        _showTransliteration.value = show
    }

    fun setShowTranslation(show: Boolean) {
        prefs.edit().putBoolean("show_translation", show).apply()
        _showTranslation.value = show
    }

    fun setHapticFeedback(enabled: Boolean) {
        prefs.edit().putBoolean("haptic_feedback", enabled).apply()
        _hapticFeedback.value = enabled
    }

    private fun getStoredLastReadSurah(): LastReadSurah? {
        val num = prefs.getInt("last_read_num", -1)
        if (num <= 0) return null
        val en = prefs.getString("last_read_en", null) ?: return null
        val ar = prefs.getString("last_read_ar", "") ?: ""
        val count = prefs.getInt("last_read_ayahs", 0)
        val ayah = prefs.getInt("last_read_ayah", 1).coerceAtLeast(1)
        val page = prefs.getInt("last_read_page", 0).coerceAtLeast(0)
        val totalPages = prefs.getInt("last_read_total_pages", 0).coerceAtLeast(0)
        return LastReadSurah(num, en, ar, count, ayah, page, totalPages)
    }

    fun saveLastReadSurah(lastRead: LastReadSurah) {
        prefs.edit()
            .putInt("last_read_num", lastRead.surahNumber)
            .putString("last_read_en", lastRead.englishName)
            .putString("last_read_ar", lastRead.arabicName)
            .putInt("last_read_ayahs", lastRead.numberOfAyahs)
            .putInt("last_read_ayah", lastRead.lastAyah.coerceAtLeast(1))
            .putInt("last_read_page", lastRead.lastPage.coerceAtLeast(0))
            .putInt("last_read_total_pages", lastRead.totalPages.coerceAtLeast(0))
            .commit()
        _lastReadSurah.value = lastRead
    }

    private fun getStoredFavoriteDuas(): Set<String> {
        return prefs.getStringSet("favorite_duas", emptySet())?.toSet() ?: emptySet()
    }

    fun toggleFavoriteDua(id: String) {
        val current = _favoriteDuaIds.value.toMutableSet()
        if (!current.add(id)) {
            current.remove(id)
        }
        prefs.edit().putStringSet("favorite_duas", current).apply()
        _favoriteDuaIds.value = current
    }

    private fun getStoredBookmarkedAyahs(): List<BookmarkedAyah> {
        val jsonStr = prefs.getString("bookmarked_ayahs_json", "[]") ?: "[]"
        val list = mutableListOf<BookmarkedAyah>()
        try {
            val arr = JSONArray(jsonStr)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    BookmarkedAyah(
                        surahNumber = obj.getInt("surahNumber"),
                        surahName = obj.getString("surahName"),
                        ayahNumber = obj.getInt("ayahNumber"),
                        arabicText = obj.getString("arabicText"),
                        translation = obj.getString("translation"),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                    )
                )
            }
        } catch (_: Exception) {
        }
        return list
    }

    fun toggleBookmarkAyah(ayah: BookmarkedAyah) {
        val current = _bookmarkedAyahs.value.toMutableList()
        val index = current.indexOfFirst {
            it.surahNumber == ayah.surahNumber && it.ayahNumber == ayah.ayahNumber
        }
        if (index >= 0) {
            current.removeAt(index)
        } else {
            current.add(0, ayah)
        }
        saveBookmarkedAyahs(current)
        _bookmarkedAyahs.value = current
    }

    private fun saveBookmarkedAyahs(list: List<BookmarkedAyah>) {
        val arr = JSONArray()
        for (item in list) {
            val obj = JSONObject()
            obj.put("surahNumber", item.surahNumber)
            obj.put("surahName", item.surahName)
            obj.put("ayahNumber", item.ayahNumber)
            obj.put("arabicText", item.arabicText)
            obj.put("translation", item.translation)
            obj.put("timestamp", item.timestamp)
            arr.put(obj)
        }
        prefs.edit().putString("bookmarked_ayahs_json", arr.toString()).apply()
    }

    private fun getTodayDateKey(): String {
        return SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
    }

    private fun getStoredCompletedAdhkar(): Set<String> {
        val savedDate = prefs.getString("adhkar_completion_date", "")
        val today = getTodayDateKey()
        if (savedDate != today) {
            prefs.edit()
                .putString("adhkar_completion_date", today)
                .putStringSet("completed_adhkar", emptySet())
                .apply()
            return emptySet()
        }
        return prefs.getStringSet("completed_adhkar", emptySet())?.toSet() ?: emptySet()
    }

    fun toggleAdhkarCompleted(id: String) {
        val today = getTodayDateKey()
        val current = _completedAdhkarToday.value.toMutableSet()
        if (!current.add(id)) {
            current.remove(id)
        }
        prefs.edit()
            .putString("adhkar_completion_date", today)
            .putStringSet("completed_adhkar", current)
            .apply()
        _completedAdhkarToday.value = current
    }

    private fun getStoredDuaCounts(): Map<String, Int> {
        val jsonStr = prefs.getString("dua_counts_json", "{}") ?: "{}"
        val map = mutableMapOf<String, Int>()
        try {
            val obj = JSONObject(jsonStr)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = obj.optInt(key, 0)
                if (value > 0) {
                    map[key] = value
                }
            }
        } catch (_: Exception) {
        }
        return map
    }

    fun setDuaCount(duaId: String, count: Int) {
        if (duaId.isBlank()) return
        val clamped = count.coerceAtLeast(0)
        val current = _duaCounts.value.toMutableMap()
        if (clamped == 0) {
            current.remove(duaId)
        } else {
            current[duaId] = clamped
        }
        val obj = JSONObject()
        current.forEach { (id, value) -> obj.put(id, value) }
        prefs.edit().putString("dua_counts_json", obj.toString()).apply()
        _duaCounts.value = current
    }

    fun setPreferDuaPager(preferPager: Boolean) {
        prefs.edit().putBoolean("prefer_dua_pager", preferPager).commit()
        _preferDuaPager.value = preferPager
    }

    fun setPreferQuranMushafMode(enabled: Boolean) {
        prefs.edit().putBoolean("prefer_quran_mushaf_mode", enabled).commit()
        _preferQuranMushafMode.value = enabled
    }

    fun setKeepScreenOn(enabled: Boolean) {
        prefs.edit().putBoolean("keep_screen_on", enabled).commit()
        _keepScreenOn.value = enabled
    }

    fun setAutoTrackReading(enabled: Boolean) {
        prefs.edit().putBoolean("auto_track_reading", enabled).commit()
        _autoTrackReading.value = enabled
    }

    fun setHijriDayOffset(offset: Int) {
        val clamped = offset.coerceIn(-2, 2)
        prefs.edit().putInt("hijri_day_offset", clamped).commit()
        _hijriDayOffset.value = clamped
    }

    fun setSelectedReciter(reciter: QuranReciter) {
        prefs.edit().putString("selected_reciter_id", reciter.id).commit()
        _selectedReciter.value = reciter
    }

    fun setOnboardingCompleted(completed: Boolean) {
        prefs.edit().putBoolean("has_completed_onboarding", completed).commit()
        _hasCompletedOnboarding.value = completed
    }

    fun setDismissedUpdateTag(tag: String?) {
        val editor = prefs.edit()
        if (tag.isNullOrBlank()) {
            editor.remove("dismissed_update_tag")
        } else {
            editor.putString("dismissed_update_tag", tag)
        }
        editor.commit()
        _dismissedUpdateTag.value = tag?.takeIf { it.isNotBlank() }
    }

    private fun getStoredCustomTasbihPresets(): List<TasbihPreset> {
        val jsonStr = prefs.getString("custom_tasbih_presets_json", "[]") ?: "[]"
        val list = mutableListOf<TasbihPreset>()
        try {
            val arr = JSONArray(jsonStr)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    TasbihPreset(
                        id = obj.getString("id"),
                        arabicLabel = obj.optString("arabicLabel", ""),
                        transliteration = obj.getString("transliteration"),
                        meaning = obj.optString("meaning", ""),
                        defaultTarget = obj.optInt("defaultTarget", 33).coerceAtLeast(1),
                        isCustom = true
                    )
                )
            }
        } catch (_: Exception) {
        }
        return list
    }

    fun addCustomTasbihPreset(preset: TasbihPreset) {
        val current = _customTasbihPresets.value.toMutableList()
        current.add(preset.copy(isCustom = true))
        saveCustomTasbihPresets(current)
        _customTasbihPresets.value = current
    }

    fun deleteCustomTasbihPreset(id: String) {
        val current = _customTasbihPresets.value.filterNot { it.id == id }
        saveCustomTasbihPresets(current)
        _customTasbihPresets.value = current
    }

    private fun saveCustomTasbihPresets(list: List<TasbihPreset>) {
        val arr = JSONArray()
        for (item in list) {
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("arabicLabel", item.arabicLabel)
            obj.put("transliteration", item.transliteration)
            obj.put("meaning", item.meaning)
            obj.put("defaultTarget", item.defaultTarget)
            arr.put(obj)
        }
        prefs.edit().putString("custom_tasbih_presets_json", arr.toString()).commit()
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        prefs.edit().putBoolean("auto_check_updates", enabled).commit()
        _autoCheckUpdates.value = enabled
    }

    fun setWifiOnlyUpdates(enabled: Boolean) {
        prefs.edit().putBoolean("wifi_only_updates", enabled).commit()
        _wifiOnlyUpdates.value = enabled
    }

    fun setNamesGridView(isGrid: Boolean) {
        prefs.edit().putBoolean("names_grid_view", isGrid).commit()
        _namesGridView.value = isGrid
    }

    fun setLatestReleaseNotes(notes: String?) {
        val clean = notes?.takeIf { it.isNotBlank() }
        val editor = prefs.edit()
        if (clean == null) editor.remove("latest_release_notes") else editor.putString("latest_release_notes", clean)
        editor.apply()
        _latestReleaseNotes.value = clean
    }

    fun setDismissedHomeReminderKey(key: String?) {
        val clean = key?.takeIf { it.isNotBlank() }
        val editor = prefs.edit()
        if (clean == null) editor.remove("dismissed_home_reminder_key") else editor.putString("dismissed_home_reminder_key", clean)
        editor.commit()
        _dismissedHomeReminderKey.value = clean
    }

    fun setKahfReadDateKey(dateKey: String?) {
        val clean = dateKey?.takeIf { it.isNotBlank() }
        val editor = prefs.edit()
        if (clean == null) editor.remove("kahf_read_date_key") else editor.putString("kahf_read_date_key", clean)
        editor.commit()
        _kahfReadDateKey.value = clean
    }

    fun setKahfDismissedDateKey(dateKey: String?) {
        val clean = dateKey?.takeIf { it.isNotBlank() }
        val editor = prefs.edit()
        if (clean == null) editor.remove("kahf_dismissed_date_key") else editor.putString("kahf_dismissed_date_key", clean)
        editor.commit()
        _kahfDismissedDateKey.value = clean
    }

    fun setMorningReminder(enabled: Boolean, hour: Int = _morningReminderHour.value, minute: Int = _morningReminderMinute.value) {
        val safeH = hour.coerceIn(0, 23)
        val safeM = minute.coerceIn(0, 59)
        prefs.edit()
            .putBoolean("reminder_morning_enabled", enabled)
            .putInt("reminder_morning_hour", safeH)
            .putInt("reminder_morning_minute", safeM)
            .commit()
        _morningReminderEnabled.value = enabled
        _morningReminderHour.value = safeH
        _morningReminderMinute.value = safeM
    }

    fun setEveningReminder(enabled: Boolean, hour: Int = _eveningReminderHour.value, minute: Int = _eveningReminderMinute.value) {
        val safeH = hour.coerceIn(0, 23)
        val safeM = minute.coerceIn(0, 59)
        prefs.edit()
            .putBoolean("reminder_evening_enabled", enabled)
            .putInt("reminder_evening_hour", safeH)
            .putInt("reminder_evening_minute", safeM)
            .commit()
        _eveningReminderEnabled.value = enabled
        _eveningReminderHour.value = safeH
        _eveningReminderMinute.value = safeM
    }

    fun setKahfReminder(enabled: Boolean, hour: Int = _kahfReminderHour.value, minute: Int = _kahfReminderMinute.value) {
        val safeH = hour.coerceIn(0, 23)
        val safeM = minute.coerceIn(0, 59)
        prefs.edit()
            .putBoolean("reminder_kahf_enabled", enabled)
            .putInt("reminder_kahf_hour", safeH)
            .putInt("reminder_kahf_minute", safeM)
            .commit()
        _kahfReminderEnabled.value = enabled
        _kahfReminderHour.value = safeH
        _kahfReminderMinute.value = safeM
    }

    /** Serializes user-authored data and preferences to a versioned portable JSON snapshot. */
    fun exportBackupJson(): String {
        val root = JSONObject()
        root.put("schemaVersion", 1)
        root.put("app", "Deen Space")
        root.put("exportedAt", System.currentTimeMillis())

        val prefsObj = JSONObject().apply {
            put("themeMode", _themeMode.value.name)
            put("appFontFamily", _appFontFamily.value.name)
            put("arabicScriptFont", _arabicScriptFont.value.name)
            put("arabicLineSpacing", _arabicLineSpacing.value.name)
            put("arabicFontSize", _arabicFontSize.value.toDouble())
            put("translationFontSize", _translationFontSize.value.toDouble())
            put("showTransliteration", _showTransliteration.value)
            put("showTranslation", _showTranslation.value)
            put("hapticFeedback", _hapticFeedback.value)
            put("keepScreenOn", _keepScreenOn.value)
            put("autoTrackReading", _autoTrackReading.value)
            put("hijriDayOffset", _hijriDayOffset.value)
            put("selectedReciterId", _selectedReciter.value.id)
            put("preferDuaPager", _preferDuaPager.value)
            put("preferQuranMushafMode", _preferQuranMushafMode.value)
            put("namesGridView", _namesGridView.value)
            put("autoCheckUpdates", _autoCheckUpdates.value)
            put("wifiOnlyUpdates", _wifiOnlyUpdates.value)
        }
        root.put("preferences", prefsObj)

        val remindersObj = JSONObject().apply {
            put("morningEnabled", _morningReminderEnabled.value)
            put("morningHour", _morningReminderHour.value)
            put("morningMinute", _morningReminderMinute.value)
            put("eveningEnabled", _eveningReminderEnabled.value)
            put("eveningHour", _eveningReminderHour.value)
            put("eveningMinute", _eveningReminderMinute.value)
            put("kahfEnabled", _kahfReminderEnabled.value)
            put("kahfHour", _kahfReminderHour.value)
            put("kahfMinute", _kahfReminderMinute.value)
        }
        root.put("reminders", remindersObj)

        val bookmarksArr = JSONArray()
        _bookmarkedAyahs.value.forEach { item ->
            bookmarksArr.put(JSONObject().apply {
                put("surahNumber", item.surahNumber)
                put("surahName", item.surahName)
                put("ayahNumber", item.ayahNumber)
                put("arabicText", item.arabicText)
                put("translation", item.translation)
                put("timestamp", item.timestamp)
            })
        }
        root.put("bookmarkedAyahs", bookmarksArr)

        val favDuasArr = JSONArray()
        _favoriteDuaIds.value.forEach { favDuasArr.put(it) }
        root.put("favoriteDuaIds", favDuasArr)

        val customTasbihArr = JSONArray()
        _customTasbihPresets.value.forEach { item ->
            customTasbihArr.put(JSONObject().apply {
                put("id", item.id)
                put("arabicLabel", item.arabicLabel)
                put("transliteration", item.transliteration)
                put("meaning", item.meaning)
                put("defaultTarget", item.defaultTarget)
            })
        }
        root.put("customTasbihPresets", customTasbihArr)

        root.put("tasbih", JSONObject().apply {
            put("presetId", getTasbihPresetId())
            put("count", getTasbihCount())
            put("target", getTasbihTarget())
            put("laps", getTasbihLaps())
            put("total", getTasbihTotal())
        })

        _lastReadSurah.value?.let { last ->
            root.put("lastReadSurah", JSONObject().apply {
                put("surahNumber", last.surahNumber)
                put("englishName", last.englishName)
                put("arabicName", last.arabicName)
                put("numberOfAyahs", last.numberOfAyahs)
                put("lastAyah", last.lastAyah)
                put("lastPage", last.lastPage)
                put("totalPages", last.totalPages)
            })
        }

        return root.toString(2)
    }

    /** Validates and restores a previously exported JSON backup snapshot. */
    fun importBackupJson(rawJson: String): Result<String> = runCatching {
        if (rawJson.isBlank() || rawJson.length > 2_000_000) {
            error("Invalid backup file.")
        }
        val root = JSONObject(rawJson)
        val schema = root.optInt("schemaVersion", -1)
        if (schema !in 1..1) {
            error("Unsupported backup format.")
        }

        root.optJSONObject("preferences")?.let { p ->
            p.optString("themeMode").takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { AppThemeMode.valueOf(raw) }.getOrNull()?.let { setThemeMode(it) }
            }
            p.optString("appFontFamily").takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { AppFontFamily.valueOf(raw) }.getOrNull()?.let { setAppFontFamily(it) }
            }
            p.optString("arabicScriptFont").takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { ArabicScriptFont.valueOf(raw) }.getOrNull()?.let { setArabicScriptFont(it) }
            }
            p.optString("arabicLineSpacing").takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { ArabicLineSpacing.valueOf(raw) }.getOrNull()?.let { setArabicLineSpacing(it) }
            }
            if (p.has("arabicFontSize")) setArabicFontSize(p.optDouble("arabicFontSize", 26.0).toFloat().coerceIn(20f, 40f))
            if (p.has("translationFontSize")) setTranslationFontSize(p.optDouble("translationFontSize", 15.0).toFloat().coerceIn(13f, 22f))
            if (p.has("showTransliteration")) setShowTransliteration(p.optBoolean("showTransliteration", true))
            if (p.has("showTranslation")) setShowTranslation(p.optBoolean("showTranslation", true))
            if (p.has("hapticFeedback")) setHapticFeedback(p.optBoolean("hapticFeedback", true))
            if (p.has("keepScreenOn")) setKeepScreenOn(p.optBoolean("keepScreenOn", true))
            if (p.has("autoTrackReading")) setAutoTrackReading(p.optBoolean("autoTrackReading", true))
            if (p.has("hijriDayOffset")) setHijriDayOffset(p.optInt("hijriDayOffset", 0))
            p.optString("selectedReciterId").takeIf { it.isNotBlank() }?.let {
                setSelectedReciter(QuranReciter.fromId(it))
            }
            if (p.has("preferDuaPager")) setPreferDuaPager(p.optBoolean("preferDuaPager", true))
            if (p.has("preferQuranMushafMode")) setPreferQuranMushafMode(p.optBoolean("preferQuranMushafMode", false))
            if (p.has("namesGridView")) setNamesGridView(p.optBoolean("namesGridView", true))
            if (p.has("autoCheckUpdates")) setAutoCheckUpdates(p.optBoolean("autoCheckUpdates", true))
            if (p.has("wifiOnlyUpdates")) setWifiOnlyUpdates(p.optBoolean("wifiOnlyUpdates", false))
        }

        root.optJSONObject("reminders")?.let { r ->
            setMorningReminder(
                enabled = r.optBoolean("morningEnabled", false),
                hour = r.optInt("morningHour", 6),
                minute = r.optInt("morningMinute", 0)
            )
            setEveningReminder(
                enabled = r.optBoolean("eveningEnabled", false),
                hour = r.optInt("eveningHour", 17),
                minute = r.optInt("eveningMinute", 30)
            )
            setKahfReminder(
                enabled = r.optBoolean("kahfEnabled", false),
                hour = r.optInt("kahfHour", 9),
                minute = r.optInt("kahfMinute", 0)
            )
        }

        var restoredBookmarks = 0
        root.optJSONArray("bookmarkedAyahs")?.let { arr ->
            val list = mutableListOf<BookmarkedAyah>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val sNum = obj.optInt("surahNumber", 0)
                val aNum = obj.optInt("ayahNumber", 0)
                if (sNum in 1..114 && aNum >= 1) {
                    list.add(
                        BookmarkedAyah(
                            surahNumber = sNum,
                            surahName = obj.optString("surahName", "Surah $sNum"),
                            ayahNumber = aNum,
                            arabicText = obj.optString("arabicText", ""),
                            translation = obj.optString("translation", ""),
                            timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                        )
                    )
                }
            }
            saveBookmarkedAyahs(list)
            _bookmarkedAyahs.value = list
            restoredBookmarks = list.size
        }

        var restoredDuas = 0
        root.optJSONArray("favoriteDuaIds")?.let { arr ->
            val set = mutableSetOf<String>()
            for (i in 0 until arr.length()) {
                val id = arr.optString(i).trim()
                if (id.isNotEmpty()) set.add(id)
            }
            prefs.edit().putStringSet("favorite_duas", set).apply()
            _favoriteDuaIds.value = set
            restoredDuas = set.size
        }

        root.optJSONArray("customTasbihPresets")?.let { arr ->
            val list = mutableListOf<TasbihPreset>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val trans = obj.optString("transliteration").trim()
                if (id.isNotEmpty() && trans.isNotEmpty()) {
                    list.add(
                        TasbihPreset(
                            id = id,
                            arabicLabel = obj.optString("arabicLabel", ""),
                            transliteration = trans,
                            meaning = obj.optString("meaning", ""),
                            defaultTarget = obj.optInt("defaultTarget", 33).coerceAtLeast(1),
                            isCustom = true
                        )
                    )
                }
            }
            saveCustomTasbihPresets(list)
            _customTasbihPresets.value = list
        }

        root.optJSONObject("tasbih")?.let { t ->
            saveTasbihState(
                presetId = t.optString("presetId", "subhanallah"),
                count = t.optInt("count", 0).coerceAtLeast(0),
                target = t.optInt("target", 33).coerceAtLeast(1),
                laps = t.optInt("laps", 0).coerceAtLeast(0),
                total = t.optInt("total", 0).coerceAtLeast(0)
            )
        }

        root.optJSONObject("lastReadSurah")?.let { l ->
            val sNum = l.optInt("surahNumber", 0)
            val en = l.optString("englishName", "")
            if (sNum in 1..114 && en.isNotBlank()) {
                saveLastReadSurah(
                    LastReadSurah(
                        surahNumber = sNum,
                        englishName = en,
                        arabicName = l.optString("arabicName", ""),
                        numberOfAyahs = l.optInt("numberOfAyahs", 0),
                        lastAyah = l.optInt("lastAyah", 1).coerceAtLeast(1),
                        lastPage = l.optInt("lastPage", 0).coerceAtLeast(0),
                        totalPages = l.optInt("totalPages", 0).coerceAtLeast(0)
                    )
                )
            }
        }

        "Restored $restoredBookmarks verses & $restoredDuas saved duas"
    }
}
