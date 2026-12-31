package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/**
 * Handles full-Surah (1..114) Qur'an audio playback and persistent offline bundling.
 * Playing or downloading a Surah online saves it into filesDir/offline_audio/surahs
 * so future playback works 100% offline.
 */
class SurahAudioPlayer(context: Context) {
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
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val playbackToken = AtomicLong(0L)
    private var playJob: Job? = null
    private var progressJob: Job? = null
    private var batchJob: Job? = null
    private val singleDownloadJobs = mutableMapOf<String, Job>()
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

    private val _surahError = MutableStateFlow<String?>(null)
    val surahError: StateFlow<String?> = _surahError.asStateFlow()

    fun surahOfflineFile(surahNumber: Int, reciter: QuranReciter): File {
        val dir = File(offlineSurahRoot, reciter.id).apply { mkdirs() }
        return File(dir, "${surahNumber.coerceIn(1, 114)}.mp3")
    }

    fun refreshOfflineInventory(reciter: QuranReciter) {
        currentReciterForState = reciter
        scope.launch {
            val (downloadedSet, totalBytes) = withContext(Dispatchers.IO) {
                val reciterDir = File(offlineSurahRoot, reciter.id)
                val set = reciterDir.listFiles()
                    ?.mapNotNull { file ->
                        if (file.isFile && file.name.endsWith(".mp3") && file.length() >= MIN_VALID_SURAH_BYTES) {
                            file.nameWithoutExtension.toIntOrNull()
                        } else null
                    }
                    ?.toSet()
                    ?: emptySet()
                val bytes = calculateDirectorySize(offlineRoot)
                set to bytes
            }
            if (currentReciterForState == reciter) {
                _downloadedSurahs.value = downloadedSet
            }
            _offlineStorageBytes.value = totalBytes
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
                } else {
                    runCatching { player.start() }
                    _isPlaying.value = true
                    startProgressTicker()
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
                val readyFile = withContext(Dispatchers.IO) {
                    if (destination.exists() && destination.length() >= MIN_VALID_SURAH_BYTES) {
                        return@withContext destination
                    }
                    downloadSurahInternal(safeSurah, reciter, destination) { progress ->
                        updateDownloadProgress(safeSurah, progress)
                    }
                }
                clearDownloadProgress(safeSurah)
                if (playbackToken.get() != token || _playingSurahNumber.value != safeSurah) {
                    return@launch
                }
                if (readyFile == null || !readyFile.exists()) {
                    stopInternal()
                    _surahError.value = "Surah not saved offline yet. Connect once to stream or download."
                    return@launch
                }

                refreshOfflineInventory(reciter)
                startLocalPlayer(readyFile, safeSurah, token, reciter)
            } catch (_: Exception) {
                clearDownloadProgress(safeSurah)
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

    fun downloadSurahOffline(surahNumber: Int, reciter: QuranReciter) {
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
                    downloadSurahInternal(safeSurah, reciter, destination) { progress ->
                        updateDownloadProgress(safeSurah, progress)
                    }
                }
                clearDownloadProgress(safeSurah)
                if (result == null) {
                    _surahError.value = "Download failed for Surah $safeSurah. Check connection."
                } else {
                    refreshOfflineInventory(reciter)
                }
            } finally {
                singleDownloadJobs.remove(jobKey)
            }
        }
        singleDownloadJobs[jobKey] = job
    }

    fun downloadAllSurahs(surahNumbers: List<Int>, reciter: QuranReciter) {
        if (_isBatchDownloading.value) return
        currentReciterForState = reciter
        _isBatchDownloading.value = true
        _surahError.value = null

        batchJob = scope.launch {
            var failedAny = false
            try {
                for (surahNum in surahNumbers) {
                    ensureActive()
                    val safeSurah = surahNum.coerceIn(1, 114)
                    val dest = surahOfflineFile(safeSurah, reciter)
                    if (dest.exists() && dest.length() >= MIN_VALID_SURAH_BYTES) {
                        continue
                    }
                    updateDownloadProgress(safeSurah, 0.02f)
                    val result = withContext(Dispatchers.IO) {
                        downloadSurahInternal(safeSurah, reciter, dest) { progress ->
                            updateDownloadProgress(safeSurah, progress)
                        }
                    }
                    clearDownloadProgress(safeSurah)
                    if (result != null) {
                        refreshOfflineInventory(reciter)
                    } else {
                        failedAny = true
                        break
                    }
                }
                if (failedAny) {
                    _surahError.value = "Offline bundle paused. Check your internet connection."
                }
            } finally {
                _isBatchDownloading.value = false
                refreshOfflineInventory(reciter)
            }
        }
    }

    fun cancelBatchDownload() {
        batchJob?.cancel()
        batchJob = null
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

    fun clearAllOfflineAudio(reciter: QuranReciter) {
        cancelBatchDownload()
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
        onProgress: (Float) -> Unit
    ): File? {
        val urls = listOf(
            buildPrimarySurahUrl(surahNumber, reciter),
            buildFallbackSurahUrl(surahNumber, reciter)
        )
        for (url in urls) {
            val tempFile = File(destination.parentFile ?: offlineSurahRoot, "${destination.name}.part")
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "DeenSpace-Android/1.0")
                .header("Accept", "audio/mpeg, audio/*;q=0.9, */*;q=0.5")
                .build()
            val call = httpClient.newCall(request)
            activePlaybackCall = call
            val ok = try {
                call.execute().use { response ->
                    if (!response.isSuccessful) return@use false
                    val body = response.body ?: return@use false
                    val contentType = response.header("Content-Type").orEmpty().lowercase()
                    if (contentType.contains("text/html")) return@use false
                    val totalBytes = body.contentLength().coerceAtLeast(-1L)

                    body.byteStream().use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buffer = ByteArray(16384)
                            var written = 0L
                            var lastEmit = 0L
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                written += read
                                if (totalBytes > 0L && written - lastEmit >= 32768L) {
                                    lastEmit = written
                                    onProgress((written.toFloat() / totalBytes.toFloat()).coerceIn(0.02f, 0.99f))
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
                if (activePlaybackCall === call) activePlaybackCall = null
            }
            if (ok && destination.exists()) {
                return destination
            }
        }
        return null
    }

    private fun startLocalPlayer(
        file: File,
        surahNumber: Int,
        token: Long,
        reciter: QuranReciter
    ) {
        try {
            val player = MediaPlayer().apply {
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
    }
}
