package com.example.data.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

sealed interface InstallSessionStatus {
    data object Idle : InstallSessionStatus
    data object Preparing : InstallSessionStatus
    data object AwaitingUserConfirmation : InstallSessionStatus
    data object Succeeded : InstallSessionStatus
    data class Failed(
        val message: String,
        val cancelledByUser: Boolean = false,
        val isSigningConflict: Boolean = false
    ) : InstallSessionStatus
}

sealed interface ApkValidationResult {
    data class Valid(val versionCode: Long, val versionName: String?) : ApkValidationResult
    data class Invalid(
        val reason: String,
        val isSigningConflict: Boolean = false
    ) : ApkValidationResult
}

/**
 * Validates downloaded update APKs before invoking Android's PackageInstaller session API
 * so downgrade, corruption, or signing-key mismatches produce clear in-app feedback instead
 * of Android's generic "package appears to be invalid" dialog.
 */
object InAppApkInstaller {

    const val ACTION_INSTALL_RESULT = "com.aistudio.deenspace.qmxztr.ACTION_UPDATE_INSTALL_RESULT"
    private const val PREFS_NAME = "deen_space_prefs"
    private const val KEY_RELAUNCH_AFTER_UPDATE = "relaunch_after_in_app_update"
    private const val KEY_RELAUNCH_REQUESTED_MS = "relaunch_after_in_app_update_ms"
    private const val RELAUNCH_WINDOW_MS = 15L * 60L * 1000L

    private val _status = MutableStateFlow<InstallSessionStatus>(InstallSessionStatus.Idle)
    val status: StateFlow<InstallSessionStatus> = _status.asStateFlow()

    fun resetStatus() {
        _status.value = InstallSessionStatus.Idle
    }

    internal fun emitStatus(newStatus: InstallSessionStatus) {
        _status.value = newStatus
    }

    fun validateApkForUpdate(context: Context, apkFile: File): ApkValidationResult {
        if (!apkFile.exists() || apkFile.length() == 0L) {
            return ApkValidationResult.Invalid("Update file not found. Please try again.")
        }

        val pm = context.packageManager
        val archiveInfo = getArchivePackageInfo(pm, apkFile.absolutePath)
            ?: return ApkValidationResult.Invalid(
                "The downloaded update appears incomplete or corrupted. Please try again."
            )

        if (archiveInfo.packageName != context.packageName) {
            return ApkValidationResult.Invalid("This update does not match Deen Space.")
        }

        val installedInfo = getInstalledPackageInfo(pm, context.packageName)
        if (installedInfo != null) {
            val archiveCode = extractVersionCode(archiveInfo)
            val installedCode = extractVersionCode(installedInfo)
            if (archiveCode <= installedCode) {
                return ApkValidationResult.Invalid(
                    "You are already on a newer build than this update."
                )
            }

            val archiveSigners = extractSignerDigests(archiveInfo)
            val installedSigners = extractSignerDigests(installedInfo)
            if (archiveSigners.isNotEmpty() && installedSigners.isNotEmpty() &&
                archiveSigners.intersect(installedSigners).isEmpty()
            ) {
                return ApkValidationResult.Invalid(
                    reason = "This update has a different signature from your installed copy. Uninstall the current app first, then install from GitHub.",
                    isSigningConflict = true
                )
            }
        }

        return ApkValidationResult.Valid(
            versionCode = extractVersionCode(archiveInfo),
            versionName = archiveInfo.versionName
        )
    }

    suspend fun installApk(context: Context, apkFile: File) {
        val appContext = context.applicationContext
        _status.value = InstallSessionStatus.Preparing

        val validation = withContext(Dispatchers.IO) {
            validateApkForUpdate(appContext, apkFile)
        }
        if (validation is ApkValidationResult.Invalid) {
            _status.value = InstallSessionStatus.Failed(
                message = validation.reason,
                isSigningConflict = validation.isSigningConflict
            )
            return
        }

        val commitError = withContext(Dispatchers.IO) {
            commitInstallSession(appContext, apkFile)
        }
        if (commitError != null) {
            _status.value = InstallSessionStatus.Failed(commitError)
        }
    }

    private fun commitInstallSession(context: Context, apkFile: File): String? {
        val installer = context.packageManager.packageInstaller
        var sessionId = -1
        var session: PackageInstaller.Session? = null
        return try {
            val params = PackageInstaller.SessionParams(
                PackageInstaller.SessionParams.MODE_FULL_INSTALL
            ).apply {
                setAppPackageName(context.packageName)
                setSize(apkFile.length())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
                }
            }
            sessionId = installer.createSession(params)
            session = installer.openSession(sessionId)

            session.openWrite("base.apk", 0L, apkFile.length()).use { output ->
                apkFile.inputStream().use { input ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                    }
                }
                session.fsync(output)
            }

            val callbackIntent = Intent(context, UpdateInstallResultReceiver::class.java).apply {
                action = ACTION_INSTALL_RESULT
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    PendingIntent.FLAG_MUTABLE
                } else {
                    0
                }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                sessionId,
                callbackIntent,
                flags
            )
            markPendingRelaunch(context)
            session.commit(pendingIntent.intentSender)
            session.close()
            session = null
            null
        } catch (e: Exception) {
            clearPendingRelaunch(context)
            runCatching { session?.abandon() }
            runCatching { session?.close() }
            if (sessionId != -1) {
                runCatching { installer.abandonSession(sessionId) }
            }
            e.message?.takeIf { it.isNotBlank() } ?: "Could not start the update installer."
        }
    }

    internal fun markPendingRelaunch(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_RELAUNCH_AFTER_UPDATE, true)
            .putLong(KEY_RELAUNCH_REQUESTED_MS, System.currentTimeMillis())
            .commit()
    }

    internal fun consumePendingRelaunch(context: Context): Boolean {
        val prefs = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val shouldRelaunch = prefs.getBoolean(KEY_RELAUNCH_AFTER_UPDATE, false)
        val requestedAt = prefs.getLong(KEY_RELAUNCH_REQUESTED_MS, 0L)
        prefs.edit()
            .remove(KEY_RELAUNCH_AFTER_UPDATE)
            .remove(KEY_RELAUNCH_REQUESTED_MS)
            .commit()
        val withinWindow = requestedAt > 0L && (System.currentTimeMillis() - requestedAt) in 0L..RELAUNCH_WINDOW_MS
        return shouldRelaunch && withinWindow
    }

    internal fun clearPendingRelaunch(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_RELAUNCH_AFTER_UPDATE)
            .remove(KEY_RELAUNCH_REQUESTED_MS)
            .commit()
    }

    @Suppress("DEPRECATION")
    private fun getArchivePackageInfo(pm: PackageManager, apkPath: String): PackageInfo? {
        return try {
            val flagBits = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES.toLong()
            } else {
                PackageManager.GET_SIGNATURES.toLong()
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(apkPath, PackageManager.PackageInfoFlags.of(flagBits))
            } else {
                pm.getPackageArchiveInfo(apkPath, flagBits.toInt())
            }
        } catch (_: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun getInstalledPackageInfo(pm: PackageManager, packageName: String): PackageInfo? {
        return try {
            val flagBits = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES.toLong()
            } else {
                PackageManager.GET_SIGNATURES.toLong()
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flagBits))
            } else {
                pm.getPackageInfo(packageName, flagBits.toInt())
            }
        } catch (_: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun extractVersionCode(info: PackageInfo): Long {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            info.versionCode.toLong()
        }
    }

    @Suppress("DEPRECATION")
    private fun extractSignerDigests(info: PackageInfo): Set<String> {
        val rawSignatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = info.signingInfo ?: return emptySet()
            if (signingInfo.hasMultipleSigners()) {
                signingInfo.apkContentsSigners
            } else {
                signingInfo.signingCertificateHistory
            }
        } else {
            info.signatures
        } ?: return emptySet()

        val md = MessageDigest.getInstance("SHA-256")
        return rawSignatures.mapNotNull { sig ->
            runCatching {
                md.reset()
                md.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
            }.getOrNull()
        }.toSet()
    }
}

class UpdateInstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(
            PackageInstaller.EXTRA_STATUS,
            PackageInstaller.STATUS_FAILURE
        )
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                if (confirmIntent != null) {
                    confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    InAppApkInstaller.emitStatus(InstallSessionStatus.AwaitingUserConfirmation)
                    runCatching { context.startActivity(confirmIntent) }.onFailure {
                        InAppApkInstaller.emitStatus(
                            InstallSessionStatus.Failed("Could not open the update prompt.")
                        )
                    }
                } else {
                    InAppApkInstaller.emitStatus(
                        InstallSessionStatus.Failed("Update confirmation could not be opened.")
                    )
                }
            }

            PackageInstaller.STATUS_SUCCESS -> {
                InAppApkInstaller.emitStatus(InstallSessionStatus.Succeeded)
            }

            PackageInstaller.STATUS_FAILURE_ABORTED -> {
                InAppApkInstaller.clearPendingRelaunch(context)
                InAppApkInstaller.emitStatus(
                    InstallSessionStatus.Failed("Update cancelled.", cancelledByUser = true)
                )
            }

            PackageInstaller.STATUS_FAILURE_CONFLICT -> {
                InAppApkInstaller.clearPendingRelaunch(context)
                InAppApkInstaller.emitStatus(
                    InstallSessionStatus.Failed(
                        message = "This update conflicts with your installed copy. Uninstall the current app first, then install from GitHub.",
                        isSigningConflict = true
                    )
                )
            }

            PackageInstaller.STATUS_FAILURE_INVALID -> {
                InAppApkInstaller.clearPendingRelaunch(context)
                InAppApkInstaller.emitStatus(
                    InstallSessionStatus.Failed("The update file is invalid. Please download it again.")
                )
            }

            PackageInstaller.STATUS_FAILURE_STORAGE -> {
                InAppApkInstaller.clearPendingRelaunch(context)
                InAppApkInstaller.emitStatus(
                    InstallSessionStatus.Failed("Not enough storage space to install the update.")
                )
            }

            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> {
                InAppApkInstaller.clearPendingRelaunch(context)
                InAppApkInstaller.emitStatus(
                    InstallSessionStatus.Failed("This update is not compatible with this device.")
                )
            }

            else -> {
                InAppApkInstaller.clearPendingRelaunch(context)
                val detail = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
                val message = detail?.takeIf { it.isNotBlank() }
                    ?: "Could not finish installing the update."
                InAppApkInstaller.emitStatus(InstallSessionStatus.Failed(message))
            }
        }
    }
}

/**
 * Fires immediately after Android finishes replacing Deen Space with an updated APK.
 * Cleans up cached APK files and automatically reopens the app when the update was
 * triggered from the in-app updater (just like BitChord).
 */
class AppUpdatedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return

        // Clean up temporary downloaded APKs now that the update succeeded.
        runCatching {
            File(context.applicationContext.cacheDir, "updates").deleteRecursively()
        }

        if (InAppApkInstaller.consumePendingRelaunch(context)) {
            val launchIntent = context.packageManager
                .getLaunchIntentForPackage(context.packageName)
                ?.apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
                    )
                }
            if (launchIntent != null) {
                runCatching { context.startActivity(launchIntent) }
            }
        }
    }
}
