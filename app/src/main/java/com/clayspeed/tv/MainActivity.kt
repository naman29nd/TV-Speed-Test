package com.clayspeed.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.clayspeed.tv.ui.NavTab
import com.clayspeed.tv.ui.SpeedTestViewModel
import com.clayspeed.tv.ui.components.ClayAnalyticsIcon
import com.clayspeed.tv.ui.components.ClayFocusableButton
import com.clayspeed.tv.ui.components.ClayHistoryIcon
import com.clayspeed.tv.ui.components.ClayHomeIcon
import com.clayspeed.tv.ui.components.ClayInfoIcon
import com.clayspeed.tv.ui.components.ClaySettingsIcon
import com.clayspeed.tv.ui.components.ClayTone
import com.clayspeed.tv.ui.components.ClayWifiIcon
import com.clayspeed.tv.ui.screens.AnalyticsScreen
import com.clayspeed.tv.ui.screens.HistoryScreen
import com.clayspeed.tv.ui.screens.HomeScreen
import com.clayspeed.tv.ui.screens.InfoScreen
import com.clayspeed.tv.ui.screens.SettingsOverlay
import com.clayspeed.tv.ui.theme.ClayPalette

class MainActivity : ComponentActivity() {

    private val viewModel: SpeedTestViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        setContent {
            ClaySpeedApp(viewModel = viewModel)
        }
    }

    override fun onStop() {
        super.onStop()
        // Never leave background speed transfers active when TV switches away or sleeps
        viewModel.cancelTest()
    }
}

@Composable
private fun ClaySpeedApp(viewModel: SpeedTestViewModel) {
    val liveState by viewModel.liveState.collectAsState()
    val history by viewModel.history.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val networkSnapshot by viewModel.networkSnapshot.collectAsState()
    val discoveredServers by viewModel.discoveredServers.collectAsState()
    val isRefreshingServers by viewModel.isRefreshingServers.collectAsState()
    val inspectedHistory by viewModel.inspectedHistoryResult.collectAsState()

    val reduceMotion = settings.reduceAnimations || viewModel.isSystemReduceMotionEnabled()

    var currentTab by rememberSaveable { mutableStateOf(NavTab.HOME) }
    var showSettings by rememberSaveable { mutableStateOf(false) }

    val homePrimaryButtonFocus = remember { FocusRequester() }
    val secondaryContentFocus = remember { FocusRequester() }
    val settingsButtonFocus = remember { FocusRequester() }
    val sidebarFocusMap = remember {
        NavTab.entries.associateWith { FocusRequester() }
    }

    var restoreHomeFocusOnReturn by remember { mutableStateOf(false) }

    // Request focus on Start Test when launching
    LaunchedEffect(Unit) {
        homePrimaryButtonFocus.requestFocus()
    }

    LaunchedEffect(currentTab) {
        if (currentTab == NavTab.INFO) {
            viewModel.refreshNetworkSnapshot()
        }
        if (currentTab == NavTab.HOME && restoreHomeFocusOnReturn) {
            restoreHomeFocusOnReturn = false
            // Allow AnimatedContent to attach HomeScreen before requesting focus
            kotlinx.coroutines.delay(50L)
            runCatching { homePrimaryButtonFocus.requestFocus() }
        }
    }

    // Standard Android TV Back button handling via Jetpack Compose BackHandler
    BackHandler(enabled = showSettings || currentTab != NavTab.HOME) {
        when {
            showSettings -> {
                showSettings = false
                runCatching { settingsButtonFocus.requestFocus() }
            }
            currentTab != NavTab.HOME -> {
                restoreHomeFocusOnReturn = true
                currentTab = NavTab.HOME
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ClayPalette.Background)
    ) {
        // TV-safe margin container
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 38.dp, vertical = 26.dp)
        ) {
            // Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Aligns above the 74.dp left sidebar column
                    Box(
                        modifier = Modifier.width(74.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ClayWifiIcon(
                            tint = ClayPalette.DeepOlive,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(24.dp))
                    Column {
                        BasicText(
                            text = "Internet Speed Tester",
                            style = TextStyle(
                                color = ClayPalette.TextPrimary,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        BasicText(
                            text = "Check your TV's internet speed",
                            style = TextStyle(
                                color = ClayPalette.TextSecondary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }

                // Rounded Clay Settings Button
                ClayFocusableButton(
                    onClick = { showSettings = true },
                    focusRequester = settingsButtonFocus,
                    tone = ClayTone.Cream,
                    cornerRadius = 28.dp,
                    reduceMotion = reduceMotion,
                    modifier = Modifier
                        .size(56.dp)
                        .focusProperties {
                            down = if (currentTab == NavTab.HOME) {
                                homePrimaryButtonFocus
                            } else {
                                secondaryContentFocus
                            }
                            left = sidebarFocusMap.getValue(currentTab)
                        }
                ) {
                    ClaySettingsIcon(
                        tint = ClayPalette.DeepOlive,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Main Body: Left Sidebar + Active Screen Content
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Navigation Sidebar
                Column(
                    modifier = Modifier
                        .width(74.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val tabs = NavTab.entries
                    tabs.forEachIndexed { idx, tab ->
                        val selected = currentTab == tab
                        val rightTarget = if (tab == NavTab.HOME && currentTab == NavTab.HOME) {
                            homePrimaryButtonFocus
                        } else {
                            secondaryContentFocus
                        }

                        ClayFocusableButton(
                            onClick = {
                                if (tab != NavTab.ANALYTICS) {
                                    viewModel.inspectHistoryResult(null)
                                }
                                currentTab = tab
                            },
                            focusRequester = sidebarFocusMap.getValue(tab),
                            tone = if (selected) ClayTone.Sage else ClayTone.Cream,
                            cornerRadius = 22.dp,
                            reduceMotion = reduceMotion,
                            modifier = Modifier
                                .size(74.dp)
                                .focusProperties {
                                    up = if (idx == 0) settingsButtonFocus else sidebarFocusMap.getValue(tabs[idx - 1])
                                    down = if (idx == tabs.lastIndex) sidebarFocusMap.getValue(tab) else sidebarFocusMap.getValue(tabs[idx + 1])
                                    right = if (currentTab == NavTab.HOME) homePrimaryButtonFocus else rightTarget
                                }
                        ) {
                            val iconTint = if (selected) ClayPalette.ButtonText else ClayPalette.DeepOlive
                            when (tab) {
                                NavTab.HOME -> ClayHomeIcon(tint = iconTint, modifier = Modifier.size(30.dp))
                                NavTab.ANALYTICS -> ClayAnalyticsIcon(tint = iconTint, modifier = Modifier.size(30.dp))
                                NavTab.HISTORY -> ClayHistoryIcon(tint = iconTint, modifier = Modifier.size(30.dp))
                                NavTab.INFO -> ClayInfoIcon(tint = iconTint, modifier = Modifier.size(30.dp))
                            }
                        }

                        if (idx < tabs.lastIndex) {
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.width(24.dp))

                // Page Content with Soft Slide & Fade Transition
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = {
                            if (reduceMotion) {
                                fadeIn(tween(60)) togetherWith fadeOut(tween(60))
                            } else {
                                (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 18 }) togetherWith
                                    (fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 24 })
                            }
                        },
                        label = "tabTransition"
                    ) { tab ->
                        val activeSidebarFocus = sidebarFocusMap.getValue(tab)
                        when (tab) {
                            NavTab.HOME -> HomeScreen(
                                liveState = liveState,
                                speedUnit = settings.speedUnit,
                                reduceMotion = reduceMotion,
                                primaryButtonFocusRequester = homePrimaryButtonFocus,
                                sidebarFocusRequester = activeSidebarFocus,
                                settingsFocusRequester = settingsButtonFocus,
                                onPrimaryAction = { viewModel.startOrCancelTest() }
                            )
                            NavTab.ANALYTICS -> AnalyticsScreen(
                                liveState = liveState,
                                latestHistory = history.firstOrNull(),
                                inspectedResult = inspectedHistory,
                                speedUnit = settings.speedUnit,
                                reduceMotion = reduceMotion,
                                sidebarFocusRequester = activeSidebarFocus,
                                primaryContentFocusRequester = secondaryContentFocus,
                                onRunTestClick = {
                                    currentTab = NavTab.HOME
                                    viewModel.startTest()
                                }
                            )
                            NavTab.HISTORY -> HistoryScreen(
                                results = history,
                                speedUnit = settings.speedUnit,
                                reduceMotion = reduceMotion,
                                sidebarFocusRequester = activeSidebarFocus,
                                primaryContentFocusRequester = secondaryContentFocus,
                                onInspectAnalytics = { item ->
                                    viewModel.inspectHistoryResult(item)
                                    currentTab = NavTab.ANALYTICS
                                },
                                onDeleteResult = { id -> viewModel.deleteHistoryResult(id) },
                                onClearAll = { viewModel.clearHistory() },
                                onRunTestClick = {
                                    currentTab = NavTab.HOME
                                    viewModel.startTest()
                                }
                            )
                            NavTab.INFO -> InfoScreen(
                                snapshot = networkSnapshot,
                                activeServer = liveState.activeServer,
                                preferredServerMachine = settings.preferredServerMachine,
                                reduceMotion = reduceMotion,
                                sidebarFocusRequester = activeSidebarFocus,
                                primaryContentFocusRequester = secondaryContentFocus,
                                onRefreshNetwork = { viewModel.refreshNetworkSnapshot() },
                                onCheckPublicIp = { viewModel.checkPublicIp() }
                            )
                        }
                    }
                }
            }
        }

        // Settings Modal Overlay
        if (showSettings) {
            SettingsOverlay(
                settings = settings,
                discoveredServers = discoveredServers,
                isRefreshingServers = isRefreshingServers,
                reduceMotion = reduceMotion,
                onSelectSpeedUnit = { viewModel.setSpeedUnit(it) },
                onSelectReduceAnimations = { viewModel.setReduceAnimations(it) },
                onSelectDataSaver = { viewModel.setDataSaverMode(it) },
                onSelectServer = { viewModel.setPreferredServer(it) },
                onRefreshServers = { viewModel.refreshAvailableServers() },
                onClearHistory = { viewModel.clearHistory() },
                onClose = {
                    showSettings = false
                    settingsButtonFocus.requestFocus()
                }
            )
        }
    }
}
