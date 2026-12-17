package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.data.model.CountryGroup
import com.example.data.model.VpnServer
import com.example.ui.components.CountryFlagBadge
import com.example.ui.components.FeatureGlyph
import com.example.ui.components.FeatureGlyphIcon
import com.example.ui.components.SignalBarsIndicator
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardBorderBright
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.CyanSky
import com.example.ui.theme.DeepNavyBg
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

private enum class ServerFilter {
    COUNTRIES, ALL, FASTEST, CUSTOM
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerListSheet(
    servers: List<VpnServer>,
    countryGroups: List<CountryGroup>,
    selectedServerId: String?,
    selectedCountryShort: String?,
    isRefreshing: Boolean,
    isPinging: Boolean,
    loadError: String?,
    onSelectAndConnect: (VpnServer) -> Unit,
    onSelectCountry: (String) -> Unit,
    onRefresh: () -> Unit,
    onTestPings: () -> Unit,
    onImportOvpn: () -> Unit,
    onRemoveCustom: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(ServerFilter.COUNTRIES) }

    val filteredCountries = remember(countryGroups, searchQuery) {
        val query = searchQuery.trim().lowercase()
        if (query.isEmpty()) {
            countryGroups
        } else {
            countryGroups.filter { grp ->
                grp.countryLong.lowercase().contains(query) ||
                    grp.countryShort.lowercase().contains(query) ||
                    grp.servers.any { it.ip.contains(query) }
            }
        }
    }

    val filteredServers = remember(servers, searchQuery, activeFilter) {
        val query = searchQuery.trim().lowercase()
        servers.filter { srv ->
            val matchesQuery = query.isEmpty() ||
                srv.countryLong.lowercase().contains(query) ||
                srv.countryShort.lowercase().contains(query) ||
                srv.ip.lowercase().contains(query) ||
                srv.hostName.lowercase().contains(query) ||
                srv.operator.lowercase().contains(query)

            val matchesFilter = when (activeFilter) {
                ServerFilter.COUNTRIES, ServerFilter.ALL -> true
                ServerFilter.FASTEST -> !srv.isCustom && srv.effectivePingMs in 1..150
                ServerFilter.CUSTOM -> srv.isCustom
            }
            matchesQuery && matchesFilter
        }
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
                .fillMaxHeight(0.92f)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FeatureGlyphIcon(
                    type = FeatureGlyph.GLOBE,
                    tint = CyanNeon,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "All Countries & VPN Relays",
                        color = TextPrimary,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = if (isPinging) {
                            "Probing live relays across ${countryGroups.size} countries…"
                        } else {
                            "${countryGroups.size} countries • ${servers.size} live relays"
                        },
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
                IconButton(onClick = onRefresh, enabled = !isRefreshing) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            color = CyanNeon,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.cd_refresh_servers),
                            tint = CyanSky
                        )
                    }
                }
                IconButton(onClick = onImportOvpn) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.cd_import_ovpn),
                        tint = EmeraldNeon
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

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search country, IP, or host…", color = TextMuted, fontSize = 14.sp) },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = TextSecondary)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = TextSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CardSurface,
                    unfocusedContainerColor = CardSurface,
                    focusedBorderColor = CyanSky,
                    unfocusedBorderColor = CardBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("server_search_input")
            )

            Spacer(Modifier.height(10.dp))

            // Filter Chips + Test Pings
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ServerFilterChip(
                    label = "Countries (${countryGroups.size})",
                    selected = activeFilter == ServerFilter.COUNTRIES,
                    onClick = { activeFilter = ServerFilter.COUNTRIES }
                )
                ServerFilterChip(
                    label = "All Relays (${servers.size})",
                    selected = activeFilter == ServerFilter.ALL,
                    onClick = { activeFilter = ServerFilter.ALL }
                )
                ServerFilterChip(
                    label = "Low Ping",
                    selected = activeFilter == ServerFilter.FASTEST,
                    onClick = { activeFilter = ServerFilter.FASTEST }
                )
                ServerFilterChip(
                    label = "Custom .ovpn",
                    selected = activeFilter == ServerFilter.CUSTOM,
                    onClick = { activeFilter = ServerFilter.CUSTOM }
                )
                TextButton(
                    onClick = onTestPings,
                    enabled = !isPinging && servers.isNotEmpty()
                ) {
                    Text(
                        text = if (isPinging) "Pinging…" else "Test Pings",
                        color = CyanNeon,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp
                    )
                }
            }

            if (!loadError.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CrimsonAlert.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Live fetch note: $loadError",
                            color = CrimsonAlert,
                            fontSize = 12.5.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Retry",
                            color = CyanNeon,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable(onClick = onRefresh)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            val isEmptyList = if (activeFilter == ServerFilter.COUNTRIES) {
                filteredCountries.isEmpty()
            } else {
                filteredServers.isEmpty()
            }

            if (isEmptyList) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (isRefreshing) {
                            CircularProgressIndicator(color = EmeraldNeon)
                            Spacer(Modifier.height(12.dp))
                            Text("Fetching live VPN Gate relays…", color = TextSecondary)
                        } else {
                            Text(
                                text = if (activeFilter == ServerFilter.CUSTOM) {
                                    "No custom .ovpn profiles imported yet"
                                } else {
                                    "No matching countries or relays found"
                                },
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = if (activeFilter == ServerFilter.CUSTOM) onImportOvpn else onRefresh,
                                border = BorderStroke(1.dp, CyanSky)
                            ) {
                                Text(
                                    text = if (activeFilter == ServerFilter.CUSTOM) "Import .ovpn File" else "Refresh Live Relays",
                                    color = CyanSky
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 18.dp)
                ) {
                    if (activeFilter == ServerFilter.COUNTRIES) {
                        items(filteredCountries, key = { it.countryShort }) { group ->
                            CountryGroupRow(
                                group = group,
                                isSelected = group.countryShort == selectedCountryShort,
                                onSelect = { onSelectCountry(group.countryShort) }
                            )
                        }
                    } else {
                        items(filteredServers, key = { it.id }) { srv ->
                            ServerListRow(
                                server = srv,
                                isSelected = srv.id == selectedServerId,
                                onSelect = { onSelectAndConnect(srv) },
                                onDeleteCustom = if (srv.isCustom) {
                                    { onRemoveCustom(srv.id) }
                                } else null
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ServerFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = CyanSky.copy(alpha = 0.18f),
            selectedLabelColor = CyanNeon,
            containerColor = CardSurface,
            labelColor = TextSecondary
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = CardBorder,
            selectedBorderColor = CyanSky
        )
    )
}

@Composable
private fun ServerListRow(
    server: VpnServer,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onDeleteCustom: (() -> Unit)?
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) CardSurfaceElevated else CardSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isSelected) EmeraldNeon.copy(alpha = 0.75f) else CardBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CountryFlagBadge(countryCode = server.countryShort)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = server.countryLong,
                        color = TextPrimary,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = server.protocol,
                        color = CyanSky,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(CyanSky.copy(alpha = 0.14f))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
                Spacer(Modifier.height(2.dp))
                val subtitle = if (server.isCustom) {
                    "${server.hostName} • ${server.ip}:${server.port}"
                } else {
                    val speedStr = if (server.speedMbps > 0.1) {
                        String.format(Locale.US, "%.1f Mbps", server.speedMbps)
                    } else "—"
                    "${server.ip} • $speedStr • ${server.numVpnSessions} users"
                }
                Text(
                    text = subtitle,
                    color = TextSecondary,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(8.dp))

            if (!server.isCustom) {
                Column(horizontalAlignment = Alignment.End) {
                    SignalBarsIndicator(bars = server.signalBars)
                    Spacer(Modifier.height(3.dp))
                    val pingText = if (server.effectivePingMs in 1..900) "${server.effectivePingMs} ms" else "—"
                    Text(
                        text = pingText,
                        color = if (server.effectivePingMs in 1..110) EmeraldNeon else TextSecondary,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (onDeleteCustom != null) {
                IconButton(onClick = onDeleteCustom) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Delete custom profile",
                        tint = CrimsonAlert
                    )
                }
            }

            Spacer(Modifier.width(6.dp))

            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .border(
                        width = 2.dp,
                        color = if (isSelected) EmeraldNeon else CardBorderBright,
                        shape = CircleShape
                    )
                    .background(if (isSelected) EmeraldNeon.copy(alpha = 0.22f) else Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = EmeraldNeon,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CountryGroupRow(
    group: CountryGroup,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) CardSurfaceElevated else CardSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isSelected) EmeraldNeon.copy(alpha = 0.75f) else CardBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CountryFlagBadge(countryCode = group.countryShort)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = group.countryLong,
                        color = TextPrimary,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${group.serverCount} relays",
                        color = EmeraldNeon,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(EmeraldNeon.copy(alpha = 0.14f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.height(2.dp))
                val mbps = if (group.maxSpeedMbps > 0.1) {
                    String.format(Locale.US, "Up to %.1f Mbps", group.maxSpeedMbps)
                } else {
                    "Auto-select fastest relay"
                }
                Text(
                    text = "$mbps • ${group.bestServer.protocol} (${group.bestServer.ip})",
                    color = TextSecondary,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                SignalBarsIndicator(bars = group.bestServer.signalBars)
                Spacer(Modifier.height(3.dp))
                val pingText = if (group.bestPingMs in 1..900) "${group.bestPingMs} ms" else "Live"
                Text(
                    text = pingText,
                    color = if (group.bestPingMs in 1..120) EmeraldNeon else TextSecondary,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .border(
                        width = 2.dp,
                        color = if (isSelected) EmeraldNeon else CardBorderBright,
                        shape = CircleShape
                    )
                    .background(if (isSelected) EmeraldNeon.copy(alpha = 0.22f) else Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = EmeraldNeon,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
