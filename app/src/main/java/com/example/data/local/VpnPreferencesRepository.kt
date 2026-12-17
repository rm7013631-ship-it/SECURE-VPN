package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.SecureVpnApplication
import com.example.data.model.DnsMode
import com.example.data.model.VpnServer
import com.example.data.model.VpnSessionRecord
import com.example.data.model.VpnSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.vpnDataStore: DataStore<Preferences> by preferencesDataStore(name = "secure_vpn_prefs")

class VpnPreferencesRepository(private val context: Context) {

    private object Keys {
        val SELECTED_SERVER_ID = stringPreferencesKey("selected_server_id")
        val CACHED_SERVERS_JSON = stringPreferencesKey("cached_servers_json")
        val CUSTOM_PROFILES_JSON = stringPreferencesKey("custom_profiles_json")
        val SESSION_HISTORY_JSON = stringPreferencesKey("session_history_json")
        val DNS_MODE = stringPreferencesKey("dns_mode")
        val AUTO_FALLBACK = booleanPreferencesKey("auto_fallback")
        val ALLOW_LAN_BYPASS = booleanPreferencesKey("allow_lan_bypass")
        val EXCLUDED_PACKAGES = stringSetPreferencesKey("excluded_packages")
    }

    val selectedServerIdFlow: Flow<String?> =
        context.vpnDataStore.data.map { prefs -> prefs[Keys.SELECTED_SERVER_ID] }

    val cachedServersFlow: Flow<List<VpnServer>> =
        context.vpnDataStore.data.map { prefs ->
            decodeServers(prefs[Keys.CACHED_SERVERS_JSON])
        }

    val customProfilesFlow: Flow<List<VpnServer>> =
        context.vpnDataStore.data.map { prefs ->
            decodeServers(prefs[Keys.CUSTOM_PROFILES_JSON])
        }

    val sessionHistoryFlow: Flow<List<VpnSessionRecord>> =
        context.vpnDataStore.data.map { prefs ->
            decodeSessions(prefs[Keys.SESSION_HISTORY_JSON])
        }

    val settingsFlow: Flow<VpnSettings> =
        context.vpnDataStore.data.map { prefs ->
            val dns = prefs[Keys.DNS_MODE]?.let { name ->
                DnsMode.entries.firstOrNull { it.name == name }
            } ?: DnsMode.CLOUDFLARE
            VpnSettings(
                dnsMode = dns,
                autoFallbackOnFail = prefs[Keys.AUTO_FALLBACK] ?: true,
                allowLanBypass = prefs[Keys.ALLOW_LAN_BYPASS] ?: true,
                excludedPackages = prefs[Keys.EXCLUDED_PACKAGES] ?: emptySet()
            )
        }

    suspend fun setSelectedServerId(serverId: String) {
        context.vpnDataStore.edit { prefs ->
            prefs[Keys.SELECTED_SERVER_ID] = serverId
        }
    }

    suspend fun saveCachedServers(servers: List<VpnServer>) {
        context.vpnDataStore.edit { prefs ->
            prefs[Keys.CACHED_SERVERS_JSON] = encodeServers(servers.take(160))
        }
    }

    suspend fun addCustomProfile(server: VpnServer) {
        context.vpnDataStore.edit { prefs ->
            val current = decodeServers(prefs[Keys.CUSTOM_PROFILES_JSON]).toMutableList()
            current.removeAll { it.id == server.id }
            current.add(0, server)
            prefs[Keys.CUSTOM_PROFILES_JSON] = encodeServers(current)
            prefs[Keys.SELECTED_SERVER_ID] = server.id
        }
    }

    suspend fun removeCustomProfile(serverId: String) {
        context.vpnDataStore.edit { prefs ->
            val current = decodeServers(prefs[Keys.CUSTOM_PROFILES_JSON]).filterNot { it.id == serverId }
            prefs[Keys.CUSTOM_PROFILES_JSON] = encodeServers(current)
        }
    }

    suspend fun appendSessionRecord(record: VpnSessionRecord) {
        context.vpnDataStore.edit { prefs ->
            val current = decodeSessions(prefs[Keys.SESSION_HISTORY_JSON]).toMutableList()
            current.add(0, record)
            prefs[Keys.SESSION_HISTORY_JSON] = encodeSessions(current.take(50))
        }
    }

    suspend fun clearSessionHistory() {
        context.vpnDataStore.edit { prefs ->
            prefs[Keys.SESSION_HISTORY_JSON] = "[]"
        }
    }

    suspend fun updateDnsMode(dnsMode: DnsMode) {
        context.vpnDataStore.edit { prefs ->
            prefs[Keys.DNS_MODE] = dnsMode.name
        }
    }

    suspend fun updateAutoFallback(enabled: Boolean) {
        context.vpnDataStore.edit { prefs ->
            prefs[Keys.AUTO_FALLBACK] = enabled
        }
    }

    suspend fun updateAllowLanBypass(enabled: Boolean) {
        context.vpnDataStore.edit { prefs ->
            prefs[Keys.ALLOW_LAN_BYPASS] = enabled
        }
    }

    suspend fun toggleExcludedPackage(packageName: String) {
        context.vpnDataStore.edit { prefs ->
            val current = (prefs[Keys.EXCLUDED_PACKAGES] ?: emptySet()).toMutableSet()
            if (packageName in current) current.remove(packageName) else current.add(packageName)
            prefs[Keys.EXCLUDED_PACKAGES] = current
            SecureVpnApplication.writeExcludedPackages(context, current)
        }
    }

    private fun encodeServers(servers: List<VpnServer>): String {
        val arr = JSONArray()
        for (s in servers) {
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("hostName", s.hostName)
                    put("ip", s.ip)
                    put("port", s.port)
                    put("protocol", s.protocol)
                    put("score", s.score)
                    put("pingMs", s.pingMs)
                    if (s.measuredPingMs != null) put("measuredPingMs", s.measuredPingMs)
                    put("speedBps", s.speedBps)
                    put("countryLong", s.countryLong)
                    put("countryShort", s.countryShort)
                    put("numVpnSessions", s.numVpnSessions)
                    put("uptimeMs", s.uptimeMs)
                    put("operator", s.operator)
                    put("ovpnConfig", s.ovpnConfig)
                    put("isCustom", s.isCustom)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeServers(raw: String?): List<VpnServer> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                VpnServer(
                    id = obj.getString("id"),
                    hostName = obj.getString("hostName"),
                    ip = obj.getString("ip"),
                    port = obj.optInt("port", 1194),
                    protocol = obj.optString("protocol", "UDP"),
                    score = obj.optLong("score", 0L),
                    pingMs = obj.optInt("pingMs", 999),
                    measuredPingMs = if (obj.has("measuredPingMs")) obj.optInt("measuredPingMs") else null,
                    speedBps = obj.optLong("speedBps", 0L),
                    countryLong = obj.optString("countryLong", "Unknown"),
                    countryShort = obj.optString("countryShort", "UN"),
                    numVpnSessions = obj.optInt("numVpnSessions", 0),
                    uptimeMs = obj.optLong("uptimeMs", 0L),
                    operator = obj.optString("operator", ""),
                    ovpnConfig = obj.getString("ovpnConfig"),
                    isCustom = obj.optBoolean("isCustom", false)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeSessions(records: List<VpnSessionRecord>): String {
        val arr = JSONArray()
        for (r in records) {
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("serverName", r.serverName)
                    put("countryLong", r.countryLong)
                    put("countryShort", r.countryShort)
                    put("serverIp", r.serverIp)
                    put("protocol", r.protocol)
                    put("startedAtMs", r.startedAtMs)
                    put("durationSeconds", r.durationSeconds)
                    put("downloadedBytes", r.downloadedBytes)
                    put("uploadedBytes", r.uploadedBytes)
                    put("verifiedExitIp", r.verifiedExitIp)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeSessions(raw: String?): List<VpnSessionRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                VpnSessionRecord(
                    id = obj.getString("id"),
                    serverName = obj.getString("serverName"),
                    countryLong = obj.optString("countryLong", "Unknown"),
                    countryShort = obj.optString("countryShort", "UN"),
                    serverIp = obj.optString("serverIp", ""),
                    protocol = obj.optString("protocol", "UDP"),
                    startedAtMs = obj.optLong("startedAtMs", 0L),
                    durationSeconds = obj.optLong("durationSeconds", 0L),
                    downloadedBytes = obj.optLong("downloadedBytes", 0L),
                    uploadedBytes = obj.optLong("uploadedBytes", 0L),
                    verifiedExitIp = obj.optString("verifiedExitIp", "")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
