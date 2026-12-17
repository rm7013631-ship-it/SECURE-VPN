package com.example

import com.example.data.model.DnsMode
import com.example.data.model.VpnSettings
import com.example.data.remote.OvpnConfigSanitizer
import com.example.ui.util.formatBytes
import com.example.ui.util.formatDurationHms
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VpnEngineUnitTest {

    @Test
    fun `extractEndpoint parses remote ip port and proto`() {
        val ovpn = """
            client
            dev tun
            proto tcp-client
            remote 203.0.113.45 443
            cipher AES-128-CBC
        """.trimIndent()

        val info = OvpnConfigSanitizer.extractEndpoint(ovpn)
        assertEquals("203.0.113.45", info.ip)
        assertEquals(443, info.port)
        assertEquals("TCP", info.protocol)
    }

    @Test
    fun `prepareForTunnel injects gateway dns data-ciphers and inline auth for vpngate`() {
        val ovpn = """
            client
            dev tun
            proto udp
            remote 198.51.100.12 1195
            cipher AES-128-CBC
            auth-user-pass
            script-security 2
            up /etc/openvpn/update-resolv-conf
            <ca>
            DUMMY_CA
            </ca>
        """.trimIndent()

        val prepared = OvpnConfigSanitizer.prepareForTunnel(
            rawConfig = ovpn,
            settings = VpnSettings(dnsMode = DnsMode.CLOUDFLARE),
            isVpnGateProfile = true
        )

        assertTrue(prepared.contains("redirect-gateway def1 bypass-dhcp"))
        assertTrue(prepared.contains("dhcp-option DNS 1.1.1.1"))
        assertTrue(prepared.contains("data-ciphers AES-256-GCM:AES-128-GCM:CHACHA20-POLY1305:AES-128-CBC:AES-256-CBC"))
        assertTrue(prepared.contains("<auth-user-pass>\nvpn\nvpn\n</auth-user-pass>"))
        assertTrue(!prepared.contains("script-security"))
        assertTrue(!prepared.contains("update-resolv-conf"))
    }

    @Test
    fun `formatters output human readable bytes and duration`() {
        assertEquals("0 KB", formatBytes(0L))
        assertEquals("1.5 MB", formatBytes(1_572_864L))
        assertEquals("00:00:00", formatDurationHms(0L))
        assertEquals("01:02:05", formatDurationHms(3725L))
    }
}
