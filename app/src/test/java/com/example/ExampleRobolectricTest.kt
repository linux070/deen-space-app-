package com.example

import android.content.Context
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.DeenDataRepository
import com.example.data.util.IslamicDateHelper
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ExampleRobolectricTest {

    @get:Rule(order = 0)
    val clearPrefsRule = object : ExternalResource() {
        override fun before() {
            // Reset ViewModelProvider.AndroidViewModelFactory's static singleton so each
            // Robolectric test binds AndroidViewModel to that test's Application & SharedPreferences.
            runCatching {
                val factoryClass = androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory::class.java
                listOf("_instance", "sInstance").forEach { name ->
                    runCatching {
                        val field = factoryClass.getDeclaredField(name)
                        field.isAccessible = true
                        field.set(null, null)
                    }
                }
            }
            ApplicationProvider.getApplicationContext<Context>()
                .getSharedPreferences("deen_space_prefs", Context.MODE_PRIVATE)
                .edit()
                .clear()
                .putBoolean("has_completed_onboarding", true)
                .commit()
        }
    }

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Deen Space", appName)
    }

    @Test
    fun `load bundled surahs and duas`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = DeenDataRepository(context)

        val surahs = repo.getSurahs()
        assertFalse("Surahs should not be empty", surahs.isEmpty())
        assertEquals(114, surahs.size)

        val duas = repo.getDuas()
        assertFalse("Duas should not be empty", duas.isEmpty())
        assertTrue("Expected 100+ duas", duas.size >= 100)

        val names = repo.getNamesOfAllah()
        assertEquals(99, names.size)
        assertEquals(24, repo.dailyVerses.size)
    }

    @Test
    fun `islamic calendar returns valid hijri and sun to sat week`() {
        val hijri = IslamicDateHelper.getTodayHijri()
        assertTrue("Expected day in 1..30, got ${hijri.day}", hijri.day in 1..30)
        assertTrue("Expected month name, got ${hijri.monthName}", hijri.monthName.isNotBlank())
        assertTrue("Expected year > 1400, got ${hijri.year}", hijri.year > 1400)

        val week = IslamicDateHelper.getCurrentWeek()
        assertEquals(7, week.size)
        assertEquals("Sun", week.first().label)
        assertEquals("Sat", week.last().label)
        assertEquals(1, week.count { it.isToday })
    }

    @Test
    fun `quran audio player builds valid primary and fallback urls for all reciters`() {
        assertEquals(
            "https://everyayah.com/data/Abdul_Basit_Murattal_128kbps/008001.mp3",
            com.example.audio.QuranAudioPlayer.buildVerseAudioUrl(8, 1, com.example.audio.QuranReciter.ABDUL_BASIT)
        )
        assertEquals(
            "https://everyayah.com/data/Alafasy_128kbps/002255.mp3",
            com.example.audio.QuranAudioPlayer.buildVerseAudioUrl(2, 255, com.example.audio.QuranReciter.ALAFASY)
        )
        assertEquals(
            "https://cdn.islamic.network/quran/audio/64/ar.abdulbasitmurattal/1161.mp3",
            com.example.audio.QuranAudioPlayer.buildFallbackAudioUrl(1161, com.example.audio.QuranReciter.ABDUL_BASIT)
        )
        assertEquals(
            com.example.audio.QuranReciter.HUSARY,
            com.example.audio.QuranReciter.fromId("husary")
        )
        assertEquals(
            "https://cdn.islamic.network/quran/audio-surah/128/ar.alafasy/114.mp3",
            com.example.audio.SurahAudioPlayer.buildPrimarySurahUrl(114, com.example.audio.QuranReciter.ALAFASY)
        )
        assertEquals(
            "https://download.quranicaudio.com/quran/mishari_rashid_al_3afaasee/114.mp3",
            com.example.audio.SurahAudioPlayer.buildFallbackSurahUrl(114, com.example.audio.QuranReciter.ALAFASY)
        )
        assertTrue(com.example.audio.QuranReciter.entries.size >= 9)
        assertEquals(
            "https://everyayah.com/data/Abdurrahmaan_As-Sudais_192kbps/001001.mp3",
            com.example.audio.QuranAudioPlayer.buildVerseAudioUrl(1, 1, com.example.audio.QuranReciter.SUDAIS)
        )
        assertEquals(
            "https://cdn.islamic.network/quran/audio-surah/128/ar.mahermuaiqly/36.mp3",
            com.example.audio.SurahAudioPlayer.buildPrimarySurahUrl(36, com.example.audio.QuranReciter.MUAIQLY)
        )
    }

    @Test
    fun `splash home containers theme toggle and verse link work cleanly`() {
        composeRule.waitForIdle()
        // Dismiss welcome splash immediately
        composeRule.onNodeWithTag("welcome_splash_screen").assertExists().performClick()
        composeRule.waitForIdle()

        // Verify fresh install hides Continue Reciting and starts with Islamic Calendar
        composeRule.onNodeWithTag("home_screen_content").assertExists()
        composeRule.onNodeWithTag("continue_reciting_card").assertDoesNotExist()
        composeRule.onNodeWithTag("islamic_calendar_card").assertExists()
        composeRule.onNodeWithTag("home_screen_content")
            .performScrollToNode(hasTestTag("explore_card"))
        composeRule.onNodeWithTag("explore_card").assertExists()
        composeRule.onNodeWithTag("home_screen_content")
            .performScrollToNode(hasTestTag("verse_of_the_day_card"))
        composeRule.onNodeWithTag("verse_of_the_day_card").assertExists()
        composeRule.onNodeWithTag("verse_ornament_divider").assertExists()

        // Scroll back to top and cycle all 3 themes
        composeRule.onNodeWithTag("home_screen_content")
            .performScrollToNode(hasTestTag("home_theme_toggle"))
        composeRule.onNodeWithTag("home_theme_toggle").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_theme_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_theme_toggle").performClick()
        composeRule.waitForIdle()

        // Open Daily Guidance Hub from Explore tile and toggle a routine
        composeRule.onNodeWithTag("home_screen_content")
            .performScrollToNode(hasTestTag("explore_daily_guidance"))
        composeRule.onNodeWithTag("explore_daily_guidance").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("daily_guidance_screen").assertExists()
        composeRule.onNodeWithTag("daily_guidance_list")
            .performScrollToNode(hasTestTag("daily_routine_check_morning"))
        composeRule.onNodeWithTag("daily_routine_check_morning", useUnmergedTree = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("top_bar_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_screen_content").assertExists()

        // Click "Read in Surah" and confirm SurahReader opens
        composeRule.onNodeWithTag("home_screen_content")
            .performScrollToNode(hasTestTag("open_daily_verse_surah"))
        composeRule.onNodeWithTag("open_daily_verse_surah").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("surah_reader_screen").assertExists()
    }

    @Test
    fun `settings displays all 5 curated fonts and persists selection`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("welcome_splash_screen").assertExists().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_screen_content").assertExists()

        composeRule.onNodeWithTag("font_dropdown_trigger").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("font_dropdown_menu").assertExists()

        val fonts = listOf(
            "plus_jakarta_sans",
            "inter",
            "lora",
            "outfit",
            "jetbrains_mono"
        )
        fonts.forEach { key ->
            composeRule.onNodeWithTag("font_option_$key").assertExists()
        }

        composeRule.onNodeWithTag("font_option_lora")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("font_dropdown_menu").assertDoesNotExist()

        // Verify Script & Line spacing compact dropdowns in Settings
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("arabic_font_dropdown_trigger"))
        composeRule.onNodeWithTag("arabic_font_dropdown_trigger").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("arabic_font_dropdown_menu").assertExists()
        composeRule.onNodeWithTag("arabic_font_option_scheherazade").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_line_spacing_trigger"))
        composeRule.onNodeWithTag("settings_line_spacing_trigger").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_line_spacing_menu").assertExists()
        composeRule.onNodeWithTag("settings_line_spacing_option_relaxed").performClick()
        composeRule.waitForIdle()

        val prefsContext = ApplicationProvider.getApplicationContext<Context>()
        val repo = com.example.data.repository.UserPreferencesRepository(prefsContext)
        repo.setAppFontFamily(com.example.ui.theme.AppFontFamily.LORA)
        repo.setArabicScriptFont(com.example.ui.theme.ArabicScriptFont.SCHEHERAZADE)
        repo.setArabicLineSpacing(com.example.ui.theme.ArabicLineSpacing.RELAXED)
        val reloaded = com.example.data.repository.UserPreferencesRepository(prefsContext)
        assertEquals(com.example.ui.theme.AppFontFamily.LORA, reloaded.appFontFamily.value)
        assertEquals(com.example.ui.theme.ArabicScriptFont.SCHEHERAZADE, reloaded.arabicScriptFont.value)
        assertEquals(com.example.ui.theme.ArabicLineSpacing.RELAXED, reloaded.arabicLineSpacing.value)

        reloaded.resetReadingPreferences()
        assertEquals(com.example.ui.theme.ArabicScriptFont.AMIRI, reloaded.arabicScriptFont.value)
        assertEquals(com.example.ui.theme.ArabicLineSpacing.NORMAL, reloaded.arabicLineSpacing.value)
    }

    @Test
    fun `home calendar card and settings shortcut open full offline calendar`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("welcome_splash_screen").assertExists().performClick()
        composeRule.waitForIdle()

        // Tap Home Islamic Calendar card -> opens full swipeable calendar
        composeRule.onNodeWithTag("islamic_calendar_card").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("islamic_calendar_screen").assertExists()
        composeRule.onNodeWithTag("calendar_month_pager").assertExists().performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calendar_next_month").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calendar_prev_month").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("top_bar_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_screen_content").assertExists()

        // Settings swatch cards + Library Calendar row
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme_option_0").assertExists()
        composeRule.onNodeWithTag("theme_option_1").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme_option_2").assertExists().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_mushaf_mode_switch").assertDoesNotExist()
        composeRule.onNodeWithTag("settings_dua_pager_switch").assertDoesNotExist()
        composeRule.onNodeWithTag("haptic_feedback_switch").assertDoesNotExist()
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_auto_track_switch"))
        composeRule.onNodeWithTag("settings_auto_track_switch").assertExists()
        composeRule.onNodeWithTag("settings_keep_screen_on_switch").assertExists()

        // Verify explicit Reciter selector and Offline audio management sheet
        composeRule.onNodeWithTag("settings_haptic_switch").assertDoesNotExist()
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_reciter_trigger"))
        composeRule.onNodeWithTag("settings_reciter_trigger").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_reciter_menu").assertExists()
        composeRule.onNodeWithTag("settings_reciter_option_husary").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_audio_compact_row"))
        composeRule.onNodeWithTag("settings_audio_compact_row").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_audio_sheet").assertExists()
        composeRule.onNodeWithTag("settings_player_row").assertExists()
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_hijri_offset_row"))
        composeRule.onNodeWithTag("hijri_offset_plus").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hijri_offset_value").assertTextEquals("+1 d")
        composeRule.onNodeWithTag("hijri_offset_minus").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hijri_offset_value").assertTextEquals("Auto")

        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_version_value"))
        composeRule.onNodeWithTag("settings_version_value", useUnmergedTree = true)
            .assertTextEquals(BuildConfig.VERSION_NAME)
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_check_updates_row"))
        composeRule.onNodeWithTag("settings_check_updates_row").assertExists()

        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_calendar_row"))
        composeRule.onNodeWithTag("settings_calendar_row").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("islamic_calendar_screen").assertExists()
    }

    @Test
    fun `tasbih target sheet reset button and custom dhikr persistence work`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("welcome_splash_screen").assertExists().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_tasbih").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tasbih_screen_content").assertExists()
        composeRule.onNodeWithTag("tasbih_haptic_toggle").assertDoesNotExist()
        composeRule.onNodeWithTag("tasbih_reset_action").assertExists()
        composeRule.onNodeWithTag("tasbih_target_label", useUnmergedTree = true).assertExists()

        // Verify top-right DropdownMenu has Create custom dhikr & Haptic feedback (no Zikr list)
        composeRule.onNodeWithTag("tasbih_more_menu").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tasbih_more_dropdown").assertExists()
        composeRule.onNodeWithTag("tasbih_all_presets_menu_item").assertDoesNotExist()
        composeRule.onNodeWithTag("tasbih_haptic_menu_item").assertExists().performClick()
        composeRule.waitForIdle()
        // Re-toggle via menu to restore default enabled state
        composeRule.onNodeWithTag("tasbih_more_menu").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tasbih_haptic_menu_item").performClick()
        composeRule.waitForIdle()
        // Use the "All" chip to open Zikr list sheet
        composeRule.onNodeWithTag("tasbih_all_presets_chip").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tasbih_preset_picker_sheet").assertExists()
        composeRule.onNodeWithTag("tasbih_sheet_preset_subhanallah").performClick()
        composeRule.waitForIdle()

        // Open modern rounded Target sheet & pick quick chip 99
        composeRule.onNodeWithTag("tasbih_target_action").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tasbih_target_sheet").assertExists()
        composeRule.onNodeWithTag("tasbih_quick_target_99").performClick()
        composeRule.onNodeWithTag("tasbih_target_save_button").performClick()
        composeRule.waitForIdle()

        // Verify custom dhikr repository persistence directly
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val repo = com.example.data.repository.UserPreferencesRepository(ctx)
        val custom = com.example.data.model.TasbihPreset(
            id = "custom_test_1",
            arabicLabel = "الْحَمْدُ لِلَّهِ",
            transliteration = "My Gratitude",
            meaning = "Personal remembrance",
            defaultTarget = 50,
            isCustom = true
        )
        repo.addCustomTasbihPreset(custom)
        val reloaded = com.example.data.repository.UserPreferencesRepository(ctx)
        assertTrue(reloaded.customTasbihPresets.value.any { it.id == "custom_test_1" })
        repo.deleteCustomTasbihPreset("custom_test_1")
        assertFalse(repo.customTasbihPresets.value.any { it.id == "custom_test_1" })
    }

    @Test
    fun `dua category defaults to swipeable pager and toggles to list view`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("welcome_splash_screen").assertExists().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_duas").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("duas_daily_guidance_card").assertExists()
        composeRule.onNodeWithTag("duas_time_guidance_row").assertExists()
        composeRule.onNodeWithTag("duas_explore_daily_guidance").assertDoesNotExist()

        composeRule.onNodeWithTag("duas_category_list")
            .performScrollToNode(hasTestTag("duas_explore_names"))
        composeRule.onNodeWithTag("duas_explore_names").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("names_screen_content").assertExists()
        composeRule.onNodeWithTag("name_card_1").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("names_detail_pager").assertExists()
        composeRule.onNodeWithTag("names_detail_counter", useUnmergedTree = true).assertTextEquals("1 / 99")
        composeRule.onNodeWithTag("names_detail_pager").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("names_detail_counter", useUnmergedTree = true).assertTextEquals("2 / 99")
        composeRule.onNodeWithTag("names_detail_prev").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("names_detail_counter", useUnmergedTree = true).assertTextEquals("1 / 99")
        composeRule.onNodeWithTag("names_detail_copy").assertExists()
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("top_bar_back_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("duas_category_list")
            .performScrollToNode(hasTestTag("dua_cat_after-salah"))
        composeRule.onNodeWithTag("dua_cat_after-salah").assertExists().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dua_category_screen").assertExists()
        composeRule.onNodeWithTag("dua_pager_view").assertExists()
        composeRule.onNodeWithTag("dua_card_reference_salah-1").assertExists()
        composeRule.onNodeWithTag("dua_bottom_bar").assertExists()
        composeRule.onNodeWithTag("dua_bottom_hint").assertExists()
        composeRule.onNodeWithTag("dua_pager_prev").assertDoesNotExist()
        composeRule.onNodeWithTag("dua_pager_next").assertDoesNotExist()

        // First after-salah dua (salah-1, repeat 3) shows Mini Tasbih & supports tap-anywhere counting
        composeRule.onNodeWithTag("pager_counter_button_salah-1").assertExists()
        composeRule.onNodeWithTag("pager_tap_surface_salah-1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pager_counter_reset_salah-1").assertExists()
        composeRule.onNodeWithTag("pager_tap_surface_salah-1").performClick()
        composeRule.onNodeWithTag("pager_tap_surface_salah-1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("3 / 3").assertExists()
        composeRule.onNodeWithText("Repeat 3×").assertExists()
        composeRule.onNodeWithText("Completed", substring = true).assertDoesNotExist()

        // Swipe horizontal pager
        composeRule.onNodeWithTag("dua_horizontal_pager").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dua_view_mode_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dua_list_view").assertExists()
        composeRule.onNodeWithTag("counter_reset_salah-1").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("0 / 3").assertExists()

        // Verify Reading sheet opens inside Dua reader without Script & Line spacing dropdowns
        composeRule.onNodeWithTag("dua_reader_settings_button").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reader_typography_sheet").assertExists()
        composeRule.onNodeWithTag("reader_script_dropdown_trigger").assertDoesNotExist()
        composeRule.onNodeWithTag("reader_line_spacing_dropdown_trigger").assertDoesNotExist()
    }

    @Test
    fun `quran selector opens surah with bismillah banner and mushaf mode toggle`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("welcome_splash_screen").assertExists().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_quran").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quran_screen_content").assertExists()
        composeRule.onNodeWithTag("quran_filter_pager").assertExists()
        composeRule.onNodeWithTag("quran_filter_pager").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quran_filter_pager").performTouchInput { swipeRight() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("quran_continue_pill").assertDoesNotExist()
        composeRule.onNodeWithTag("quran_surah_list_all")
            .performScrollToNode(hasTestTag("surah_card_2"))
        composeRule.onNodeWithTag("surah_card_2").assertExists().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("surah_reader_screen").assertExists()
        composeRule.onNodeWithTag("bismillah_banner").assertExists()
        composeRule.onNodeWithTag("surah_verses_view").assertExists()
        composeRule.onNodeWithTag("reader_settings_button").assertDoesNotExist()
        composeRule.onNodeWithTag("surah_verses_view")
            .performScrollToNode(hasTestTag("ayah_1_mark"))
        composeRule.onNodeWithTag("ayah_1_audio").assertExists()
        composeRule.onNodeWithTag("ayah_1_mark").assertExists().performClick()
        composeRule.waitForIdle()

        // Verify top-bar Surah dropdown switcher opens as Surah List & jumps cleanly
        composeRule.onNodeWithTag("reader_surah_dropdown_trigger").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reader_surah_picker_sheet").assertExists()
        composeRule.onNodeWithText("Surah List").assertExists()
        composeRule.onNodeWithTag("switcher_surah_1").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("surah_reader_screen").assertExists()

        // Verify top-bar Play button exists and reciter moved into 3-dot Reading sheet
        composeRule.onNodeWithTag("reader_play_page_button").assertExists()
        composeRule.onNodeWithTag("reader_reciter_button").assertDoesNotExist()

        // Open streamlined 3-dot Reading sheet with Reading Tip, Reciter dropdown & Reading style
        composeRule.onNodeWithTag("reader_more_menu").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reader_typography_sheet").assertExists()
        composeRule.onNodeWithTag("reader_tracking_tip").assertExists()
        composeRule.onNodeWithTag("reader_reciter_button").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reader_reciter_dropdown").assertExists()
        composeRule.onNodeWithTag("reciter_option_abdul_basit").assertExists()
        composeRule.onNodeWithTag("reciter_option_alafasy").assertExists()
        composeRule.onNodeWithTag("reciter_option_husary").assertExists()
        composeRule.onNodeWithTag("reciter_option_minshawi").assertExists()
        composeRule.onNodeWithTag("reciter_option_sudais").performScrollTo().assertExists()
        composeRule.onNodeWithTag("reciter_option_alafasy").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reader_reciter_dropdown").assertDoesNotExist()
        composeRule.onNodeWithTag("reader_script_dropdown_trigger").assertDoesNotExist()
        composeRule.onNodeWithTag("reader_line_spacing_dropdown_trigger").assertDoesNotExist()
        composeRule.onNodeWithTag("reader_style_1").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("surah_mushaf_view").assertExists()
        composeRule.onNodeWithTag("mushaf_page_frame").assertExists()
        composeRule.onNodeWithTag("reader_play_page_button").assertExists()
        composeRule.onNodeWithTag("end_of_surah_card").assertDoesNotExist()
        composeRule.onNodeWithTag("resumed_place_banner").assertDoesNotExist()
        composeRule.onNodeWithTag("mushaf_continuous_text").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mushaf_verse_peek").assertExists()
        composeRule.onNodeWithTag("mushaf_mark_place_button").assertDoesNotExist()
        composeRule.onNodeWithTag("mushaf_audio_button").assertExists()
        composeRule.onNodeWithText("AbdulBasit").assertDoesNotExist()
        composeRule.onNodeWithTag("mushaf_peek_bookmark").assertExists()
        composeRule.onNodeWithTag("mushaf_peek_copy").assertExists()
        composeRule.onNodeWithTag("mushaf_peek_share").assertExists()
        composeRule.onNodeWithTag("mushaf_peek_close").performClick()
        composeRule.waitForIdle()

        // Switch back via Reading style inside sheet so shared Robolectric prefs stay in Verse-by-Verse default
        composeRule.onNodeWithTag("reader_style_0").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("surah_verses_view").assertExists()
    }

    @Test
    fun `quran tab groups read and recitation sub-tabs with offline bundle and reciter picker`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("welcome_splash_screen").assertExists().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_player").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_quran").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quran_hub_tab_0").assertExists()
        composeRule.onNodeWithTag("quran_hub_tab_1").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("player_screen_content").assertExists()
        composeRule.onNodeWithTag("player_offline_card").assertExists()
        composeRule.onNodeWithText("Offline").assertExists()
        composeRule.onNodeWithTag("player_download_all_button").assertExists()
        composeRule.onNodeWithTag("player_filter_all").assertExists()
        composeRule.onNodeWithTag("player_filter_offline").assertExists()
        composeRule.onNodeWithTag("player_surah_1").assertExists()
        assertEquals(1, composeRule.onAllNodes(hasTestTag("quran_hub_tab_0")).fetchSemanticsNodes().size)

        // Verify reciter dropdown on Recitation sub-tab top bar
        composeRule.onNodeWithTag("player_reciter_button").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("player_reciter_dropdown").assertExists()
        composeRule.onNodeWithTag("player_reciter_option_minshawi").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("player_reciter_dropdown").assertDoesNotExist()
    }

    @Test
    fun `onboarding flow walks through theme reading layout and reciter then enters home`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        composeRule.activityRule.scenario.onActivity { activity ->
            androidx.lifecycle.ViewModelProvider(activity)[com.example.ui.viewmodel.DeenViewModel::class.java]
                .replayOnboarding()
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("welcome_splash_screen").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("onboarding_screen").assertExists()
        composeRule.onNodeWithTag("onboarding_skip_button").assertExists()

        // Step 1: pick Sepia theme
        composeRule.onNodeWithTag("onboarding_theme_sepia")
            .assertExists()
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.activityRule.scenario.onActivity { activity ->
            val vm = androidx.lifecycle.ViewModelProvider(activity)[com.example.ui.viewmodel.DeenViewModel::class.java]
            assertEquals("Expected SEPIA immediately after tap", com.example.data.repository.AppThemeMode.SEPIA, vm.themeMode.value)
        }
        composeRule.onNodeWithTag("onboarding_continue_button").performClick()
        composeRule.waitForIdle()

        // Step 2: pick Qur'an mode layout
        composeRule.onNodeWithTag("onboarding_style_mushaf")
            .assertExists()
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("onboarding_continue_button").performClick()
        composeRule.waitForIdle()

        // Step 3: pick Mishary Alafasy reciter and finish
        composeRule.onNodeWithTag("onboarding_reciter_alafasy").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("onboarding_continue_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_screen_content").assertExists()

        val prefs = com.example.data.repository.UserPreferencesRepository(ctx)
        assertTrue(prefs.hasCompletedOnboarding.value)
        assertEquals(com.example.data.repository.AppThemeMode.SEPIA, prefs.themeMode.value)
        assertTrue(prefs.preferQuranMushafMode.value)
        assertEquals(com.example.audio.QuranReciter.ALAFASY, prefs.selectedReciter.value)
    }

    @Test
    fun `settings live wireframe opens four slides toggles blueprint and exits cleanly`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("welcome_splash_screen").assertExists().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.activityRule.scenario.onActivity { activity ->
            androidx.lifecycle.ViewModelProvider(activity)[com.example.ui.viewmodel.DeenViewModel::class.java]
                .navigateTo(com.example.ui.viewmodel.Screen.WireframeSlides)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("wireframe_slides_screen").assertExists()
        composeRule.onNodeWithTag("wireframe_slide_counter").assertTextEquals("Store walkthrough · 1 / 4")
        composeRule.onNodeWithTag("wireframe_slide_0").assertExists()

        // Toggle Wireframe blueprint mode and back to Preview
        composeRule.onNodeWithTag("wireframe_mode_blueprint").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wireframe_mode_preview").performClick()
        composeRule.waitForIdle()

        // Advance through slides with Next button
        composeRule.onNodeWithTag("wireframe_next_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wireframe_slide_counter").assertTextEquals("Store walkthrough · 2 / 4")
        composeRule.onNodeWithTag("wireframe_next_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wireframe_next_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wireframe_slide_counter").assertTextEquals("Store walkthrough · 4 / 4")

        // Enter & exit fullscreen mode
        composeRule.onNodeWithTag("wireframe_fullscreen_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wireframe_exit_fullscreen").assertExists().performClick()
        composeRule.waitForIdle()

        // Return to Settings
        composeRule.onNodeWithTag("top_bar_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_screen_content").assertExists()
    }

    @Test
    fun `mini player expands to full now playing screen and opens surah queue`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("welcome_splash_screen").assertExists().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_quran").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quran_hub_tab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("player_surah_1").assertExists().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("player_now_playing_bar").assertExists()
        composeRule.onNodeWithTag("player_mini_status_label", useUnmergedTree = true)
            .assertTextEquals("Streaming")

        // Tap mini player title/status area to open full Apple Music / Spotify-style player
        composeRule.onNodeWithTag("player_mini_status_label", useUnmergedTree = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("full_player_screen").assertExists()
        composeRule.onNodeWithTag("full_player_surah_title").assertTextEquals("1. Al-Faatiha")
        composeRule.onNodeWithTag("full_player_seekbar").assertExists()

        // Open 3-dot / list Surah queue sheet
        composeRule.onNodeWithTag("full_player_queue_button").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("full_player_queue_sheet").assertExists()
        composeRule.onNodeWithTag("queue_filter_all").assertExists()
        composeRule.onNodeWithTag("queue_filter_offline").assertExists()
        composeRule.onNodeWithTag("queue_surah_1").assertExists()

        // Dismiss queue sheet then minimize full player
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("full_player_close_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("player_screen_content").assertExists()
    }

    @Test
    fun `github updater compares versions and cleans release notes`() {
        assertTrue(com.example.data.update.GitHubUpdateManager.isNewerVersion("v18.0", "17.0"))
        assertTrue(com.example.data.update.GitHubUpdateManager.isNewerVersion("v17.10", "17.2"))
        assertTrue(com.example.data.update.GitHubUpdateManager.isNewerVersion("17.0.1", "17.0"))
        assertFalse(com.example.data.update.GitHubUpdateManager.isNewerVersion("v17.0", "17.0"))
        assertFalse(com.example.data.update.GitHubUpdateManager.isNewerVersion("v16.9", "17.0"))

        val raw = """
            ## Deen Space v18.0
            Smoother reader animations and faster audio buffering.
            ### Verification
            - **File:** `Deen-Space-v18.0.apk`
            - **SHA-256:** `abc123`
        """.trimIndent()
        val cleaned = com.example.data.update.GitHubUpdateManager.cleanReleaseNotes(raw)
        assertTrue(cleaned.contains("Smoother reader animations"))
        assertFalse(cleaned.contains("SHA-256"))

        // Trusted GitHub HTTPS URL validation
        assertTrue(
            com.example.data.update.GitHubUpdateManager.isTrustedGitHubHttpsUrl(
                "https://github.com/linux070/deen-space-app-/releases/download/v18.0/Deen-Space-v18.0.apk"
            )
        )
        assertTrue(
            com.example.data.update.GitHubUpdateManager.isTrustedGitHubHttpsUrl(
                "https://objects.githubusercontent.com/github-production-release-asset/12345"
            )
        )
        assertFalse(
            com.example.data.update.GitHubUpdateManager.isTrustedGitHubHttpsUrl(
                "http://github.com/linux070/deen-space-app-/releases/latest"
            )
        )
        assertFalse(
            com.example.data.update.GitHubUpdateManager.isTrustedGitHubHttpsUrl(
                "https://evil-example.com/Deen-Space-v18.0.apk"
            )
        )
        assertFalse(
            com.example.data.update.GitHubUpdateManager.isTrustedGitHubHttpsUrl(
                "javascript:alert(1)"
            )
        )

        // SHA-256 extraction from release notes
        val sampleHash = "a".repeat(64)
        val notesWithHash = "### Verification\n- **SHA-256:** `$sampleHash`"
        assertEquals(sampleHash, com.example.data.update.GitHubUpdateManager.extractSha256FromNotes(notesWithHash))

        // Version code extraction and unified v1.10 (versionCode 25) baseline upgrade & forward checks
        val notesWithCode = "### Verification\n- **Version Code:** `25`\n- **SHA-256:** `$sampleHash`"
        assertEquals(25L, com.example.data.update.GitHubUpdateManager.extractVersionCodeFromNotes(notesWithCode))
        assertFalse(cleaned.contains("Version Code"))

        val v110Release = com.example.data.update.GitHubReleaseInfo(
            tagName = "v1.10",
            versionName = "1.10",
            title = "Deen Space v1.10",
            releaseNotes = "",
            htmlUrl = "https://github.com/linux070/deen-space-app-/releases/tag/v1.10",
            apkDownloadUrl = "https://github.com/linux070/deen-space-app-/releases/download/v1.10/Deen-Space-v1.10.apk",
            apkFileName = "Deen-Space-v1.10.apk",
            apkSizeBytes = 100L,
            versionCode = 25L
        )
        assertTrue(
            com.example.data.update.GitHubUpdateManager.isReleaseNewer(
                release = v110Release,
                currentVersionName = "1.17.4",
                currentVersionCode = 24L
            )
        )
        assertFalse(
            com.example.data.update.GitHubUpdateManager.isReleaseNewer(
                release = v110Release,
                currentVersionName = "1.10",
                currentVersionCode = 25L
            )
        )
        assertTrue(
            com.example.data.update.GitHubUpdateManager.isReleaseNewer(
                release = v110Release.copy(tagName = "v1.10.1", versionName = "1.10.1", versionCode = 26L),
                currentVersionName = "1.10",
                currentVersionCode = 25L
            )
        )

        val appContext = ApplicationProvider.getApplicationContext<Context>()
        com.example.data.update.InAppApkInstaller.markPendingRelaunch(appContext)
        assertTrue(com.example.data.update.InAppApkInstaller.consumePendingRelaunch(appContext))
        assertFalse(com.example.data.update.InAppApkInstaller.consumePendingRelaunch(appContext))
    }
}
