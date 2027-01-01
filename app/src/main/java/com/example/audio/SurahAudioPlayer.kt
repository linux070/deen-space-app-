package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.PowerManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

data class ReciterStorageInfo(
    val reciter: QuranReciter,
    val savedSurahs: Int,
    val bytes: Long
)

/**
 * Handles full-Surah (1..114) Qur'an audio playback and persistent offline bundling.
 * Playing an uncached Surah streams immediately while caching to filesDir/offline_audio/surahs
 * so future playback works 100% offline.
 */
class SurahAudioPlayer(context: Context) {
    private val appContext = context.applicationContext
    companion object {
        private const val ISLAMIC_NETWORK_SURAH_BASE = "https://cdn.islamic.network/quran/audio-surah/128"
        private const val QURANIC_AUDIO_BASE = "https://download.quranicaudio.com/quran"
        private const val MIN_VALID_SURAH_BYTES = 2048L

        fun buildPrimarySurahUrl(surahNumber: Int, reciter: QuranReciter): String {
            val safeSurah = surahNumber.coerceIn(1, 114)
            return "$ISLAMIC_NETWORK_SURAH_BASE/${reciter.islamicNetworkId}/$safeSurah.mp3"
        }

        fun buildFallbackSurahUrl(surahNumber: Int, reciter: QuranReciter): String {
            val padded = surahNumber.coerceIn(1, 114).toString().padStart(3, '0')
            return "$QURANIC_AUDIO_BASE/${reciter.quranicAudioFolder}/$padded.mp3"
        }
    }

    private val offlineRoot = File(context.applicationContext.filesDir, "offline_audio").apply { mkdirs() }
    private val offlineSurahRoot = File(offlineRoot, "surahs").apply { mkdirs() }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val httpClient = OkHttpClient.Builder()
        .dispatcher(Dispatcher().apply {
            maxRequests = 16
            maxRequestsPerHost = 8
        })
        .connectionPool(ConnectionPool(8, 2, TimeUnit.MINUTES))
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private val playbackToken = AtomicLong(0L)
    private var playJob: Job? = null
    private var progressJob: Job? = null
    private var batchJob: Job? = null
    private val singleDownloadJobs = mutableMapOf<String, Job>()
    private val activeBatchCalls = ConcurrentHashMap<String, Call>()
    private var activePlaybackCall: Call? = null
    private var mediaPlayer: MediaPlayer? = null
    private var isPlayerPrepared = false
    private var currentReciterForState = QuranReciter.ABDUL_BASIT

    private val _playingSurahNumber = MutableStateFlow<Int?>(null)
    val playingSurahNumber: StateFlow<Int?> = _playingSurahNumber.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isPreparing = MutableStateFlow(false)
    val isPreparing: StateFlow<Boolean> = _isPreparing.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _downloadedSurahs = MutableStateFlow<Set<Int>>(emptySet())
    val downloadedSurahs: StateFlow<Set<Int>> = _downloadedSurahs.asStateFlow()

    private val _downloadingProgress = MutableStateFlow<Map<Int, Float>>(emptyMap())
    val downloadingProgress: StateFlow<Map<Int, Float>> = _downloadingProgress.asStateFlow()

    private val _isBatchDownloading = MutableStateFlow(false)
    val isBatchDownloading: StateFlow<Boolean> = _isBatchDownloading.asStateFlow()

    private val _offlineStorageBytes = MutableStateFlow(0L)
    val offlineStorageBytes: StateFlow<Long> = _offlineStorageBytes.asStateFlow()

    private val _reciterStorageBreakdown = MutableStateFlow<List<ReciterStorageInfo>>(emptyList())
    val reciterStorageBreakdown: StateFlow<List<ReciterStorageInfo>> = _reciterStorageBreakdown.asStateFlow()

    private val _surahError = MutableStateFlow<String?>(null)
    val surahError: StateFlow<String?> = _surahError.asStateFlow()

    var surahTitleResolver: ((Int) -> String)? = null

    fun surahOfflineFile(surahNumber: Int, reciter: QuranReciter): File {
        val dir = File(offlineSurahRoot, reciter.id).apply { mkdirs() }
        return File(dir, "${surahNumber.coerceIn(1, 114)}.mp3")
    }

    fun refreshOfflineInventory(reciter: QuranReciter) {
        currentReciterForState = reciter
        scope.launch {
            val (downloadedSet, totalBytes, breakdown) = withContext(Dispatchers.IO) {
                val reciterDir = File(offlineSurahRoot, reciter.id)
                val set = reciterDir.listFiles()
                    ?.mapNotNull { file ->
                        if (file.isFile && file.name.endsWith(".mp3") && file.length() >= MIN_VALID_SURAH_BYTES) {
                            file.nameWithoutExtension.toIntOrNull()
                        } else null
                    }
                    ?.toSet()
                    ?: emptySet()
                val versesRoot = File(offlineRoot, "verses")
                val perReciter = QuranReciter.entries.mapNotNull { entry ->
                    val sDir = File(offlineSurahRoot, entry.id)
                    val vDir = File(versesRoot, entry.id)
                    val surahCount = sDir.listFiles()?.count {
                        it.isFile && it.name.endsWith(".mp3") && it.length() >= MIN_VALID_SURAH_BYTES
                    } ?: 0
                    val bytes = calculateDirectorySize(sDir) + calculateDirectorySize(vDir)
                    if (bytes > 0L || surahCount > 0) {
                        ReciterStorageInfo(
                            reciter = entry,
                            savedSurahs = surahCount,
                            bytes = bytes
                        )
                    } else null
                }
                val bytes = calculateDirectorySize(offlineRoot)
                Triple(set, bytes, perReciter)
            }
            if (currentReciterForState == reciter) {
                _downloadedSurahs.value = downloadedSet
            }
            _offlineStorageBytes.value = totalBytes
            _reciterStorageBreakdown.value = breakdown
        }
    }

    private fun calculateDirectorySize(dir: File): Long {
        if (!dir.exists()) return 0L
        var total = 0L
        dir.walkTopDown().forEach { file ->
            if (file.isFile && file.name.endsWith(".mp3")) {
                total += file.length()
            }
        }
        return total
    }

    fun toggleSurah(surahNumber: Int, reciter: QuranReciter) {
        val safeSurah = surahNumber.coerceIn(1, 114)
        if (_playingSurahNumber.value == safeSurah) {
            if (_isPreparing.value) {
                stop()
                return
            }
            val player = mediaPlayer
            if (player != null && isPlayerPrepared) {
                if (player.isPlaying) {
                    runCatching { player.pause() }
                    _isPlaying.value = false
                    stopProgressTicker()
                    syncNotification(safeSurah, reciter, isPlaying = false)
                } else {
                    runCatching { player.start() }
                    _isPlaying.value = true
                    startProgressTicker()
                    syncNotification(safeSurah, reciter, isPlaying = true)
                }
                return
            }
        }
        playSurah(safeSurah, reciter)
    }

    fun playSurah(surahNumber: Int, reciter: QuranReciter) {
        val safeSurah = surahNumber.coerceIn(1, 114)
        currentReciterForState = reciter
        val token = playbackToken.incrementAndGet()
        stopPlayerOnly()

        _surahError.value = null
        _playingSurahNumber.value = safeSurah
        _isPlaying.value = false
        _isPreparing.value = true
        _positionMs.value = 0L
        _durationMs.value = 0L

        val destination = surahOfflineFile(safeSurah, reciter)
        playJob = scope.launch {
            try {
                val hasLocal = withContext(Dispatchers.IO) {
                    destination.exists() && destination.length() >= MIN_VALID_SURAH_BYTES
                }
                if (playbackToken.get() != token || _playingSurahNumber.value != safeSurah) {
                    return@launch
                }
                if (hasLocal) {
                    refreshOfflineInventory(reciter)
                    startLocalPlayer(destination, safeSurah, token, reciter)
                } else {
                    // Stream immediately so even long Surahs start right away,
                    // while caching offline in the background for next time.
                    downloadSurahOffline(safeSurah, reciter, suppressError = true)
                    val urls = listOf(
                        buildPrimarySurahUrl(safeSurah, reciter),
                        buildFallbackSurahUrl(safeSurah, reciter)
                    )
                    startStreamingPlayer(urls, 0, safeSurah, token, reciter)
                }
            } catch (_: Exception) {
                if (playbackToken.get() == token && _playingSurahNumber.value == safeSurah) {
                    stopInternal()
                    _surahError.value = "Unable to play Surah $safeSurah"
                }
            }
        }
    }

    fun seekTo(positionMs: Long) {
        val player = mediaPlayer ?: return
        if (!isPlayerPrepared) return
        val clamped = positionMs.coerceIn(0L, _durationMs.value.coerceAtLeast(1L))
        runCatching {
            player.seekTo(clamped.toInt())
            _positionMs.value = clamped
        }
    }

    fun downloadSurahOffline(
        surahNumber: Int,
        reciter: QuranReciter,
        suppressError: Boolean = false
    ) {
        val safeSurah = surahNumber.coerceIn(1, 114)
        val jobKey = "${reciter.id}:$safeSurah"
        if (singleDownloadJobs[jobKey]?.isActive == true) return
        val destination = surahOfflineFile(safeSurah, reciter)
        if (destination.exists() && destination.length() >= MIN_VALID_SURAH_BYTES) {
            refreshOfflineInventory(reciter)
            return
        }

        val job = scope.launch {
            try {
                updateDownloadProgress(safeSurah, 0.02f)
                val result = withContext(Dispatchers.IO) {
                    downloadSurahInternal(
                        surahNumber = safeSurah,
                        reciter = reciter,
                        destination = destination,
                        isPlaybackCall = false,
                        trackingKey = "single:$jobKey"
                    ) { progress ->
                        updateDownloadProgress(safeSurah, progress)
                    }
                }
                clearDownloadProgress(safeSurah)
                if (result == null) {
                    if (!suppressError) {
                        _surahError.value = "Download failed for Surah $safeSurah. Check connection."
                    }
                } else {
                    refreshOfflineInventory(reciter)
                }
            } finally {
                singleDownloadJobs.remove(jobKey)
                activeBatchCalls.remove("single:$jobKey")
            }
        }
        singleDownloadJobs[jobKey] = job
    }

    fun cancelSurahDownload(surahNumber: Int, reciter: QuranReciter) {
        val safeSurah = surahNumber.coerceIn(1, 114)
        val jobKey = "${reciter.id}:$safeSurah"
        singleDownloadJobs.remove(jobKey)?.cancel()
        activeBatchCalls.remove("single:$jobKey")?.cancel()
        activeBatchCalls.remove("batch:$jobKey")?.cancel()
        clearDownloadProgress(safeSurah)
    }

    fun downloadAllSurahs(surahNumbers: List<Int>, reciter: QuranReciter) {
        if (_isBatchDownloading.value) return
        currentReciterForState = reciter
        _isBatchDownloading.value = true
        _surahError.value = null

        batchJob = scope.launch {
            val consecutiveFailures = AtomicInteger(0)
            val semaphore = Semaphore(permits = 4)
            try {
                coroutineScope {
                    for (surahNum in surahNumbers) {
                        val safeSurah = surahNum.coerceIn(1, 114)
                        val dest = surahOfflineFile(safeSurah, reciter)
                        if (dest.exists() && dest.length() >= MIN_VALID_SURAH_BYTES) {
                            continue
                        }
                        launch(Dispatchers.IO) {
                            semaphore.withPermit {
                                ensureActive()
                                if (consecutiveFailures.get() >= 3) return@withPermit
                                updateDownloadProgress(safeSurah, 0.02f)
                                val callKey = "batch:${reciter.id}:$safeSurah"
                                val result = downloadSurahInternal(
                                    surahNumber = safeSurah,
                                    reciter = reciter,
                                    destination = dest,
                                    isPlaybackCall = false,
                                    trackingKey = callKey
                                ) { progress ->
                                    updateDownloadProgress(safeSurah, progress)
                                }
                                clearDownloadProgress(safeSurah)
                                if (result != null) {
                                    consecutiveFailures.set(0)
                                    refreshOfflineInventory(reciter)
                                } else {
                                    consecutiveFailures.incrementAndGet()
                                }
                            }
                        }
                    }
                }
                if (consecutiveFailures.get() >= 3) {
                    _surahError.value = "Offline bundle paused. Check your internet connection."
                }
            } finally {
                activeBatchCalls.values.forEach { it.cancel() }
                activeBatchCalls.clear()
                _isBatchDownloading.value = false
                refreshOfflineInventory(reciter)
            }
        }
    }

    fun cancelBatchDownload() {
        batchJob?.cancel()
        batchJob = null
        activeBatchCalls.values.forEach { it.cancel() }
        activeBatchCalls.clear()
        _isBatchDownloading.value = false
        _downloadingProgress.value = emptyMap()
    }

    fun deleteOfflineSurah(surahNumber: Int, reciter: QuranReciter) {
        val safeSurah = surahNumber.coerceIn(1, 114)
        scope.launch {
            withContext(Dispatchers.IO) {
                val file = surahOfflineFile(safeSurah, reciter)
                if (file.exists()) file.delete()
            }
            refreshOfflineInventory(reciter)
        }
    }

    fun clearReciterOfflineAudio(targetReciter: QuranReciter, currentReciter: QuranReciter) {
        // Cancel any active downloads for this reciter.
        val prefix = "${targetReciter.id}:"
        singleDownloadJobs.entries.toList().forEach { (key, job) ->
            if (key.startsWith(prefix)) {
                job.cancel()
                singleDownloadJobs.remove(key)
            }
        }
        activeBatchCalls.entries.toList().forEach { (key, call) ->
            if (key.contains(prefix)) {
                call.cancel()
                activeBatchCalls.remove(key)
            }
        }
        if (currentReciterForState == targetReciter && _playingSurahNumber.value != null) {
            stop()
        }
        scope.launch {
            withContext(Dispatchers.IO) {
                File(offlineSurahRoot, targetReciter.id).deleteRecursively()
                File(File(offlineRoot, "verses"), targetReciter.id).deleteRecursively()
            }
            refreshOfflineInventory(currentReciter)
        }
    }

    fun clearAllOfflineAudio(reciter: QuranReciter) {
        cancelBatchDownload()
        singleDownloadJobs.values.forEach { it.cancel() }
        singleDownloadJobs.clear()
        stop()
        scope.launch {
            withContext(Dispatchers.IO) {
                offlineRoot.deleteRecursively()
                offlineRoot.mkdirs()
                offlineSurahRoot.mkdirs()
            }
            refreshOfflineInventory(reciter)
        }
    }

    private fun downloadSurahInternal(
        surahNumber: Int,
        reciter: QuranReciter,
        destination: File,
        isPlaybackCall: Boolean = false,
        trackingKey: String? = null,
        onProgress: (Float) -> Unit
    ): File? {
        val urls = listOf(
            buildPrimarySurahUrl(surahNumber, reciter),
            buildFallbackSurahUrl(surahNumber, reciter)
        )
        val partSuffix = if (isPlaybackCall) ".play.part" else ".part"
        for (url in urls) {
            val tempFile = File(destination.parentFile ?: offlineSurahRoot, "${destination.name}$partSuffix")
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "DeenSpace-Android/1.0")
                .header("Accept", "audio/mpeg, audio/*;q=0.9, */*;q=0.5")
                .build()
            val call = httpClient.newCall(request)
            if (isPlaybackCall) {
                activePlaybackCall = call
            } else if (trackingKey != null) {
                activeBatchCalls[trackingKey] = call
            }
            val ok = try {
                call.execute().use { response ->
                    if (!response.isSuccessful) return@use false
                    val body = response.body ?: return@use false
                    val contentType = response.header("Content-Type").orEmpty().lowercase()
                    if (contentType.contains("text/html")) return@use false
                    val totalBytes = body.contentLength().coerceAtLeast(-1L)

                    body.byteStream().use { input ->
                        BufferedOutputStream(FileOutputStream(tempFile), 65536).use { output ->
                            val buffer = ByteArray(65536)
                            var written = 0L
                            var lastPct = -1
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                written += read
                                if (totalBytes > 0L) {
                                    val fraction = (written.toFloat() / totalBytes.toFloat()).coerceIn(0.02f, 0.99f)
                                    val pct = (fraction * 100f).toInt()
                                    if (pct >= lastPct + 2) {
                                        lastPct = pct
                                        onProgress(fraction)
                                    }
                                }
                            }
                            output.flush()
                        }
                    }
                    if (tempFile.length() < MIN_VALID_SURAH_BYTES) {
                        tempFile.delete()
                        return@use false
                    }
                    if (destination.exists()) destination.delete()
                    tempFile.renameTo(destination)
                }
            } catch (_: Exception) {
                tempFile.delete()
                false
            } finally {
                if (isPlaybackCall && activePlaybackCall === call) {
                    activePlaybackCall = null
                } else if (trackingKey != null) {
                    activeBatchCalls.remove(trackingKey, call)
                }
            }
            if (ok && destination.exists()) {
                return destination
            }
        }
        return null
    }

    private fun startStreamingPlayer(
        urls: List<String>,
        index: Int,
        surahNumber: Int,
        token: Long,
        reciter: QuranReciter
    ) {
        if (playbackToken.get() != token || _playingSurahNumber.value != surahNumber) return
        if (index >= urls.size) {
            fallbackToActiveDownload(safeSurah = surahNumber, token = token, reciter = reciter)
            return
        }
        val url = urls[index]
        try {
            val player = MediaPlayer().apply {
                setWakeMode(appContext, PowerManager.PARTIAL_WAKE_LOCK)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(url)
                setOnPreparedListener { mp ->
                    if (playbackToken.get() == token && _playingSurahNumber.value == surahNumber) {
                        isPlayerPrepared = true
                        _isPreparing.value = false
                        _durationMs.value = mp.duration.coerceAtLeast(0).toLong()
                        _positionMs.value = 0L
                        mp.start()
                        _isPlaying.value = true
                        startProgressTicker()
                        syncNotification(surahNumber, reciter, isPlaying = true)
                    } else {
                        runCatching { mp.release() }
                    }
                }
                setOnCompletionListener {
                    if (playbackToken.get() == token && _playingSurahNumber.value == surahNumber) {
                        if (surahNumber < 114) {
                            playSurah(surahNumber + 1, currentReciterForState)
                        } else {
                            stopInternal()
                        }
                    }
                }
                setOnErrorListener { _, _, _ ->
                    if (playbackToken.get() == token && _playingSurahNumber.value == surahNumber) {
                        runCatching { release() }
                        if (mediaPlayer === this) mediaPlayer = null
                        isPlayerPrepared = false
                        startStreamingPlayer(urls, index + 1, surahNumber, token, reciter)
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (_: Exception) {
            startStreamingPlayer(urls, index + 1, surahNumber, token, reciter)
        }
    }

    private fun fallbackToActiveDownload(
        safeSurah: Int,
        token: Long,
        reciter: QuranReciter
    ) {
        val jobKey = "${reciter.id}:$safeSurah"
        val destination = surahOfflineFile(safeSurah, reciter)
        val activeJob = singleDownloadJobs[jobKey]
        if (activeJob == null || !activeJob.isActive) {
            if (playbackToken.get() == token && _playingSurahNumber.value == safeSurah) {
                stopInternal()
                _surahError.value = "Surah not saved offline yet. Check your connection."
            }
            return
        }
        scope.launch {
            activeJob.join()
            if (playbackToken.get() != token || _playingSurahNumber.value != safeSurah) {
                return@launch
            }
            val hasLocal = withContext(Dispatchers.IO) {
                destination.exists() && destination.length() >= MIN_VALID_SURAH_BYTES
            }
            if (hasLocal) {
                refreshOfflineInventory(reciter)
                startLocalPlayer(destination, safeSurah, token, reciter)
            } else {
                stopInternal()
                _surahError.value = "Surah not saved offline yet. Check your connection."
            }
        }
    }

    private fun startLocalPlayer(
        file: File,
        surahNumber: Int,
        token: Long,
        reciter: QuranReciter
    ) {
        try {
            val player = MediaPlayer().apply {
                setWakeMode(appContext, PowerManager.PARTIAL_WAKE_LOCK)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                FileInputStream(file).use { fis ->
                    setDataSource(fis.fd, 0L, file.length())
                }
                setOnPreparedListener { mp ->
                    if (playbackToken.get() == token && _playingSurahNumber.value == surahNumber) {
                        isPlayerPrepared = true
                        _isPreparing.value = false
                        _durationMs.value = mp.duration.coerceAtLeast(0).toLong()
                        _positionMs.value = 0L
                        mp.start()
                        _isPlaying.value = true
                        startProgressTicker()
                        syncNotification(surahNumber, reciter, isPlaying = true)
                    } else {
                        runCatching { mp.release() }
                    }
                }
                setOnCompletionListener {
                    if (playbackToken.get() == token && _playingSurahNumber.value == surahNumber) {
                        if (surahNumber < 114) {
                            playSurah(surahNumber + 1, currentReciterForState)
                        } else {
                            stopInternal()
                        }
                    }
                }
                setOnErrorListener { _, _, _ ->
                    file.delete()
                    refreshOfflineInventory(reciter)
                    if (playbackToken.get() == token && _playingSurahNumber.value == surahNumber) {
                        stopInternal()
                        _surahError.value = "Unable to play Surah $surahNumber"
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (_: Exception) {
            file.delete()
            refreshOfflineInventory(reciter)
            if (playbackToken.get() == token) {
                stopInternal()
                _surahError.value = "Unable to play Surah $surahNumber"
            }
        }
    }

    private fun syncNotification(surahNumber: Int, reciter: QuranReciter, isPlaying: Boolean) {
        val title = surahTitleResolver?.invoke(surahNumber) ?: "Surah $surahNumber"
        SurahPlaybackBridge.updateNotification(
            context = appContext,
            surahTitle = title,
            reciterName = reciter.displayName,
            isPlaying = isPlaying,
            positionMs = _positionMs.value,
            durationMs = _durationMs.value
        )
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val player = mediaPlayer
                if (player != null && isPlayerPrepared) {
                    runCatching {
                        _positionMs.value = player.currentPosition.coerceAtLeast(0).toLong()
                        val d = player.duration.coerceAtLeast(0).toLong()
                        if (d > 0L) _durationMs.value = d
                    }
                }
                delay(350)
            }
        }
    }

    private fun stopProgressTicker() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun updateDownloadProgress(surahNumber: Int, progress: Float) {
        scope.launch {
            val next = _downloadingProgress.value.toMutableMap()
            next[surahNumber] = progress
            _downloadingProgress.value = next
        }
    }

    private fun clearDownloadProgress(surahNumber: Int) {
        scope.launch {
            if (_downloadingProgress.value.containsKey(surahNumber)) {
                val next = _downloadingProgress.value.toMutableMap()
                next.remove(surahNumber)
                _downloadingProgress.value = next
            }
        }
    }

    fun stop() {
        playbackToken.incrementAndGet()
        stopInternal()
    }

    fun clearError() {
        _surahError.value = null
    }

    fun release() {
        playbackToken.incrementAndGet()
        cancelBatchDownload()
        singleDownloadJobs.values.forEach { it.cancel() }
        singleDownloadJobs.clear()
        stopInternal()
        scope.cancel()
    }

    private fun stopPlayerOnly() {
        stopProgressTicker()
        playJob?.cancel()
        playJob = null
        activePlaybackCall?.cancel()
        activePlaybackCall = null
        val player = mediaPlayer
        mediaPlayer = null
        val wasPrepared = isPlayerPrepared
        isPlayerPrepared = false
        if (player != null) {
            runCatching {
                if (wasPrepared && player.isPlaying) {
                    player.stop()
                }
            }
            runCatching { player.reset() }
            runCatching { player.release() }
        }
    }

    private fun stopInternal() {
        _isPlaying.value = false
        _isPreparing.value = false
        _playingSurahNumber.value = null
        _positionMs.value = 0L
        _durationMs.value = 0L
        stopPlayerOnly()
        SurahPlaybackBridge.stopService(appContext)
    }
}
