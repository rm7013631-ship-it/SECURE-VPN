package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ConnectionProgress
import com.example.data.model.ConnectionStage
import com.example.data.model.CountryGroup
import com.example.data.model.PublicIpInfo
import com.example.data.model.TrafficMetrics
import com.example.data.model.VpnConnectionState
import com.example.data.model.VpnServer
import com.example.data.model.VpnSettings
import kotlin.math.roundToInt
import com.example.ui.components.CountryFlagBadge
import com.example.ui.components.DottedWorldMapAndAurora
import com.example.ui.components.FeatureGlyph
import com.example.ui.components.FeatureGlyphIcon
import com.example.ui.components.HeroShieldEmblem
import com.example.ui.components.MiniShieldLogo
import com.example.ui.components.SignalBarsIndicator
import com.example.ui.theme.AmberGoldBg
import com.example.ui.theme.AmberPro
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardBorderBright
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.CyanSky
import com.example.ui.theme.DeepSpaceBg
import com.example.ui.theme.DividerSubtle
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletNeon
import com.example.ui.util.formatBytes
import com.example.ui.util.formatDurationHms
import java.util.Locale

@Composable
fun HomeScreen(
    connectionState: VpnConnectionState,
    connectionProgress: ConnectionProgress,
    selectedServer: VpnServer?,
    countryGroups: List<CountryGroup>,
    trafficMetrics: TrafficMetrics,
    publicIpInfo: PublicIpInfo,
    settings: VpnSettings,
    isRefreshingServers: Boolean,
    serverCount: Int,
    onToggleConnect: () -> Unit,
    onSelectCountry: (String) -> Unit,
    onOpenProgressSheet: () -> Unit,
    onOpenServerList: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenProTools: () -> Unit,
    onOpenSettings: () -> Unit,
    onRefreshIp: () -> Unit,
    onRefreshServers: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isConnected = connectionState is VpnConnectionState.Connected
    val isConnecting = connectionState is VpnConnectionState.Connecting
    val isDisconnecting = connectionState is VpnConnectionState.Disconnecting

    var infoDialogTitle by remember { mutableStateOf<String?>(null) }
    var infoDialogBody by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF030814), DeepSpaceBg, Color(0xFF050E20))
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Branding & Actions Header
            TopBrandHeader(
                onOpenProTools = onOpenProTools,
                onOpenSettings = onOpenSettings
            )

            Spacer(Modifier.height(2.dp))

            // Hero World Map + Shield + Status + Connect CTA
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                DottedWorldMapAndAurora(
                    isConnected = isConnected,
                    isConnecting = isConnecting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    HeroShieldEmblem(
                        isConnected = isConnected,
                        isConnecting = isConnecting,
                        modifier = Modifier.size(124.dp)
                    )

                    Spacer(Modifier.height(8.dp))

                    val statusWord: String
                    val statusColor: Color
                    when (connectionState) {
                        is VpnConnectionState.Connected -> {
                            statusWord = stringResource(R.string.status_connected)
                            statusColor = EmeraldNeon
                        }
                        is VpnConnectionState.Connecting -> {
                            statusWord = stringResource(R.string.status_connecting)
                            statusColor = CyanNeon
                        }
                        is VpnConnectionState.Disconnecting -> {
                            statusWord = stringResource(R.string.status_disconnecting)
                            statusColor = AmberPro
                        }
                        is VpnConnectionState.Error -> {
                            statusWord = stringResource(R.string.status_disconnected)
                            statusColor = CrimsonAlert
                        }
                        VpnConnectionState.Disconnected -> {
                            statusWord = stringResource(R.string.status_disconnected)
                            statusColor = CrimsonAlert
                        }
                    }

                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = TextPrimary)) {
                                append(stringResource(R.string.status_vpn_prefix))
                                append(" ")
                            }
                            withStyle(SpanStyle(color = statusColor)) {
                                append(statusWord)
                            }
                        },
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 23.sp
                    )

                    Spacer(Modifier.height(4.dp))

                    val subText = when (connectionState) {
                        is VpnConnectionState.Connected -> {
                            val ipPart = if (publicIpInfo.ip.isNotBlank()) publicIpInfo.ip else connectionState.server.ip
                            "Encrypted • IP: $ipPart (${connectionState.server.countryLong})"
                        }
                        is VpnConnectionState.Connecting -> connectionState.statusLabel
                        is VpnConnectionState.Disconnecting -> stringResource(R.string.subtitle_disconnecting)
                        is VpnConnectionState.Error -> connectionState.message
                        VpnConnectionState.Disconnected -> {
                            if (publicIpInfo.ip.isNotBlank()) {
                                "${stringResource(R.string.subtitle_not_secure)} • IP: ${publicIpInfo.ip}"
                            } else {
                                stringResource(R.string.subtitle_not_secure)
                            }
                        }
                    }

                    Text(
                        text = subText,
                        color = if (connectionState is VpnConnectionState.Error) CrimsonAlert.copy(alpha = 0.9f) else TextSecondary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .clickable { onRefreshIp() }
                    )

                    Spacer(Modifier.height(12.dp))

                    ConnectPrimaryButton(
                        connectionState = connectionState,
                        onClick = onToggleConnect
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Clickable Live VPN Progress & Engine Log Bar
            LiveProgressClickCard(
                connectionProgress = connectionProgress,
                onClick = onOpenProgressSheet
            )

            Spacer(Modifier.height(10.dp))

            // Select Server + All Countries Card
            SelectServerCard(
                selectedServer = selectedServer,
                countryGroups = countryGroups,
                isConnected = isConnected,
                isRefreshingServers = isRefreshingServers,
                serverCount = serverCount,
                onSelectCountry = onSelectCountry,
                onOpenServerList = onOpenServerList,
                onRefreshServers = onRefreshServers
            )

            Spacer(Modifier.height(10.dp))

            // 4 Feature Pills Row matching mockup
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val pingLabel = selectedServer?.let {
                    if (it.effectivePingMs in 1..900) "${it.effectivePingMs} ms" else "Ultra Fast"
                } ?: "Ultra Fast"

                FeatureTileCard(
                    glyph = FeatureGlyph.BOLT,
                    accentColor = CyanSky,
                    title = pingLabel,
                    subtitle = "Speed",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        infoDialogTitle = "Live Relay Speed"
                        infoDialogBody = if (selectedServer != null) {
                            val mbps = if (selectedServer.speedMbps > 0) {
                                String.format(Locale.US, "%.1f Mbps", selectedServer.speedMbps)
                            } else {
                                "Custom profile"
                            }
                            "Selected relay: ${selectedServer.countryLong} (${selectedServer.ip}:${selectedServer.port})\nProtocol: OpenVPN ${selectedServer.protocol}\nThroughput: $mbps • Latency: ${selectedServer.effectivePingMs} ms"
                        } else {
                            "Live servers are fetched directly from VPN Gate public relays and tested for TCP latency."
                        }
                    }
                )
                FeatureTileCard(
                    glyph = FeatureGlyph.SHIELD_CHECK,
                    accentColor = EmeraldNeon,
                    title = "OpenVPN 3",
                    subtitle = "Security",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        infoDialogTitle = "OpenVPN 3 Encryption"
                        infoDialogBody = "Traffic is encapsulated via Android VpnService using native OpenVPN 3 (TLS control channel + AES-256-GCM / AES-128-CBC data ciphers) with ${settings.dnsMode.displayName}."
                    }
                )
                FeatureTileCard(
                    glyph = FeatureGlyph.EYE_OFF,
                    accentColor = VioletNeon,
                    title = "No Logs",
                    subtitle = "Policy",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        infoDialogTitle = "Zero Tracking Policy"
                        infoDialogBody = "SecureVPN does not collect telemetry, analytics, or browsing history. Session statistics and custom profiles stay strictly on your device."
                    }
                )
                FeatureTileCard(
                    glyph = FeatureGlyph.INFINITY,
                    accentColor = Color(0xFF4F8BFF),
                    title = "Unlimited",
                    subtitle = "Access",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        infoDialogTitle = "Full Device Tunnel"
                        infoDialogBody = "Routes websites, Telegram, and all apps through the selected VPN gateway using redirect-gateway def1. Use Pro Tools to customize DNS or bypass specific apps."
                    }
                )
            }

            Spacer(Modifier.height(10.dp))

            // VPN Statistics Card
            VpnStatisticsSummaryCard(
                trafficMetrics = trafficMetrics,
                onViewDetails = onOpenStats
            )

            Spacer(Modifier.height(12.dp))
        }
    }

    if (infoDialogTitle != null && infoDialogBody != null) {
        AlertDialog(
            onDismissRequest = { infoDialogTitle = null },
            containerColor = CardSurfaceElevated,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Text(
                    text = infoDialogTitle!!,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(text = infoDialogBody!!, fontSize = 14.sp, lineHeight = 20.sp)
            },
            confirmButton = {
                TextButton(onClick = { infoDialogTitle = null }) {
                    Text("Got it", color = CyanNeon, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

@Composable
private fun TopBrandHeader(
    onOpenProTools: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MiniShieldLogo(modifier = Modifier.size(40.dp))

        Spacer(Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = TextPrimary)) {
                        append(stringResource(R.string.brand_secure))
                    }
                    withStyle(SpanStyle(color = EmeraldNeon)) {
                        append(stringResource(R.string.brand_vpn))
                    }
                },
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 21.sp,
                lineHeight = 24.sp
            )
            Text(
                text = stringResource(R.string.brand_tagline),
                color = TextSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium
            )
        }

        // Pro pill badge (48dp min touch target height wrapper)
        Box(
            modifier = Modifier
                .height(48.dp)
                .clickable(onClick = onOpenProTools)
                .testTag("pro_badge_button"),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(AmberGoldBg)
                    .border(1.2.dp, AmberPro.copy(alpha = 0.85f), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FeatureGlyphIcon(
                    type = FeatureGlyph.CROWN,
                    tint = AmberPro,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = stringResource(R.string.badge_pro),
                    color = AmberPro,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }

        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier.testTag("settings_button")
        ) {
            FeatureGlyphIcon(
                type = FeatureGlyph.SETTINGS_GEAR,
                tint = TextPrimary,
                modifier = Modifier.size(23.dp)
            )
        }
    }
}

@Composable
private fun ConnectPrimaryButton(
    connectionState: VpnConnectionState,
    onClick: () -> Unit
) {
    val isConnected = connectionState is VpnConnectionState.Connected
    val isBusy = connectionState is VpnConnectionState.Connecting ||
        connectionState is VpnConnectionState.Disconnecting

    val gradientColors = when (connectionState) {
        is VpnConnectionState.Connected -> listOf(Color(0xFF06B6D4), Color(0xFF10B981))
        is VpnConnectionState.Connecting, is VpnConnectionState.Disconnecting ->
            listOf(Color(0xFF0EA5E9), Color(0xFF2563EB))
        else -> listOf(Color(0xFF12E876), Color(0xFF02B957))
    }

    val buttonLabel = when (connectionState) {
        is VpnConnectionState.Connected -> stringResource(R.string.btn_disconnect)
        is VpnConnectionState.Connecting -> stringResource(R.string.btn_cancel)
        is VpnConnectionState.Disconnecting -> stringResource(R.string.status_disconnecting)
        else -> stringResource(R.string.btn_connect)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth(0.76f)
            .height(54.dp)
            .shadow(
                elevation = 16.dp,
                shape = RoundedCornerShape(50),
                ambientColor = EmeraldNeon.copy(alpha = 0.55f),
                spotColor = EmeraldNeon.copy(alpha = 0.65f)
            )
            .clip(RoundedCornerShape(50))
            .background(Brush.horizontalGradient(gradientColors))
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.25f),
                shape = RoundedCornerShape(50)
            )
            .clickable(enabled = connectionState !is VpnConnectionState.Disconnecting, onClick = onClick)
            .testTag("connect_button"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            if (isBusy) {
                CircularProgressIndicator(
                    color = TextPrimary,
                    strokeWidth = 2.4.dp,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                FeatureGlyphIcon(
                    type = if (isConnected) FeatureGlyph.SHIELD_CHECK else FeatureGlyph.BOLT,
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = buttonLabel,
                color = TextPrimary,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
            Spacer(Modifier.width(10.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = TextPrimary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun LiveProgressClickCard(
    connectionProgress: ConnectionProgress,
    onClick: () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = connectionProgress.progressFraction.coerceIn(0f, 1f),
        label = "home_progress"
    )
    val percent = (animatedProgress * 100f).roundToInt()

    val accentColor = when (connectionProgress.stage) {
        ConnectionStage.CONNECTED -> EmeraldNeon
        ConnectionStage.ERROR -> CrimsonAlert
        ConnectionStage.DISCONNECTING -> AmberPro
        ConnectionStage.IDLE -> CyanSky
        else -> CyanNeon
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("vpn_progress_card"),
        shape = RoundedCornerShape(16.dp),
        color = CardSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${connectionProgress.stage.label} • $percent%",
                    color = TextPrimary,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "All Progress",
                    color = accentColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open VPN progress and live logs",
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(Modifier.height(6.dp))

            LinearProgressIndicator(
                progress = { animatedProgress },
                color = accentColor,
                trackColor = CardBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = connectionProgress.latestEngineLog.ifBlank { connectionProgress.detailMessage },
                color = TextSecondary,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SelectServerCard(
    selectedServer: VpnServer?,
    countryGroups: List<CountryGroup>,
    isConnected: Boolean,
    isRefreshingServers: Boolean,
    serverCount: Int,
    onSelectCountry: (String) -> Unit,
    onOpenServerList: () -> Unit,
    onRefreshServers: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("select_server_card"),
        shape = RoundedCornerShape(20.dp),
        color = CardSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FeatureGlyphIcon(
                    type = FeatureGlyph.GLOBE,
                    tint = CyanSky,
                    modifier = Modifier.size(21.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.section_select_server),
                    color = TextPrimary,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    modifier = Modifier.weight(1f)
                )
                if (serverCount > 0) {
                    val countLabel = if (countryGroups.isNotEmpty()) {
                        "${countryGroups.size} countries • $serverCount"
                    } else {
                        "$serverCount live"
                    }
                    Text(
                        text = countLabel,
                        color = EmeraldNeon,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(EmeraldNeon.copy(alpha = 0.12f))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenServerList)
                        .padding(horizontal = 6.dp)
                        .testTag("see_all_servers_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.action_see_all),
                        color = CyanSky,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp
                    )
                    Spacer(Modifier.width(3.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = CyanSky,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            // Inner Selected Server Row
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenServerList)
                    .testTag("selected_server_row"),
                shape = RoundedCornerShape(15.dp),
                color = CardSurfaceElevated.copy(alpha = 0.65f),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isConnected) EmeraldNeon.copy(alpha = 0.6f) else CardBorderBright.copy(alpha = 0.6f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selectedServer != null) {
                        CountryFlagBadge(countryCode = selectedServer.countryShort)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedServer.countryLong,
                                color = TextPrimary,
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val sub = if (selectedServer.isCustom) {
                                "${selectedServer.hostName} • ${selectedServer.protocol}:${selectedServer.port}"
                            } else {
                                val pingStr = if (selectedServer.effectivePingMs in 1..900) {
                                    "${selectedServer.effectivePingMs} ms"
                                } else {
                                    "Live"
                                }
                                val mbpsStr = if (selectedServer.speedMbps > 0.1) {
                                    String.format(Locale.US, " • %.1f Mbps", selectedServer.speedMbps)
                                } else {
                                    ""
                                }
                                "$pingStr$mbpsStr • ${selectedServer.protocol}"
                            }
                            Text(
                                text = sub,
                                color = TextSecondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        SignalBarsIndicator(bars = selectedServer.signalBars)
                        Spacer(Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .border(
                                    width = 2.dp,
                                    color = if (isConnected) EmeraldNeon else CyanSky,
                                    shape = CircleShape
                                )
                                .background(
                                    if (isConnected) EmeraldNeon.copy(alpha = 0.2f) else Color.Transparent
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isConnected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = EmeraldNeon,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier.size(44.dp, 30.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isRefreshingServers) {
                                CircularProgressIndicator(
                                    color = CyanSky,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                FeatureGlyphIcon(
                                    type = FeatureGlyph.GLOBE,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isRefreshingServers) "Loading live VPN relays…" else "Tap to choose server",
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp
                            )
                            Text(
                                text = "Live OpenVPN servers from VPN Gate",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        IconButton(onClick = onRefreshServers) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = stringResource(R.string.cd_refresh_servers),
                                tint = CyanSky
                            )
                        }
                    }
                }
            }

            if (countryGroups.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("country_quick_strip"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = 4.dp)
                ) {
                    items(countryGroups, key = { it.countryShort }) { group ->
                        val isActiveCountry = selectedServer?.countryShort == group.countryShort
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .clickable { onSelectCountry(group.countryShort) },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isActiveCountry) EmeraldNeon.copy(alpha = 0.16f)
                                        else CardSurfaceElevated.copy(alpha = 0.72f)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isActiveCountry) EmeraldNeon else CardBorder,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CountryFlagBadge(
                                    countryCode = group.countryShort,
                                    width = 24.dp,
                                    height = 16.dp
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = group.countryShort,
                                    color = if (isActiveCountry) EmeraldNeon else TextPrimary,
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                if (group.bestPingMs in 1..900) {
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "${group.bestPingMs}ms",
                                        color = if (group.bestPingMs <= 120) EmeraldNeon else TextSecondary,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp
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
private fun FeatureTileCard(
    glyph: FeatureGlyph,
    accentColor: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(92.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = CardSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            FeatureGlyphIcon(
                type = glyph,
                tint = accentColor,
                modifier = Modifier.size(23.dp)
            )
            Spacer(Modifier.height(7.dp))
            Text(
                text = title,
                color = TextPrimary,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                color = TextSecondary,
                fontSize = 10.5.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun VpnStatisticsSummaryCard(
    trafficMetrics: TrafficMetrics,
    onViewDetails: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vpn_statistics_card"),
        shape = RoundedCornerShape(20.dp),
        color = CardSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FeatureGlyphIcon(
                    type = FeatureGlyph.STATS_BARS,
                    tint = CyanNeon,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.section_vpn_stats),
                    color = TextPrimary,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.5.sp,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onViewDetails)
                        .padding(horizontal = 6.dp)
                        .testTag("view_details_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.action_view_details),
                        color = CyanSky,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp
                    )
                    Spacer(Modifier.width(3.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = CyanSky,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatMetricColumn(
                    glyph = FeatureGlyph.ARROW_DOWN,
                    tint = CyanSky,
                    value = formatBytes(trafficMetrics.downloadBytes),
                    label = stringResource(R.string.stat_download),
                    modifier = Modifier.weight(1f)
                )

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(38.dp)
                        .background(DividerSubtle)
                )

                StatMetricColumn(
                    glyph = FeatureGlyph.ARROW_UP,
                    tint = EmeraldNeon,
                    value = formatBytes(trafficMetrics.uploadBytes),
                    label = stringResource(R.string.stat_upload),
                    modifier = Modifier.weight(1f)
                )

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(38.dp)
                        .background(DividerSubtle)
                )

                StatMetricColumn(
                    glyph = FeatureGlyph.CLOCK,
                    tint = VioletNeon,
                    value = formatDurationHms(trafficMetrics.connectedSeconds),
                    label = stringResource(R.string.stat_connected_time),
                    modifier = Modifier.weight(1.15f)
                )
            }
        }
    }
}

@Composable
private fun StatMetricColumn(
    glyph: FeatureGlyph,
    tint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FeatureGlyphIcon(
                type = glyph,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = value,
                color = TextPrimary,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            color = TextSecondary,
            fontSize = 11.sp,
            maxLines = 1
        )
    }
}
