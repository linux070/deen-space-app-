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
}
