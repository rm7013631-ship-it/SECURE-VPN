package com.example

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.VpnConnectionState
import com.example.data.model.VpnServer
import com.example.ui.BottomNavTab
import com.example.ui.SecureVpnViewModel
import com.example.ui.components.SecureVpnBottomBar
import com.example.ui.screens.ConnectionProgressSheet
import com.example.ui.screens.HelpScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProToolsScreen
import com.example.ui.screens.ServerListSheet
import com.example.ui.screens.SettingsSheet
import com.example.ui.screens.StatsScreen
import com.example.ui.theme.DeepSpaceBg
import com.example.ui.theme.SecureVpnTheme

class MainActivity : ComponentActivity() {

    private val viewModel: SecureVpnViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(DeepSpaceBg.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(DeepSpaceBg.toArgb())
        )
        setContent {
            SecureVpnTheme {
                SecureVpnApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun SecureVpnApp(viewModel: SecureVpnViewModel) {
    val context = LocalContext.current

    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
    val connectionProgress by viewModel.connectionProgress.collectAsStateWithLifecycle()
    val selectedServer by viewModel.selectedServer.collectAsStateWithLifecycle()
    val allServers by viewModel.allServers.collectAsStateWithLifecycle()
    val countryGroups by viewModel.countryGroups.collectAsStateWithLifecycle()
    val customProfiles by viewModel.customProfiles.collectAsStateWithLifecycle()
    val trafficMetrics by viewModel.trafficMetrics.collectAsStateWithLifecycle()
    val publicIpInfo by viewModel.publicIpInfo.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sessionHistory by viewModel.sessionHistory.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val openVpnLogs by viewModel.openVpnLogs.collectAsStateWithLifecycle()
    val diagnosticsResult by viewModel.diagnosticsResult.collectAsStateWithLifecycle()
    val isRefreshingServers by viewModel.isRefreshingServers.collectAsStateWithLifecycle()
    val isPingingServers by viewModel.isPingingServers.collectAsStateWithLifecycle()
    val isRunningDiagnostics by viewModel.isRunningDiagnostics.collectAsStateWithLifecycle()
    val serverLoadError by viewModel.serverLoadError.collectAsStateWithLifecycle()
    val uiMessage by viewModel.uiMessage.collectAsStateWithLifecycle()

    var showServerListSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showProgressSheet by remember { mutableStateOf(false) }
    var pendingConnectServer by remember { mutableStateOf<VpnServer?>(null) }
    var pendingConnectCountry by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiMessage) {
        uiMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeUiMessage()
        }
    }

    fun executePendingConnect() {
        val country = pendingConnectCountry
        val server = pendingConnectServer
        pendingConnectCountry = null
        pendingConnectServer = null
        if (country != null) {
            viewModel.connectToCountry(country)
        } else {
            viewModel.connectSelectedOrServer(server)
        }
    }

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            executePendingConnect()
        } else {
            pendingConnectServer = null
            pendingConnectCountry = null
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Proceed with VPN preparation regardless of notification choice
        val vpnIntent = VpnService.prepare(context)
        if (vpnIntent != null) {
            vpnPermissionLauncher.launch(vpnIntent)
        } else {
            executePendingConnect()
        }
    }

    val ovpnPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importOvpnUri(it) }
    }

    fun startVpnWithPermissions(targetServer: VpnServer?, targetCountryShort: String? = null) {
        pendingConnectServer = targetServer
        pendingConnectCountry = targetCountryShort
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasNotif = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasNotif) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        val vpnIntent = VpnService.prepare(context)
        if (vpnIntent != null) {
            vpnPermissionLauncher.launch(vpnIntent)
        } else {
            executePendingConnect()
        }
    }

    if (activeTab != BottomNavTab.HOME) {
        BackHandler {
            viewModel.selectTab(BottomNavTab.HOME)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = DeepSpaceBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            SecureVpnBottomBar(
                activeTab = activeTab,
                onSelectTab = { viewModel.selectTab(it) }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            when (activeTab) {
                BottomNavTab.HOME -> HomeScreen(
                    connectionState = connectionState,
                    connectionProgress = connectionProgress,
                    selectedServer = selectedServer,
                    countryGroups = countryGroups,
                    trafficMetrics = trafficMetrics,
                    publicIpInfo = publicIpInfo,
                    settings = settings,
                    isRefreshingServers = isRefreshingServers,
                    serverCount = allServers.size,
                    onToggleConnect = {
                        when (connectionState) {
                            is VpnConnectionState.Connected,
                            is VpnConnectionState.Connecting -> viewModel.disconnect()
                            is VpnConnectionState.Disconnecting -> Unit
                            else -> startVpnWithPermissions(null)
                        }
                    },
                    onSelectCountry = { countryShort ->
                        startVpnWithPermissions(null, targetCountryShort = countryShort)
                    },
                    onOpenProgressSheet = {
                        viewModel.refreshLogs()
                        showProgressSheet = true
                    },
                    onOpenServerList = { showServerListSheet = true },
                    onOpenStats = { viewModel.selectTab(BottomNavTab.STATS) },
                    onOpenProTools = { viewModel.selectTab(BottomNavTab.UPGRADE) },
                    onOpenSettings = { showSettingsSheet = true },
                    onRefreshIp = { viewModel.refreshPublicIp() },
                    onRefreshServers = { viewModel.refreshLiveServers() }
                )

                BottomNavTab.STATS -> StatsScreen(
                    connectionState = connectionState,
                    publicIpInfo = publicIpInfo,
                    trafficMetrics = trafficMetrics,
                    sessionHistory = sessionHistory,
                    openVpnLogs = openVpnLogs,
                    onRefreshIp = { viewModel.refreshPublicIp() },
                    onClearHistory = { viewModel.clearSessionHistory() },
                    onRefreshLogs = { viewModel.refreshLogs() },
                    onClearLogs = { viewModel.clearLogs() }
                )

                BottomNavTab.UPGRADE -> ProToolsScreen(
                    settings = settings,
                    customProfiles = customProfiles,
                    installedApps = installedApps,
                    onSelectDnsMode = { viewModel.updateDnsMode(it) },
                    onImportOvpn = { ovpnPickerLauncher.launch(arrayOf("*/*")) },
                    onConnectCustomProfile = { profile ->
                        viewModel.selectServer(profile)
                        viewModel.selectTab(BottomNavTab.HOME)
                        startVpnWithPermissions(profile)
                    },
                    onRemoveCustomProfile = { viewModel.removeCustomProfile(it) },
                    onToggleAppBypass = { viewModel.toggleExcludedPackage(it) },
                    onRefreshApps = { viewModel.loadInstalledApps() }
                )

                BottomNavTab.HELP -> HelpScreen(
                    diagnosticsResult = diagnosticsResult,
                    isRunningDiagnostics = isRunningDiagnostics,
                    onRunDiagnostics = { viewModel.runDiagnostics() }
                )
            }
        }
    }

    if (showServerListSheet) {
        ServerListSheet(
            servers = allServers,
            countryGroups = countryGroups,
            selectedServerId = selectedServer?.id,
            selectedCountryShort = selectedServer?.countryShort,
            isRefreshing = isRefreshingServers,
            isPinging = isPingingServers,
            loadError = serverLoadError,
            onSelectAndConnect = { server ->
                showServerListSheet = false
                viewModel.selectServer(server)
                startVpnWithPermissions(server)
            },
            onSelectCountry = { countryShort ->
                showServerListSheet = false
                startVpnWithPermissions(null, targetCountryShort = countryShort)
            },
            onRefresh = { viewModel.refreshLiveServers() },
            onTestPings = { viewModel.measureTopServerLatencies() },
            onImportOvpn = { ovpnPickerLauncher.launch(arrayOf("*/*")) },
            onRemoveCustom = { viewModel.removeCustomProfile(it) },
            onDismiss = { showServerListSheet = false }
        )
    }

    if (showProgressSheet) {
        ConnectionProgressSheet(
            connectionState = connectionState,
            connectionProgress = connectionProgress,
            selectedServer = selectedServer,
            publicIpInfo = publicIpInfo,
            openVpnLogs = openVpnLogs,
            onToggleConnect = {
                when (connectionState) {
                    is VpnConnectionState.Connected,
                    is VpnConnectionState.Connecting -> viewModel.disconnect()
                    is VpnConnectionState.Disconnecting -> Unit
                    else -> startVpnWithPermissions(null)
                }
            },
            onOpenServerList = { showServerListSheet = true },
            onRefreshLogs = { viewModel.refreshLogs() },
            onClearLogs = { viewModel.clearLogs() },
            onDismiss = { showProgressSheet = false }
        )
    }

    if (showSettingsSheet) {
        SettingsSheet(
            settings = settings,
            onToggleAutoFallback = { viewModel.updateAutoFallback(it) },
            onToggleAllowLanBypass = { viewModel.updateAllowLanBypass(it) },
            onClearLogs = { viewModel.clearLogs() },
            onClearHistory = { viewModel.clearSessionHistory() },
            onDismiss = { showSettingsSheet = false }
        )
    }
}
