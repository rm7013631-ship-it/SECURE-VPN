package com.example.data.remote

import android.util.Base64
import com.example.data.model.CountryGroup
import com.example.data.model.VpnServer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit

class VpnGateClient(
    private val httpClient: OkHttpClient = defaultOkHttpClient()
) {

    suspend fun fetchLiveServers(): Result<List<VpnServer>> = withContext(Dispatchers.IO) {
        val urls = listOf(
            "https://www.vpngate.net/api/iphone/",
            "http://www.vpngate.net/api/iphone/"
        )
        var lastException: Exception? = null

        for (url in urls) {
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "SecureVPN-Android/1.0")
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        lastException = IllegalStateException("HTTP ${response.code}")
                        return@use
                    }
                    val body = response.body?.string().orEmpty()
                    val parsed = parseCsv(body)
                    if (parsed.isNotEmpty()) {
                        return@withContext Result.success(parsed)
                    } else {
                        lastException = IllegalStateException("Server list returned empty")
                    }
                }
            } catch (e: Exception) {
                lastException = e
            }
        }
        Result.failure(lastException ?: IllegalStateException("Unable to reach VPN Gate servers"))
    }

    suspend fun measureTcpLatency(ip: String, port: Int, timeoutMs: Int = 1800): Int? =
        withContext(Dispatchers.IO) {
            val start = System.currentTimeMillis()
            try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(ip, port), timeoutMs)
                    (System.currentTimeMillis() - start).toInt().coerceAtLeast(1)
                }
            } catch (_: Exception) {
                null
            }
        }

    suspend fun measureBatchLatencies(servers: List<VpnServer>, limit: Int = 40): Map<String, Int?> =
        coroutineScope {
            // Ensure at least 1-2 servers per country are probed so ALL countries get real latency checks
            val perCountryTop = servers
                .groupBy { it.countryShort }
                .values
                .flatMap { it.take(2) }
            val candidates = (perCountryTop + servers).distinctBy { it.id }.take(limit)

            candidates.map { server ->
                async(Dispatchers.IO) {
                    val ms = measureTcpLatency(server.ip, server.port, timeoutMs = 1600)
                    server.id to ms
                }
            }.awaitAll().toMap()
        }

    suspend fun findFirstReachableServer(candidates: List<VpnServer>): VpnServer? =
        withContext(Dispatchers.IO) {
            for (srv in candidates.take(6)) {
                if (srv.protocol.equals("TCP", ignoreCase = true)) {
                    val ms = measureTcpLatency(srv.ip, srv.port, timeoutMs = 1600)
                    if (ms != null) {
                        return@withContext srv.copy(measuredPingMs = ms)
                    }
                } else {
                    // UDP cannot be reliably verified by TCP connect on VPN port; return first UDP candidate
                    return@withContext srv
                }
            }
            candidates.firstOrNull()
        }

    suspend fun checkReachability(): Pair<Boolean, Long?> = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        try {
            val request = Request.Builder()
                .url("https://www.vpngate.net/api/iphone/")
                .head()
                .build()
            httpClient.newCall(request).execute().use { resp ->
                val elapsed = System.currentTimeMillis() - start
                (resp.isSuccessful || resp.code in 200..399) to elapsed
            }
        } catch (_: Exception) {
            false to null
        }
    }

    internal fun parseCsv(rawCsv: String): List<VpnServer> {
        val servers = mutableListOf<VpnServer>()
        val lines = rawCsv.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("*") && !it.startsWith("#") }

        for (line in lines) {
            val cols = splitCsvLine(line)
            if (cols.size < 15) continue

            val hostName = cols[0].trim()
            val ip = cols[1].trim()
            val score = cols[2].trim().toLongOrNull() ?: 0L
            val ping = cols[3].trim().toIntOrNull() ?: 999
            val speed = cols[4].trim().toLongOrNull() ?: 0L
            val countryLong = cols[5].trim()
            val countryShort = cols[6].trim().uppercase()
            val sessions = cols[7].trim().toIntOrNull() ?: 0
            val uptime = cols[8].trim().toLongOrNull() ?: 0L
            val operator = cols[12].trim()
            val configB64 = cols[14].trim()

            if (ip.isBlank() || configB64.isBlank()) continue

            val ovpnConfig = try {
                String(Base64.decode(configB64, Base64.DEFAULT), Charsets.UTF_8)
            } catch (_: Exception) {
                continue
            }
            if (!ovpnConfig.contains("remote ") && !ovpnConfig.contains("<ca>")) continue

            val endpoint = OvpnConfigSanitizer.extractEndpoint(ovpnConfig, fallbackIp = ip)
            val resolvedIp = endpoint.ip.ifBlank { ip }

            servers.add(
                VpnServer(
                    id = "vg_${resolvedIp}_${endpoint.port}_${endpoint.protocol}",
                    hostName = hostName.ifBlank { resolvedIp },
                    ip = resolvedIp,
                    port = endpoint.port,
                    protocol = endpoint.protocol,
                    score = score,
                    pingMs = if (ping <= 0) 999 else ping,
                    speedBps = speed,
                    countryLong = countryLong.ifBlank { "Unknown" },
                    countryShort = countryShort.ifBlank { "UN" },
                    numVpnSessions = sessions,
                    uptimeMs = uptime,
                    operator = operator.ifBlank { "Academic Volunteer" },
                    ovpnConfig = ovpnConfig,
                    isCustom = false
                )
            )
        }

        // Keep top servers across EVERY country represented in VPN Gate!
        val sortedAll = servers
            .distinctBy { it.id }
            .sortedWith(
                compareBy<VpnServer> { if (it.pingMs in 1..160) 0 else 1 }
                    .thenBy { if (it.protocol == "TCP") 0 else 1 }
                    .thenByDescending { it.speedBps }
                    .thenBy { it.pingMs }
                    .thenByDescending { it.score }
            )

        // Ensure up to 5 best servers per country so every available country is preserved
        return sortedAll
            .groupBy { it.countryShort }
            .values
            .flatMap { it.take(5) }
            .sortedWith(
                compareBy<VpnServer> { it.effectivePingMs }
                    .thenByDescending { it.speedBps }
            )
    }

    private fun splitCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    result.add(current.toString())
                    current.clear()
                }
                else -> current.append(ch)
            }
        }
        result.add(current.toString())
        return result
    }

    companion object {
        fun groupByCountry(servers: List<VpnServer>): List<CountryGroup> {
            return servers
                .filter { !it.isCustom }
                .groupBy { it.countryShort }
                .map { (code, list) ->
                    val sorted = list.sortedWith(
                        compareBy<VpnServer> { it.measuredPingMs == null }
                            .thenBy { it.effectivePingMs }
                            .thenByDescending { it.speedBps }
                    )
                    CountryGroup(
                        countryShort = code,
                        countryLong = sorted.first().countryLong,
                        servers = sorted,
                        bestServer = sorted.first()
                    )
                }
                .sortedWith(
                    compareBy<CountryGroup> { it.bestPingMs }
                        .thenByDescending { it.maxSpeedMbps }
                )
        }

        fun defaultOkHttpClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(22, TimeUnit.SECONDS)
                .writeTimeout(12, TimeUnit.SECONDS)
                .followRedirects(true)
                .build()
        }
    }
}
