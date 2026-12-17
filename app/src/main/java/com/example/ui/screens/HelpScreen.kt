package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DiagnosticsResult
import com.example.ui.components.FeatureGlyph
import com.example.ui.components.FeatureGlyphIcon
import com.example.ui.theme.AmberPro
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.CyanSky
import com.example.ui.theme.DeepSpaceBg
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HelpScreen(
    diagnosticsResult: DiagnosticsResult?,
    isRunningDiagnostics: Boolean,
    onRunDiagnostics: () -> Unit,
    modifier: Modifier = Modifier
) {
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                FeatureGlyphIcon(
                    type = FeatureGlyph.HELP_CIRCLE,
                    tint = CyanNeon,
                    modifier = Modifier.size(25.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Diagnostics & Help",
                    color = TextPrimary,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp
                )
            }

            // Live Diagnostics Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Real Network Diagnostics",
                        color = TextPrimary,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Verify VPN Gate directory reachability, public IP API, and Android VPN system permissions.",
                        color = TextSecondary,
                        fontSize = 12.5.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onRunDiagnostics,
                        enabled = !isRunningDiagnostics,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyanSky,
                            contentColor = DeepSpaceBg
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isRunningDiagnostics) {
                            CircularProgressIndicator(
                                color = DeepSpaceBg,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            text = if (isRunningDiagnostics) "Testing endpoints…" else "Run Live Diagnostics",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (diagnosticsResult != null) {
                        Spacer(Modifier.height(12.dp))
                        DiagnosticRow(
                            label = "VPN Gate Relay API",
                            ok = diagnosticsResult.vpnGateReachable == true,
                            detail = if (diagnosticsResult.vpnGateReachable == true) {
                                "Reachable (${diagnosticsResult.vpnGateLatencyMs ?: 0} ms)"
                            } else {
                                "Unreachable from current network"
                            }
                        )
                        DiagnosticRow(
                            label = "Public IP Verification API",
                            ok = diagnosticsResult.ipApiReachable == true,
                            detail = diagnosticsResult.currentIp ?: "Unreachable"
                        )
                        DiagnosticRow(
                            label = "Android VpnService Permission",
                            ok = diagnosticsResult.vpnPermissionGranted,
                            detail = if (diagnosticsResult.vpnPermissionGranted) "Granted" else "Will prompt on first Connect"
                        )
                        DiagnosticRow(
                            label = "Notification Permission",
                            ok = diagnosticsResult.notificationPermissionGranted,
                            detail = if (diagnosticsResult.notificationPermissionGranted) "Granted" else "Optional on Android 13+"
                        )
                    }
                }
            }

            HelpInfoCard(
                title = "How Real IP Change Works",
                body = "When you tap Connect, SecureVPN creates a real Android VpnService TUN interface powered by OpenVPN 3 and routes all device traffic (websites, Telegram, apps) through the selected relay server via redirect-gateway def1. Open the Stats tab to verify your new public exit IP."
            )

            HelpInfoCard(
                title = "Using Telegram & Restricted Websites",
                body = "All TCP and UDP traffic (including Telegram MTProto, HTTPS websites, and DNS queries) is encapsulated inside the OpenVPN tunnel with Cloudflare 1.1.1.1 or Google 8.8.8.8 DNS to bypass local ISP DNS filtering."
            )

            HelpInfoCard(
                title = "If a Volunteer Node Fails to Connect",
                body = "VPN Gate servers are academic volunteer relays whose capacity changes dynamically. Enable Auto-Fallback in Settings (enabled by default) or choose a Low Ping server in Select Server, or import your own .ovpn profile in Upgrade > Pro Tools."
            )

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun DiagnosticRow(
    label: String,
    ok: Boolean,
    detail: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, color = TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
            Text(
                text = detail,
                color = TextSecondary,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.5.sp
            )
        }
        Text(
            text = if (ok) "OK" else "CHECK",
            color = if (ok) EmeraldNeon else AmberPro,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun HelpInfoCard(title: String, body: String) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                color = TextPrimary,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.5.sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = body,
                color = TextSecondary,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
        }
    }
}
