package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.update.AppUpdateState
import com.example.data.update.GitHubReleaseInfo
import com.example.data.update.InAppApkInstaller
import com.example.data.update.InstallSessionStatus
import com.example.ui.theme.DeenTheme
import kotlinx.coroutines.launch

/**
 * Minimal iOS-style centered update dialog with plain text, a classic blue
 * left-to-right progress bar, and stacked hairline-divided link actions.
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
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val installStatus by InAppApkInstaller.status.collectAsState()

    var awaitingInstallPermission by remember { mutableStateOf(false) }
    var autoLaunchedFilePath by remember { mutableStateOf<String?>(null) }

    val failedInstall = installStatus as? InstallSessionStatus.Failed

    val triggerInstall: (java.io.File) -> Unit = { file ->
        coroutineScope.launch {
            InAppApkInstaller.installApk(context, file)
        }
    }

    LaunchedEffect(installStatus) {
        if (installStatus is InstallSessionStatus.Succeeded) {
            onDismiss()
        }
    }

    LaunchedEffect(updateState) {
        if (updateState is AppUpdateState.Downloaded) {
            val filePath = updateState.apkFile.absolutePath
            if (autoLaunchedFilePath != filePath) {
                autoLaunchedFilePath = filePath
                InAppApkInstaller.resetStatus()
                if (canInstallPackages(context)) {
                    awaitingInstallPermission = false
                    triggerInstall(updateState.apkFile)
                } else {
                    awaitingInstallPermission = true
                }
            }
        } else if (updateState !is AppUpdateState.Downloading) {
            awaitingInstallPermission = false
            autoLaunchedFilePath = null
            InAppApkInstaller.resetStatus()
        }
    }

    DisposableEffect(lifecycleOwner, updateState, awaitingInstallPermission) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME &&
                awaitingInstallPermission &&
                updateState is AppUpdateState.Downloaded &&
                canInstallPackages(context)
            ) {
                awaitingInstallPermission = false
                triggerInstall(updateState.apkFile)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val scale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.94f,
        animationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "update_modal_scale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "update_modal_alpha"
    )

    val canDismissOutside = updateState !is AppUpdateState.Downloading
    val dividerColor = colors.hairline.copy(alpha = if (colors.isDark) 0.75f else 0.85f)
    val borderColor = if (colors.isDark) {
        Color.White.copy(alpha = 0.10f)
    } else {
        colors.hairline.copy(alpha = 0.65f)
    }
    val linkBlue = if (colors.isDark) Color(0xFF0A84FF) else Color(0xFF007AFF)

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
                .padding(horizontal = 40.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.card,
                border = BorderStroke(0.6.dp, borderColor),
                shadowElevation = if (colors.isDark) 0.dp else 14.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 286.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        this.alpha = alpha
                    }
                    .testTag("app_update_sheet")
            ) {
                AnimatedContent(
                    targetState = updateState,
                    contentKey = { state ->
                        when (state) {
                            is AppUpdateState.Checking -> "checking"
                            is AppUpdateState.UpToDate -> "uptodate"
                            is AppUpdateState.UpdateAvailable -> "available"
                            is AppUpdateState.Downloading -> "updating"
                            is AppUpdateState.Downloaded -> when {
                                awaitingInstallPermission -> "allow_install"
                                failedInstall != null -> {
                                    if (failedInstall.cancelledByUser) "install_cancelled" else "install_failed"
                                }
                                else -> "updating"
                            }
                            is AppUpdateState.Error -> "error"
                            AppUpdateState.Idle -> "idle"
                        }
                    },
                    transitionSpec = {
                        fadeIn(tween(150)) togetherWith fadeOut(tween(120))
                    },
                    label = "update_modal_content"
                ) { modalState ->
                    val currentFailedInstall = if (modalState is AppUpdateState.Downloaded) {
                        installStatus as? InstallSessionStatus.Failed
                    } else null
                    val isBackgroundInstalling = modalState is AppUpdateState.Downloaded &&
                        !awaitingInstallPermission &&
                        currentFailedInstall == null

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 22.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val titleText = when (modalState) {
                                is AppUpdateState.Checking -> "Checking for updates"
                                is AppUpdateState.UpToDate -> "Up to date"
                                is AppUpdateState.UpdateAvailable -> "Update available"
                                is AppUpdateState.Downloading -> "Updating"
                                is AppUpdateState.Downloaded -> when {
                                    awaitingInstallPermission -> "Allow installs"
                                    currentFailedInstall != null && currentFailedInstall.isSigningConflict -> "Reinstall needed"
                                    currentFailedInstall != null && !currentFailedInstall.cancelledByUser -> "Could not install"
                                    currentFailedInstall != null && currentFailedInstall.cancelledByUser -> "Ready to install"
                                    else -> "Updating"
                                }
                                is AppUpdateState.Error -> "Could not update"
                                AppUpdateState.Idle -> "Check for updates"
                            }

                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 17.sp,
                                    lineHeight = 22.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = (-0.2).sp
                                ),
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center
                            )

                            when (modalState) {
                                is AppUpdateState.Checking,
                                is AppUpdateState.UpdateAvailable -> {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    BlueLoaderBar(
                                        progress = null,
                                        barColor = linkBlue
                                    )
                                }

                                is AppUpdateState.Downloading -> {
                                    val pct = (modalState.progress * 100f).toInt().coerceIn(0, 100)
                                    Spacer(modifier = Modifier.height(14.dp))
                                    BlueLoaderBar(
                                        progress = modalState.progress,
                                        barColor = linkBlue
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "$pct%",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Medium,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = colors.textSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                is AppUpdateState.Downloaded -> {
                                    if (isBackgroundInstalling) {
                                        Spacer(modifier = Modifier.height(14.dp))
                                        BlueLoaderBar(
                                            progress = null,
                                            barColor = linkBlue
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "Installing update...",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Medium
                                            ),
                                            color = colors.textSecondary,
                                            textAlign = TextAlign.Center
                                        )
                                    } else {
                                        val helper = when {
                                            awaitingInstallPermission -> "Allow installs from this app to finish."
                                            currentFailedInstall != null && !currentFailedInstall.cancelledByUser ->
                                                currentFailedInstall.message
                                            else -> null
                                        }
                                        if (helper != null) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = helper,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontSize = 13.sp,
                                                    lineHeight = 18.sp
                                                ),
                                                color = colors.textSecondary,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }

                                is AppUpdateState.UpToDate -> {
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Text(
                                        text = "You have the latest version.",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 13.5.sp,
                                            lineHeight = 18.sp
                                        ),
                                        color = colors.textSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                is AppUpdateState.Error -> {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = modalState.message,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 13.sp,
                                            lineHeight = 18.sp
                                        ),
                                        color = colors.textSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                AppUpdateState.Idle -> {
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Text(
                                        text = "Tap to check if a new update is ready.",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 13.5.sp,
                                            lineHeight = 18.sp
                                        ),
                                        color = colors.textSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        // Stacked iOS-style hairline-divided link actions
                        HorizontalDivider(thickness = 0.6.dp, color = dividerColor)

                        when (modalState) {
                            is AppUpdateState.UpdateAvailable -> {
                                StackedLinkButton(
                                    text = "Install Now",
                                    color = linkBlue,
                                    fontWeight = FontWeight.SemiBold,
                                    onClick = { onStartDownload(modalState.release) },
                                    modifier = Modifier.testTag("update_sheet_download_button")
                                )
                                HorizontalDivider(thickness = 0.6.dp, color = dividerColor)
                                StackedLinkButton(
                                    text = "Later",
                                    color = colors.textSecondary,
                                    fontWeight = FontWeight.Normal,
                                    onClick = {
                                        if (onLater != null) {
                                            onLater(modalState.release.tagName)
                                        } else {
                                            onDismiss()
                                        }
                                    },
                                    modifier = Modifier.testTag("update_sheet_later_button")
                                )
                            }

                            is AppUpdateState.Downloaded -> {
                                when {
                                    isBackgroundInstalling -> {
                                        StackedLinkButton(
                                            text = "Later",
                                            color = colors.textSecondary,
                                            fontWeight = FontWeight.Normal,
                                            onClick = onDismiss
                                        )
                                    }

                                    currentFailedInstall?.isSigningConflict == true -> {
                                        StackedLinkButton(
                                            text = "Open GitHub",
                                            color = linkBlue,
                                            fontWeight = FontWeight.SemiBold,
                                            onClick = {
                                                openReleasesPage(context, releasesPageUrl)
                                            },
                                            modifier = Modifier.testTag("update_sheet_open_github_button")
                                        )
                                        HorizontalDivider(thickness = 0.6.dp, color = dividerColor)
                                        StackedLinkButton(
                                            text = "Later",
                                            color = colors.textSecondary,
                                            fontWeight = FontWeight.Normal,
                                            onClick = onDismiss
                                        )
                                    }

                                    else -> {
                                        val primaryLabel = when {
                                            awaitingInstallPermission -> "Allow"
                                            currentFailedInstall != null && !currentFailedInstall.cancelledByUser -> "Try Again"
                                            else -> "Install Now"
                                        }
                                        StackedLinkButton(
                                            text = primaryLabel,
                                            color = linkBlue,
                                            fontWeight = FontWeight.SemiBold,
                                            onClick = {
                                                if (canInstallPackages(context)) {
                                                    awaitingInstallPermission = false
                                                    InAppApkInstaller.resetStatus()
                                                    triggerInstall(modalState.apkFile)
                                                } else {
                                                    awaitingInstallPermission = true
                                                    openUnknownAppSourcesSettings(context)
                                                }
                                            },
                                            modifier = Modifier.testTag("update_sheet_save_apk_button")
                                        )
                                        HorizontalDivider(thickness = 0.6.dp, color = dividerColor)
                                        StackedLinkButton(
                                            text = "Later",
                                            color = colors.textSecondary,
                                            fontWeight = FontWeight.Normal,
                                            onClick = onDismiss
                                        )
                                    }
                                }
                            }

                            is AppUpdateState.Downloading -> {
                                StackedLinkButton(
                                    text = "Cancel",
                                    color = colors.destructive,
                                    fontWeight = FontWeight.Normal,
                                    onClick = onCancelDownload,
                                    modifier = Modifier.testTag("update_sheet_cancel_button")
                                )
                            }

                            is AppUpdateState.Error -> {
                                StackedLinkButton(
                                    text = "Try Again",
                                    color = linkBlue,
                                    fontWeight = FontWeight.SemiBold,
                                    onClick = {
                                        val r = modalState.release
                                        if (r != null) onStartDownload(r) else onRetryCheck()
                                    },
                                    modifier = Modifier.testTag("update_sheet_retry_button")
                                )
                                HorizontalDivider(thickness = 0.6.dp, color = dividerColor)
                                StackedLinkButton(
                                    text = "Later",
                                    color = colors.textSecondary,
                                    fontWeight = FontWeight.Normal,
                                    onClick = onDismiss
                                )
                            }

                            is AppUpdateState.Checking -> {
                                StackedLinkButton(
                                    text = "Cancel",
                                    color = colors.textSecondary,
                                    fontWeight = FontWeight.Normal,
                                    onClick = onDismiss
                                )
                            }

                            is AppUpdateState.UpToDate, AppUpdateState.Idle -> {
                                StackedLinkButton(
                                    text = "OK",
                                    color = linkBlue,
                                    fontWeight = FontWeight.SemiBold,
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

@Composable
private fun StackedLinkButton(
    text: String,
    color: Color,
    fontWeight: FontWeight,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 16.sp,
                fontWeight = fontWeight,
                letterSpacing = (-0.1).sp
            ),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Classic minimal blue left-to-right horizontal loader bar.
 * When [progress] is null, sweeps continuously from left to right.
 * When [progress] is provided, fills smoothly from left to right.
 */
@Composable
private fun BlueLoaderBar(
    progress: Float?,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = DeenTheme.colors
    val trackColor = if (colors.isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        barColor.copy(alpha = 0.16f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(CircleShape)
            .background(trackColor)
            .testTag("update_progress_slider")
    ) {
        if (progress != null) {
            val animatedProgress by animateFloatAsState(
                targetValue = progress.coerceIn(0f, 1f),
                animationSpec = tween(durationMillis = 220),
                label = "update_loader_fill"
            )
            if (animatedProgress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress.coerceAtLeast(0.04f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(barColor)
                )
            }
        } else {
            val infiniteTransition = rememberInfiniteTransition(label = "update_loader_sweep")
            val sweep by infiniteTransition.animateFloat(
                initialValue = -0.4f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1350, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "update_loader_offset"
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.38f)
                    .fillMaxHeight()
                    .graphicsLayer {
                        translationX = sweep * size.width / 0.38f
                    }
                    .clip(CircleShape)
                    .background(barColor)
            )
        }
    }
}

private fun canInstallPackages(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.packageManager.canRequestPackageInstalls()
    } else {
        true
    }
}

private fun openUnknownAppSourcesSettings(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val intent = Intent(
        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        Uri.parse("package:${context.packageName}")
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Open Settings to allow app installs", Toast.LENGTH_LONG).show()
    }
}

private fun openReleasesPage(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Open GitHub releases in your browser", Toast.LENGTH_LONG).show()
    }
}
