package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.data.update.AppUpdateState
import com.example.data.update.GitHubReleaseInfo
import com.example.data.update.GitHubUpdateManager
import com.example.ui.theme.DeenTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Calm, refined tooltip banner rendered on Home when a newer GitHub Release exists.
 * Dismissing with "Later" hides this banner for the current tag while keeping the update
 * accessible inside Settings.
 */
@Composable
fun UpdateTooltipBanner(
    updateState: AppUpdateState,
    dismissedTag: String?,
    onUpdateNow: () -> Unit,
    onLater: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeRelease = when (updateState) {
        is AppUpdateState.UpdateAvailable -> updateState.release
        is AppUpdateState.Downloading -> updateState.release
        is AppUpdateState.Downloaded -> updateState.release
        else -> null
    }
    val visible = activeRelease != null && (
        updateState is AppUpdateState.Downloading ||
            updateState is AppUpdateState.Downloaded ||
            dismissedTag != activeRelease.tagName
        )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)) + expandVertically(tween(260)),
        exit = fadeOut(tween(180)) + shrinkVertically(tween(220)),
        modifier = modifier
    ) {
        val release = activeRelease ?: return@AnimatedVisibility
        val colors = DeenTheme.colors

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.card,
            border = BorderStroke(0.9.dp, colors.accent.copy(alpha = 0.36f)),
            shadowElevation = if (colors.isDark) 0.dp else 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_update_banner")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                colors.accentSoft.copy(alpha = if (colors.isDark) 0.42f else 0.55f),
                                colors.card
                            )
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.accent.copy(alpha = if (colors.isDark) 0.22f else 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (updateState) {
                                is AppUpdateState.Downloaded -> Icons.Rounded.CheckCircle
                                else -> Icons.Rounded.SystemUpdateAlt
                            },
                            contentDescription = "App update available",
                            tint = colors.accent,
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (updateState) {
                                is AppUpdateState.Downloading -> "DOWNLOADING UPDATE"
                                is AppUpdateState.Downloaded -> "READY TO SAVE"
                                else -> "UPDATE AVAILABLE"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.9.sp
                            ),
                            color = colors.accent
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Deen Space v${release.versionName}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subtitle = when (updateState) {
                            is AppUpdateState.Downloading -> {
                                val pct = (updateState.progress * 100f).toInt().coerceIn(0, 100)
                                "${GitHubUpdateManager.formatBytes(updateState.downloadedBytes)} / ${GitHubUpdateManager.formatBytes(updateState.totalBytes)} · $pct%"
                            }
                            is AppUpdateState.Downloaded -> "Tap to save APK & install"
                            else -> if (release.apkSizeBytes > 0L) {
                                "New release ready · ${GitHubUpdateManager.formatBytes(release.apkSizeBytes)}"
                            } else {
                                "A newer version is ready inside Deen Space"
                            }
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (updateState is AppUpdateState.Downloading) {
                    Spacer(modifier = Modifier.height(12.dp))
                    SmoothUpdateSlider(progress = updateState.progress)
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onUpdateNow,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("update_banner_now_button")
                    ) {
                        Text(
                            text = when (updateState) {
                                is AppUpdateState.Downloading -> "View Progress"
                                is AppUpdateState.Downloaded -> "Save APK"
                                else -> "Update Now"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1
                        )
                    }

                    if (updateState !is AppUpdateState.Downloading) {
                        TextButton(
                            onClick = { onLater(release.tagName) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("update_banner_later_button")
                        ) {
                            Text(
                                text = "Later",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * In-app update sheet showing changelog, live progress slider, and zero-permission
 * Save APK / browser handoff actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateProgressSheet(
    updateState: AppUpdateState,
    releasesPageUrl: String,
    onDismiss: () -> Unit,
    onLater: ((String) -> Unit)? = null,
    onStartDownload: (GitHubReleaseInfo) -> Unit,
    onCancelDownload: () -> Unit,
    onRetryCheck: () -> Unit
) {
    val context = LocalContext.current
    val colors = DeenTheme.colors
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val pendingSaveFile: File? = (updateState as? AppUpdateState.Downloaded)?.apkFile
    val saveApkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")
    ) { targetUri ->
        val sourceFile = pendingSaveFile
        if (targetUri != null && sourceFile != null && sourceFile.exists()) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(targetUri)?.use { out ->
                            sourceFile.inputStream().use { input -> input.copyTo(out) }
                        } ?: error("Could not open destination file")
                    }.isSuccess
                }
                Toast.makeText(
                    context,
                    if (saved) "APK saved — tap it in Downloads/Files to install" else "Could not save APK file",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.groupedBackground,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = Modifier.testTag("app_update_sheet")
    ) {
        val release = when (updateState) {
            is AppUpdateState.UpdateAvailable -> updateState.release
            is AppUpdateState.Downloading -> updateState.release
            is AppUpdateState.Downloaded -> updateState.release
            is AppUpdateState.Error -> updateState.release
            else -> null
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header row with app icon + title
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_deen_space_logo),
                    contentDescription = "Deen Space",
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(13.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (updateState) {
                            is AppUpdateState.Checking -> "Checking for updates..."
                            is AppUpdateState.UpToDate -> "You're up to date"
                            is AppUpdateState.Downloaded -> "Update downloaded"
                            is AppUpdateState.Downloading -> "Downloading update"
                            is AppUpdateState.Error -> "Update unavailable"
                            else -> release?.title ?: "Deen Space Update"
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (release != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            VersionPill("v${BuildConfig.VERSION_NAME}", isAccent = false)
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = colors.textTertiary,
                                modifier = Modifier.size(14.dp)
                            )
                            VersionPill("v${release.versionName}", isAccent = true)
                            if (release.apkSizeBytes > 0L) {
                                Text(
                                    text = "· ${GitHubUpdateManager.formatBytes(release.apkSizeBytes)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            // State-specific content panel
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.card,
                border = BorderStroke(0.6.dp, colors.hairline.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (updateState) {
                        is AppUpdateState.Checking -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = colors.accent,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Looking for the latest update...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary
                                )
                            }
                        }

                        is AppUpdateState.UpToDate -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "You're on the latest version (v${updateState.currentVersion}).",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary
                                )
                            }
                        }

                        is AppUpdateState.UpdateAvailable -> {
                            Text(
                                text = "WHAT'S NEW",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.9.sp
                                ),
                                color = colors.textTertiary
                            )
                            Text(
                                text = updateState.release.releaseNotes,
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                                color = colors.textPrimary
                            )
                        }

                        is AppUpdateState.Downloading -> {
                            val pct = (updateState.progress * 100f).toInt().coerceIn(0, 100)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Downloading ${updateState.release.apkFileName}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                Text(
                                    text = "$pct%",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = colors.accent
                                )
                            }
                            SmoothUpdateSlider(progress = updateState.progress)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = GitHubUpdateManager.formatBytes(updateState.downloadedBytes),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = colors.textSecondary
                                )
                                Text(
                                    text = if (updateState.totalBytes > 0L) {
                                        GitHubUpdateManager.formatBytes(updateState.totalBytes)
                                    } else {
                                        "—"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = colors.textSecondary
                                )
                            }
                        }

                        is AppUpdateState.Downloaded -> {
                            SmoothUpdateSlider(progress = 1f)
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "${updateState.release.apkFileName} is ready. Save it to Downloads, then tap it to finish installing.",
                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                                    color = colors.textPrimary
                                )
                            }
                        }

                        is AppUpdateState.Error -> {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = colors.destructive,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = updateState.message,
                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                                    color = colors.textPrimary
                                )
                            }
                        }

                        AppUpdateState.Idle -> {
                            Text(
                                text = "Check for the latest version right inside the app.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }

            // Action buttons
            when (updateState) {
                is AppUpdateState.UpdateAvailable -> {
                    Button(
                        onClick = { onStartDownload(updateState.release) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("update_sheet_download_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Update Now",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onLater != null) {
                            OutlinedButton(
                                onClick = { onLater(updateState.release.tagName) },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(0.8.dp, colors.hairline),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("update_sheet_later_button")
                            ) {
                                Text(
                                    text = "Later",
                                    color = colors.textSecondary,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        TextButton(
                            onClick = { openExternalUrl(context, updateState.release.apkDownloadUrl) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("update_sheet_browser_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Browser",
                                color = colors.textSecondary,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                is AppUpdateState.Downloading -> {
                    OutlinedButton(
                        onClick = onCancelDownload,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(0.8.dp, colors.hairline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("update_sheet_cancel_button")
                    ) {
                        Text(
                            text = "Cancel Download",
                            color = colors.textSecondary,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                is AppUpdateState.Downloaded -> {
                    Button(
                        onClick = { saveApkLauncher.launch(updateState.release.apkFileName) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("update_sheet_save_apk_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SaveAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Save APK to Device",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }

                    TextButton(
                        onClick = { openExternalUrl(context, updateState.release.htmlUrl) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "Open in Browser",
                            color = colors.textSecondary,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                is AppUpdateState.Error -> {
                    Button(
                        onClick = {
                            val r = updateState.release
                            if (r != null) onStartDownload(r) else onRetryCheck()
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("update_sheet_retry_button")
                    ) {
                        Text(
                            text = "Try Again",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }

                    TextButton(
                        onClick = {
                            openExternalUrl(context, updateState.release?.htmlUrl ?: releasesPageUrl)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "Open in Browser",
                            color = colors.textSecondary,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                is AppUpdateState.UpToDate, AppUpdateState.Idle -> {
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "Done",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }

                is AppUpdateState.Checking -> Unit
            }
        }
    }
}

@Composable
private fun SmoothUpdateSlider(
    progress: Float,
    modifier: Modifier = Modifier
) {
    val colors = DeenTheme.colors
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 220),
        label = "update_slider_progress"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(CircleShape)
            .background(colors.tonalFill)
            .testTag("update_progress_slider")
    ) {
        if (animatedProgress > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress.coerceAtLeast(0.03f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                colors.accent.copy(alpha = 0.85f),
                                colors.accent
                            )
                        )
                    )
            )
        }
    }
}

@Composable
private fun VersionPill(
    text: String,
    isAccent: Boolean
) {
    val colors = DeenTheme.colors
    Surface(
        shape = CircleShape,
        color = if (isAccent) colors.accentSoft else colors.tonalFill
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = if (isAccent) colors.accent else colors.textSecondary,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

private fun openExternalUrl(context: Context, url: String) {
    if (!GitHubUpdateManager.isTrustedGitHubHttpsUrl(url)) {
        Toast.makeText(context, "Blocked untrusted link", Toast.LENGTH_SHORT).show()
        return
    }
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "Could not open browser", Toast.LENGTH_SHORT).show()
    }
}
