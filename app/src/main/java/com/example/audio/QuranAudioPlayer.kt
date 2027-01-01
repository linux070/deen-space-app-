package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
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
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

enum class QuranReciter(
    val id: String,
    val displayName: String,
    val styleLabel: String,
    val folder: String,
    val islamicNetworkId: String,
    val islamicNetworkBitrate: Int = 128,
    val quranicAudioFolder: String
) {
    ABDUL_BASIT(
        id = "abdul_basit",
        displayName = "Abdul Basit",
        styleLabel = "Murattal",
        folder = "Abdul_Basit_Murattal_128kbps",
        islamicNetworkId = "ar.abdulbasitmurattal",
        islamicNetworkBitrate = 64,
        quranicAudioFolder = "abdul_basit_murattal"
    ),
    ALAFASY(
        id = "alafasy",
        displayName = "Mishary Alafasy",
        styleLabel = "Murattal",
        folder = "Alafasy_128kbps",
        islamicNetworkId = "ar.alafasy",
        islamicNetworkBitrate = 128,
        quranicAudioFolder = "mishari_rashid_al_3afaasee"
    ),
    HUSARY(
        id = "husary",
        displayName = "Mahmoud Al-Husary",
        styleLabel = "Murattal",
        folder = "Husary_128kbps",
        islamicNetworkId = "ar.husary",
        islamicNetworkBitrate = 128,
        quranicAudioFolder = "husary"
    ),
    MINSHAWI(
        id = "minshawi",
        displayName = "Siddiq El-Minshawy",
        styleLabel = "Murattal",
        folder = "Minshawy_Murattal_128kbps",
        islamicNetworkId = "ar.minshawi",
        islamicNetworkBitrate = 128,
        quranicAudioFolder = "minshawi"
    ),
    SUDAIS(
        id = "sudais",
        displayName = "Abdurrahman As-Sudais",
        styleLabel = "Haramain · Makkah",
        folder = "Abdurrahmaan_As-Sudais_192kbps",
        islamicNetworkId = "ar.abdurrahmaansudais",
        islamicNetworkBitrate = 192,
        quranicAudioFolder = "abdurrahmaan_as-sudays"
    ),
    MUAIQLY(
        id = "muaiqly",
        displayName = "Maher Al-Muaiqly",
        styleLabel = "Haramain · Makkah",
        folder = "MaherAlMuaiqly128kbps",
        islamicNetworkId = "ar.mahermuaiqly",
        islamicNetworkBitrate = 128,
        quranicAudioFolder = "maher_almuaiqly"
    ),
    HUDHAIFY(
        id = "hudhaify",
        displayName = "Ali Al-Hudhaify",
        styleLabel = "Masjid an-Nabawi",
        folder = "Hudhaify_128kbps",
        islamicNetworkId = "ar.hudhaify",
        islamicNetworkBitrate = 128,
        quranicAudioFolder = "huthayfi"
    ),
    SHAATREE(
        id = "shaatree",
        displayName = "Abu Bakr Al-Shatri",
        styleLabel = "Murattal",
        folder = "Abu_Bakr_Ash-Shaatree_128kbps",
        islamicNetworkId = "ar.shaatree",
        islamicNetworkBitrate = 128,
        quranicAudioFolder = "abu_bakr_ash-shaatree"
    ),
    AJAMY(
        id = "ajamy",
        displayName = "Ahmed Al-Ajamy",
        styleLabel = "Murattal",
        folder = "Ahmed_ibn_Ali_al-Ajamy_128kbps_ketaballah.net",
        islamicNetworkId = "ar.ahmedajamy",
        islamicNetworkBitrate = 128,
        quranicAudioFolder = "ahmed_ibn_ali_al_ajamy"
    );

    companion object {
        fun fromId(id: String?): QuranReciter {
            return entries.find { it.id == id } ?: ABDUL_BASIT
        }
    }
}

/**
 * Fetches and permanently saves verse-by-verse Qur'an audio to app-private offline storage
 * (filesDir/offline_audio/verses) via OkHttp and plays the local file descriptor cleanly.
 */
class QuranAudioPlayer(context: Context) {
    companion object {
        private const val EVERYAYAH_BASE_URL = "https://everyayah.com/data"
        private const val ISLAMIC_NETWORK_BASE_URL = "https://cdn.islamic.network/quran/audio"
        private const val MIN_VALID_MP3_BYTES = 512L

        fun verseKey(surahNumber: Int, ayahNumber: Int): String = "$surahNumber:$ayahNumber"

        fun buildVerseAudioUrl(
            surahNumber: Int,
            ayahNumber: Int,
            reciter: QuranReciter = QuranReciter.ABDUL_BASIT
        ): String {
            val surahPart = surahNumber.coerceIn(1, 114).toString().padStart(3, '0')
            val ayahPart = ayahNumber.coerceAtLeast(1).toString().padStart(3, '0')
            return "$EVERYAYAH_BASE_URL/${reciter.folder}/$surahPart$ayahPart.mp3"
        }

        fun buildFallbackAudioUrl(
            globalAyahNumber: Int,
            reciter: QuranReciter = QuranReciter.ABDUL_BASIT
        ): String? {
            if (globalAyahNumber <= 0) return null
            return "$ISLAMIC_NETWORK_BASE_URL/${reciter.islamicNetworkBitrate}/${reciter.islamicNetworkId}/$globalAyahNumber.mp3"
        }
    }

    private val offlineVerseRoot = File(context.applicationContext.filesDir, "offline_audio/verses").apply { mkdirs() }
    private val legacyCacheDir = File(context.applicationContext.cacheDir, "quran_audio")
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
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private val requestCounter = AtomicLong(0L)
    private var fetchJob: Job? = null
    private var prefetchJob: Job? = null
    private var activeCall: Call? = null
    private var mediaPlayer: MediaPlayer? = null
    private var isPlayerPrepared = false
    private var completionCallback: ((surahNumber: Int, ayahNumber: Int) -> Unit)? = null

    private val _playingAyahKey = MutableStateFlow<String?>(null)
    val playingAyahKey: StateFlow<String?> = _playingAyahKey.asStateFlow()

    private val _isBuffering = MutableStateFlow(false)
    val isBuffering: StateFlow<Boolean> = _isBuffering.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private val _audioError = MutableStateFlow<String?>(null)
    val audioError: StateFlow<String?> = _audioError.asStateFlow()

    private fun verseOfflineFile(reciter: QuranReciter, surahNumber: Int, ayahNumber: Int): File {
        val reciterDir = File(offlineVerseRoot, reciter.id).apply { mkdirs() }
        return File(reciterDir, "${surahNumber}_${ayahNumber}.mp3")
    }

    fun toggleVerse(
        surahNumber: Int,
        ayahNumber: Int,
        reciter: QuranReciter = QuranReciter.ABDUL_BASIT,
        globalAyahNumber: Int = 0,
        onCompleted: ((surahNumber: Int, ayahNumber: Int) -> Unit)? = null
    ) {
        val targetKey = verseKey(surahNumber, ayahNumber)
        if (_playingAyahKey.value == targetKey) {
            when {
                _isBuffering.value -> stop()
                _isPaused.value -> resume()
                else -> pause()
            }
            return
        }
        playVerse(surahNumber, ayahNumber, reciter, globalAyahNumber, onCompleted)
    }

    fun pause() {
        val player = mediaPlayer ?: return
        if (!isPlayerPrepared || _isPaused.value) return
        runCatching {
            if (player.isPlaying) {
                player.pause()
            }
            _isPaused.value = true
        }
    }

    fun resume() {
        val player = mediaPlayer ?: return
        if (!isPlayerPrepared || !_isPaused.value) return
        runCatching {
            player.start()
            _isPaused.value = false
        }
    }

    fun playVerse(
        surahNumber: Int,
        ayahNumber: Int,
        reciter: QuranReciter = QuranReciter.ABDUL_BASIT,
        globalAyahNumber: Int = 0,
        onCompleted: ((surahNumber: Int, ayahNumber: Int) -> Unit)? = null
    ) {
        val token = requestCounter.incrementAndGet()
        stopPlayerOnly()
        completionCallback = onCompleted
        val key = verseKey(surahNumber, ayahNumber)
        _audioError.value = null
        _isPaused.value = false
        _playingAyahKey.value = key
        _isBuffering.value = true

        val offlineFile = verseOfflineFile(reciter, surahNumber, ayahNumber)
        val legacyFile = File(legacyCacheDir, "${reciter.id}_${surahNumber}_${ayahNumber}.mp3")
        val candidateUrls = buildList {
            add(buildVerseAudioUrl(surahNumber, ayahNumber, reciter))
            buildFallbackAudioUrl(globalAyahNumber, reciter)?.let { add(it) }
        }

        fetchJob = scope.launch {
            try {
                val readyFile = withContext(Dispatchers.IO) {
                    if (offlineFile.exists() && offlineFile.length() >= MIN_VALID_MP3_BYTES) {
                        return@withContext offlineFile
                    }
                    if (legacyFile.exists() && legacyFile.length() >= MIN_VALID_MP3_BYTES) {
                        if (legacyFile.renameTo(offlineFile) || runCatching { legacyFile.copyTo(offlineFile, overwrite = true) }.isSuccess) {
                            legacyFile.delete()
                            return@withContext offlineFile
                        }
                    }
                    var downloaded: File? = null
                    for (url in candidateUrls) {
                        ensureActive()
                        if (downloadToFile(url, offlineFile)) {
                            downloaded = offlineFile
                            break
                        }
                    }
                    downloaded
                }

                if (requestCounter.get() != token || _playingAyahKey.value != key) {
                    return@launch
                }
                if (readyFile == null || !readyFile.exists()) {
                    stopInternal()
                    _audioError.value = "Offline copy not saved yet. Connect once to download ${reciter.displayName}."
                    return@launch
                }

                startLocalMediaPlayer(readyFile, surahNumber, ayahNumber, key, token, reciter)
            } catch (_: Exception) {
                if (requestCounter.get() == token && _playingAyahKey.value == key) {
                    stopInternal()
                    _audioError.value = "Unable to play ${reciter.displayName} recitation"
                }
            }
        }
    }

    fun prefetchVerse(
        surahNumber: Int,
        ayahNumber: Int,
        reciter: QuranReciter = QuranReciter.ABDUL_BASIT,
        globalAyahNumber: Int = 0
    ) {
        val offlineFile = verseOfflineFile(reciter, surahNumber, ayahNumber)
        if (offlineFile.exists() && offlineFile.length() >= MIN_VALID_MP3_BYTES) return
        prefetchJob?.cancel()
        prefetchJob = scope.launch(Dispatchers.IO) {
            val urls = buildList {
                add(buildVerseAudioUrl(surahNumber, ayahNumber, reciter))
                buildFallbackAudioUrl(globalAyahNumber, reciter)?.let { add(it) }
            }
            for (url in urls) {
                ensureActive()
                if (downloadToFile(url, offlineFile, trackActiveCall = false)) break
            }
        }
    }

    private fun downloadToFile(
        url: String,
        destination: File,
        trackActiveCall: Boolean = true
    ): Boolean {
        val tempFile = File(destination.parentFile ?: offlineVerseRoot, "${destination.name}.tmp")
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "DeenSpace-Android/1.0")
            .header("Accept", "audio/mpeg, audio/*;q=0.9, */*;q=0.5")
            .build()
        val call = httpClient.newCall(request)
        if (trackActiveCall) activeCall = call
        return try {
            call.execute().use { response ->
                if (!response.isSuccessful) return false
                val body = response.body ?: return false
                val contentType = response.header("Content-Type").orEmpty().lowercase()
                if (contentType.contains("text/html")) return false

                body.byteStream().use { input ->
                    BufferedOutputStream(FileOutputStream(tempFile), 32768).use { output ->
                        val buffer = ByteArray(32768)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                        }
                        output.flush()
                    }
                }
                if (tempFile.length() < MIN_VALID_MP3_BYTES) {
                    tempFile.delete()
                    return false
                }
                if (destination.exists()) destination.delete()
                tempFile.renameTo(destination)
            }
        } catch (_: Exception) {
            tempFile.delete()
            false
        } finally {
            if (trackActiveCall && activeCall === call) activeCall = null
        }
    }

    private fun startLocalMediaPlayer(
        file: File,
        surahNumber: Int,
        ayahNumber: Int,
        key: String,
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
                    if (requestCounter.get() == token && _playingAyahKey.value == key) {
                        isPlayerPrepared = true
                        _isBuffering.value = false
                        _isPaused.value = false
                        mp.start()
                    } else {
                        runCatching { mp.release() }
                    }
                }
                setOnCompletionListener {
                    if (requestCounter.get() == token && _playingAyahKey.value == key) {
                        val callback = completionCallback
                        if (callback != null) {
                            callback(surahNumber, ayahNumber)
                        } else {
                            stopInternal()
                        }
                    }
                }
                setOnErrorListener { _, _, _ ->
                    file.delete()
                    if (requestCounter.get() == token && _playingAyahKey.value == key) {
                        stopInternal()
                        _audioError.value = "Unable to play ${reciter.displayName} recitation"
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (_: Exception) {
            file.delete()
            if (requestCounter.get() == token) {
                stopInternal()
                _audioError.value = "Unable to play ${reciter.displayName} recitation"
            }
        }
    }

    fun stop() {
        requestCounter.incrementAndGet()
        stopInternal()
    }

    fun clearError() {
        _audioError.value = null
    }

    fun release() {
        requestCounter.incrementAndGet()
        stopInternal()
        scope.cancel()
    }

    private fun stopPlayerOnly() {
        fetchJob?.cancel()
        fetchJob = null
        activeCall?.cancel()
        activeCall = null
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
        completionCallback = null
        prefetchJob?.cancel()
        prefetchJob = null
        _isBuffering.value = false
        _isPaused.value = false
        _playingAyahKey.value = null
        stopPlayerOnly()
    }
}
