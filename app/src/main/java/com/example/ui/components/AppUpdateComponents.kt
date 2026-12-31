package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
 * Refined, iOS-inspired centered update alert modal with hairline-divided actions,
 * spring entrance animation, and smooth state morphing across Light, Sepia, and Dark themes.
 */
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

    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val scale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.90f,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "update_modal_scale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "update_modal_alpha"
    )

    val canDismissOutside = updateState !is AppUpdateState.Downloading
    val dividerColor = colors.hairline.copy(alpha = if (colors.isDark) 0.75f else 0.85f)
    val borderColor = if (colors.isDark) {
        Color.White.copy(alpha = 0.11f)
    } else {
        colors.hairline.copy(alpha = 0.65f)
    }
    val topSheenColor = if (colors.isDark) {
        Color.White.copy(alpha = 0.045f)
    } else {
        Color.White.copy(alpha = if (colors.isSepia) 0.25f else 0.65f)
    }

    Dialog(
        onDismissRequest = { if (canDismissOutside) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = canDismissOutside,
            dismissOnBackPress = canDismissOutside
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = colors.card,
                border = BorderStroke(0.6.dp, borderColor),
                shadowElevation = if (colors.isDark) 0.dp else 18.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 310.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        this.alpha = alpha
                    }
                    .testTag("app_update_sheet")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(topSheenColor, Color.Transparent),
                                startY = 0f,
                                endY = 260f
                            )
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnimatedContent(
                        targetState = updateState,
                        contentKey = { state ->
                            when (state) {
                                is AppUpdateState.Checking -> "checking"
                                is AppUpdateState.UpToDate -> "uptodate"
                                is AppUpdateState.UpdateAvailable -> "available"
                                is AppUpdateState.Downloading -> "downloading"
                                is AppUpdateState.Downloaded -> "downloaded"
                                is AppUpdateState.Error -> "error"
                                AppUpdateState.Idle -> "idle"
                            }
                        },
                        transitionSpec = {
                            fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                        },
                        label = "update_modal_content"
                    ) { modalState ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Centered content body
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = 24.dp,
                                        end = 24.dp,
                                        top = 26.dp,
                                        bottom = 22.dp
                                    ),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Clean top emblem
                                when (modalState) {
                                    is AppUpdateState.Checking -> {
                                        Box(
                                            modifier = Modifier
                                                .size(54.dp)
                                                .clip(RoundedCornerShape(15.dp))
                                                .background(colors.accentSoft.copy(alpha = if (colors.isDark) 0.5f else 0.7f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(
                                                color = colors.accent,
                                                strokeWidth = 2.4.dp,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }

                                    is AppUpdateState.UpToDate, is AppUpdateState.Downloaded -> {
                                        Box(
                                            modifier = Modifier
                                                .size(52.dp)
                                                .clip(CircleShape)
                                                .background(colors.accent.copy(alpha = if (colors.isDark) 0.18f else 0.13f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = colors.accent,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }

                                    is AppUpdateState.Error -> {
                                        Box(
                                            modifier = Modifier
                                                .size(52.dp)
                                                .clip(CircleShape)
                                                .background(colors.destructive.copy(alpha = if (colors.isDark) 0.18f else 0.12f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ErrorOutline,
                                                contentDescription = null,
                                                tint = colors.destructive,
                                                modifier = Modifier.size(27.dp)
                                            )
                                        }
                                    }

                                    else -> {
                                        Surface(
                                            shape = RoundedCornerShape(15.dp),
                                            border = BorderStroke(0.6.dp, borderColor),
                                            shadowElevation = if (colors.isDark) 0.dp else 4.dp
                                        ) {
                                            Image(
                                                painter = painterResource(id = R.drawable.ic_deen_space_logo),
                                                contentDescription = "Deen Space",
                                                modifier = Modifier
                                                    .size(54.dp)
                                                    .clip(RoundedCornerShape(15.dp))
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                // Crisp centered title
                                Text(
                                    text = when (modalState) {
                                        is AppUpdateState.Checking -> "Checking for Update"
                                        is AppUpdateState.UpToDate -> "Up to Date"
                                        is AppUpdateState.Downloaded -> "Ready to Install"
                                        is AppUpdateState.Downloading -> "Downloading Update"
                                        is AppUpdateState.Error -> "Update Unavailable"
                                        else -> "Update Available"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 19.sp,
                                        lineHeight = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.35).sp
                                    ),
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                // State-specific concise copy / progress
                                when (modalState) {
                                    is AppUpdateState.Checking -> {
                                        Text(
                                            text = "One moment\u2026",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 14.sp,
                                                lineHeight = 20.sp
                                            ),
                                            color = colors.textSecondary,
                                            textAlign = TextAlign.Center
                                        )
                                    }

                                    is AppUpdateState.UpToDate -> {
                                        Text(
                                            text = "You are running the latest version of Deen Space.",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 14.sp,
                                                lineHeight = 20.sp
                                            ),
                                            color = colors.textSecondary,
                                            textAlign = TextAlign.Center
                                        )
                                    }

                                    is AppUpdateState.UpdateAvailable -> {
                                        val sizeLabel = if (modalState.release.apkSizeBytes > 0L) {
                                            " \u00B7 ${GitHubUpdateManager.formatBytes(modalState.release.apkSizeBytes)}"
                                        } else {
                                            ""
                                        }
                                        VersionPill(
                                            text = "Version ${modalState.release.versionName}$sizeLabel",
                                            isAccent = true
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = "A new version of Deen Space is ready to download and install.",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 13.5.sp,
                                                lineHeight = 19.sp
                                            ),
                                            color = colors.textSecondary,
                                            textAlign = TextAlign.Center
                                        )
                                    }

                                    is AppUpdateState.Downloading -> {
                                        val pct = (modalState.progress * 100f).toInt().coerceIn(0, 100)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        SmoothUpdateSlider(progress = modalState.progress)
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "$pct%",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = colors.accent
                                            )
                                            val totalText = if (modalState.totalBytes > 0L) {
                                                " / ${GitHubUpdateManager.formatBytes(modalState.totalBytes)}"
                                            } else {
                                                ""
                                            }
                                            Text(
                                                text = "${GitHubUpdateManager.formatBytes(modalState.downloadedBytes)}$totalText",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = colors.textSecondary
                                            )
                                        }
                                    }

                                    is AppUpdateState.Downloaded -> {
                                        Text(
                                            text = "Save the update file to your device, then tap it to finish installing.",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 13.5.sp,
                                                lineHeight = 19.sp
                                            ),
                                            color = colors.textSecondary,
                                            textAlign = TextAlign.Center
                                        )
                                    }

                                    is AppUpdateState.Error -> {
                                        Text(
                                            text = modalState.message,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 13.5.sp,
                                                lineHeight = 19.sp
                                            ),
                                            color = colors.textSecondary,
                                            textAlign = TextAlign.Center
                                        )
                                    }

                                    AppUpdateState.Idle -> {
                                        Text(
                                            text = "Check for the latest version of Deen Space.",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 14.sp,
                                                lineHeight = 20.sp
                                            ),
                                            color = colors.textSecondary,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }

                            // Signature iOS hairline-divided action bar
                            HorizontalDivider(thickness = 0.6.dp, color = dividerColor)

                            when (modalState) {
                                is AppUpdateState.UpdateAvailable -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Min)
                                    ) {
                                        AlertActionButton(
                                            text = "Later",
                                            color = colors.textSecondary,
                                            fontWeight = FontWeight.Normal,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("update_sheet_later_button"),
                                            onClick = {
                                                if (onLater != null) {
                                                    onLater(modalState.release.tagName)
                                                } else {
                                                    onDismiss()
                                                }
                                            }
                                        )
                                        Box(
                                            modifier = Modifier
                                                .width(0.6.dp)
                                                .fillMaxHeight()
                                                .background(dividerColor)
                                        )
                                        AlertActionButton(
                                            text = "Update Now",
                                            color = colors.accent,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("update_sheet_download_button"),
                                            onClick = { onStartDownload(modalState.release) }
                                        )
                                    }
                                }

                                is AppUpdateState.Downloading -> {
                                    AlertActionButton(
                                        text = "Cancel",
                                        color = colors.destructive,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("update_sheet_cancel_button"),
                                        onClick = onCancelDownload
                                    )
                                }

                                is AppUpdateState.Downloaded -> {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        AlertActionButton(
                                            text = "Save Update",
                                            color = colors.accent,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("update_sheet_save_apk_button"),
                                            onClick = { saveApkLauncher.launch(modalState.release.apkFileName) }
                                        )
                                        HorizontalDivider(thickness = 0.6.dp, color = dividerColor)
                                        AlertActionButton(
                                            text = "Open in Browser",
                                            color = colors.textSecondary,
                                            fontWeight = FontWeight.Normal,
                                            modifier = Modifier.fillMaxWidth(),
                                            onClick = { openExternalUrl(context, modalState.release.htmlUrl) }
                                        )
                                    }
                                }

                                is AppUpdateState.Error -> {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(IntrinsicSize.Min)
                                        ) {
                                            AlertActionButton(
                                                text = "Close",
                                                color = colors.textSecondary,
                                                fontWeight = FontWeight.Normal,
                                                modifier = Modifier.weight(1f),
                                                onClick = onDismiss
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .width(0.6.dp)
                                                    .fillMaxHeight()
                                                    .background(dividerColor)
                                            )
                                            AlertActionButton(
                                                text = "Try Again",
                                                color = colors.accent,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("update_sheet_retry_button"),
                                                onClick = {
                                                    val r = modalState.release
                                                    if (r != null) onStartDownload(r) else onRetryCheck()
                                                }
                                            )
                                        }
                                        if (modalState.release != null) {
                                            HorizontalDivider(thickness = 0.6.dp, color = dividerColor)
                                            AlertActionButton(
                                                text = "Open in Browser",
                                                color = colors.textSecondary,
                                                fontWeight = FontWeight.Normal,
                                                modifier = Modifier.fillMaxWidth(),
                                                onClick = {
                                                    openExternalUrl(
                                                        context,
                                                        modalState.release?.htmlUrl ?: releasesPageUrl
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }

                                is AppUpdateState.Checking -> {
                                    AlertActionButton(
                                        text = "Cancel",
                                        color = colors.textSecondary,
                                        fontWeight = FontWeight.Normal,
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = onDismiss
                                    )
                                }

                                is AppUpdateState.UpToDate, AppUpdateState.Idle -> {
                                    AlertActionButton(
                                        text = "OK",
                                        color = colors.accent,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = onDismiss
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AlertActionButton(
    text: String,
    color: Color,
    fontWeight: FontWeight,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 16.sp,
                fontWeight = fontWeight,
                letterSpacing = (-0.15).sp
            ),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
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
            .height(5.dp)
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
        color = if (isAccent) colors.accentSoft.copy(alpha = if (colors.isDark) 0.55f else 0.78f) else colors.tonalFill
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
                letterSpacing = 0.1.sp
            ),
            color = if (isAccent) colors.accent else colors.textSecondary,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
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
