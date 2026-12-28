package com.nh.xtriotunnelapp.model

enum class TunnelProtocol(
    val displayName: String,
    val shortCode: String,
    val defaultPort: Int,
    val requiresSni: Boolean
) {
    SSH_DIRECT("SSH Direct", "SSH", 22, false),
    SSL_TLS("SSL / TLS", "TLS", 443, true),
    WEBSOCKET("WebSocket", "WS", 80, true),
    VLESS("VLESS TLS", "VLESS", 443, true),
    VMESS("VMess WS", "VMESS", 443, true),
    SLOW_DNS("SlowDNS", "DNS", 53, false),
    TROJAN("Trojan", "TRJ", 443, true);

    companion object {
        fun fromName(raw: String): TunnelProtocol {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: WEBSOCKET
        }
    }
}

enum class ConnectionState(val label: String, val isActive: Boolean) {
    DISCONNECTED("Disconnected", false),
    CONNECTING("Connecting", true),
    HANDSHAKING("Handshaking", true),
    CONNECTED("Connected", true),
    RECONNECTING("Reconnecting", true)
}

enum class LogLevel(val tag: String) {
    INFO("INFO"),
    DEBUG("DEBUG"),
    WARN("WARN"),
    ERROR("ERROR"),
    CORE("CORE");

    companion object {
        fun fromName(raw: String): LogLevel {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: INFO
        }
    }
}

enum class SplitMode(val label: String, val token: String) {
    NONE("None", ""),
    NORMAL("Normal Split", "[split]"),
    INSTANT("Instant Split", "[instant_split]"),
    DELAY("Delay Split", "[delay_split]");

    companion object {
        fun fromName(raw: String): SplitMode {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
        }
    }
}

enum class DnsPreset(val label: String, val primary: String, val secondary: String) {
    CLOUDFLARE("Cloudflare", "1.1.1.1", "1.0.0.1"),
    GOOGLE("Google DNS", "8.8.8.8", "8.8.4.4"),
    QUAD9("Quad9", "9.9.9.9", "149.112.112.112"),
    ADGUARD("AdGuard", "94.140.14.14", "94.140.15.15"),
    CUSTOM("Custom", "1.1.1.1", "8.8.8.8")
}

enum class RoutingRuleMode(val label: String) {
    ALLOW_ALL("Tunnel All Apps"),
    BYPASS_SELECTED("Bypass Selected"),
    ONLY_SELECTED("Only Selected");

    companion object {
        fun fromName(raw: String): RoutingRuleMode {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BYPASS_SELECTED
        }
    }
}

enum class ServerSortOption(val label: String) {
    PING("Lowest Ping"),
    NAME("Name A-Z"),
    LOAD("Lowest Load"),
    FAVORITES("Favorites")
}

enum class ProbeMode(val label: String, val description: String) {
    LOCAL_SIMULATOR(
        "Local Simulator",
        "100% offline engine with realistic latency & telemetry simulation."
    ),
    HYBRID_TCP_PROBE(
        "Hybrid TCP Probe",
        "Attempts a non-blocking TCP socket ping when online; falls back locally offline."
    );

    companion object {
        fun fromName(raw: String): ProbeMode {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LOCAL_SIMULATOR
        }
    }
}

enum class DiagnosticStatus(val label: String) {
    PASS("PASS"),
    WARN("WARN"),
    FAIL("FAIL")
}

data class ServerProfile(
    val id: String,
    val name: String,
    val regionCode: String,
    val country: String,
    val host: String,
    val port: Int,
    val protocol: TunnelProtocol,
    val username: String,
    val sniHost: String,
    val wsPath: String,
    val tlsVersion: String,
    val pingMs: Int,
    val loadPercent: Int,
    val isFavorite: Boolean,
    val notes: String,
    val updatedAtMillis: Long
)

data class PayloadTweak(
    val id: String,
    val name: String,
    val protocol: TunnelProtocol,
    val networkTag: String,
    val payloadTemplate: String,
    val sniHost: String,
    val splitMode: SplitMode,
    val keepAlive: Boolean,
    val isFavorite: Boolean,
    val description: String,
    val updatedAtMillis: Long
)

data class PayloadBuilderState(
    val method: String = "GET",
    val bugHost: String = "cdn.edge-example.net",
    val path: String = "/xtrio-ws",
    val splitMode: SplitMode = SplitMode.NORMAL,
    val keepAlive: Boolean = true,
    val onlineHost: Boolean = true,
    val forwardHost: Boolean = false,
    val reverseProxy: Boolean = false,
    val dualConnect: Boolean = false,
    val userAgent: Boolean = true,
    val webSocketUpgrade: Boolean = true,
    val customHeaders: String = ""
)

data class PayloadValidationResult(
    val isValid: Boolean,
    val errors: List<String>,
    val warnings: List<String>
)

data class LogEntry(
    val id: String,
    val timestampMillis: Long,
    val level: LogLevel,
    val source: String,
    val message: String
)

data class SessionRecord(
    val id: String,
    val serverName: String,
    val regionCode: String,
    val protocol: TunnelProtocol,
    val startedAtMillis: Long,
    val durationSeconds: Long,
    val bytesDown: Long,
    val bytesUp: Long,
    val peakDownMbps: Double
)

data class TrafficSample(
    val downMbps: Float,
    val upMbps: Float
)

data class SplitAppRule(
    val packageName: String,
    val label: String,
    val enabled: Boolean
)

data class AppSettings(
    val darkMode: Boolean = false,
    val compactLogs: Boolean = false,
    val showLatencyBars: Boolean = true,
    val autoReconnect: Boolean = true,
    val payloadInjectionEnabled: Boolean = true,
    val sniOverrideEnabled: Boolean = true,
    val dnsGuardEnabled: Boolean = true,
    val udpForwarding: Boolean = true,
    val ipv6Enabled: Boolean = false,
    val bypassLan: Boolean = true,
    val keepAliveSeconds: Int = 45,
    val timeoutSeconds: Int = 15,
    val mtuSize: Int = 1420,
    val primaryDns: String = "1.1.1.1",
    val secondaryDns: String = "1.0.0.1",
    val routingRuleMode: RoutingRuleMode = RoutingRuleMode.BYPASS_SELECTED,
    val probeMode: ProbeMode = ProbeMode.LOCAL_SIMULATOR
)

data class DiagnosticCheckResult(
    val id: String,
    val title: String,
    val detail: String,
    val status: DiagnosticStatus
)

data class MtuEstimate(
    val recommendedMtu: Int,
    val payloadEfficiencyPercent: Double,
    val estimatedHours: Double,
    val effectiveThroughputMbps: Double
)

data class BackupSnapshot(
    val servers: List<ServerProfile>,
    val tweaks: List<PayloadTweak>,
    val settings: AppSettings,
    val splitApps: List<SplitAppRule>,
    val activeServerId: String,
    val activeTweakId: String
)
