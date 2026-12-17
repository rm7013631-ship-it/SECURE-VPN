package com.example.data.remote

import com.example.data.model.PublicIpInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class IpLookupClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()
) {

    suspend fun fetchPublicIp(): PublicIpInfo = withContext(Dispatchers.IO) {
        // Primary: ipwho.is (HTTPS, no key required, returns IP + country + city + ISP)
        try {
            val request = Request.Builder()
                .url("https://ipwho.is/")
                .header("User-Agent", "SecureVPN-Android/1.0")
                .build()
            httpClient.newCall(request).execute().use { resp ->
                if (resp.isSuccessful) {
                    val raw = resp.body?.string().orEmpty()
                    val json = JSONObject(raw)
                    if (json.optBoolean("success", true) && json.optString("ip").isNotBlank()) {
                        val conn = json.optJSONObject("connection")
                        return@withContext PublicIpInfo(
                            ip = json.optString("ip"),
                            country = json.optString("country", ""),
                            countryCode = json.optString("country_code", ""),
                            city = json.optString("city", ""),
                            isp = conn?.optString("isp", "") ?: "",
                            isLoading = false,
                            error = null
                        )
                    }
                }
            }
        } catch (_: Exception) {
            // Fall through to secondary endpoint
        }

        // Fallback: api64.ipify.org
        try {
            val request = Request.Builder()
                .url("https://api64.ipify.org?format=json")
                .build()
            httpClient.newCall(request).execute().use { resp ->
                if (resp.isSuccessful) {
                    val raw = resp.body?.string().orEmpty()
                    val json = JSONObject(raw)
                    val ip = json.optString("ip")
                    if (ip.isNotBlank()) {
                        return@withContext PublicIpInfo(
                            ip = ip,
                            country = "",
                            countryCode = "",
                            city = "",
                            isp = "",
                            isLoading = false,
                            error = null
                        )
                    }
                }
            }
        } catch (e: Exception) {
            return@withContext PublicIpInfo(
                isLoading = false,
                error = e.message ?: "Unable to verify public IP"
            )
        }

        PublicIpInfo(
            isLoading = false,
            error = "Unable to verify public IP"
        )
    }
}
