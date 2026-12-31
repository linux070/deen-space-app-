package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.HairlineDivider
import com.example.ui.components.UpdateProgressSheet
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.DailyGuidanceScreen
import com.example.ui.screens.DuaCategoryScreen
import com.example.ui.screens.DuasScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IslamicCalendarScreen
import com.example.ui.screens.NamesScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.QuranScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SurahReaderScreen
import com.example.ui.screens.TasbihScreen
import com.example.ui.screens.WireframeSlidesScreen
import com.example.ui.theme.DeenTheme
import com.example.ui.viewmodel.DeenViewModel
import com.example.ui.viewmodel.Screen

private data class TabItem(
    val label: String,
    val selectedIcon: ImageVector? = null,
    val unselectedIcon: ImageVector? = null,
    val selectedDrawableRes: Int? = null,
    val unselectedDrawableRes: Int? = null,
    val screen: Screen,
    val testTag: String
)

@Composable
fun DeenApp(
    viewModel: DeenViewModel,
    modifier: Modifier = Modifier
) {
    val colors = DeenTheme.colors
    val currentScreen = viewModel.currentScreen

    val tabs = listOf(
        TabItem("Home", Icons.Filled.Home, Icons.Outlined.Home, screen = Screen.Home, testTag = "nav_home"),
        TabItem(
            "Duas",
            selectedDrawableRes = R.drawable.ic_dua_hands_filled,
            unselectedDrawableRes = R.drawable.ic_dua_hands_outlined,
            screen = Screen.Duas,
            testTag = "nav_duas"
        ),
        TabItem(
            "Qur'an",
            Icons.AutoMirrored.Filled.MenuBook,
            Icons.AutoMirrored.Outlined.MenuBook,
            screen = Screen.Quran,
            testTag = "nav_quran"
        ),
        TabItem("Tasbih", Icons.Filled.TouchApp, Icons.Outlined.TouchApp, screen = Screen.Tasbih, testTag = "nav_tasbih"),
        TabItem("Settings", Icons.Filled.Settings, Icons.Outlined.Settings, screen = Screen.Settings, testTag = "nav_settings")
    )

    val showBottomBar = currentScreen is Screen.Home ||
        currentScreen is Screen.Quran ||
        currentScreen is Screen.Player ||
        currentScreen is Screen.Duas ||
        currentScreen is Screen.Tasbih ||
        currentScreen is Screen.Settings

    val preferMushafMode by viewModel.preferQuranMushafMode.collectAsState()
    val preferDuaPager by viewModel.preferDuaPager.collectAsState()
    val appUpdateState by viewModel.appUpdateState.collectAsState()
    val showUpdateSheet by viewModel.showUpdateSheet.collectAsState()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.autoCheckForUpdatesIfNeeded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val topBarBg = when (currentScreen) {
        is Screen.Home,
        is Screen.Quran,
        is Screen.Player,
        is Screen.Settings,
        is Screen.DailyGuidance,
        is Screen.IslamicCalendar,
        is Screen.WireframeSlides,
        is Screen.NowPlaying -> colors.groupedBackground
        is Screen.SurahReader -> if (preferMushafMode) colors.groupedBackground else colors.background
        is Screen.DuaCategory -> if (preferDuaPager) colors.groupedBackground else colors.background
        is Screen.Duas -> if (viewModel.duaSearchQuery.value.isBlank()) colors.groupedBackground else colors.background
        else -> colors.background
    }

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.background)
                        .testTag("deen_bottom_navigation")
                ) {
                    HairlineDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .height(60.dp)
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentScreen == tab.screen ||
                                (tab.screen is Screen.Quran && currentScreen is Screen.Player)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        viewModel.selectTab(tab.screen)
                                    }
                                    .testTag(tab.testTag),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                val drawableRes = if (selected) tab.selectedDrawableRes else tab.unselectedDrawableRes
                                val iconVector = if (selected) tab.selectedIcon else tab.unselectedIcon
                                if (drawableRes != null) {
                                    Icon(
                                        painter = painterResource(id = drawableRes),
                                        contentDescription = tab.label,
                                        tint = if (selected) colors.accent else colors.textTertiary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                } else if (iconVector != null) {
                                    Icon(
                                        imageVector = iconVector,
                                        contentDescription = tab.label,
                                        tint = if (selected) colors.accent else colors.textTertiary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (selected) colors.accent else colors.textTertiary,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(topBarBg)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(innerPadding)
                .then(
                    if (!showBottomBar) Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    else Modifier
                )
        ) {
            when (val screen = currentScreen) {
                is Screen.Home -> HomeScreen(viewModel = viewModel)
                is Screen.Quran -> QuranScreen(viewModel = viewModel)
                is Screen.Player -> PlayerScreen(viewModel = viewModel)
                is Screen.SurahReader -> SurahReaderScreen(
                    surahNumber = screen.surahNumber,
                    targetAyah = screen.targetAyah,
                    viewModel = viewModel
                )
                is Screen.Duas -> DuasScreen(viewModel = viewModel)
                is Screen.DailyGuidance -> DailyGuidanceScreen(viewModel = viewModel)
                is Screen.DuaCategory -> DuaCategoryScreen(
                    categoryId = screen.categoryId,
                    title = screen.title,
                    targetDuaId = screen.targetDuaId,
                    viewModel = viewModel
                )
                is Screen.Tasbih -> TasbihScreen(viewModel = viewModel)
                is Screen.Names -> NamesScreen(viewModel = viewModel)
                is Screen.Settings -> SettingsScreen(viewModel = viewModel)
                is Screen.Bookmarks -> BookmarksScreen(viewModel = viewModel)
                is Screen.IslamicCalendar -> IslamicCalendarScreen(viewModel = viewModel)
                is Screen.WireframeSlides -> WireframeSlidesScreen(viewModel = viewModel)
                is Screen.NowPlaying -> NowPlayingScreen(viewModel = viewModel)
            }
        }
    }

    if (showUpdateSheet) {
        UpdateProgressSheet(
            updateState = appUpdateState,
            releasesPageUrl = viewModel.getReleasesPageUrl(),
            onDismiss = { viewModel.closeUpdateSheet() },
            onLater = { tag -> viewModel.dismissUpdateForLater(tag) },
            onStartDownload = { release -> viewModel.startUpdateDownload(release) },
            onCancelDownload = { viewModel.cancelUpdateDownload() },
            onRetryCheck = { viewModel.checkForAppUpdates(userInitiated = true) }
        )
    }
}
