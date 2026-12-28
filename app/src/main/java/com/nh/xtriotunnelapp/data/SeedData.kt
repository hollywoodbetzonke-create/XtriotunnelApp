package com.nh.xtriotunnelapp.data

import com.nh.xtriotunnelapp.model.LogEntry
import com.nh.xtriotunnelapp.model.LogLevel
import com.nh.xtriotunnelapp.model.PayloadTweak
import com.nh.xtriotunnelapp.model.ServerProfile
import com.nh.xtriotunnelapp.model.SessionRecord
import com.nh.xtriotunnelapp.model.SplitAppRule
import com.nh.xtriotunnelapp.model.SplitMode
import com.nh.xtriotunnelapp.model.TunnelProtocol

object SeedData {

    fun defaultServers(nowMillis: Long = System.currentTimeMillis()): List<ServerProfile> = listOf(
        ServerProfile(
            id = "srv-sg-01",
            name = "Singapore Edge 01",
            regionCode = "SG",
            country = "Singapore",
            host = "sg1.xtriotunnel.local",
            port = 443,
            protocol = TunnelProtocol.WEBSOCKET,
            username = "xtrio-sg-user",
            sniHost = "edge.sg.xtriotunnel.local",
            wsPath = "/xtrio-ws",
            tlsVersion = "TLS 1.3",
            pingMs = 34,
            loadPercent = 28,
            isFavorite = true,
            notes = "Low-latency APAC WebSocket relay profile.",
            updatedAtMillis = nowMillis - 86_400_000L
        ),
        ServerProfile(
            id = "srv-de-01",
            name = "Frankfurt Core TLS",
            regionCode = "DE",
            country = "Germany",
            host = "de-fra.xtriotunnel.local",
            port = 443,
            protocol = TunnelProtocol.SSL_TLS,
            username = "xtrio-de-user",
            sniHost = "tls.de.xtriotunnel.local",
            wsPath = "/",
            tlsVersion = "TLS 1.3",
            pingMs = 68,
            loadPercent = 41,
            isFavorite = true,
            notes = "Balanced European TLS tunnel profile.",
            updatedAtMillis = nowMillis - 72_000_000L
        ),
        ServerProfile(
            id = "srv-us-01",
            name = "New York VLESS Hub",
            regionCode = "US",
            country = "United States",
            host = "us-nyc.xtriotunnel.local",
            port = 443,
            protocol = TunnelProtocol.VLESS,
            username = "3b7c8e90-1a2b-4c3d-9e8f-0123456789ab",
            sniHost = "cdn.us.xtriotunnel.local",
            wsPath = "/vless-stream",
            tlsVersion = "TLS 1.3",
            pingMs = 92,
            loadPercent = 54,
            isFavorite = false,
            notes = "East Coast VLESS over TLS template.",
            updatedAtMillis = nowMillis - 60_000_000L
        ),
        ServerProfile(
            id = "srv-jp-01",
            name = "Tokyo VMess Relay",
            regionCode = "JP",
            country = "Japan",
            host = "jp-tyo.xtriotunnel.local",
            port = 443,
            protocol = TunnelProtocol.VMESS,
            username = "7f129a31-45de-41c8-8a01-ff0099112233",
            sniHost = "ws.jp.xtriotunnel.local",
            wsPath = "/vmess-ws",
            tlsVersion = "TLS 1.2",
            pingMs = 59,
            loadPercent = 36,
            isFavorite = false,
            notes = "Clean WS transport tuned for mobile networks.",
            updatedAtMillis = nowMillis - 50_000_000L
        ),
        ServerProfile(
            id = "srv-nl-01",
            name = "Amsterdam Trojan X",
            regionCode = "NL",
            country = "Netherlands",
            host = "nl-ams.xtriotunnel.local",
            port = 443,
            protocol = TunnelProtocol.TROJAN,
            username = "xtrio-trojan-key",
            sniHost = "ams.xtriotunnel.local",
            wsPath = "/trj",
            tlsVersion = "TLS 1.3",
            pingMs = 74,
            loadPercent = 47,
            isFavorite = false,
            notes = "Stealth TLS fallback profile.",
            updatedAtMillis = nowMillis - 40_000_000L
        ),
        ServerProfile(
            id = "srv-uk-01",
            name = "London SSH Direct",
            regionCode = "GB",
            country = "United Kingdom",
            host = "uk-lon.xtriotunnel.local",
            port = 22,
            protocol = TunnelProtocol.SSH_DIRECT,
            username = "xtrio-uk",
            sniHost = "",
            wsPath = "/",
            tlsVersion = "SSH-2.0",
            pingMs = 83,
            loadPercent = 22,
            isFavorite = false,
            notes = "Minimal overhead SSH direct profile.",
            updatedAtMillis = nowMillis - 30_000_000L
        ),
        ServerProfile(
            id = "srv-za-01",
            name = "Cape Town SlowDNS",
            regionCode = "ZA",
            country = "South Africa",
            host = "ns1.za.xtriotunnel.local",
            port = 53,
            protocol = TunnelProtocol.SLOW_DNS,
            username = "xtrio-dns",
            sniHost = "dns.za.xtriotunnel.local",
            wsPath = "/",
            tlsVersion = "DNSTT",
            pingMs = 138,
            loadPercent = 19,
            isFavorite = false,
            notes = "Fallback UDP port 53 tunnel template.",
            updatedAtMillis = nowMillis - 20_000_000L
        )
    )

    fun defaultTweaks(nowMillis: Long = System.currentTimeMillis()): List<PayloadTweak> = listOf(
        PayloadTweak(
            id = "twk-ws-01",
            name = "HTTP WS Upgrade",
            protocol = TunnelProtocol.WEBSOCKET,
            networkTag = "Universal",
            payloadTemplate = "GET /xtrio-ws HTTP/1.1[crlf]Host: [host][crlf]Upgrade: websocket[crlf]Connection: Upgrade[crlf]User-Agent: [ua][crlf][crlf]",
            sniHost = "edge.sg.xtriotunnel.local",
            splitMode = SplitMode.NONE,
            keepAlive = true,
            isFavorite = true,
            description = "Clean WebSocket HTTP/1.1 upgrade handshake for TLS/WS edge endpoints.",
            updatedAtMillis = nowMillis - 80_000_000L
        ),
        PayloadTweak(
            id = "twk-split-01",
            name = "Front Inject Split",
            protocol = TunnelProtocol.WEBSOCKET,
            networkTag = "Mobile Data",
            payloadTemplate = "GET http://[host]/ HTTP/1.1[crlf]Host: [host][crlf]X-Online-Host: [host][crlf]Connection: Keep-Alive[crlf][crlf][split]CONNECT [host_port] [protocol][crlf][crlf]",
            sniHost = "cdn.edge-example.net",
            splitMode = SplitMode.NORMAL,
            keepAlive = true,
            isFavorite = true,
            description = "Splits initial HTTP header from CONNECT tunnel frame.",
            updatedAtMillis = nowMillis - 65_000_000L
        ),
        PayloadTweak(
            id = "twk-tls-01",
            name = "SSL / TLS SNI Direct",
            protocol = TunnelProtocol.SSL_TLS,
            networkTag = "Wi-Fi & LTE",
            payloadTemplate = "CONNECT [host_port] [protocol][crlf]Host: [host][crlf]Connection: Keep-Alive[crlf][crlf]",
            sniHost = "tls.de.xtriotunnel.local",
            splitMode = SplitMode.NONE,
            keepAlive = true,
            isFavorite = false,
            description = "Lightweight TLS SNI tunnel header with Keep-Alive.",
            updatedAtMillis = nowMillis - 45_000_000L
        ),
        PayloadTweak(
            id = "twk-vless-01",
            name = "VLESS Stream TLS",
            protocol = TunnelProtocol.VLESS,
            networkTag = "High Speed",
            payloadTemplate = "GET /vless-stream HTTP/1.1[crlf]Host: [host][crlf]Upgrade: websocket[crlf]Connection: Keep-Alive, Upgrade[crlf][crlf]",
            sniHost = "cdn.us.xtriotunnel.local",
            splitMode = SplitMode.NONE,
            keepAlive = true,
            isFavorite = false,
            description = "Standardized WS upgrade template tailored for VLESS edge relays.",
            updatedAtMillis = nowMillis - 35_000_000L
        ),
        PayloadTweak(
            id = "twk-ssh-01",
            name = "SSH Keep-Alive Direct",
            protocol = TunnelProtocol.SSH_DIRECT,
            networkTag = "Low Overhead",
            payloadTemplate = "CONNECT [host_port] [protocol][crlf]Connection: Keep-Alive[crlf][crlf]",
            sniHost = "",
            splitMode = SplitMode.INSTANT,
            keepAlive = true,
            isFavorite = false,
            description = "Direct SSH tunnel frame with instant split fallback.",
            updatedAtMillis = nowMillis - 25_000_000L
        ),
        PayloadTweak(
            id = "twk-dns-01",
            name = "SlowDNS Resolver",
            protocol = TunnelProtocol.SLOW_DNS,
            networkTag = "Fallback",
            payloadTemplate = "DNS-TUNNEL [host]:53[crlf]Mode: TXT-Poll[crlf]Keep-Alive: 30[crlf][crlf]",
            sniHost = "dns.za.xtriotunnel.local",
            splitMode = SplitMode.DELAY,
            keepAlive = false,
            isFavorite = false,
            description = "TXT record polling profile template for port 53 fallback.",
            updatedAtMillis = nowMillis - 15_000_000L
        )
    )

    fun defaultSplitApps(): List<SplitAppRule> = listOf(
        SplitAppRule("com.android.chrome", "Chrome Browser", false),
        SplitAppRule("com.google.android.youtube", "YouTube", false),
        SplitAppRule("com.whatsapp", "WhatsApp", true),
        SplitAppRule("org.telegram.messenger", "Telegram", false),
        SplitAppRule("com.android.vending", "Google Play Store", true),
        SplitAppRule("com.spotify.music", "Spotify", false)
    )

    fun defaultSessions(nowMillis: Long = System.currentTimeMillis()): List<SessionRecord> = listOf(
        SessionRecord(
            id = "ses-01",
            serverName = "Singapore Edge 01",
            regionCode = "SG",
            protocol = TunnelProtocol.WEBSOCKET,
            startedAtMillis = nowMillis - 7_200_000L,
            durationSeconds = 1_845L,
            bytesDown = 248_512_512L,
            bytesUp = 42_198_016L,
            peakDownMbps = 38.4
        ),
        SessionRecord(
            id = "ses-02",
            serverName = "Frankfurt Core TLS",
            regionCode = "DE",
            protocol = TunnelProtocol.SSL_TLS,
            startedAtMillis = nowMillis - 86_400_000L,
            durationSeconds = 960L,
            bytesDown = 112_742_891L,
            bytesUp = 18_350_080L,
            peakDownMbps = 29.1
        )
    )

    fun welcomeLogs(nowMillis: Long = System.currentTimeMillis()): List<LogEntry> = listOf(
        LogEntry(
            id = "log-init-1",
            timestampMillis = nowMillis - 5_000L,
            level = LogLevel.CORE,
            source = "ENGINE",
            message = "Xtriotunnel Local Engine ready (offline persistence active)."
        ),
        LogEntry(
            id = "log-init-2",
            timestampMillis = nowMillis - 4_000L,
            level = LogLevel.INFO,
            source = "STORE",
            message = "Loaded default server profiles and payload tweak library."
        ),
        LogEntry(
            id = "log-init-3",
            timestampMillis = nowMillis - 3_000L,
            level = LogLevel.DEBUG,
            source = "DNS",
            message = "Primary DNS resolver configured to 1.1.1.1 / 1.0.0.1."
        )
    )
}
