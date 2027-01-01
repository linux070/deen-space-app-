package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.QuranAudioPlayer
import com.example.audio.QuranReciter
import com.example.audio.ReciterStorageInfo
import com.example.audio.SurahAudioPlayer
import com.example.audio.SurahAudioPlayerHolder
import com.example.audio.SurahPlaybackBridge
import com.example.data.model.AllahName
import com.example.data.model.BookmarkedAyah
import com.example.data.model.DailyVerse
import com.example.data.model.DuaItem
import com.example.data.model.LastReadSurah
import com.example.data.model.SurahDetail
import com.example.data.model.SurahMeta
import com.example.data.model.TasbihPreset
import com.example.BuildConfig
import com.example.data.repository.AppThemeMode
import com.example.data.repository.DeenDataRepository
import com.example.data.repository.UserPreferencesRepository
import com.example.data.update.AppUpdateState
import com.example.data.update.GitHubReleaseInfo
import com.example.data.update.GitHubUpdateManager
import com.example.notifications.ReminderKind
import com.example.notifications.ReminderScheduler
import com.example.ui.theme.AppFontFamily
import com.example.ui.theme.ArabicLineSpacing
import com.example.ui.theme.ArabicScriptFont
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface Screen {
    data object Home : Screen
    data object Quran : Screen
    data object Player : Screen
    data class SurahReader(val surahNumber: Int, val targetAyah: Int = 1) : Screen
    data object Duas : Screen
    data object DailyGuidance : Screen
    data class DuaCategory(val categoryId: String, val title: String, val targetDuaId: String? = null) : Screen
    data object Tasbih : Screen
    data object Names : Screen
    data object Settings : Screen
    data object Bookmarks : Screen
    data object IslamicCalendar : Screen
    data object WireframeSlides : Screen
    data object NowPlaying : Screen
}

class DeenViewModel(application: Application) : AndroidViewModel(application) {
    private val dataRepo = DeenDataRepository(application)
    private val prefsRepo = UserPreferencesRepository(application)
    private val audioPlayer = QuranAudioPlayer(application)
    private val surahAudioPlayer = SurahAudioPlayerHolder.get(application)
    private val updateManager = GitHubUpdateManager(application)

    val playingAyahKey: StateFlow<String?> = audioPlayer.playingAyahKey
    val isAudioBuffering: StateFlow<Boolean> = audioPlayer.isBuffering
    val isAudioPaused: StateFlow<Boolean> = audioPlayer.isPaused
    val audioPlaybackError: StateFlow<String?> = audioPlayer.audioError
    private val _isContinuousRecitation = MutableStateFlow(false)
    val isContinuousRecitation: StateFlow<Boolean> = _isContinuousRecitation.asStateFlow()

    val playingSurahNumber: StateFlow<Int?> = surahAudioPlayer.playingSurahNumber
    val isSurahPlaying: StateFlow<Boolean> = surahAudioPlayer.isPlaying
    val isSurahPreparing: StateFlow<Boolean> = surahAudioPlayer.isPreparing
    val surahPositionMs: StateFlow<Long> = surahAudioPlayer.positionMs
    val surahDurationMs: StateFlow<Long> = surahAudioPlayer.durationMs
    val downloadedSurahs: StateFlow<Set<Int>> = surahAudioPlayer.downloadedSurahs
    val surahDownloadProgress: StateFlow<Map<Int, Float>> = surahAudioPlayer.downloadingProgress
    val isBatchDownloadingSurahs: StateFlow<Boolean> = surahAudioPlayer.isBatchDownloading
    val offlineAudioBytes: StateFlow<Long> = surahAudioPlayer.offlineStorageBytes
    val reciterStorageBreakdown: StateFlow<List<ReciterStorageInfo>> = surahAudioPlayer.reciterStorageBreakdown
    val surahAudioError: StateFlow<String?> = surahAudioPlayer.surahError

    // Backstack navigation
    private val _screenStack = mutableStateListOf<Screen>(Screen.Home)
    val currentScreen: Screen get() = _screenStack.lastOrNull() ?: Screen.Home

    /** Switch bottom navigation root tabs cleanly like a native mobile app. */
    fun selectTab(root: Screen) {
        if (_screenStack.size == 1 && _screenStack.first() == root) return
        _screenStack.clear()
        _screenStack.add(root)
    }

    /** Push a detail/sub-screen on top of the current view. */
    fun navigateTo(screen: Screen) {
        if (_screenStack.lastOrNull() != screen) {
            _screenStack.add(screen)
        }
    }

    fun navigateBack(): Boolean {
        if (_screenStack.size > 1) {
            if (_screenStack.lastOrNull() is Screen.SurahReader) {
                stopRecitation()
            }
            _screenStack.removeAt(_screenStack.size - 1)
            return true
        }
        return false
    }

    // Daily Verse
    val todayVerse: DailyVerse = dataRepo.getTodayVerse()

    // Quran state
    private val _surahs = mutableStateOf<List<SurahMeta>>(emptyList())
    val surahs: State<List<SurahMeta>> = _surahs

    private val _quranSearchQuery = mutableStateOf("")
    val quranSearchQuery: State<String> = _quranSearchQuery

    private val _selectedRevelationFilter = mutableStateOf("all")
    val selectedRevelationFilter: State<String> = _selectedRevelationFilter

    private val _quranHubTabIndex = MutableStateFlow(0)
    val quranHubTabIndex: StateFlow<Int> = _quranHubTabIndex.asStateFlow()

    private val _currentSurahDetail = mutableStateOf<SurahDetail?>(null)
    val currentSurahDetail: State<SurahDetail?> = _currentSurahDetail

    private val _isLoadingSurah = mutableStateOf(false)
    val isLoadingSurah: State<Boolean> = _isLoadingSurah

    // Duas state
    private val _duas = mutableStateOf<List<DuaItem>>(emptyList())
    val duas: State<List<DuaItem>> = _duas

    private val _duaSearchQuery = mutableStateOf("")
    val duaSearchQuery: State<String> = _duaSearchQuery

    // 99 Names state
    private val _namesOfAllah = mutableStateOf<List<AllahName>>(emptyList())
    val namesOfAllah: State<List<AllahName>> = _namesOfAllah

    private val _namesSearchQuery = mutableStateOf("")
    val namesSearchQuery: State<String> = _namesSearchQuery

    // Tasbih persisted state
    val tasbihPresets: List<TasbihPreset> = dataRepo.tasbihPresets
    val customTasbihPresets: StateFlow<List<TasbihPreset>> = prefsRepo.customTasbihPresets
    val allTasbihPresets: StateFlow<List<TasbihPreset>> = prefsRepo.customTasbihPresets
        .map { custom -> dataRepo.tasbihPresets + custom }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = dataRepo.tasbihPresets + prefsRepo.customTasbihPresets.value
        )

    private val initialPreset = (dataRepo.tasbihPresets + prefsRepo.customTasbihPresets.value)
        .find { it.id == prefsRepo.getTasbihPresetId() }
        ?: tasbihPresets.first()

    private val _selectedTasbihPreset = mutableStateOf(initialPreset)
    val selectedTasbihPreset: State<TasbihPreset> = _selectedTasbihPreset

    private val _tasbihCount = mutableIntStateOf(prefsRepo.getTasbihCount())
    val tasbihCount: State<Int> = _tasbihCount

    private val _tasbihTarget = mutableIntStateOf(prefsRepo.getTasbihTarget().coerceAtLeast(1))
    val tasbihTarget: State<Int> = _tasbihTarget

    private val _tasbihLaps = mutableIntStateOf(prefsRepo.getTasbihLaps())
    val tasbihLaps: State<Int> = _tasbihLaps

    private val _tasbihTotal = mutableIntStateOf(prefsRepo.getTasbihTotal())
    val tasbihTotal: State<Int> = _tasbihTotal

    private val _tasbihCompleted = mutableStateOf(
        _tasbihTarget.intValue > 0 && _tasbihCount.intValue >= _tasbihTarget.intValue
    )
    val tasbihCompleted: State<Boolean> = _tasbihCompleted

    // Preferences flows
    val themeMode: StateFlow<AppThemeMode> = prefsRepo.themeMode
    val appFontFamily: StateFlow<AppFontFamily> = prefsRepo.appFontFamily
    val arabicScriptFont: StateFlow<ArabicScriptFont> = prefsRepo.arabicScriptFont
    val arabicLineSpacing: StateFlow<ArabicLineSpacing> = prefsRepo.arabicLineSpacing
    val arabicFontSize: StateFlow<Float> = prefsRepo.arabicFontSize
    val translationFontSize: StateFlow<Float> = prefsRepo.translationFontSize
    val showTransliteration: StateFlow<Boolean> = prefsRepo.showTransliteration
    val showTranslation: StateFlow<Boolean> = prefsRepo.showTranslation
    val hapticFeedback: StateFlow<Boolean> = prefsRepo.hapticFeedback
    val favoriteDuaIds: StateFlow<Set<String>> = prefsRepo.favoriteDuaIds
    val bookmarkedAyahs: StateFlow<List<BookmarkedAyah>> = prefsRepo.bookmarkedAyahs
    val completedAdhkarToday: StateFlow<Set<String>> = prefsRepo.completedAdhkarToday
    val duaCounts: StateFlow<Map<String, Int>> = prefsRepo.duaCounts
    val lastReadSurah: StateFlow<LastReadSurah?> = prefsRepo.lastReadSurah
    val preferDuaPager: StateFlow<Boolean> = prefsRepo.preferDuaPager
    val preferQuranMushafMode: StateFlow<Boolean> = prefsRepo.preferQuranMushafMode
    val keepScreenOn: StateFlow<Boolean> = prefsRepo.keepScreenOn
    val autoTrackReading: StateFlow<Boolean> = prefsRepo.autoTrackReading
    val hijriDayOffset: StateFlow<Int> = prefsRepo.hijriDayOffset
    val selectedReciter: StateFlow<QuranReciter> = prefsRepo.selectedReciter
    val hasCompletedOnboarding: StateFlow<Boolean> = prefsRepo.hasCompletedOnboarding
    val dismissedUpdateTag: StateFlow<String?> = prefsRepo.dismissedUpdateTag
    val autoCheckUpdates: StateFlow<Boolean> = prefsRepo.autoCheckUpdates
    val wifiOnlyUpdates: StateFlow<Boolean> = prefsRepo.wifiOnlyUpdates
    val namesGridView: StateFlow<Boolean> = prefsRepo.namesGridView
    val latestReleaseNotes: StateFlow<String?> = prefsRepo.latestReleaseNotes
    val dismissedHomeReminderKey: StateFlow<String?> = prefsRepo.dismissedHomeReminderKey
    val kahfReadDateKey: StateFlow<String?> = prefsRepo.kahfReadDateKey
    val kahfDismissedDateKey: StateFlow<String?> = prefsRepo.kahfDismissedDateKey
    val morningReminderEnabled: StateFlow<Boolean> = prefsRepo.morningReminderEnabled
    val morningReminderHour: StateFlow<Int> = prefsRepo.morningReminderHour
    val morningReminderMinute: StateFlow<Int> = prefsRepo.morningReminderMinute
    val eveningReminderEnabled: StateFlow<Boolean> = prefsRepo.eveningReminderEnabled
    val eveningReminderHour: StateFlow<Int> = prefsRepo.eveningReminderHour
    val eveningReminderMinute: StateFlow<Int> = prefsRepo.eveningReminderMinute
    val kahfReminderEnabled: StateFlow<Boolean> = prefsRepo.kahfReminderEnabled
    val kahfReminderHour: StateFlow<Int> = prefsRepo.kahfReminderHour
    val kahfReminderMinute: StateFlow<Int> = prefsRepo.kahfReminderMinute

    // In-app GitHub Releases updater state
    private val _appUpdateState = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    val appUpdateState: StateFlow<AppUpdateState> = _appUpdateState.asStateFlow()

    private val _showUpdateSheet = MutableStateFlow(false)
    val showUpdateSheet: StateFlow<Boolean> = _showUpdateSheet.asStateFlow()

    private val _fridayKahfDismissedForSession = MutableStateFlow(false)
    val fridayKahfDismissedForSession: StateFlow<Boolean> = _fridayKahfDismissedForSession.asStateFlow()

    private val _latestReleaseTag = MutableStateFlow<String?>(null)
    val latestReleaseTag: StateFlow<String?> = _latestReleaseTag.asStateFlow()

    private val _isRefreshingReleaseNotes = MutableStateFlow(false)
    val isRefreshingReleaseNotes: StateFlow<Boolean> = _isRefreshingReleaseNotes.asStateFlow()

    private var lastAutoCheckMs = 0L
    private var lastAutoCheckSucceeded = false
    private var autoPromptedTag: String? = null
    private var updateDownloadJob: Job? = null

    init {
        loadInitialData()
        surahAudioPlayer.surahTitleResolver = { number ->
            _surahs.value.firstOrNull { it.number == number }?.englishName ?: "Surah $number"
        }
        SurahPlaybackBridge.onTogglePlayPause = {
            val active = playingSurahNumber.value
            if (active != null) toggleSurahAudio(active)
        }
        SurahPlaybackBridge.onPrevious = {
            val active = playingSurahNumber.value ?: 1
            playSurahAudio((active - 1).coerceAtLeast(1))
        }
        SurahPlaybackBridge.onNext = {
            val active = playingSurahNumber.value ?: 1
            playSurahAudio((active + 1).coerceAtMost(114))
        }
        SurahPlaybackBridge.onSeekTo = { positionMs ->
            surahAudioPlayer.seekTo(positionMs)
        }
        SurahPlaybackBridge.onStop = {
            stopSurahAudio()
        }
        surahAudioPlayer.refreshOfflineInventory(selectedReciter.value)
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            _surahs.value = dataRepo.getSurahs()
            _duas.value = dataRepo.getDuas()
            _namesOfAllah.value = dataRepo.getNamesOfAllah()
        }
    }

    // Quran actions
    fun setQuranSearch(query: String) {
        _quranSearchQuery.value = query
    }

    fun setRevelationFilter(filter: String) {
        _selectedRevelationFilter.value = filter
    }

    fun setQuranHubTabIndex(index: Int) {
        _quranHubTabIndex.value = index.coerceIn(0, 1)
    }

    fun openQuranRecitation() {
        _quranHubTabIndex.value = 1
        selectTab(Screen.Quran)
    }

    fun openSurah(surahNumber: Int, targetAyah: Int = 1, replaceCurrentReader: Boolean = false) {
        if (surahNumber == 18) {
            markKahfOpenedToday()
        }
        val safeAyah = targetAyah.coerceAtLeast(1)
        _isLoadingSurah.value = true
        _currentSurahDetail.value = null
        val targetScreen = Screen.SurahReader(surahNumber, safeAyah)
        if (replaceCurrentReader && _screenStack.lastOrNull() is Screen.SurahReader) {
            _screenStack[_screenStack.size - 1] = targetScreen
        } else {
            navigateTo(targetScreen)
        }
        viewModelScope.launch {
            val detail = dataRepo.getSurahDetail(surahNumber)
            _currentSurahDetail.value = detail
            _isLoadingSurah.value = false
            val shouldAutoSaveOnOpen = autoTrackReading.value && (!preferQuranMushafMode.value || safeAyah > 1)
            if (detail != null && shouldAutoSaveOnOpen) {
                val clampedAyah = safeAyah.coerceIn(1, detail.numberOfAyahs)
                val mushafPage = detail.ayahs.find { it.numberInSurah == clampedAyah }?.page ?: 1
                prefsRepo.saveLastReadSurah(
                    LastReadSurah(
                        surahNumber = detail.number,
                        englishName = detail.englishName,
                        arabicName = detail.name,
                        numberOfAyahs = detail.numberOfAyahs,
                        lastAyah = clampedAyah,
                        lastPage = mushafPage,
                        totalPages = 604
                    )
                )
            }
        }
    }

    fun jumpToSurah(surahNumber: Int, targetAyah: Int = 1) {
        openSurah(surahNumber, targetAyah, replaceCurrentReader = true)
    }

    fun updateLastReadAyah(
        surah: SurahDetail,
        ayahNumber: Int,
        pageNumber: Int = 0,
        totalPages: Int = 604
    ) {
        val clampedAyah = ayahNumber.coerceIn(1, surah.numberOfAyahs)
        val resolvedPage = if (pageNumber > 0) {
            pageNumber
        } else {
            surah.ayahs.find { it.numberInSurah == clampedAyah }?.page ?: 1
        }
        prefsRepo.saveLastReadSurah(
            LastReadSurah(
                surahNumber = surah.number,
                englishName = surah.englishName,
                arabicName = surah.name,
                numberOfAyahs = surah.numberOfAyahs,
                lastAyah = clampedAyah,
                lastPage = resolvedPage,
                totalPages = totalPages.coerceAtLeast(1)
            )
        )
    }

    fun toggleAyahBookmark(ayah: BookmarkedAyah) {
        prefsRepo.toggleBookmarkAyah(ayah)
    }

    private fun resolveGlobalAyahNumber(surahNumber: Int, ayahNumber: Int): Int {
        val detail = _currentSurahDetail.value
        if (detail != null && detail.number == surahNumber) {
            return detail.ayahs.find { it.numberInSurah == ayahNumber }?.number ?: 0
        }
        return 0
    }

    fun toggleVerseRecitation(surahNumber: Int, ayahNumber: Int) {
        val targetKey = QuranAudioPlayer.verseKey(surahNumber, ayahNumber)
        if (playingAyahKey.value == targetKey) {
            audioPlayer.toggleVerse(surahNumber, ayahNumber, selectedReciter.value, resolveGlobalAyahNumber(surahNumber, ayahNumber))
            return
        }
        surahAudioPlayer.stop()
        _isContinuousRecitation.value = false
        val globalAyah = resolveGlobalAyahNumber(surahNumber, ayahNumber)
        audioPlayer.toggleVerse(surahNumber, ayahNumber, selectedReciter.value, globalAyah)
    }

    fun toggleContinuousRecitation(surahNumber: Int, startAyahNumber: Int) {
        if (_isContinuousRecitation.value && playingAyahKey.value != null) {
            when {
                isAudioBuffering.value -> stopRecitation()
                audioPlayer.isPaused.value -> audioPlayer.resume()
                else -> audioPlayer.pause()
            }
            return
        }
        surahAudioPlayer.stop()
        _isContinuousRecitation.value = true
        playVerseContinuous(surahNumber, startAyahNumber, selectedReciter.value)
    }

    private fun playVerseContinuous(surahNumber: Int, ayahNumber: Int, reciter: QuranReciter) {
        val detail = _currentSurahDetail.value
        val totalAyahs = detail?.takeIf { it.number == surahNumber }?.numberOfAyahs ?: 0
        if (totalAyahs <= 0 || ayahNumber !in 1..totalAyahs) {
            stopRecitation()
            return
        }
        val globalAyah = resolveGlobalAyahNumber(surahNumber, ayahNumber)
        audioPlayer.playVerse(
            surahNumber = surahNumber,
            ayahNumber = ayahNumber,
            reciter = reciter,
            globalAyahNumber = globalAyah,
            onCompleted = { finishedSurah, finishedAyah ->
                val nextAyah = finishedAyah + 1
                val latestDetail = _currentSurahDetail.value
                if (_isContinuousRecitation.value &&
                    latestDetail != null &&
                    latestDetail.number == finishedSurah &&
                    nextAyah <= latestDetail.numberOfAyahs
                ) {
                    playVerseContinuous(finishedSurah, nextAyah, selectedReciter.value)
                } else {
                    stopRecitation()
                }
            }
        )
        val nextAyah = ayahNumber + 1
        if (nextAyah <= totalAyahs) {
            val nextGlobal = resolveGlobalAyahNumber(surahNumber, nextAyah)
            audioPlayer.prefetchVerse(surahNumber, nextAyah, reciter, nextGlobal)
        }
    }

    fun setSelectedReciter(reciter: QuranReciter) {
        val currentAyahKey = playingAyahKey.value
        val wasContinuous = _isContinuousRecitation.value
        val currentSurahNum = playingSurahNumber.value
        val wasSurahActive = currentSurahNum != null && (isSurahPlaying.value || isSurahPreparing.value)
        prefsRepo.setSelectedReciter(reciter)
        surahAudioPlayer.refreshOfflineInventory(reciter)
        if (currentAyahKey != null) {
            val parts = currentAyahKey.split(":")
            val surah = parts.getOrNull(0)?.toIntOrNull()
            val ayah = parts.getOrNull(1)?.toIntOrNull()
            if (surah != null && ayah != null) {
                if (wasContinuous) {
                    playVerseContinuous(surah, ayah, reciter)
                } else {
                    val globalAyah = resolveGlobalAyahNumber(surah, ayah)
                    audioPlayer.playVerse(surah, ayah, reciter, globalAyah)
                }
            }
        } else if (wasSurahActive && currentSurahNum != null) {
            surahAudioPlayer.playSurah(currentSurahNum, reciter)
        }
    }

    fun stopRecitation() {
        _isContinuousRecitation.value = false
        audioPlayer.stop()
    }

    fun clearAudioPlaybackError() {
        audioPlayer.clearError()
    }

    // Full-Surah Player actions
    fun toggleSurahAudio(surahNumber: Int) {
        stopRecitation()
        surahAudioPlayer.toggleSurah(surahNumber, selectedReciter.value)
    }

    fun playSurahAudio(surahNumber: Int) {
        stopRecitation()
        surahAudioPlayer.playSurah(surahNumber, selectedReciter.value)
    }

    fun seekSurahAudio(positionMs: Long) {
        surahAudioPlayer.seekTo(positionMs)
    }

    fun stopSurahAudio() {
        surahAudioPlayer.stop()
    }

    fun downloadSurahOffline(surahNumber: Int) {
        surahAudioPlayer.downloadSurahOffline(surahNumber, selectedReciter.value)
    }

    fun downloadAllSurahsOffline() {
        val allNumbers = _surahs.value.map { it.number }.ifEmpty { (1..114).toList() }
        surahAudioPlayer.downloadAllSurahs(allNumbers, selectedReciter.value)
    }

    fun cancelSurahDownload(surahNumber: Int) {
        surahAudioPlayer.cancelSurahDownload(surahNumber, selectedReciter.value)
    }

    fun cancelSurahBatchDownload() {
        surahAudioPlayer.cancelBatchDownload()
    }

    fun deleteOfflineSurah(surahNumber: Int) {
        surahAudioPlayer.deleteOfflineSurah(surahNumber, selectedReciter.value)
    }

    fun clearReciterOfflineAudio(reciter: QuranReciter) {
        surahAudioPlayer.clearReciterOfflineAudio(reciter, selectedReciter.value)
    }

    fun clearAllOfflineAudio() {
        surahAudioPlayer.clearAllOfflineAudio(selectedReciter.value)
    }

    fun clearSurahAudioError() {
        surahAudioPlayer.clearError()
    }

    // Dua actions
    fun setDuaSearch(query: String) {
        _duaSearchQuery.value = query
    }

    fun openDuaCategory(categoryId: String, title: String, targetDuaId: String? = null) {
        navigateTo(Screen.DuaCategory(categoryId, title, targetDuaId))
    }

    fun toggleFavoriteDua(id: String) {
        prefsRepo.toggleFavoriteDua(id)
    }

    fun toggleAdhkarCompleted(id: String) {
        prefsRepo.toggleAdhkarCompleted(id)
    }

    fun setDuaCount(duaId: String, count: Int) {
        prefsRepo.setDuaCount(duaId, count)
    }

    fun setPreferDuaPager(preferPager: Boolean) {
        prefsRepo.setPreferDuaPager(preferPager)
    }

    fun toggleDuaViewMode() {
        prefsRepo.setPreferDuaPager(!preferDuaPager.value)
    }

    fun setPreferQuranMushafMode(enabled: Boolean) {
        prefsRepo.setPreferQuranMushafMode(enabled)
    }

    fun toggleQuranMushafMode() {
        prefsRepo.setPreferQuranMushafMode(!preferQuranMushafMode.value)
    }

    fun setKeepScreenOn(enabled: Boolean) {
        prefsRepo.setKeepScreenOn(enabled)
    }

    fun setAutoTrackReading(enabled: Boolean) {
        prefsRepo.setAutoTrackReading(enabled)
    }

    fun setHijriDayOffset(offset: Int) {
        prefsRepo.setHijriDayOffset(offset)
    }

    // Names actions
    fun setNamesSearch(query: String) {
        _namesSearchQuery.value = query
    }

    // Tasbih actions
    private fun persistTasbih() {
        prefsRepo.saveTasbihState(
            presetId = _selectedTasbihPreset.value.id,
            count = _tasbihCount.intValue,
            target = _tasbihTarget.intValue,
            laps = _tasbihLaps.intValue,
            total = _tasbihTotal.intValue
        )
    }

    fun selectTasbihPreset(preset: TasbihPreset) {
        _selectedTasbihPreset.value = preset
        _tasbihTarget.intValue = preset.defaultTarget
        _tasbihCount.intValue = 0
        _tasbihLaps.intValue = 0
        _tasbihCompleted.value = false
        persistTasbih()
    }

    fun incrementTasbih(): Boolean {
        var reachedTarget = false
        val target = _tasbihTarget.intValue.coerceAtLeast(1)
        if (_tasbihCompleted.value) {
            // User already saw "Completed" on the previous tap — start the next round at 1.
            _tasbihCompleted.value = false
            _tasbihLaps.intValue += 1
            _tasbihCount.intValue = 1
            _tasbihTotal.intValue += 1
            persistTasbih()
            return false
        }
        _tasbihTotal.intValue += 1
        val next = _tasbihCount.intValue + 1
        if (next >= target) {
            _tasbihCount.intValue = target
            _tasbihCompleted.value = true
            reachedTarget = true
        } else {
            _tasbihCount.intValue = next
        }
        persistTasbih()
        return reachedTarget
    }

    fun resetTasbih() {
        _tasbihCount.intValue = 0
        _tasbihLaps.intValue = 0
        _tasbihCompleted.value = false
        persistTasbih()
    }

    fun setCustomTarget(target: Int) {
        _tasbihTarget.intValue = target.coerceAtLeast(1)
        _tasbihCount.intValue = 0
        _tasbihCompleted.value = false
        persistTasbih()
    }

    fun addCustomTasbihPreset(
        transliteration: String,
        arabicLabel: String,
        meaning: String,
        defaultTarget: Int
    ): TasbihPreset? {
        val cleanTitle = transliteration.trim()
        if (cleanTitle.isEmpty()) return null
        val preset = TasbihPreset(
            id = "custom_${System.currentTimeMillis()}",
            arabicLabel = arabicLabel.trim(),
            transliteration = cleanTitle,
            meaning = meaning.trim(),
            defaultTarget = defaultTarget.coerceIn(1, 9999),
            isCustom = true
        )
        prefsRepo.addCustomTasbihPreset(preset)
        selectTasbihPreset(preset)
        return preset
    }

    fun deleteCustomTasbihPreset(id: String) {
        prefsRepo.deleteCustomTasbihPreset(id)
        if (_selectedTasbihPreset.value.id == id) {
            selectTasbihPreset(tasbihPresets.first())
        }
    }

    // Preferences actions
    fun setThemeMode(mode: AppThemeMode) {
        prefsRepo.setThemeMode(mode)
    }

    fun cycleThemeMode() {
        val next = when (themeMode.value) {
            AppThemeMode.LIGHT -> AppThemeMode.SEPIA
            AppThemeMode.SEPIA -> AppThemeMode.DARK
            AppThemeMode.DARK -> AppThemeMode.LIGHT
        }
        setThemeMode(next)
    }

    fun setAppFontFamily(fontFamily: AppFontFamily) {
        prefsRepo.setAppFontFamily(fontFamily)
    }

    fun setArabicScriptFont(font: ArabicScriptFont) {
        prefsRepo.setArabicScriptFont(font)
    }

    fun setArabicLineSpacing(spacing: ArabicLineSpacing) {
        prefsRepo.setArabicLineSpacing(spacing)
    }

    fun resetReadingPreferences() {
        prefsRepo.resetReadingPreferences()
    }

    fun setArabicFontSize(size: Float) {
        prefsRepo.setArabicFontSize(size)
    }

    fun setTranslationFontSize(size: Float) {
        prefsRepo.setTranslationFontSize(size)
    }

    fun setShowTransliteration(show: Boolean) {
        prefsRepo.setShowTransliteration(show)
    }

    fun setShowTranslation(show: Boolean) {
        prefsRepo.setShowTranslation(show)
    }

    fun setHapticFeedback(enabled: Boolean) {
        prefsRepo.setHapticFeedback(enabled)
    }

    fun completeOnboarding() {
        prefsRepo.setOnboardingCompleted(true)
    }

    fun replayOnboarding() {
        prefsRepo.setOnboardingCompleted(false)
    }

    // In-app update actions
    fun autoCheckForUpdatesOnce() {
        autoCheckForUpdatesIfNeeded()
    }

    fun autoCheckForUpdatesIfNeeded() {
        if (!prefsRepo.autoCheckUpdates.value) return
        val now = System.currentTimeMillis()
        val cooldownMs = if (lastAutoCheckSucceeded) 15 * 60 * 1000L else 15 * 1000L
        if (lastAutoCheckMs > 0L && (now - lastAutoCheckMs) < cooldownMs) return
        if (_appUpdateState.value is AppUpdateState.Checking ||
            _appUpdateState.value is AppUpdateState.Downloading ||
            _appUpdateState.value is AppUpdateState.Downloaded
        ) {
            return
        }
        lastAutoCheckMs = now
        checkForAppUpdates(userInitiated = false)
    }

    fun checkForAppUpdates(userInitiated: Boolean = true) {
        if (_appUpdateState.value is AppUpdateState.Checking ||
            _appUpdateState.value is AppUpdateState.Downloading
        ) {
            if (userInitiated) _showUpdateSheet.value = true
            return
        }
        if (userInitiated) {
            _showUpdateSheet.value = true
        }
        _appUpdateState.value = AppUpdateState.Checking(userInitiated = userInitiated)
        viewModelScope.launch {
            val result = updateManager.fetchLatestRelease()
            result.onSuccess { release ->
                lastAutoCheckSucceeded = true
                lastAutoCheckMs = System.currentTimeMillis()
                _latestReleaseTag.value = release.versionName
                prefsRepo.setLatestReleaseNotes(release.releaseNotes)
                val isNewer = GitHubUpdateManager.isReleaseNewer(
                    release = release,
                    currentVersionName = BuildConfig.VERSION_NAME,
                    currentVersionCode = BuildConfig.VERSION_CODE.toLong()
                )
                if (isNewer) {
                    _appUpdateState.value = AppUpdateState.UpdateAvailable(release)
                    val isDismissed = prefsRepo.dismissedUpdateTag.value == release.tagName
                    if (!userInitiated && !isDismissed && autoPromptedTag != release.tagName) {
                        autoPromptedTag = release.tagName
                        _showUpdateSheet.value = true
                    }
                } else {
                    prefsRepo.setDismissedUpdateTag(null)
                    autoPromptedTag = null
                    _appUpdateState.value = AppUpdateState.UpToDate(BuildConfig.VERSION_NAME)
                }
            }.onFailure { err ->
                lastAutoCheckSucceeded = false
                if (userInitiated) {
                    _appUpdateState.value = AppUpdateState.Error(
                        message = err.message ?: "Could not check for updates.",
                        release = null,
                        userInitiated = true
                    )
                } else {
                    _appUpdateState.value = AppUpdateState.Idle
                }
            }
        }
    }

    fun openUpdateSheet() {
        _showUpdateSheet.value = true
    }

    fun closeUpdateSheet() {
        _showUpdateSheet.value = false
    }

    fun dismissUpdateBanner(tagName: String) {
        prefsRepo.setDismissedUpdateTag(tagName)
    }

    fun dismissUpdateForLater(tagName: String) {
        prefsRepo.setDismissedUpdateTag(tagName)
        autoPromptedTag = tagName
        _showUpdateSheet.value = false
    }

    fun getReleasesPageUrl(): String = updateManager.getReleasesPageUrl()

    fun startUpdateDownload(release: GitHubReleaseInfo) {
        if (_appUpdateState.value is AppUpdateState.Downloading) return
        if (prefsRepo.wifiOnlyUpdates.value && !isOnUnmeteredWifi()) {
            _showUpdateSheet.value = true
            _appUpdateState.value = AppUpdateState.Error(
                message = "Wi-Fi only downloads is on. Connect to Wi-Fi or turn it off in Settings.",
                release = release,
                userInitiated = true
            )
            return
        }
        _showUpdateSheet.value = true
        _appUpdateState.value = AppUpdateState.Downloading(
            release = release,
            progress = 0f,
            downloadedBytes = 0L,
            totalBytes = release.apkSizeBytes
        )
        updateDownloadJob?.cancel()
        updateDownloadJob = viewModelScope.launch {
            val result = updateManager.downloadReleaseApk(release) { progress, downloaded, total ->
                _appUpdateState.value = AppUpdateState.Downloading(
                    release = release,
                    progress = progress,
                    downloadedBytes = downloaded,
                    totalBytes = total
                )
            }
            result.onSuccess { file ->
                _appUpdateState.value = AppUpdateState.Downloaded(
                    release = release,
                    apkFile = file
                )
            }.onFailure { err ->
                _appUpdateState.value = AppUpdateState.Error(
                    message = err.message ?: "Could not download the update.",
                    release = release,
                    userInitiated = true
                )
            }
        }
    }

    fun cancelUpdateDownload() {
        val current = _appUpdateState.value
        updateManager.cancelDownload()
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        if (current is AppUpdateState.Downloading) {
            _appUpdateState.value = AppUpdateState.UpdateAvailable(current.release)
        }
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        prefsRepo.setAutoCheckUpdates(enabled)
    }

    fun setWifiOnlyUpdates(enabled: Boolean) {
        prefsRepo.setWifiOnlyUpdates(enabled)
    }

    fun setNamesGridView(isGrid: Boolean) {
        prefsRepo.setNamesGridView(isGrid)
    }

    fun dismissHomeReminderToday(key: String) {
        prefsRepo.setDismissedHomeReminderKey(key)
    }

    fun todayDateKey(): String {
        return java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(java.util.Date())
    }

    fun markKahfOpenedToday() {
        val today = todayDateKey()
        prefsRepo.setKahfReadDateKey(today)
        _fridayKahfDismissedForSession.value = true
    }

    fun dismissFridayKahfModal() {
        prefsRepo.setKahfDismissedDateKey(todayDateKey())
        _fridayKahfDismissedForSession.value = true
    }

    fun openNowPlayingIfActive() {
        if (playingSurahNumber.value != null && currentScreen != Screen.NowPlaying) {
            navigateTo(Screen.NowPlaying)
        }
    }

    fun refreshWhatsNewNotes() {
        if (_isRefreshingReleaseNotes.value) return
        _isRefreshingReleaseNotes.value = true
        viewModelScope.launch {
            try {
                val result = updateManager.fetchLatestRelease()
                result.onSuccess { release ->
                    _latestReleaseTag.value = release.versionName
                    prefsRepo.setLatestReleaseNotes(release.releaseNotes)
                }
            } finally {
                _isRefreshingReleaseNotes.value = false
            }
        }
    }

    fun setMorningReminder(enabled: Boolean, hour: Int = morningReminderHour.value, minute: Int = morningReminderMinute.value) {
        prefsRepo.setMorningReminder(enabled, hour, minute)
        ReminderScheduler.syncReminder(getApplication(), ReminderKind.MORNING, enabled, hour, minute)
    }

    fun setEveningReminder(enabled: Boolean, hour: Int = eveningReminderHour.value, minute: Int = eveningReminderMinute.value) {
        prefsRepo.setEveningReminder(enabled, hour, minute)
        ReminderScheduler.syncReminder(getApplication(), ReminderKind.EVENING, enabled, hour, minute)
    }

    fun setKahfReminder(enabled: Boolean, hour: Int = kahfReminderHour.value, minute: Int = kahfReminderMinute.value) {
        prefsRepo.setKahfReminder(enabled, hour, minute)
        ReminderScheduler.syncReminder(getApplication(), ReminderKind.FRIDAY_KAHF, enabled, hour, minute)
    }

    fun handleReminderDeepLink(target: String?) {
        when (target) {
            "surah_kahf" -> openSurah(18, 1)
            "morning_adhkar" -> openDuaCategory("morning", "Morning")
            "evening_adhkar" -> openDuaCategory("evening", "Evening")
        }
    }

    fun exportBackupJson(): String = prefsRepo.exportBackupJson()

    fun importBackupJson(rawJson: String): Result<String> {
        val result = prefsRepo.importBackupJson(rawJson)
        if (result.isSuccess) {
            _tasbihCount.intValue = prefsRepo.getTasbihCount()
            _tasbihTarget.intValue = prefsRepo.getTasbihTarget().coerceAtLeast(1)
            _tasbihLaps.intValue = prefsRepo.getTasbihLaps()
            _tasbihTotal.intValue = prefsRepo.getTasbihTotal()
            val restoredPresetId = prefsRepo.getTasbihPresetId()
            _selectedTasbihPreset.value = (dataRepo.tasbihPresets + prefsRepo.customTasbihPresets.value)
                .find { it.id == restoredPresetId }
                ?: tasbihPresets.first()
            ReminderScheduler.rescheduleAllFromPrefs(getApplication())
        }
        return result
    }

    private fun isOnUnmeteredWifi(): Boolean {
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    override fun onCleared() {
        updateDownloadJob?.cancel()
        updateManager.cancelDownload()
        audioPlayer.release()
        // Keep SurahAudioPlayerHolder alive when a Surah is playing/active so background
        // and lock-screen controls survive swiping the app away from Recents.
        if (!surahAudioPlayer.isPlaying.value && surahAudioPlayer.playingSurahNumber.value == null) {
            SurahPlaybackBridge.onTogglePlayPause = null
            SurahPlaybackBridge.onPrevious = null
            SurahPlaybackBridge.onNext = null
            SurahPlaybackBridge.onSeekTo = null
            SurahPlaybackBridge.onStop = null
        }
        super.onCleared()
    }
}
