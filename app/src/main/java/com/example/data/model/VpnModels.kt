package com.example.data.model

data class VpnServer(
    val id: String,
    val hostName: String,
    val ip: String,
    val port: Int,
    val protocol: String,
    val score: Long,
    val pingMs: Int,
    val measuredPingMs: Int? = null,
    val speedBps: Long,
    val countryLong: String,
    val countryShort: String,
    val numVpnSessions: Int,
    val uptimeMs: Long,
    val operator: String,
    val ovpnConfig: String,
    val isCustom: Boolean = false
) {
    val effectivePingMs: Int
        get() = measuredPingMs ?: pingMs

    val speedMbps: Double
        get() = speedBps / 1_000_000.0

    val signalBars: Int
        get() {
            val p = effectivePingMs
            return when {
                p in 1..70 && speedMbps >= 20.0 -> 4
                p in 1..130 && speedMbps >= 8.0 -> 3
                p in 1..240 -> 2
                else -> 1
            }
        }
}

data class CountryGroup(
    val countryShort: String,
    val countryLong: String,
    val servers: List<VpnServer>,
    val bestServer: VpnServer
) {
    val serverCount: Int get() = servers.size
    val bestPingMs: Int get() = bestServer.effectivePingMs
    val maxSpeedMbps: Double get() = servers.maxOfOrNull { it.speedMbps } ?: 0.0
}

data class PublicIpInfo(
    val ip: String = "",
    val country: String = "",
    val countryCode: String = "",
    val city: String = "",
    val isp: String = "",
    val isLoading: Boolean = false,
    val error: String? = null
)

sealed interface VpnConnectionState {
    data object Disconnected : VpnConnectionState
    data class Connecting(
        val server: VpnServer,
        val attempt: Int = 1,
        val statusLabel: String = "Connecting..."
    ) : VpnConnectionState

    data class Connected(
        val server: VpnServer,
        val connectedSinceEpochMs: Long,
        val sessionId: String
    ) : VpnConnectionState

    data class Disconnecting(val server: VpnServer?) : VpnConnectionState
    data class Error(val message: String, val lastServer: VpnServer? = null) : VpnConnectionState
}

enum class ConnectionStage(val stepIndex: Int, val label: String) {
    IDLE(0, "Ready"),
    PROBING(1, "Checking Relay"),
    HANDSHAKE(2, "TLS Handshake"),
    TUNNEL(3, "Configuring Tunnel"),
    VERIFYING_IP(4, "Verifying Exit IP"),
    CONNECTED(5, "Encrypted & Active"),
    DISCONNECTING(0, "Closing Tunnel"),
    ERROR(0, "Connection Failed")
}

data class ConnectionProgress(
    val stage: ConnectionStage = ConnectionStage.IDLE,
    val progressFraction: Float = 0f,
    val detailMessage: String = "Tap Connect to secure your traffic",
    val latestEngineLog: String = "",
    val attempt: Int = 1,
    val maxAttempts: Int = 1,
    val activeEndpoint: String = ""
)

data class TrafficMetrics(
    val downloadBytes: Long = 0L,
    val uploadBytes: Long = 0L,
    val downloadSpeedBps: Long = 0L,
    val uploadSpeedBps: Long = 0L,
    val connectedSeconds: Long = 0L,
    val downloadHistoryBps: List<Long> = emptyList(),
    val uploadHistoryBps: List<Long> = emptyList()
)

data class VpnSessionRecord(
    val id: String,
    val serverName: String,
    val countryLong: String,
    val countryShort: String,
    val serverIp: String,
    val protocol: String,
    val startedAtMs: Long,
    val durationSeconds: Long,
    val downloadedBytes: Long,
    val uploadedBytes: Long,
    val verifiedExitIp: String
)

enum class DnsMode(
    val displayName: String,
    val description: String,
    val primaryDns: String?,
    val secondaryDns: String?
) {
    CLOUDFLARE(
        displayName = "Cloudflare 1.1.1.1",
        description = "Fast privacy-first DNS",
        primaryDns = "1.1.1.1",
        secondaryDns = "1.0.0.1"
    ),
    GOOGLE(
        displayName = "Google 8.8.8.8",
        description = "High-availability global DNS",
        primaryDns = "8.8.8.8",
        secondaryDns = "8.8.4.4"
    ),
    ADGUARD(
        displayName = "AdGuard DNS",
        description = "Blocks ads & tracker domains",
        primaryDns = "94.140.14.14",
        secondaryDns = "94.140.15.15"
    ),
    SERVER_DEFAULT(
        displayName = "VPN Server DNS",
        description = "Use DNS pushed by VPN server",
        primaryDns = null,
        secondaryDns = null
    )
}

data class VpnSettings(
    val dnsMode: DnsMode = DnsMode.CLOUDFLARE,
    val autoFallbackOnFail: Boolean = true,
    val allowLanBypass: Boolean = true,
    val excludedPackages: Set<String> = emptySet()
)

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isExcluded: Boolean
)

data class DiagnosticsResult(
    val vpnGateReachable: Boolean?,
    val vpnGateLatencyMs: Long?,
    val ipApiReachable: Boolean?,
    val currentIp: String?,
    val vpnPermissionGranted: Boolean,
    val notificationPermissionGranted: Boolean,
    val checkedAtMs: Long
)
