package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ConnectionProgress
import com.example.data.model.ConnectionStage
import com.example.data.model.PublicIpInfo
import com.example.data.model.VpnConnectionState
import com.example.data.model.VpnServer
import com.example.ui.components.CountryFlagBadge
import com.example.ui.components.FeatureGlyph
import com.example.ui.components.FeatureGlyphIcon
import com.example.ui.theme.AmberPro
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.CyanSky
import com.example.ui.theme.DeepNavyBg
import com.example.ui.theme.DeepSpaceBg
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectionProgressSheet(
    connectionState: VpnConnectionState,
    connectionProgress: ConnectionProgress,
    selectedServer: VpnServer?,
    publicIpInfo: PublicIpInfo,
    openVpnLogs: List<String>,
    onToggleConnect: () -> Unit,
    onOpenServerList: () -> Unit,
    onRefreshLogs: () -> Unit,
    onClearLogs: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val animatedProgress by animateFloatAsState(
        targetValue = connectionProgress.progressFraction.coerceIn(0f, 1f),
        label = "sheet_progress"
    )
    val percent = (animatedProgress * 100f).roundToInt()

    val accentColor = when (connectionProgress.stage) {
        ConnectionStage.CONNECTED -> EmeraldNeon
        ConnectionStage.ERROR -> CrimsonAlert
        ConnectionStage.DISCONNECTING -> AmberPro
        ConnectionStage.IDLE -> CyanSky
        else -> CyanNeon
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeepNavyBg,
        contentColor = TextPrimary,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.90f)
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .verticalScroll(rememberScrollState())
                .testTag("connection_progress_sheet")
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FeatureGlyphIcon(
                    type = FeatureGlyph.SHIELD_CHECK,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "VPN Connection Progress",
                        color = TextPrimary,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp
                    )
                    Text(
                        text = "${connectionProgress.stage.label} • $percent%",
                        color = accentColor,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                IconButton(onClick = onRefreshLogs) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Refresh engine logs",
                        tint = CyanSky
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = TextSecondary
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Main Progress Bar Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selectedServer != null) {
                            CountryFlagBadge(
                                countryCode = selectedServer.countryShort,
                                width = 36.dp,
                                height = 24.dp
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedServer?.countryLong ?: "No server selected",
                                color = TextPrimary,
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = connectionProgress.activeEndpoint.ifBlank {
                                    selectedServer?.let { "${it.ip}:${it.port} (${it.protocol})" }
                                        ?: "Choose any country relay"
                                },
                                color = TextSecondary,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "$percent%",
                            color = accentColor,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        color = accentColor,
                        trackColor = CardBorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(50))
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = connectionProgress.detailMessage,
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )

                    if (connectionProgress.maxAttempts > 1 &&
                        connectionState is VpnConnectionState.Connecting
                    ) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Relay attempt ${connectionProgress.attempt} of ${connectionProgress.maxAttempts} (auto-fallback active)",
                            color = CyanSky,
                            fontSize = 11.5.sp
                        )
                    }

                    if (publicIpInfo.ip.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Public IP: ${publicIpInfo.ip}" +
                                if (publicIpInfo.country.isNotBlank()) " (${publicIpInfo.country})" else "",
                            color = if (connectionState is VpnConnectionState.Connected) EmeraldNeon else TextSecondary,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // 4-Stage Pipeline Steps
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Tunnel Handshake Pipeline",
                        color = TextPrimary,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp
                    )
                    Spacer(Modifier.height(10.dp))

                    val currentStep = connectionProgress.stage.stepIndex
                    val isError = connectionProgress.stage == ConnectionStage.ERROR

                    PipelineStepRow(
                        stepNumber = 1,
                        title = "Relay Reachability Probe",
                        subtitle = "Checks live TCP port responsiveness before handshake",
                        currentStep = currentStep,
                        isError = isError
                    )
                    PipelineStepRow(
                        stepNumber = 2,
                        title = "OpenVPN 3 TLS Handshake",
                        subtitle = "Authenticates control channel & negotiates data cipher",
                        currentStep = currentStep,
                        isError = isError
                    )
                    PipelineStepRow(
                        stepNumber = 3,
                        title = "Android TUN & Full Routing",
                        subtitle = "Applies redirect-gateway def1, MSS 1400 & active DNS",
                        currentStep = currentStep,
                        isError = isError
                    )
                    PipelineStepRow(
                        stepNumber = 4,
                        title = "Public Exit IP Verification",
                        subtitle = "Confirms websites & Telegram route through VPN IP",
                        currentStep = currentStep,
                        isError = isError,
                        isLast = true
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val isBusyOrConnected = connectionState is VpnConnectionState.Connected ||
                    connectionState is VpnConnectionState.Connecting
                Button(
                    onClick = onToggleConnect,
                    enabled = connectionState !is VpnConnectionState.Disconnecting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isBusyOrConnected) CrimsonAlert else EmeraldNeon,
                        contentColor = if (isBusyOrConnected) TextPrimary else DeepSpaceBg
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("progress_sheet_action_button")
                ) {
                    Text(
                        text = when (connectionState) {
                            is VpnConnectionState.Connected -> "Disconnect"
                            is VpnConnectionState.Connecting -> "Cancel"
                            is VpnConnectionState.Disconnecting -> "Disconnecting…"
                            is VpnConnectionState.Error -> "Retry Connect"
                            VpnConnectionState.Disconnected -> "Connect Now"
                        },
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenServerList()
                    },
                    border = BorderStroke(1.dp, CyanSky),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(
                        text = "All Countries",
                        color = CyanSky,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Live OpenVPN 3 Engine Logs
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("progress_sheet_logs")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "OpenVPN 3 Live Engine Log",
                            color = TextPrimary,
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onClearLogs) {
                            Text("Clear", color = TextSecondary, fontSize = 12.sp)
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 240.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(DeepSpaceBg)
                            .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
                            .padding(10.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        if (openVpnLogs.isEmpty()) {
                            Text(
                                text = "Engine logs appear here during connection, handshake, and tunnel events.",
                                color = TextMuted,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp
                            )
                        } else {
                            Text(
                                text = openVpnLogs.takeLast(50).joinToString("\n"),
                                color = CyanSky,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun PipelineStepRow(
    stepNumber: Int,
    title: String,
    subtitle: String,
    currentStep: Int,
    isError: Boolean,
    isLast: Boolean = false
) {
    val isDone = currentStep > stepNumber || (stepNumber == 4 && currentStep >= 5)
    val isActive = currentStep == stepNumber && !isError

    val circleBg = when {
        isDone -> EmeraldNeon.copy(alpha = 0.2f)
        isActive -> CyanNeon.copy(alpha = 0.2f)
        else -> CardSurfaceElevated
    }
    val circleBorder = when {
        isDone -> EmeraldNeon
        isActive -> CyanNeon
        else -> CardBorder
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = if (isLast) 0.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(circleBg)
                .border(1.2.dp, circleBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            when {
                isDone -> Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Completed",
                    tint = EmeraldNeon,
                    modifier = Modifier.size(16.dp)
                )
                isActive -> CircularProgressIndicator(
                    color = CyanNeon,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(14.dp)
                )
                else -> Text(
                    text = stepNumber.toString(),
                    color = TextMuted,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (isDone || isActive) TextPrimary else TextSecondary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp
            )
            Text(
                text = subtitle,
                color = TextMuted,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
