package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.data.repository.AppThemeMode
import com.example.notifications.ReminderScheduler
import com.example.ui.DeenApp
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.DeenSpaceTheme
import com.example.ui.viewmodel.DeenViewModel

// Set to false (or comment out the OnboardingScreen branch) to disable first-launch onboarding
private const val ENABLE_ONBOARDING = true

class MainActivity : ComponentActivity() {
    private val viewModel: DeenViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialReminderTarget = intent?.getStringExtra(ReminderScheduler.EXTRA_DEEP_LINK_TARGET)
        if (!initialReminderTarget.isNullOrBlank()) {
            viewModel.handleReminderDeepLink(initialReminderTarget)
            intent?.removeExtra(ReminderScheduler.EXTRA_DEEP_LINK_TARGET)
        }
        enableEdgeToEdge()
        setContent {
            val themeMode by viewModel.themeMode.collectAsState()
            val appFontFamily by viewModel.appFontFamily.collectAsState()
            val arabicScriptFont by viewModel.arabicScriptFont.collectAsState()
            val arabicLineSpacing by viewModel.arabicLineSpacing.collectAsState()
            val hasCompletedOnboarding by viewModel.hasCompletedOnboarding.collectAsState()
            val isDark = themeMode == AppThemeMode.DARK
            val view = LocalView.current
            var showSplash by rememberSaveable { mutableStateOf(initialReminderTarget.isNullOrBlank()) }

            if (!view.isInEditMode) {
                SideEffect {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !isDark
                    controller.isAppearanceLightNavigationBars = !isDark
                }
            }

            DeenSpaceTheme(
                themeMode = themeMode,
                fontFamily = appFontFamily,
                arabicScriptFont = arabicScriptFont,
                arabicLineSpacing = arabicLineSpacing
            ) {
                val launchStage = when {
                    showSplash -> "splash"
                    ENABLE_ONBOARDING && !hasCompletedOnboarding -> "onboarding"
                    else -> "app"
                }
                Crossfade(
                    targetState = launchStage,
                    animationSpec = tween(durationMillis = 320),
                    label = "splash_to_app"
                ) { stage ->
                    when (stage) {
                        "splash" -> SplashScreen(onFinished = { showSplash = false })
                        "onboarding" -> OnboardingScreen(
                            viewModel = viewModel,
                            onFinish = { viewModel.completeOnboarding() }
                        )
                        else -> DeenApp(viewModel = viewModel)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val target = intent.getStringExtra(ReminderScheduler.EXTRA_DEEP_LINK_TARGET)
        if (!target.isNullOrBlank()) {
            viewModel.handleReminderDeepLink(target)
            intent.removeExtra(ReminderScheduler.EXTRA_DEEP_LINK_TARGET)
        }
    }
}
