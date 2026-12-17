package com.example

import android.util.Base64
import com.example.data.remote.VpnGateClient
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class VpnGateParserRobolectricTest {

    @Test
    fun `vpngate csv parser decodes valid openvpn relay row`() {
        val rawOvpn = "client\ndev tun\nproto udp\nremote 192.0.2.10 1195\n<ca>\nCERT\n</ca>"
        val b64 = Base64.encodeToString(rawOvpn.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        val csv = """
            *vpn_servers
            #HostName,IP,Score,Ping,Speed,CountryLong,CountryShort,NumVpnSessions,Uptime,TotalUsers,TotalTraffic,LogType,Operator,Message,OpenVPN_ConfigData_Base64
            vpn123,192.0.2.10,900000,18,54000000,Japan,JP,42,100000,500,1000000,2weeks,UnivLab,,$b64
            *
        """.trimIndent()

        val client = VpnGateClient()
        val parsed = client.parseCsv(csv)
        assertEquals(1, parsed.size)
        assertEquals("Japan", parsed[0].countryLong)
        assertEquals("JP", parsed[0].countryShort)
        assertEquals("192.0.2.10", parsed[0].ip)
        assertEquals(1195, parsed[0].port)
        assertEquals("UDP", parsed[0].protocol)
    }

    @Test
    fun `vpngate parser and groupByCountry preserve every country and pick best relay`() {
        val rawOvpn1 = "client\ndev tun\nproto tcp\nremote 198.51.100.10 443\n<ca>\nCERT\n</ca>"
        val rawOvpn2 = "client\ndev tun\nproto tcp\nremote 198.51.100.20 443\n<ca>\nCERT\n</ca>"
        val rawOvpn3 = "client\ndev tun\nproto udp\nremote 203.0.113.30 1194\n<ca>\nCERT\n</ca>"
        val b641 = Base64.encodeToString(rawOvpn1.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        val b642 = Base64.encodeToString(rawOvpn2.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        val b643 = Base64.encodeToString(rawOvpn3.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

        val csv = """
            *vpn_servers
            #HostName,IP,Score,Ping,Speed,CountryLong,CountryShort,NumVpnSessions,Uptime,TotalUsers,TotalTraffic,LogType,Operator,Message,OpenVPN_ConfigData_Base64
            vpn-us-slow,198.51.100.10,500000,95,20000000,United States,US,10,100000,500,1000000,2weeks,Op1,,$b641
            vpn-us-fast,198.51.100.20,900000,25,80000000,United States,US,20,100000,500,1000000,2weeks,Op2,,$b642
            vpn-in,203.0.113.30,700000,40,45000000,India,IN,15,100000,500,1000000,2weeks,Op3,,$b643
            *
        """.trimIndent()

        val parsed = VpnGateClient().parseCsv(csv)
        val groups = VpnGateClient.groupByCountry(parsed)
        assertEquals(2, groups.size)
        assertEquals("US", groups[0].countryShort)
        assertEquals(2, groups[0].serverCount)
        assertEquals("198.51.100.20", groups[0].bestServer.ip)
        assertEquals("IN", groups[1].countryShort)
    }
}
