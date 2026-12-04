package com.clayspeed.tv.ui

import android.app.Application
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.clayspeed.tv.data.HistoryRepository
import com.clayspeed.tv.data.SettingsRepository
import com.clayspeed.tv.domain.AppSettings
import com.clayspeed.tv.domain.NetworkSnapshot
import com.clayspeed.tv.domain.SpeedScale
import com.clayspeed.tv.domain.SpeedTestLiveState
import com.clayspeed.tv.domain.SpeedTestResult
import com.clayspeed.tv.domain.SpeedTestServer
import com.clayspeed.tv.domain.SpeedUnit
import com.clayspeed.tv.domain.TestErrorType
import com.clayspeed.tv.domain.TestPhase
import com.clayspeed.tv.network.MlabNdt7Provider
import com.clayspeed.tv.network.NetworkInfoProvider
import com.clayspeed.tv.network.SpeedTestOutcome
import com.clayspeed.tv.update.AppUpdater
import com.clayspeed.tv.update.UpdateUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

enum class NavTab {
    HOME,
    ANALYTICS,
    HISTORY,
    INFO
}

class SpeedTestViewModel(application: Application) : AndroidViewModel(application) {

    private val httpClient = MlabNdt7Provider.defaultClient()
    private val provider = MlabNdt7Provider(httpClient = httpClient)
    private val appUpdater = AppUpdater(httpClient = AppUpdater.defaultClient())
    private val historyRepo = HistoryRepository(application)
    private val settingsRepo = SettingsRepository(application)
    private val networkInfo = NetworkInfoProvider(application)

    val history: StateFlow<List<SpeedTestResult>> = historyRepo.results
    val settings: StateFlow<AppSettings> = settingsRepo.settings

    private val _liveState = MutableStateFlow(SpeedTestLiveState())
    val liveState: StateFlow<SpeedTestLiveState> = _liveState.asStateFlow()

    private val _networkSnapshot = MutableStateFlow(networkInfo.captureSnapshot())
    val networkSnapshot: StateFlow<NetworkSnapshot> = _networkSnapshot.asStateFlow()

    private val _discoveredServers = MutableStateFlow<List<SpeedTestServer>>(emptyList())
    val discoveredServers: StateFlow<List<SpeedTestServer>> = _discoveredServers.asStateFlow()

    private val _isRefreshingServers = MutableStateFlow(false)
    val isRefreshingServers: StateFlow<Boolean> = _isRefreshingServers.asStateFlow()

    private val _inspectedHistoryResult = MutableStateFlow<SpeedTestResult?>(null)
    val inspectedHistoryResult: StateFlow<SpeedTestResult?> = _inspectedHistoryResult.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    private var activeTestJob: Job? = null
    private var activeUpdateJob: Job? = null
    private var pendingInstallApk: File? = null
    private var unregisterNetworkObserver: (() -> Unit)? = null

    init {
        viewModelScope.launch {
            historyRepo.loadHistory()
        }
        viewModelScope.launch {
            delay(1200L)
            if (networkInfo.isConnected()) {
                val info = appUpdater.checkForUpdate()
                if (info != null && _updateState.value == UpdateUiState.Idle) {
                    _updateState.value = UpdateUiState.Available(info)
                }
            }
        }
    }

    fun isSystemReduceMotionEnabled(): Boolean {
        return try {
            val scale = Settings.Global.getFloat(
                getApplication<Application>().contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f
        } catch (_: Exception) {
            false
        }
    }

    fun startOrCancelTest() {
        if (_liveState.value.phase.isRunning) {
            cancelTest()
        } else {
            startTest()
        }
    }

    fun startTest() {
        if (activeTestJob?.isActive == true) return

        if (!networkInfo.isConnected()) {
            _liveState.value = SpeedTestLiveState(
                phase = TestPhase.ERROR,
                error = TestErrorType.NO_INTERNET,
                hasCompletedAtLeastOne = _liveState.value.hasCompletedAtLeastOne
            )
            refreshNetworkSnapshot()
            return
        }

        _inspectedHistoryResult.value = null
        val connType = networkInfo.getConnectionTypeLabel()
        val currentSettings = settingsRepo.settings.value

        var abortedByNetworkError: TestErrorType? = null
        unregisterNetworkObserver?.invoke()
        unregisterNetworkObserver = networkInfo.observeActiveNetworkChanges(
            onLost = {
                if (!networkInfo.isConnected()) {
                    abortedByNetworkError = TestErrorType.NO_INTERNET
                    provider.cancelActiveNetworkOps()
                    activeTestJob?.cancel()
                }
            },
            onTransportChanged = {
                abortedByNetworkError = TestErrorType.NETWORK_CHANGED
                provider.cancelActiveNetworkOps()
                activeTestJob?.cancel()
            }
        )

        activeTestJob = viewModelScope.launch {
            _liveState.value = SpeedTestLiveState(
                phase = TestPhase.CONNECTING,
                isLiveResult = true,
                hasCompletedAtLeastOne = _liveState.value.hasCompletedAtLeastOne
            )

            val outcome = provider.runSpeedTest(
                preferredMachine = currentSettings.preferredServerMachine,
                dataSaverMode = currentSettings.dataSaverMode,
                connectionType = connType
            ) { progress ->
                val gaugeFrac = when (progress.phase) {
                    TestPhase.MEASURING_DOWNLOAD, TestPhase.MEASURING_UPLOAD ->
                        SpeedScale.mbpsToFraction(progress.liveGaugeMbps ?: 0.0)
                    TestPhase.MEASURING_LATENCY, TestPhase.MEASURING_JITTER ->
                        SpeedScale.latencyMsToFraction(progress.pingMs ?: 0.0) * 0.25f
                    TestPhase.FINALIZING ->
                        SpeedScale.mbpsToFraction(progress.downloadMbps ?: 0.0)
                    else -> 0f
                }

                _liveState.value = _liveState.value.copy(
                    phase = progress.phase,
                    activeServer = progress.server ?: _liveState.value.activeServer,
                    pingMs = progress.pingMs,
                    jitterMs = progress.jitterMs,
                    downloadMbps = progress.downloadMbps,
                    uploadMbps = progress.uploadMbps,
                    liveGaugeMbps = progress.liveGaugeMbps,
                    liveGaugeFraction = gaugeFrac,
                    loadedLatencyMs = progress.loadedLatencyMs,
                    packetRetransmissionPercent = progress.packetRetransmissionPercent,
                    downloadSeries = progress.downloadSamples,
                    uploadSeries = progress.uploadSamples,
                    error = null,
                    isLiveResult = true
                )
            }

            unregisterNetworkObserver?.invoke()
            unregisterNetworkObserver = null

            when (outcome) {
                is SpeedTestOutcome.Success -> {
                    val saved = historyRepo.saveResult(outcome.result)
                    _liveState.value = SpeedTestLiveState(
                        phase = TestPhase.COMPLETED,
                        pingMs = saved.pingMs,
                        jitterMs = saved.jitterMs,
                        downloadMbps = saved.downloadMbps,
                        uploadMbps = saved.uploadMbps,
                        liveGaugeMbps = saved.downloadMbps,
                        liveGaugeFraction = SpeedScale.mbpsToFraction(saved.downloadMbps),
                        loadedLatencyMs = saved.loadedLatencyMs,
                        packetRetransmissionPercent = saved.packetRetransmissionPercent,
                        stabilityPercent = saved.stabilityPercent,
                        activeServer = _liveState.value.activeServer,
                        downloadSeries = saved.downloadSamples,
                        uploadSeries = saved.uploadSamples,
                        error = null,
                        hasCompletedAtLeastOne = true,
                        isLiveResult = false
                    )
                    refreshNetworkSnapshot()
                }
                is SpeedTestOutcome.Failure -> {
                    _liveState.value = _liveState.value.copy(
                        phase = TestPhase.ERROR,
                        error = abortedByNetworkError ?: outcome.errorType,
                        liveGaugeFraction = 0f,
                        isLiveResult = false
                    )
                    refreshNetworkSnapshot()
                }
                is SpeedTestOutcome.Cancelled -> {
                    val netErr = abortedByNetworkError
                    if (netErr != null) {
                        _liveState.value = _liveState.value.copy(
                            phase = TestPhase.ERROR,
                            error = netErr,
                            liveGaugeFraction = 0f,
                            isLiveResult = false
                        )
                    } else {
                        _liveState.value = _liveState.value.copy(
                            phase = TestPhase.CANCELLED,
                            error = null,
                            liveGaugeFraction = 0f,
                            isLiveResult = false
                        )
                    }
                }
            }
        }
    }

    fun cancelTest() {
        provider.cancelActiveNetworkOps()
        activeTestJob?.cancel()
        unregisterNetworkObserver?.invoke()
        unregisterNetworkObserver = null
        if (_liveState.value.phase.isRunning) {
            _liveState.value = _liveState.value.copy(
                phase = TestPhase.CANCELLED,
                liveGaugeFraction = 0f,
                isLiveResult = false
            )
        }
    }

    fun dismissError() {
        if (_liveState.value.phase == TestPhase.ERROR) {
            _liveState.value = _liveState.value.copy(
                phase = TestPhase.READY,
                error = null
            )
        }
    }

    fun refreshNetworkSnapshot() {
        val currentIp = _networkSnapshot.value.publicIp
        _networkSnapshot.value = networkInfo.captureSnapshot(currentPublicIp = currentIp)
    }

    fun checkPublicIp() {
        if (_networkSnapshot.value.isPublicIpLoading) return
        _networkSnapshot.value = _networkSnapshot.value.copy(isPublicIpLoading = true)
        viewModelScope.launch {
            val ip = networkInfo.fetchPublicIp(httpClient)
            _networkSnapshot.value = networkInfo.captureSnapshot(currentPublicIp = ip)
                .copy(isPublicIpLoading = false)
        }
    }

    fun refreshAvailableServers() {
        if (_isRefreshingServers.value) return
        _isRefreshingServers.value = true
        viewModelScope.launch {
            provider.discoverServers().onSuccess { list ->
                _discoveredServers.value = list
            }
            _isRefreshingServers.value = false
        }
    }

    fun setPreferredServer(machine: String?) = settingsRepo.setPreferredServer(machine)
    fun setSpeedUnit(unit: SpeedUnit) = settingsRepo.setSpeedUnit(unit)
    fun setReduceAnimations(reduce: Boolean) = settingsRepo.setReduceAnimations(reduce)
    fun setDataSaverMode(enabled: Boolean) = settingsRepo.setDataSaverMode(enabled)

    fun inspectHistoryResult(result: SpeedTestResult?) {
        _inspectedHistoryResult.value = result
    }

    fun deleteHistoryResult(id: Long) {
        viewModelScope.launch {
            if (_inspectedHistoryResult.value?.id == id) {
                _inspectedHistoryResult.value = null
            }
            historyRepo.deleteResult(id)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            _inspectedHistoryResult.value = null
            historyRepo.clearAll()
        }
    }

    fun startUpdateDownload() {
        val info = when (val s = _updateState.value) {
            is UpdateUiState.Available -> s.info
            is UpdateUiState.Error -> s.info
            else -> return
        }
        if (activeUpdateJob?.isActive == true) return

        activeUpdateJob = viewModelScope.launch {
            _updateState.value = UpdateUiState.Downloading(info, 0)
            try {
                val app = getApplication<Application>()
                val apkFile = appUpdater.downloadApk(info, app.cacheDir) { pct ->
                    _updateState.value = UpdateUiState.Downloading(info, pct)
                }
                val launchedDirect = AppUpdater.launchInstallerOrPermissionSettings(app, apkFile)
                if (!launchedDirect) {
                    // User was sent to Settings -> Allow install unknown apps; auto-launch on resume
                    pendingInstallApk = apkFile
                }
                _updateState.value = UpdateUiState.Available(info)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _updateState.value = UpdateUiState.Error(
                    info = info,
                    message = e.message?.take(48) ?: "Download error"
                )
            }
        }
    }

    fun retryPendingInstallIfAllowed() {
        val apk = pendingInstallApk ?: return
        val app = getApplication<Application>()
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.O ||
            app.packageManager.canRequestPackageInstalls()
        ) {
            pendingInstallApk = null
            runCatching { AppUpdater.launchInstallerOrPermissionSettings(app, apk) }
        }
    }

    fun dismissUpdateBanner() {
        activeUpdateJob?.cancel()
        pendingInstallApk = null
        _updateState.value = UpdateUiState.Dismissed
    }

    override fun onCleared() {
        cancelTest()
        activeUpdateJob?.cancel()
        super.onCleared()
    }
}
