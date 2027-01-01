package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.update.AppUpdateState
import com.example.data.update.GitHubReleaseInfo
import com.example.data.update.InAppApkInstaller
import com.example.data.update.InstallSessionStatus
import com.example.ui.theme.DeenTheme
import kotlinx.coroutines.launch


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
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val installStatus by InAppApkInstaller.status.collectAsState()

    var awaitingInstallPermission by remember { mutableStateOf(false) }
    var autoLaunchedFilePath by remember { mutableStateOf<String?>(null) }

    val triggerInstall: (java.io.File) -> Unit = { file ->
        coroutineScope.launch {
            InAppApkInstaller.installApk(context, file)
        }
    }

    // Automatically validate and launch Android's native in-app update prompt once downloaded
    // (or prompt once for the "Install unknown apps" toggle if not yet granted).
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

    // Resume directly into the native Android Update dialog once the user grants install permission.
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

                                    is AppUpdateState.UpToDate -> {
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

                                    is AppUpdateState.Downloaded -> {
                                        val isInstallError = installStatus is InstallSessionStatus.Failed &&
                                            !(installStatus as InstallSessionStatus.Failed).cancelledByUser
                                        val tint = if (isInstallError) colors.destructive else colors.accent
                                        Box(
                                            modifier = Modifier
                                                .size(52.dp)
                                                .clip(CircleShape)
                                                .background(tint.copy(alpha = if (colors.isDark) 0.18f else 0.13f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (isInstallError) {
                                                    Icons.Rounded.ErrorOutline
                                                } else {
                                                    Icons.Rounded.CheckCircle
                                                },
                                                contentDescription = null,
                                                tint = tint,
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
                                        is AppUpdateState.Downloaded -> when {
                                            awaitingInstallPermission -> "Allow Installs"
                                            installStatus is InstallSessionStatus.Failed &&
                                                !(installStatus as InstallSessionStatus.Failed).cancelledByUser -> "Cannot Install"
                                            installStatus is InstallSessionStatus.Preparing -> "Preparing Update"
                                            else -> "Ready to Install"
                                        }
                                        is AppUpdateState.Downloading -> "Updating"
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

                                // State-specific minimal copy / progress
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
                                            text = "You have the latest update.",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 14.sp,
                                                lineHeight = 20.sp
                                            ),
                                            color = colors.textSecondary,
                                            textAlign = TextAlign.Center
                                        )
                                    }

                                    is AppUpdateState.UpdateAvailable -> {
                                        Text(
                                            text = "A newer version is ready to install.",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 14.sp,
                                                lineHeight = 20.sp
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
                                        Text(
                                            text = "$pct%",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = colors.accent,
                                            textAlign = TextAlign.Center
                                        )
                                    }

                                    is AppUpdateState.Downloaded -> {
                                        val failedInstall = installStatus as? InstallSessionStatus.Failed
                                        Text(
                                            text = when {
                                                awaitingInstallPermission ->
                                                    "Allow installs from this app once to finish updating."
                                                failedInstall != null && !failedInstall.cancelledByUser ->
                                                    failedInstall.message
                                                installStatus is InstallSessionStatus.Preparing ->
                                                    "Verifying and preparing the update\u2026"
                                                else ->
                                                    "Tap Install Now to apply the update."
                                            },
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 14.sp,
                                                lineHeight = 20.sp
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
                                            text = "Check if a newer update is ready.",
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
                                            text = "Install Now",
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
                                        text = "Not Now",
                                        color = colors.destructive,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("update_sheet_cancel_button"),
                                        onClick = onCancelDownload
                                    )
                                }

                                is AppUpdateState.Downloaded -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Min)
                                    ) {
                                        AlertActionButton(
                                            text = "Not Now",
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
                                            text = if (awaitingInstallPermission) "Allow" else "Install Now",
                                            color = colors.accent,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("update_sheet_save_apk_button"),
                                            onClick = {
                                                if (canInstallPackages(context)) {
                                                    awaitingInstallPermission = false
                                                    triggerInstall(modalState.apkFile)
                                                } else {
                                                    awaitingInstallPermission = true
                                                    openUnknownAppSourcesSettings(context)
                                                }
                                            }
                                        )
                                    }
                                }

                                is AppUpdateState.Error -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Min)
                                    ) {
                                        AlertActionButton(
                                            text = "Not Now",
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
                                }

                                is AppUpdateState.Checking -> {
                                    AlertActionButton(
                                        text = "Not Now",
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
