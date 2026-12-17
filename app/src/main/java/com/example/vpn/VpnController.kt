package com.example.vpn

import android.content.Context
import android.net.TrafficStats
import com.example.SecureVpnApplication
import com.example.data.model.ConnectionProgress
import com.example.data.model.ConnectionStage
import com.example.data.model.TrafficMetrics
import com.example.data.model.VpnConnectionState
import com.example.data.model.VpnServer
import com.example.data.model.VpnSessionRecord
import com.example.data.model.VpnSettings
import com.example.data.remote.OvpnConfigSanitizer
import com.example.data.remote.VpnGateClient
import com.tim.basevpn.vpn.api.CommandResult
import com.tim.basevpn.vpn.api.DisconnectReason
import com.tim.basevpn.vpn.api.VpnConfig
import com.tim.basevpn.vpn.api.VpnLogger
import com.tim.basevpn.vpn.api.VpnStateHolder
import com.tim.basevpn.vpn.api.VpnUiState
import com.tim.openvpn.OpenVpnProtocol
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

class VpnController(
    private val context: Context,
    private val vpnGateClient: VpnGateClient,
    private val onConnectedCallback: () -> Unit,
    private val onLogsUpdatedCallback: () -> Unit,
    private val onSessionFinishedCallback: (VpnSessionRecord) -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var stateHolder: VpnStateHolder? = null
    private var stateObserverJob: Job? = null
    private var telemetryJob: Job? = null
    private var handshakeTimeoutJob: Job? = null
    private var progressWatcherJob: Job? = null
    private var disconnectSafetyJob: Job? = null
    private var connectAttemptJob: Job? = null

    private var activeServer: VpnServer? = null
    private var activeSettings: VpnSettings = VpnSettings()
    private var fallbackQueue: List<VpnServer> = emptyList()
    private var attemptCount: Int = 1
    private var totalPlannedAttempts: Int = 1
    private var userInitiatedDisconnect: Boolean = false

    private var baselineRxBytes: Long = 0L
    private var baselineTxBytes: Long = 0L
    private var previousRxBytes: Long = 0L
    private var previousTxBytes: Long = 0L
    private var sessionStartMs: Long = 0L
    private var latestVerifiedExitIp: String = ""

    private val _connectionState = MutableStateFlow<VpnConnectionState>(VpnConnectionState.Disconnected)
    val connectionState: StateFlow<VpnConnectionState> = _connectionState.asStateFlow()

    private val _connectionProgress = MutableStateFlow(ConnectionProgress())
    val connectionProgress: StateFlow<ConnectionProgress> = _connectionProgress.asStateFlow()

    private val _trafficMetrics = MutableStateFlow(TrafficMetrics())
    val trafficMetrics: StateFlow<TrafficMetrics> = _trafficMetrics.asStateFlow()

    init {
        initStateHolder()
    }

    private fun initStateHolder() {
        scope.launch {
            try {
                val holder = VpnStateHolder.createForDescriptor(
                    context,
                    OpenVpnProtocol.descriptor,
                    VpnLogger.androidLogcat("SecureVPN-IPC")
                )
                stateHolder = holder
                observeHolderState(holder)
            } catch (e: Exception) {
                val msg = "VPN engine initialization failed: ${e.message ?: "Unknown error"}"
                _connectionState.value = VpnConnectionState.Error(message = msg)
                _connectionProgress.value = ConnectionProgress(
                    stage = ConnectionStage.ERROR,
                    progressFraction = 0f,
                    detailMessage = msg
                )
            }
        }
    }

    private fun observeHolderState(holder: VpnStateHolder) {
        stateObserverJob?.cancel()
        stateObserverJob = scope.launch {
            holder.state.collect { uiState ->
                when (uiState) {
                    is VpnUiState.Connecting -> {
                        val srv = activeServer ?: return@collect
                        val label = if (attemptCount > 1) {
                            "Trying backup relay in ${srv.countryLong} (${srv.ip})…"
                        } else {
                            "Handshaking with ${srv.countryLong} (${srv.ip}:${srv.port})…"
                        }
                        _connectionState.value = VpnConnectionState.Connecting(
                            server = srv,
                            attempt = attemptCount,
                            statusLabel = label
                        )
                        if (_connectionProgress.value.stage == ConnectionStage.IDLE ||
                            _connectionProgress.value.stage == ConnectionStage.PROBING
                        ) {
                            _connectionProgress.value = _connectionProgress.value.copy(
                                stage = ConnectionStage.HANDSHAKE,
                                progressFraction = 0.38f,
                                detailMessage = label,
                                attempt = attemptCount,
                                maxAttempts = totalPlannedAttempts,
                                activeEndpoint = "${srv.ip}:${srv.port} (${srv.protocol})"
                            )
                        }
                    }

                    is VpnUiState.Connected -> {
                        handshakeTimeoutJob?.cancel()
                        progressWatcherJob?.cancel()
                        disconnectSafetyJob?.cancel()
                        val srv = activeServer ?: return@collect
                        val since = if (uiState.connectedSince > 0L) uiState.connectedSince else System.currentTimeMillis()
                        sessionStartMs = since
                        _connectionState.value = VpnConnectionState.Connected(
                            server = srv,
                            connectedSinceEpochMs = since,
                            sessionId = uiState.sessionId.orEmpty()
                        )
                        _connectionProgress.value = ConnectionProgress(
                            stage = ConnectionStage.VERIFYING_IP,
                            progressFraction = 0.92f,
                            detailMessage = "Tunnel established. Verifying new exit IP…",
                            latestEngineLog = "TUN interface active on ${srv.countryLong} (${srv.ip})",
                            attempt = attemptCount,
                            maxAttempts = totalPlannedAttempts,
                            activeEndpoint = "${srv.ip}:${srv.port} (${srv.protocol})"
                        )
                        startTelemetryPolling(since)
                        onLogsUpdatedCallback()
                        onConnectedCallback()
                    }

                    is VpnUiState.Disconnecting -> {
                        stopTelemetryAndRecordIfNeeded()
                        progressWatcherJob?.cancel()
                        _connectionState.value = VpnConnectionState.Disconnecting(activeServer)
                        _connectionProgress.value = ConnectionProgress(
                            stage = ConnectionStage.DISCONNECTING,
                            progressFraction = 0.25f,
                            detailMessage = "Closing OpenVPN 3 tunnel & restoring routes…",
                            activeEndpoint = activeServer?.let { "${it.ip}:${it.port}" }.orEmpty()
                        )
                    }

                    is VpnUiState.Disconnected -> {
                        handshakeTimeoutJob?.cancel()
                        progressWatcherJob?.cancel()
                        disconnectSafetyJob?.cancel()
                        stopTelemetryAndRecordIfNeeded()
                        onLogsUpdatedCallback()

                        val reason = uiState.reason
                        if (!userInitiatedDisconnect &&
                            (reason == DisconnectReason.ConnectionFailed || reason == DisconnectReason.ConnectionLost) &&
                            activeSettings.autoFallbackOnFail &&
                            fallbackQueue.isNotEmpty()
                        ) {
                            val nextServer = fallbackQueue.first()
                            fallbackQueue = fallbackQueue.drop(1)
                            attemptCount += 1
                            connectInternal(nextServer)
                        } else if (reason == DisconnectReason.ConnectionFailed || reason == DisconnectReason.ConnectionLost) {
                            val msg = if (reason == DisconnectReason.ConnectionFailed) {
                                "Handshake failed for ${activeServer?.countryLong ?: "server"}. Try another relay or refresh list."
                            } else {
                                "VPN tunnel connection dropped."
                            }
                            _connectionState.value = VpnConnectionState.Error(
                                message = msg,
                                lastServer = activeServer
                            )
                            _connectionProgress.value = ConnectionProgress(
                                stage = ConnectionStage.ERROR,
                                progressFraction = 0f,
                                detailMessage = msg,
                                latestEngineLog = readLatestEngineLogLine(),
                                attempt = attemptCount,
                                maxAttempts = totalPlannedAttempts,
                                activeEndpoint = activeServer?.let { "${it.ip}:${it.port}" }.orEmpty()
                            )
                        } else if (reason == DisconnectReason.Revoked) {
                            val msg = "VPN permission was revoked by Android or another VPN app."
                            _connectionState.value = VpnConnectionState.Error(
                                message = msg,
                                lastServer = activeServer
                            )
                            _connectionProgress.value = ConnectionProgress(
                                stage = ConnectionStage.ERROR,
                                progressFraction = 0f,
                                detailMessage = msg
                            )
                        } else {
                            _connectionState.value = VpnConnectionState.Disconnected
                            _connectionProgress.value = ConnectionProgress(
                                stage = ConnectionStage.IDLE,
                                progressFraction = 0f,
                                detailMessage = "Disconnected • Tap Connect to encrypt traffic"
                            )
                        }
                    }

                    is VpnUiState.ServiceUnavailable -> {
                        handshakeTimeoutJob?.cancel()
                        progressWatcherJob?.cancel()
                        disconnectSafetyJob?.cancel()
                        stopTelemetryAndRecordIfNeeded()
                        val msg = "VPN background service unavailable (${uiState.reason.name})."
                        _connectionState.value = VpnConnectionState.Error(
                            message = msg,
                            lastServer = activeServer
                        )
                        _connectionProgress.value = ConnectionProgress(
                            stage = ConnectionStage.ERROR,
                            progressFraction = 0f,
                            detailMessage = msg
                        )
                    }

                    else -> Unit
                }
            }
        }
    }

    fun updateVerifiedExitIp(ip: String, country: String = "") {
        if (ip.isNotBlank()) {
            latestVerifiedExitIp = ip
            val current = _connectionState.value
            if (current is VpnConnectionState.Connected) {
                val loc = if (country.isNotBlank()) " ($country)" else ""
                _connectionProgress.value = _connectionProgress.value.copy(
                    stage = ConnectionStage.CONNECTED,
                    progressFraction = 1f,
                    detailMessage = "Protected • Exit IP: $ip$loc",
                    latestEngineLog = "All websites & Telegram routed via $ip"
                )
            }
        }
    }

    fun connect(
        server: VpnServer,
        settings: VpnSettings,
        fallbackServers: List<VpnServer>
    ) {
        connectAttemptJob?.cancel()
        disconnectSafetyJob?.cancel()
        userInitiatedDisconnect = false
        activeSettings = settings
        attemptCount = 1
        latestVerifiedExitIp = ""
        fallbackQueue = if (settings.autoFallbackOnFail) {
            fallbackServers.filter { it.id != server.id }.take(4)
        } else {
            emptyList()
        }
        totalPlannedAttempts = 1 + fallbackQueue.size
        connectInternal(server)
    }

    private fun connectInternal(server: VpnServer) {
        connectAttemptJob?.cancel()
        activeServer = server
        val endpointLabel = "${server.ip}:${server.port} (${server.protocol})"

        _connectionState.value = VpnConnectionState.Connecting(
            server = server,
            attempt = attemptCount,
            statusLabel = "Probing ${server.countryLong} ($endpointLabel)…"
        )
        _connectionProgress.value = ConnectionProgress(
            stage = ConnectionStage.PROBING,
            progressFraction = 0.16f,
            detailMessage = "Checking relay reachability in ${server.countryLong}…",
            latestEngineLog = "Probing $endpointLabel",
            attempt = attemptCount,
            maxAttempts = totalPlannedAttempts,
            activeEndpoint = endpointLabel
        )

        connectAttemptJob = scope.launch {
            var chosenServer = server

            // Pre-probe TCP relays so dead volunteer nodes are skipped immediately
            if (chosenServer.protocol.equals("TCP", ignoreCase = true) && !chosenServer.isCustom) {
                val latency = vpnGateClient.measureTcpLatency(chosenServer.ip, chosenServer.port, timeoutMs = 1500)
                if (latency == null && activeSettings.autoFallbackOnFail && fallbackQueue.isNotEmpty()) {
                    val reachable = vpnGateClient.findFirstReachableServer(fallbackQueue)
                    if (reachable != null) {
                        fallbackQueue = fallbackQueue.filter { it.id != reachable.id }
                        chosenServer = reachable
                        activeServer = reachable
                        attemptCount = (attemptCount + 1).coerceAtMost(totalPlannedAttempts)
                    }
                } else if (latency != null) {
                    chosenServer = chosenServer.copy(measuredPingMs = latency)
                    activeServer = chosenServer
                }
            }

            if (userInitiatedDisconnect) return@launch

            val holder = stateHolder ?: run {
                val created = VpnStateHolder.createForDescriptor(
                    context,
                    OpenVpnProtocol.descriptor,
                    VpnLogger.androidLogcat("SecureVPN-IPC")
                )
                stateHolder = created
                observeHolderState(created)
                created
            }

            _connectionState.value = VpnConnectionState.Connecting(
                server = chosenServer,
                attempt = attemptCount,
                statusLabel = "TLS handshake with ${chosenServer.countryLong}…"
            )
            _connectionProgress.value = ConnectionProgress(
                stage = ConnectionStage.HANDSHAKE,
                progressFraction = 0.36f,
                detailMessage = "Starting OpenVPN 3 TLS handshake (${chosenServer.countryLong})…",
                latestEngineLog = "Connecting to ${chosenServer.ip}:${chosenServer.port}",
                attempt = attemptCount,
                maxAttempts = totalPlannedAttempts,
                activeEndpoint = "${chosenServer.ip}:${chosenServer.port} (${chosenServer.protocol})"
            )

            val preparedConfig = OvpnConfigSanitizer.prepareForTunnel(
                rawConfig = chosenServer.ovpnConfig,
                settings = activeSettings,
                isVpnGateProfile = !chosenServer.isCustom
            )

            startProgressLogWatcher(chosenServer)
            startHandshakeTimeoutGuard(chosenServer)

            when (val result = holder.connect(VpnConfig(preparedConfig))) {
                is CommandResult.Accepted -> Unit
                is CommandResult.Rejected -> {
                    handshakeTimeoutJob?.cancel()
                    progressWatcherJob?.cancel()
                    val msg = "Connection rejected: ${result.reason.name}"
                    _connectionState.value = VpnConnectionState.Error(
                        message = msg,
                        lastServer = chosenServer
                    )
                    _connectionProgress.value = ConnectionProgress(
                        stage = ConnectionStage.ERROR,
                        progressFraction = 0f,
                        detailMessage = msg,
                        attempt = attemptCount,
                        maxAttempts = totalPlannedAttempts,
                        activeEndpoint = "${chosenServer.ip}:${chosenServer.port}"
                    )
                }
            }
        }
    }

    fun disconnect() {
        userInitiatedDisconnect = true
        fallbackQueue = emptyList()
        connectAttemptJob?.cancel()
        handshakeTimeoutJob?.cancel()
        progressWatcherJob?.cancel()

        scope.launch {
            _connectionState.value = VpnConnectionState.Disconnecting(activeServer)
            _connectionProgress.value = ConnectionProgress(
                stage = ConnectionStage.DISCONNECTING,
                progressFraction = 0.2f,
                detailMessage = "Disconnecting VPN & restoring direct network…",
                activeEndpoint = activeServer?.let { "${it.ip}:${it.port}" }.orEmpty()
            )
            val holder = stateHolder
            if (holder != null) {
                startDisconnectSafetyTimeout()
                try {
                    holder.disconnect()
                } catch (_: Exception) {
                    forceCleanDisconnectedState()
                }
            } else {
                forceCleanDisconnectedState()
            }
        }
    }

    private fun startDisconnectSafetyTimeout() {
        disconnectSafetyJob?.cancel()
        disconnectSafetyJob = scope.launch {
            delay(4000L)
            if (_connectionState.value is VpnConnectionState.Disconnecting) {
                forceCleanDisconnectedState()
            }
        }
    }

    private fun forceCleanDisconnectedState() {
        stopTelemetryAndRecordIfNeeded()
        _connectionState.value = VpnConnectionState.Disconnected
        _connectionProgress.value = ConnectionProgress(
            stage = ConnectionStage.IDLE,
            progressFraction = 0f,
            detailMessage = "Disconnected • Tap Connect to encrypt traffic"
        )
    }

    private fun startProgressLogWatcher(server: VpnServer) {
        progressWatcherJob?.cancel()
        progressWatcherJob = scope.launch {
            while (isActive && _connectionState.value is VpnConnectionState.Connecting) {
                delay(450L)
                val recentLogs = SecureVpnApplication.readRecentLogs(context, maxLines = 12)
                val latestLine = recentLogs.lastOrNull().orEmpty()
                val joined = recentLogs.takeLast(6).joinToString(" ").uppercase()

                val (stage, fraction, msg) = when {
                    joined.contains("ASSIGN_IP") || joined.contains("ADD_ROUTES") || joined.contains("TUN_BUILDER_ESTABLISH") ->
                        Triple(ConnectionStage.TUNNEL, 0.80f, "Configuring Android TUN interface & routes…")
                    joined.contains("GET_CONFIG") || joined.contains("PUSH_REPLY") ->
                        Triple(ConnectionStage.TUNNEL, 0.68f, "Receiving server IP & DNS configuration…")
                    joined.contains("AUTH") || joined.contains("TLS") ->
                        Triple(ConnectionStage.HANDSHAKE, 0.54f, "Authenticating TLS session with ${server.countryLong}…")
                    joined.contains("WAIT") || joined.contains("CONNECT") || joined.contains("RESOLVE") ->
                        Triple(ConnectionStage.HANDSHAKE, 0.42f, "Negotiating OpenVPN 3 socket (${server.ip})…")
                    else -> {
                        val cur = _connectionProgress.value
                        Triple(cur.stage, (cur.progressFraction + 0.03f).coerceAtMost(0.62f), cur.detailMessage)
                    }
                }

                _connectionProgress.value = _connectionProgress.value.copy(
                    stage = stage,
                    progressFraction = fraction,
                    detailMessage = msg,
                    latestEngineLog = latestLine.ifBlank { _connectionProgress.value.latestEngineLog }
                )
                onLogsUpdatedCallback()
            }
        }
    }

    private fun startHandshakeTimeoutGuard(server: VpnServer) {
        handshakeTimeoutJob?.cancel()
        handshakeTimeoutJob = scope.launch {
            delay(18_000L)
            val current = _connectionState.value
            if (current is VpnConnectionState.Connecting && current.server.id == server.id) {
                progressWatcherJob?.cancel()
                if (activeSettings.autoFallbackOnFail && fallbackQueue.isNotEmpty()) {
                    stateHolder?.disconnect()
                    delay(450L)
                    val next = fallbackQueue.first()
                    fallbackQueue = fallbackQueue.drop(1)
                    attemptCount += 1
                    connectInternal(next)
                } else {
                    userInitiatedDisconnect = true
                    stateHolder?.disconnect()
                    val msg = "Timed out connecting to ${server.countryLong} (${server.ip}). Try another server."
                    _connectionState.value = VpnConnectionState.Error(
                        message = msg,
                        lastServer = server
                    )
                    _connectionProgress.value = ConnectionProgress(
                        stage = ConnectionStage.ERROR,
                        progressFraction = 0f,
                        detailMessage = msg,
                        latestEngineLog = readLatestEngineLogLine(),
                        attempt = attemptCount,
                        maxAttempts = totalPlannedAttempts,
                        activeEndpoint = "${server.ip}:${server.port}"
                    )
                }
            }
        }
    }

    private fun startTelemetryPolling(connectedSinceMs: Long) {
        telemetryJob?.cancel()
        val initialRx = TrafficStats.getTotalRxBytes().takeIf { it != TrafficStats.UNSUPPORTED.toLong() } ?: 0L
        val initialTx = TrafficStats.getTotalTxBytes().takeIf { it != TrafficStats.UNSUPPORTED.toLong() } ?: 0L
        baselineRxBytes = initialRx
        baselineTxBytes = initialTx
        previousRxBytes = initialRx
        previousTxBytes = initialTx
        _trafficMetrics.value = TrafficMetrics()

        telemetryJob = scope.launch {
            val downHist = ArrayDeque<Long>(24)
            val upHist = ArrayDeque<Long>(24)
            while (isActive) {
                delay(1000L)
                val nowRx = TrafficStats.getTotalRxBytes().takeIf { it != TrafficStats.UNSUPPORTED.toLong() } ?: previousRxBytes
                val nowTx = TrafficStats.getTotalTxBytes().takeIf { it != TrafficStats.UNSUPPORTED.toLong() } ?: previousTxBytes

                val totalDown = (nowRx - baselineRxBytes).coerceAtLeast(0L)
                val totalUp = (nowTx - baselineTxBytes).coerceAtLeast(0L)
                val speedDown = (nowRx - previousRxBytes).coerceAtLeast(0L)
                val speedUp = (nowTx - previousTxBytes).coerceAtLeast(0L)

                previousRxBytes = nowRx
                previousTxBytes = nowTx

                if (downHist.size >= 24) downHist.removeFirst()
                if (upHist.size >= 24) upHist.removeFirst()
                downHist.addLast(speedDown)
                upHist.addLast(speedUp)

                val elapsedSec = ((System.currentTimeMillis() - connectedSinceMs) / 1000L).coerceAtLeast(0L)

                _trafficMetrics.value = TrafficMetrics(
                    downloadBytes = totalDown,
                    uploadBytes = totalUp,
                    downloadSpeedBps = speedDown,
                    uploadSpeedBps = speedUp,
                    connectedSeconds = elapsedSec,
                    downloadHistoryBps = downHist.toList(),
                    uploadHistoryBps = upHist.toList()
                )
            }
        }
    }

    private fun stopTelemetryAndRecordIfNeeded() {
        val currentMetrics = _trafficMetrics.value
        val srv = activeServer
        if (telemetryJob != null && srv != null && sessionStartMs > 0L && currentMetrics.connectedSeconds >= 1L) {
            onSessionFinishedCallback(
                VpnSessionRecord(
                    id = UUID.randomUUID().toString(),
                    serverName = srv.hostName,
                    countryLong = srv.countryLong,
                    countryShort = srv.countryShort,
                    serverIp = srv.ip,
                    protocol = srv.protocol,
                    startedAtMs = sessionStartMs,
                    durationSeconds = currentMetrics.connectedSeconds,
                    downloadedBytes = currentMetrics.downloadBytes,
                    uploadedBytes = currentMetrics.uploadBytes,
                    verifiedExitIp = latestVerifiedExitIp.ifBlank { srv.ip }
                )
            )
        }
        telemetryJob?.cancel()
        telemetryJob = null
        sessionStartMs = 0L
        _trafficMetrics.value = TrafficMetrics()
    }

    private fun readLatestEngineLogLine(): String {
        return SecureVpnApplication.readRecentLogs(context, maxLines = 1).lastOrNull().orEmpty()
    }
}
