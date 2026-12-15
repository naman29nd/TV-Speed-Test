package com.clayspeed.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.CompositionLocalProvider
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
import com.clayspeed.tv.domain.SpeedTestResult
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
import com.clayspeed.tv.ui.components.LocalModalBlocked
import com.clayspeed.tv.ui.components.UpdateBannerBar
import com.clayspeed.tv.ui.components.UpdateChangelogDialog
import com.clayspeed.tv.ui.components.claySurface
import com.clayspeed.tv.ui.screens.AnalyticsScreen
import com.clayspeed.tv.ui.screens.ConfirmClearDialog
import com.clayspeed.tv.ui.screens.HistoryDetailDialog
import com.clayspeed.tv.ui.screens.HistoryScreen
import com.clayspeed.tv.ui.screens.HomeScreen
import com.clayspeed.tv.ui.screens.InfoScreen
import com.clayspeed.tv.ui.screens.SettingsOverlay
import com.clayspeed.tv.ui.theme.ClayPalette
import com.clayspeed.tv.update.UpdateUiState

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

    override fun onResume() {
        super.onResume()
        viewModel.retryPendingInstallIfAllowed()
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
    val updateState by viewModel.updateState.collectAsState()

    val reduceMotion = settings.reduceAnimations || viewModel.isSystemReduceMotionEnabled()

    var currentTab by rememberSaveable { mutableStateOf(NavTab.HOME) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showUpdateChangelog by rememberSaveable { mutableStateOf(false) }
    var selectedHistoryDialogItem by remember { mutableStateOf<SpeedTestResult?>(null) }
    var showClearHistoryConfirm by rememberSaveable { mutableStateOf(false) }

    val homePrimaryButtonFocus = remember { FocusRequester() }
    val secondaryContentFocus = remember { FocusRequester() }
    val historyClearAllFocus = remember { FocusRequester() }
    val settingsButtonFocus = remember { FocusRequester() }
    val updateBannerUpdateFocus = remember { FocusRequester() }
    val updateBannerInfoFocus = remember { FocusRequester() }
    val sidebarFocusMap = remember {
        NavTab.entries.associateWith { FocusRequester() }
    }

    var restoreHomeFocusOnReturn by remember { mutableStateOf(false) }
    var restoreSettingsFocusOnClose by remember { mutableStateOf(false) }
    var restoreUpdateInfoFocusOnClose by remember { mutableStateOf(false) }
    var restoreHistoryFocusTarget by remember { mutableStateOf<FocusRequester?>(null) }

    val showUpdateBar = updateState is UpdateUiState.Available ||
        updateState is UpdateUiState.Downloading ||
        updateState is UpdateUiState.Error

    val activeUpdateInfo = when (val s = updateState) {
        is UpdateUiState.Available -> s.info
        is UpdateUiState.Downloading -> s.info
        is UpdateUiState.Error -> s.info
        else -> null
    }

    val hasHistoryModal = selectedHistoryDialogItem != null || showClearHistoryConfirm
    val anyOverlayOpen = showSettings || showUpdateChangelog || hasHistoryModal

    // Request focus on Start Test when launching
    LaunchedEffect(Unit) {
        homePrimaryButtonFocus.requestFocus()
    }

    LaunchedEffect(currentTab) {
        if (currentTab != NavTab.HISTORY) {
            selectedHistoryDialogItem = null
            showClearHistoryConfirm = false
        }
        if (currentTab == NavTab.INFO) {
            viewModel.refreshNetworkSnapshot()
        }
        if (currentTab == NavTab.HOME && restoreHomeFocusOnReturn) {
            restoreHomeFocusOnReturn = false
            kotlinx.coroutines.delay(50L)
            runCatching { homePrimaryButtonFocus.requestFocus() }
        }
    }

    LaunchedEffect(hasHistoryModal) {
        if (!hasHistoryModal && restoreHistoryFocusTarget != null) {
            val target = restoreHistoryFocusTarget
            restoreHistoryFocusTarget = null
            kotlinx.coroutines.delay(40L)
            runCatching { target?.requestFocus() }
        }
    }

    LaunchedEffect(showSettings) {
        if (!showSettings && restoreSettingsFocusOnClose) {
            restoreSettingsFocusOnClose = false
            kotlinx.coroutines.delay(40L)
            runCatching { settingsButtonFocus.requestFocus() }
        }
    }

    LaunchedEffect(showUpdateChangelog) {
        if (!showUpdateChangelog && restoreUpdateInfoFocusOnClose) {
            restoreUpdateInfoFocusOnClose = false
            kotlinx.coroutines.delay(40L)
            runCatching { updateBannerInfoFocus.requestFocus() }
        }
    }

    // Standard Android TV Back button handling via Jetpack Compose BackHandler
    BackHandler(enabled = showClearHistoryConfirm || selectedHistoryDialogItem != null || showUpdateChangelog || showSettings || currentTab != NavTab.HOME) {
        when {
            showClearHistoryConfirm -> showClearHistoryConfirm = false
            selectedHistoryDialogItem != null -> selectedHistoryDialogItem = null
            showUpdateChangelog -> {
                restoreUpdateInfoFocusOnClose = true
                showUpdateChangelog = false
            }
            showSettings -> {
                restoreSettingsFocusOnClose = true
                showSettings = false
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
        // Background UI tree: strictly blocked from D-pad focus whenever a popup/modal is open
        CompositionLocalProvider(LocalModalBlocked provides anyOverlayOpen) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = 38.dp,
                        vertical = if (showUpdateBar) 16.dp else 26.dp
                    )
            ) {
                // Nuvio-style top update banner (shown only when a newer GitHub Release exists)
                AnimatedVisibility(
                    visible = showUpdateBar,
                    enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                    exit = fadeOut(tween(140)) + shrinkVertically(tween(160))
                ) {
                    Column {
                        UpdateBannerBar(
                            updateState = updateState,
                            reduceMotion = reduceMotion,
                            updateButtonFocusRequester = updateBannerUpdateFocus,
                            infoButtonFocusRequester = updateBannerInfoFocus,
                            downFocusTarget = settingsButtonFocus,
                            onUpdateClick = { viewModel.startUpdateDownload() },
                            onInfoClick = { showUpdateChangelog = true },
                            onDismissClick = {
                                viewModel.dismissUpdateBanner()
                                runCatching {
                                    if (currentTab == NavTab.HOME) homePrimaryButtonFocus.requestFocus()
                                    else settingsButtonFocus.requestFocus()
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }

                // Top Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (showUpdateBar) 60.dp else 68.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Aligns above the 74.dp left sidebar column inside a sculpted clay badge
                        Box(
                            modifier = Modifier.width(74.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .claySurface(cornerRadius = 28.dp, tone = ClayTone.Cream),
                                contentAlignment = Alignment.Center
                            ) {
                                ClayWifiIcon(
                                    tint = ClayPalette.DeepOlive,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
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
                                if (showUpdateBar) {
                                    up = updateBannerUpdateFocus
                                }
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

                Spacer(modifier = Modifier.height(if (showUpdateBar) 12.dp else 18.dp))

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
                                        up = if (idx == 0) {
                                            if (showUpdateBar) updateBannerUpdateFocus else settingsButtonFocus
                                        } else {
                                            sidebarFocusMap.getValue(tabs[idx - 1])
                                        }
                                        down = if (idx == tabs.lastIndex) sidebarFocusMap.getValue(tab) else sidebarFocusMap.getValue(tabs[idx + 1])
                                        right = if (currentTab == NavTab.HOME) homePrimaryButtonFocus else rightTarget
                                    }
                            ) {
                                val iconTint = if (selected) ClayPalette.ButtonText else ClayPalette.DeepOlive
                                when (tab) {
                                    NavTab.HOME -> ClayHomeIcon(tint = iconTint, modifier = Modifier.size(36.dp))
                                    NavTab.ANALYTICS -> ClayAnalyticsIcon(tint = iconTint, modifier = Modifier.size(36.dp))
                                    NavTab.HISTORY -> ClayHistoryIcon(tint = iconTint, modifier = Modifier.size(36.dp))
                                    NavTab.INFO -> ClayInfoIcon(tint = iconTint, modifier = Modifier.size(36.dp))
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
                                    clearAllButtonFocus = historyClearAllFocus,
                                    onOpenDetails = { item ->
                                        restoreHistoryFocusTarget = secondaryContentFocus
                                        selectedHistoryDialogItem = item
                                    },
                                    onRequestClearAll = {
                                        restoreHistoryFocusTarget = historyClearAllFocus
                                        showClearHistoryConfirm = true
                                    },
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
        }

        // Settings Modal Overlay (focus trapped inside ClayModalContainer)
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
                    restoreSettingsFocusOnClose = true
                    showSettings = false
                }
            )
        }

        // Update Changelog Modal Overlay (focus trapped inside ClayModalContainer)
        if (showUpdateChangelog && activeUpdateInfo != null) {
            UpdateChangelogDialog(
                info = activeUpdateInfo,
                isDownloading = updateState is UpdateUiState.Downloading,
                downloadProgress = (updateState as? UpdateUiState.Downloading)?.progressPercent,
                reduceMotion = reduceMotion,
                onUpdateNow = {
                    restoreUpdateInfoFocusOnClose = true
                    showUpdateChangelog = false
                    viewModel.startUpdateDownload()
                },
                onDismiss = {
                    restoreUpdateInfoFocusOnClose = true
                    showUpdateChangelog = false
                }
            )
        }

        // History Detail Modal Overlay (full-screen scrim + focus trapped)
        selectedHistoryDialogItem?.let { item ->
            HistoryDetailDialog(
                result = item,
                speedUnit = settings.speedUnit,
                reduceMotion = reduceMotion,
                onInspect = {
                    selectedHistoryDialogItem = null
                    viewModel.inspectHistoryResult(item)
                    currentTab = NavTab.ANALYTICS
                },
                onDelete = {
                    selectedHistoryDialogItem = null
                    viewModel.deleteHistoryResult(item.id)
                },
                onDismiss = { selectedHistoryDialogItem = null }
            )
        }

        // Clear History Confirmation Overlay (full-screen scrim + focus trapped)
        if (showClearHistoryConfirm) {
            ConfirmClearDialog(
                reduceMotion = reduceMotion,
                onConfirm = {
                    showClearHistoryConfirm = false
                    viewModel.clearHistory()
                },
                onDismiss = { showClearHistoryConfirm = false }
            )
        }
    }
}
