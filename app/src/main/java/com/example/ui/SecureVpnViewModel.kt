package com.example.ui

import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SecureVpnApplication
import com.example.data.local.VpnPreferencesRepository
import com.example.data.model.ConnectionProgress
import com.example.data.model.CountryGroup
import com.example.data.model.DiagnosticsResult
import com.example.data.model.DnsMode
import com.example.data.model.InstalledAppInfo
import com.example.data.model.PublicIpInfo
import com.example.data.model.TrafficMetrics
import com.example.data.model.VpnConnectionState
import com.example.data.model.VpnServer
import com.example.data.model.VpnSessionRecord
import com.example.data.model.VpnSettings
import com.example.data.remote.IpLookupClient
import com.example.data.remote.OvpnConfigSanitizer
import com.example.data.remote.VpnGateClient
import com.example.vpn.VpnController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class BottomNavTab {
    HOME, STATS, UPGRADE, HELP
}

class SecureVpnViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefsRepo = VpnPreferencesRepository(appContext)
    private val vpnGateClient = VpnGateClient()
    private val ipLookupClient = IpLookupClient()

    private lateinit var vpnController: VpnController

    private val _activeTab = MutableStateFlow(BottomNavTab.HOME)
    val activeTab: StateFlow<BottomNavTab> = _activeTab.asStateFlow()

    private val _liveServers = MutableStateFlow<List<VpnServer>>(emptyList())
    private val _isRefreshingServers = MutableStateFlow(false)
    val isRefreshingServers: StateFlow<Boolean> = _isRefreshingServers.asStateFlow()

    private val _isPingingServers = MutableStateFlow(false)
    val isPingingServers: StateFlow<Boolean> = _isPingingServers.asStateFlow()

    private val _serverLoadError = MutableStateFlow<String?>(null)
    val serverLoadError: StateFlow<String?> = _serverLoadError.asStateFlow()

    private val _publicIpInfo = MutableStateFlow(PublicIpInfo(isLoading = true))
    val publicIpInfo: StateFlow<PublicIpInfo> = _publicIpInfo.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _openVpnLogs = MutableStateFlow<List<String>>(emptyList())
    val openVpnLogs: StateFlow<List<String>> = _openVpnLogs.asStateFlow()

    private val _diagnosticsResult = MutableStateFlow<DiagnosticsResult?>(null)
    val diagnosticsResult: StateFlow<DiagnosticsResult?> = _diagnosticsResult.asStateFlow()

    private val _isRunningDiagnostics = MutableStateFlow(false)
    val isRunningDiagnostics: StateFlow<Boolean> = _isRunningDiagnostics.asStateFlow()

    private val _uiMessage = MutableStateFlow<String?>(null)
    val uiMessage: StateFlow<String?> = _uiMessage.asStateFlow()

    val settings: StateFlow<VpnSettings> = prefsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, VpnSettings())

    val customProfiles: StateFlow<List<VpnServer>> = prefsRepo.customProfilesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val sessionHistory: StateFlow<List<VpnSessionRecord>> = prefsRepo.sessionHistoryFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allServers: StateFlow<List<VpnServer>> = combine(
        customProfiles,
        _liveServers,
        prefsRepo.cachedServersFlow
    ) { custom, live, cached ->
        val networkServers = if (live.isNotEmpty()) live else cached
        custom + networkServers
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val countryGroups: StateFlow<List<CountryGroup>> = allServers
        .map { servers -> VpnGateClient.groupByCountry(servers) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val selectedServer: StateFlow<VpnServer?> = combine(
        allServers,
        prefsRepo.selectedServerIdFlow
    ) { servers, selectedId ->
        servers.firstOrNull { it.id == selectedId } ?: servers.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val connectionState: StateFlow<VpnConnectionState>
    val connectionProgress: StateFlow<ConnectionProgress>
    val trafficMetrics: StateFlow<TrafficMetrics>

    init {
        vpnController = VpnController(
            context = appContext,
            vpnGateClient = vpnGateClient,
            onConnectedCallback = {
                viewModelScope.launch {
                    delay(1600L)
                    refreshPublicIp(retryIfSame = true)
                    refreshLogs()
                }
            },
            onLogsUpdatedCallback = {
                refreshLogs()
            },
            onSessionFinishedCallback = { record ->
                viewModelScope.launch {
                    prefsRepo.appendSessionRecord(record)
                    delay(900L)
                    refreshPublicIp(retryIfSame = false)
                    refreshLogs()
                }
            }
        )
        connectionState = vpnController.connectionState
        connectionProgress = vpnController.connectionProgress
        trafficMetrics = vpnController.trafficMetrics

        viewModelScope.launch {
            val currentSettings = prefsRepo.settingsFlow.first()
            SecureVpnApplication.writeExcludedPackages(appContext, currentSettings.excludedPackages)
        }

        refreshLiveServers()
        refreshPublicIp(retryIfSame = false)
        refreshLogs()
    }

    fun selectTab(tab: BottomNavTab) {
        _activeTab.value = tab
        if (tab == BottomNavTab.STATS) {
            refreshLogs()
        } else if (tab == BottomNavTab.UPGRADE && _installedApps.value.isEmpty()) {
            loadInstalledApps()
        }
    }

    fun selectServer(server: VpnServer) {
        viewModelScope.launch {
            prefsRepo.setSelectedServerId(server.id)
        }
    }

    fun connectSelectedOrServer(targetServer: VpnServer? = null) {
        val server = targetServer ?: selectedServer.value
        if (server == null) {
            _uiMessage.value = "Fetching live VPN servers first. Please wait or import a .ovpn profile."
            refreshLiveServers()
            return
        }
        viewModelScope.launch {
            prefsRepo.setSelectedServerId(server.id)
        }
        val sameCountryFallbacks = allServers.value.filter {
            it.id != server.id && it.countryShort == server.countryShort
        }
        val otherFallbacks = allServers.value.filter {
            it.id != server.id && it.countryShort != server.countryShort
        }
        vpnController.connect(
            server = server,
            settings = settings.value,
            fallbackServers = sameCountryFallbacks + otherFallbacks
        )
    }

    fun connectToCountry(countryShort: String) {
        val group = countryGroups.value.firstOrNull { it.countryShort == countryShort }
        val target = group?.bestServer ?: allServers.value.firstOrNull { it.countryShort == countryShort }
        if (target != null) {
            connectSelectedOrServer(target)
        } else {
            _uiMessage.value = "No live servers currently listed for $countryShort. Refreshing list…"
            refreshLiveServers()
        }
    }

    fun disconnect() {
        vpnController.disconnect()
    }

    fun refreshLiveServers() {
        if (_isRefreshingServers.value) return
        viewModelScope.launch {
            _isRefreshingServers.value = true
            _serverLoadError.value = null
            val result = vpnGateClient.fetchLiveServers()
            result.onSuccess { servers ->
                _liveServers.value = servers
                prefsRepo.saveCachedServers(servers)
                _isRefreshingServers.value = false
                measureTopServerLatencies(servers)
            }.onFailure { err ->
                _serverLoadError.value = err.message ?: "Unable to fetch live servers"
                _isRefreshingServers.value = false
            }
        }
    }

    fun measureTopServerLatencies(servers: List<VpnServer> = _liveServers.value) {
        if (_isPingingServers.value || servers.isEmpty()) return
        viewModelScope.launch {
            _isPingingServers.value = true
            val latencies = vpnGateClient.measureBatchLatencies(servers, limit = 40)
            _liveServers.value = _liveServers.value.map { srv ->
                if (latencies.containsKey(srv.id)) {
                    val measured = latencies[srv.id]
                    srv.copy(measuredPingMs = measured ?: srv.pingMs)
                } else {
                    srv
                }
            }.sortedWith(
                compareBy<VpnServer> { it.measuredPingMs == null }
                    .thenBy { it.effectivePingMs }
                    .thenByDescending { it.speedBps }
            )
            _isPingingServers.value = false
        }
    }

    fun refreshPublicIp(retryIfSame: Boolean = false) {
        viewModelScope.launch {
            val previousIp = _publicIpInfo.value.ip
            _publicIpInfo.value = _publicIpInfo.value.copy(isLoading = true, error = null)
            var info = ipLookupClient.fetchPublicIp()
            if (retryIfSame && previousIp.isNotBlank() && info.ip == previousIp) {
                delay(2000L)
                info = ipLookupClient.fetchPublicIp()
            }
            _publicIpInfo.value = info
            if (info.ip.isNotBlank()) {
                vpnController.updateVerifiedExitIp(info.ip, info.country)
            }
        }
    }

    fun importOvpnUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val content = withContext(Dispatchers.IO) {
                    appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }
                if (content.isNullOrBlank() || (!content.contains("remote ") && !content.contains("<ca>"))) {
                    _uiMessage.value = "Invalid .ovpn file: missing OpenVPN remote or certificate directives."
                    return@launch
                }
                val fileName = resolveDisplayName(uri) ?: "Custom Profile"
                val cleanName = fileName.removeSuffix(".ovpn").ifBlank { "Custom Profile" }
                val endpoint = OvpnConfigSanitizer.extractEndpoint(content)
                val customServer = VpnServer(
                    id = "custom_${UUID.randomUUID()}",
                    hostName = cleanName,
                    ip = endpoint.ip.ifBlank { "Custom Host" },
                    port = endpoint.port,
                    protocol = endpoint.protocol,
                    score = Long.MAX_VALUE,
                    pingMs = 0,
                    speedBps = 0L,
                    countryLong = "Custom Profile",
                    countryShort = "OVPN",
                    numVpnSessions = 0,
                    uptimeMs = 0L,
                    operator = "Imported .ovpn",
                    ovpnConfig = content,
                    isCustom = true
                )
                prefsRepo.addCustomProfile(customServer)
                _uiMessage.value = "Imported \"$cleanName\" (${endpoint.ip}:${endpoint.port} ${endpoint.protocol})."
            } catch (e: Exception) {
                _uiMessage.value = "Failed to import .ovpn: ${e.message ?: "Read error"}"
            }
        }
    }

    fun removeCustomProfile(serverId: String) {
        viewModelScope.launch {
            prefsRepo.removeCustomProfile(serverId)
        }
    }

    fun updateDnsMode(dnsMode: DnsMode) {
        viewModelScope.launch {
            prefsRepo.updateDnsMode(dnsMode)
        }
    }

    fun updateAutoFallback(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateAutoFallback(enabled)
        }
    }

    fun updateAllowLanBypass(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateAllowLanBypass(enabled)
        }
    }

    fun toggleExcludedPackage(packageName: String) {
        viewModelScope.launch {
            prefsRepo.toggleExcludedPackage(packageName)
            _installedApps.value = _installedApps.value.map { app ->
                if (app.packageName == packageName) app.copy(isExcluded = !app.isExcluded) else app
            }
        }
    }

    fun loadInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            val pm = appContext.packageManager
            val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(launcherIntent, 0)
            }
            val excluded = settings.value.excludedPackages
            val apps = resolved
                .mapNotNull { info ->
                    val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                    if (pkg == appContext.packageName) return@mapNotNull null
                    val label = info.loadLabel(pm).toString()
                    InstalledAppInfo(
                        packageName = pkg,
                        label = label,
                        isExcluded = pkg in excluded
                    )
                }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase() }
            _installedApps.value = apps
        }
    }

    fun clearSessionHistory() {
        viewModelScope.launch {
            prefsRepo.clearSessionHistory()
        }
    }

    fun refreshLogs() {
        viewModelScope.launch(Dispatchers.IO) {
            _openVpnLogs.value = SecureVpnApplication.readRecentLogs(appContext, maxLines = 120)
        }
    }

    fun clearLogs() {
        viewModelScope.launch(Dispatchers.IO) {
            SecureVpnApplication.clearLogs(appContext)
            _openVpnLogs.value = emptyList()
        }
    }

    fun runDiagnostics() {
        if (_isRunningDiagnostics.value) return
        viewModelScope.launch {
            _isRunningDiagnostics.value = true
            val (vgOk, vgLatency) = vpnGateClient.checkReachability()
            val ipInfo = ipLookupClient.fetchPublicIp()
            val vpnGranted = VpnService.prepare(appContext) == null
            val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    appContext,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
            _diagnosticsResult.value = DiagnosticsResult(
                vpnGateReachable = vgOk,
                vpnGateLatencyMs = vgLatency,
                ipApiReachable = ipInfo.ip.isNotBlank(),
                currentIp = ipInfo.ip.ifBlank { null },
                vpnPermissionGranted = vpnGranted,
                notificationPermissionGranted = notifGranted,
                checkedAtMs = System.currentTimeMillis()
            )
            _isRunningDiagnostics.value = false
        }
    }

    fun consumeUiMessage() {
        _uiMessage.value = null
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return try {
            appContext.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        } catch (_: Exception) {
            null
        }
    }
}
