package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PublicIpInfo
import com.example.data.model.TrafficMetrics
import com.example.data.model.VpnConnectionState
import com.example.data.model.VpnSessionRecord
import com.example.ui.components.CountryFlagBadge
import com.example.ui.components.FeatureGlyph
import com.example.ui.components.FeatureGlyphIcon
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardBorderBright
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.CyanSky
import com.example.ui.theme.DeepSpaceBg
import com.example.ui.theme.DividerSubtle
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletNeon
import com.example.ui.util.formatBytes
import com.example.ui.util.formatBytesPerSec
import com.example.ui.util.formatDurationHms
import com.example.ui.util.formatTimestamp

@Composable
fun StatsScreen(
    connectionState: VpnConnectionState,
    publicIpInfo: PublicIpInfo,
    trafficMetrics: TrafficMetrics,
    sessionHistory: List<VpnSessionRecord>,
    openVpnLogs: List<String>,
    onRefreshIp: () -> Unit,
    onClearHistory: () -> Unit,
    onRefreshLogs: () -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isConnected = connectionState is VpnConnectionState.Connected
    var logsExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF030814), DeepSpaceBg, Color(0xFF050E20)))
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Network & IP Statistics",
                color = TextPrimary,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp
            )

            // Real Public IP Verification Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CardSurface,
                border = BorderStroke(
                    1.dp,
                    if (isConnected) EmeraldNeon.copy(alpha = 0.55f) else CardBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ip_verification_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FeatureGlyphIcon(
                            type = FeatureGlyph.GLOBE,
                            tint = if (isConnected) EmeraldNeon else CyanSky,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Real Public IP Check",
                            color = TextPrimary,
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (isConnected) "TUNNEL ACTIVE" else "DIRECT ISP",
                            color = if (isConnected) EmeraldNeon else CrimsonAlert,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    (if (isConnected) EmeraldNeon else CrimsonAlert).copy(alpha = 0.14f)
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (publicIpInfo.countryCode.isNotBlank()) {
                            CountryFlagBadge(
                                countryCode = publicIpInfo.countryCode,
                                width = 46.dp,
                                height = 32.dp
                            )
                            Spacer(Modifier.width(12.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    publicIpInfo.isLoading -> "Verifying live IP…"
                                    publicIpInfo.ip.isNotBlank() -> publicIpInfo.ip
                                    else -> "IP Unavailable"
                                },
                                color = TextPrimary,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp
                            )
                            val locationLine = listOfNotNull(
                                publicIpInfo.city.takeIf { it.isNotBlank() },
                                publicIpInfo.country.takeIf { it.isNotBlank() }
                            ).joinToString(", ")
                            val ispLine = publicIpInfo.isp.takeIf { it.isNotBlank() }
                            Text(
                                text = when {
                                    publicIpInfo.error != null -> publicIpInfo.error
                                    locationLine.isNotBlank() && ispLine != null -> "$locationLine • $ispLine"
                                    locationLine.isNotBlank() -> locationLine
                                    ispLine != null -> ispLine
                                    else -> "Tap refresh to query live exit IP"
                                },
                                color = TextSecondary,
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onRefreshIp, enabled = !publicIpInfo.isLoading) {
                            if (publicIpInfo.isLoading) {
                                CircularProgressIndicator(
                                    color = CyanNeon,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Verify public IP",
                                    tint = CyanSky
                                )
                            }
                        }
                    }
                }
            }

            // Live Throughput & Sparkline Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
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
                            text = "Live Tunnel Throughput",
                            color = TextPrimary,
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = formatDurationHms(trafficMetrics.connectedSeconds),
                            color = VioletNeon,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ThroughputBox(
                            title = "Download",
                            totalValue = formatBytes(trafficMetrics.downloadBytes),
                            speedValue = formatBytesPerSec(trafficMetrics.downloadSpeedBps),
                            accent = CyanSky,
                            glyph = FeatureGlyph.ARROW_DOWN,
                            modifier = Modifier.weight(1f)
                        )
                        ThroughputBox(
                            title = "Upload",
                            totalValue = formatBytes(trafficMetrics.uploadBytes),
                            speedValue = formatBytesPerSec(trafficMetrics.uploadSpeedBps),
                            accent = EmeraldNeon,
                            glyph = FeatureGlyph.ARROW_UP,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    // Real sampled throughput chart
                    LiveThroughputChart(
                        downloadSamples = trafficMetrics.downloadHistoryBps,
                        uploadSamples = trafficMetrics.uploadHistoryBps,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp)
                    )
                }
            }

            // Real Session History Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FeatureGlyphIcon(
                            type = FeatureGlyph.CLOCK,
                            tint = VioletNeon,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Session History",
                            color = TextPrimary,
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            modifier = Modifier.weight(1f)
                        )
                        if (sessionHistory.isNotEmpty()) {
                            IconButton(onClick = onClearHistory) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Clear history",
                                    tint = TextSecondary
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    if (sessionHistory.isEmpty()) {
                        Text(
                            text = "No completed VPN sessions yet. Connect and disconnect to record real session totals.",
                            color = TextSecondary,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    } else {
                        sessionHistory.take(15).forEachIndexed { index, record ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CountryFlagBadge(
                                    countryCode = record.countryShort,
                                    width = 38.dp,
                                    height = 26.dp
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${record.countryLong} (${record.verifiedExitIp})",
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${formatTimestamp(record.startedAtMs)} • ${formatDurationHms(record.durationSeconds)}",
                                        color = TextSecondary,
                                        fontSize = 11.5.sp
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "↓ ${formatBytes(record.downloadedBytes)}",
                                        color = CyanSky,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.5.sp
                                    )
                                    Text(
                                        text = "↑ ${formatBytes(record.uploadedBytes)}",
                                        color = EmeraldNeon,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                            if (index < sessionHistory.take(15).lastIndex) {
                                HorizontalDivider(color = DividerSubtle.copy(alpha = 0.6f))
                            }
                        }
                    }
                }
            }

            // Expandable Real OpenVPN3 Engine Logs
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                logsExpanded = !logsExpanded
                                if (logsExpanded) onRefreshLogs()
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FeatureGlyphIcon(
                            type = FeatureGlyph.SHIELD_CHECK,
                            tint = EmeraldNeon,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "OpenVPN 3 Engine Logs",
                            color = TextPrimary,
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (logsExpanded) "Hide" else "Show (${openVpnLogs.size})",
                            color = CyanSky,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }

                    if (logsExpanded) {
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onRefreshLogs,
                                border = BorderStroke(1.dp, CardBorderBright)
                            ) {
                                Text("Refresh", color = CyanSky, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = onClearLogs,
                                border = BorderStroke(1.dp, CardBorderBright)
                            ) {
                                Text("Clear", color = TextSecondary, fontSize = 12.sp)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF040914))
                                .padding(10.dp)
                        ) {
                            if (openVpnLogs.isEmpty()) {
                                Text(
                                    text = "No OpenVPN runtime logs recorded yet.",
                                    color = TextMuted,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp
                                )
                            } else {
                                Text(
                                    text = openVpnLogs.takeLast(45).joinToString("\n"),
                                    color = TextSecondary,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.5.sp,
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ThroughputBox(
    title: String,
    totalValue: String,
    speedValue: String,
    accent: Color,
    glyph: FeatureGlyph,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = CardSurfaceElevated.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FeatureGlyphIcon(type = glyph, tint = accent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(text = title, color = TextSecondary, fontSize = 12.sp)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = totalValue,
                color = TextPrimary,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            Text(
                text = speedValue,
                color = accent,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.5.sp
            )
        }
    }
}

@Composable
private fun LiveThroughputChart(
    downloadSamples: List<Long>,
    uploadSamples: List<Long>,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF060E1F))
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        if (downloadSamples.size < 2 && uploadSamples.size < 2) {
            Text(
                text = "Live throughput chart activates while tunnel is connected",
                color = TextMuted,
                fontSize = 11.5.sp
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val maxVal = ((downloadSamples + uploadSamples).maxOrNull() ?: 1L)
                    .coerceAtLeast(1024L).toFloat()

                fun drawLineSeries(samples: List<Long>, color: Color) {
                    if (samples.size < 2) return
                    val path = Path()
                    val stepX = size.width / (samples.size - 1).coerceAtLeast(1)
                    samples.forEachIndexed { i, v ->
                        val x = i * stepX
                        val y = size.height - (v / maxVal).coerceIn(0f, 1f) * (size.height * 0.86f) - 4f
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path = path,
                        color = color,
                        style = Stroke(
                            width = 2.2.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                // Subtle grid lines
                for (i in 1..2) {
                    val y = size.height * (i / 3f)
                    drawLine(
                        color = DividerSubtle.copy(alpha = 0.5f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                drawLineSeries(downloadSamples, CyanSky)
                drawLineSeries(uploadSamples, EmeraldNeon)
            }
        }
    }
}
