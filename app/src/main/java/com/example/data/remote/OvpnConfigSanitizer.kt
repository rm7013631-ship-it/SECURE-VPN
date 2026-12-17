package com.example.data.remote

import com.example.data.model.DnsMode
import com.example.data.model.VpnSettings

object OvpnConfigSanitizer {

    data class EndpointInfo(
        val ip: String,
        val port: Int,
        val protocol: String
    )

    fun extractEndpoint(rawConfig: String, fallbackIp: String = ""): EndpointInfo {
        var ip = fallbackIp
        var port = 1194
        var proto = "UDP"

        val lines = rawConfig.lines()
        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.startsWith("#") || line.startsWith(";")) continue
            val parts = line.split(Regex("\\s+"))
            when (parts.firstOrNull()?.lowercase()) {
                "remote" -> {
                    if (parts.size >= 2 && parts[1].isNotBlank()) {
                        ip = parts[1].trim()
                    }
                    if (parts.size >= 3) {
                        parts[2].toIntOrNull()?.let { port = it }
                    }
                    if (parts.size >= 4) {
                        val p = parts[3].uppercase()
                        if (p.contains("TCP")) proto = "TCP" else if (p.contains("UDP")) proto = "UDP"
                    }
                }
                "proto" -> {
                    if (parts.size >= 2) {
                        val p = parts[1].uppercase()
                        if (p.contains("TCP")) proto = "TCP" else if (p.contains("UDP")) proto = "UDP"
                    }
                }
            }
        }
        return EndpointInfo(ip = ip, port = port, protocol = proto)
    }

    /**
     * Normalizes OpenVPN profile (including VPNGate profiles) for OpenVPN3:
     * - Ensures full gateway redirection so websites/Telegram/IP change work globally
     * - Applies selected DNS servers
     * - Ensures data-ciphers compatibility with AES-128-CBC / AES-256-GCM
     * - Adds mobile-friendly mssfix 1400 and finite resolv-retry
     * - Strips unsupported desktop directives that could break mobile tun setup
     */
    fun prepareForTunnel(
        rawConfig: String,
        settings: VpnSettings,
        isVpnGateProfile: Boolean
    ): String {
        val cleanedLines = mutableListOf<String>()
        var hasRedirectGateway = false
        var hasDataCiphers = false
        var hasAuthUserPass = false
        var hasInlineAuthBlock = false
        var hasMssfix = false
        var cipherValue: String? = null
        var inInlineAuth = false

        val normalizedInput = rawConfig.replace("\r\n", "\n").replace("\r", "\n")
        for (line in normalizedInput.lines()) {
            val trimmed = line.trim()
            if (trimmed.equals("<auth-user-pass>", ignoreCase = true)) {
                hasInlineAuthBlock = true
                inInlineAuth = true
                cleanedLines.add(line)
                continue
            }
            if (inInlineAuth) {
                if (trimmed.equals("</auth-user-pass>", ignoreCase = true)) {
                    inInlineAuth = false
                }
                cleanedLines.add(line)
                continue
            }

            val lower = trimmed.lowercase()
            if (lower.startsWith("script-security") ||
                lower.startsWith("up ") ||
                lower.startsWith("down ") ||
                lower.startsWith("route-method") ||
                lower.startsWith("block-outside-dns") ||
                lower.startsWith("register-dns")
            ) {
                continue
            }

            if (lower.startsWith("resolv-retry infinite")) {
                cleanedLines.add("resolv-retry 4")
                continue
            }

            if (settings.dnsMode != DnsMode.SERVER_DEFAULT && lower.startsWith("dhcp-option dns")) {
                continue
            }

            if (lower.startsWith("redirect-gateway")) {
                hasRedirectGateway = true
            }
            if (lower.startsWith("data-ciphers")) {
                hasDataCiphers = true
            }
            if (lower.startsWith("mssfix")) {
                hasMssfix = true
            }
            if (lower.startsWith("cipher ")) {
                cipherValue = trimmed.substringAfter(" ").trim()
            }
            if (lower == "auth-user-pass" || lower.startsWith("auth-user-pass ")) {
                hasAuthUserPass = true
                if (isVpnGateProfile) {
                    continue
                }
            }

            cleanedLines.add(line)
        }

        if (!hasRedirectGateway) {
            cleanedLines.add("redirect-gateway def1 bypass-dhcp")
        }

        if (!hasMssfix) {
            cleanedLines.add("mssfix 1400")
        }

        if (!hasDataCiphers) {
            val ciphers = buildString {
                append("AES-256-GCM:AES-128-GCM:CHACHA20-POLY1305:AES-128-CBC:AES-256-CBC")
                if (!cipherValue.isNullOrBlank() && !toString().contains(cipherValue!!, ignoreCase = true)) {
                    append(":")
                    append(cipherValue)
                }
            }
            cleanedLines.add("data-ciphers $ciphers")
            if (!cipherValue.isNullOrBlank()) {
                cleanedLines.add("data-ciphers-fallback $cipherValue")
            }
        }

        val primaryDns = settings.dnsMode.primaryDns
        val secondaryDns = settings.dnsMode.secondaryDns
        if (primaryDns != null) {
            cleanedLines.add("dhcp-option DNS $primaryDns")
        }
        if (secondaryDns != null) {
            cleanedLines.add("dhcp-option DNS $secondaryDns")
        }

        if (isVpnGateProfile && hasAuthUserPass && !hasInlineAuthBlock) {
            cleanedLines.add("<auth-user-pass>")
            cleanedLines.add("vpn")
            cleanedLines.add("vpn")
            cleanedLines.add("</auth-user-pass>")
        }

        return cleanedLines.joinToString("\n")
    }
}
