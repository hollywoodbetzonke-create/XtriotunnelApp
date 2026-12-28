package com.nh.xtriotunnelapp.data

import com.nh.xtriotunnelapp.model.AppSettings
import com.nh.xtriotunnelapp.model.BackupSnapshot
import com.nh.xtriotunnelapp.model.DiagnosticCheckResult
import com.nh.xtriotunnelapp.model.DiagnosticStatus
import com.nh.xtriotunnelapp.model.LogEntry
import com.nh.xtriotunnelapp.model.LogLevel
import com.nh.xtriotunnelapp.model.MtuEstimate
import com.nh.xtriotunnelapp.model.PayloadBuilderState
import com.nh.xtriotunnelapp.model.PayloadTweak
import com.nh.xtriotunnelapp.model.PayloadValidationResult
import com.nh.xtriotunnelapp.model.ProbeMode
import com.nh.xtriotunnelapp.model.RoutingRuleMode
import com.nh.xtriotunnelapp.model.ServerProfile
import com.nh.xtriotunnelapp.model.SessionRecord
import com.nh.xtriotunnelapp.model.SplitAppRule
import com.nh.xtriotunnelapp.model.SplitMode
import com.nh.xtriotunnelapp.model.TunnelProtocol
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.math.max
import kotlin.math.min

object TunnelJsonCodec {

    private val ipv4Regex = Regex(
        "^((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)$"
    )
    private val hostRegex = Regex("^[A-Za-z0-9][A-Za-z0-9.-]*[A-Za-z0-9]$")
    private val packageRegex = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+$")

    fun isValidIpv4(value: String): Boolean = ipv4Regex.matches(value.trim())

    fun isValidHost(value: String): Boolean {
        val clean = value.trim()
        return clean.isNotEmpty() && (isValidIpv4(clean) || hostRegex.matches(clean) || clean == "localhost")
    }

    fun isValidPackageName(value: String): Boolean = packageRegex.matches(value.trim())

    fun serverToJson(server: ServerProfile): JSONObject {
        return JSONObject().apply {
            put("id", server.id)
            put("name", server.name)
            put("regionCode", server.regionCode)
            put("country", server.country)
            put("host", server.host)
            put("port", server.port)
            put("protocol", server.protocol.name)
            put("username", server.username)
            put("sniHost", server.sniHost)
            put("wsPath", server.wsPath)
            put("tlsVersion", server.tlsVersion)
            put("pingMs", server.pingMs)
            put("loadPercent", server.loadPercent)
            put("isFavorite", server.isFavorite)
            put("notes", server.notes)
            put("updatedAtMillis", server.updatedAtMillis)
        }
    }

    fun serverFromJson(obj: JSONObject): ServerProfile? {
        val name = obj.optString("name", "").trim()
        val host = obj.optString("host", "").trim()
        if (name.isEmpty() || host.isEmpty()) return null
        val protocol = TunnelProtocol.fromName(obj.optString("protocol", TunnelProtocol.WEBSOCKET.name))
        val rawPort = obj.optInt("port", protocol.defaultPort)
        val safePort = rawPort.coerceIn(1, 65535)
        val region = obj.optString("regionCode", "XX").uppercase().take(3).ifEmpty { "XX" }
        return ServerProfile(
            id = obj.optString("id", "").ifBlank { "srv-${UUID.randomUUID().toString().take(8)}" },
            name = name,
            regionCode = region,
            country = obj.optString("country", "Global"),
            host = host,
            port = safePort,
            protocol = protocol,
            username = obj.optString("username", ""),
            sniHost = obj.optString("sniHost", ""),
            wsPath = obj.optString("wsPath", "/").ifBlank { "/" },
            tlsVersion = obj.optString("tlsVersion", "TLS 1.3").ifBlank { "TLS 1.3" },
            pingMs = obj.optInt("pingMs", 85).coerceIn(5, 999),
            loadPercent = obj.optInt("loadPercent", 30).coerceIn(1, 100),
            isFavorite = obj.optBoolean("isFavorite", false),
            notes = obj.optString("notes", ""),
            updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
        )
    }

    fun encodeServers(servers: List<ServerProfile>): String {
        val array = JSONArray()
        servers.forEach { array.put(serverToJson(it)) }
        return array.toString()
    }

    fun decodeServers(raw: String): List<ServerProfile> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val trimmed = raw.trim()
            if (trimmed.startsWith("[")) {
                val array = JSONArray(trimmed)
                buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        serverFromJson(obj)?.let { add(it) }
                    }
                }
            } else {
                val single = JSONObject(trimmed)
                if (single.has("servers")) {
                    val array = single.optJSONArray("servers") ?: JSONArray()
                    buildList {
                        for (i in 0 until array.length()) {
                            val obj = array.optJSONObject(i) ?: continue
                            serverFromJson(obj)?.let { add(it) }
                        }
                    }
                } else {
                    listOfNotNull(serverFromJson(single))
                }
            }
        }.getOrDefault(emptyList())
    }

    fun tweakToJson(tweak: PayloadTweak): JSONObject {
        return JSONObject().apply {
            put("id", tweak.id)
            put("name", tweak.name)
            put("protocol", tweak.protocol.name)
            put("networkTag", tweak.networkTag)
            put("payloadTemplate", tweak.payloadTemplate)
            put("sniHost", tweak.sniHost)
            put("splitMode", tweak.splitMode.name)
            put("keepAlive", tweak.keepAlive)
            put("isFavorite", tweak.isFavorite)
            put("description", tweak.description)
            put("updatedAtMillis", tweak.updatedAtMillis)
        }
    }

    fun tweakFromJson(obj: JSONObject): PayloadTweak? {
        val name = obj.optString("name", "").trim()
        val payload = obj.optString("payloadTemplate", "").trim()
        if (name.isEmpty() || payload.isEmpty()) return null
        return PayloadTweak(
            id = obj.optString("id", "").ifBlank { "twk-${UUID.randomUUID().toString().take(8)}" },
            name = name,
            protocol = TunnelProtocol.fromName(obj.optString("protocol", TunnelProtocol.WEBSOCKET.name)),
            networkTag = obj.optString("networkTag", "Custom").ifBlank { "Custom" },
            payloadTemplate = payload,
            sniHost = obj.optString("sniHost", ""),
            splitMode = SplitMode.fromName(obj.optString("splitMode", SplitMode.NONE.name)),
            keepAlive = obj.optBoolean("keepAlive", true),
            isFavorite = obj.optBoolean("isFavorite", false),
            description = obj.optString("description", ""),
            updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
        )
    }

    fun encodeTweaks(tweaks: List<PayloadTweak>): String {
        val array = JSONArray()
        tweaks.forEach { array.put(tweakToJson(it)) }
        return array.toString()
    }

    fun decodeTweaks(raw: String): List<PayloadTweak> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    tweakFromJson(obj)?.let { add(it) }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun settingsToJson(settings: AppSettings): JSONObject {
        return JSONObject().apply {
            put("darkMode", settings.darkMode)
            put("compactLogs", settings.compactLogs)
            put("showLatencyBars", settings.showLatencyBars)
            put("autoReconnect", settings.autoReconnect)
            put("payloadInjectionEnabled", settings.payloadInjectionEnabled)
            put("sniOverrideEnabled", settings.sniOverrideEnabled)
            put("dnsGuardEnabled", settings.dnsGuardEnabled)
            put("udpForwarding", settings.udpForwarding)
            put("ipv6Enabled", settings.ipv6Enabled)
            put("bypassLan", settings.bypassLan)
            put("keepAliveSeconds", settings.keepAliveSeconds)
            put("timeoutSeconds", settings.timeoutSeconds)
            put("mtuSize", settings.mtuSize)
            put("primaryDns", settings.primaryDns)
            put("secondaryDns", settings.secondaryDns)
            put("routingRuleMode", settings.routingRuleMode.name)
            put("probeMode", settings.probeMode.name)
        }
    }

    fun settingsFromJson(obj: JSONObject): AppSettings {
        val primary = obj.optString("primaryDns", "1.1.1.1").ifBlank { "1.1.1.1" }
        val secondary = obj.optString("secondaryDns", "1.0.0.1").ifBlank { "1.0.0.1" }
        return AppSettings(
            darkMode = obj.optBoolean("darkMode", false),
            compactLogs = obj.optBoolean("compactLogs", false),
            showLatencyBars = obj.optBoolean("showLatencyBars", true),
            autoReconnect = obj.optBoolean("autoReconnect", true),
            payloadInjectionEnabled = obj.optBoolean("payloadInjectionEnabled", true),
            sniOverrideEnabled = obj.optBoolean("sniOverrideEnabled", true),
            dnsGuardEnabled = obj.optBoolean("dnsGuardEnabled", true),
            udpForwarding = obj.optBoolean("udpForwarding", true),
            ipv6Enabled = obj.optBoolean("ipv6Enabled", false),
            bypassLan = obj.optBoolean("bypassLan", true),
            keepAliveSeconds = obj.optInt("keepAliveSeconds", 45).coerceIn(15, 120),
            timeoutSeconds = obj.optInt("timeoutSeconds", 15).coerceIn(5, 60),
            mtuSize = obj.optInt("mtuSize", 1420).coerceIn(1280, 1500),
            primaryDns = primary,
            secondaryDns = secondary,
            routingRuleMode = RoutingRuleMode.fromName(
                obj.optString("routingRuleMode", RoutingRuleMode.BYPASS_SELECTED.name)
            ),
            probeMode = ProbeMode.fromName(
                obj.optString("probeMode", ProbeMode.LOCAL_SIMULATOR.name)
            )
        )
    }

    fun encodeSessions(sessions: List<SessionRecord>): String {
        val array = JSONArray()
        sessions.forEach { session ->
            array.put(
                JSONObject().apply {
                    put("id", session.id)
                    put("serverName", session.serverName)
                    put("regionCode", session.regionCode)
                    put("protocol", session.protocol.name)
                    put("startedAtMillis", session.startedAtMillis)
                    put("durationSeconds", session.durationSeconds)
                    put("bytesDown", session.bytesDown)
                    put("bytesUp", session.bytesUp)
                    put("peakDownMbps", session.peakDownMbps)
                }
            )
        }
        return array.toString()
    }

    fun decodeSessions(raw: String): List<SessionRecord> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    add(
                        SessionRecord(
                            id = obj.optString("id", "ses-${i}"),
                            serverName = obj.optString("serverName", "Unknown Server"),
                            regionCode = obj.optString("regionCode", "XX"),
                            protocol = TunnelProtocol.fromName(
                                obj.optString("protocol", TunnelProtocol.WEBSOCKET.name)
                            ),
                            startedAtMillis = obj.optLong("startedAtMillis", 0L),
                            durationSeconds = obj.optLong("durationSeconds", 0L),
                            bytesDown = obj.optLong("bytesDown", 0L),
                            bytesUp = obj.optLong("bytesUp", 0L),
                            peakDownMbps = obj.optDouble("peakDownMbps", 0.0)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeSplitApps(rules: List<SplitAppRule>): String {
        val array = JSONArray()
        rules.forEach { rule ->
            array.put(
                JSONObject().apply {
                    put("packageName", rule.packageName)
                    put("label", rule.label)
                    put("enabled", rule.enabled)
                }
            )
        }
        return array.toString()
    }

    fun decodeSplitApps(raw: String): List<SplitAppRule> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val pkg = obj.optString("packageName", "").trim()
                    if (pkg.isEmpty()) continue
                    add(
                        SplitAppRule(
                            packageName = pkg,
                            label = obj.optString("label", pkg).ifBlank { pkg },
                            enabled = obj.optBoolean("enabled", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeLogs(logs: List<LogEntry>): String {
        val array = JSONArray()
        logs.takeLast(200).forEach { entry ->
            array.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("timestampMillis", entry.timestampMillis)
                    put("level", entry.level.name)
                    put("source", entry.source)
                    put("message", entry.message)
                }
            )
        }
        return array.toString()
    }

    fun decodeLogs(raw: String): List<LogEntry> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val msg = obj.optString("message", "")
                    if (msg.isEmpty()) continue
                    add(
                        LogEntry(
                            id = obj.optString("id", "log-$i"),
                            timestampMillis = obj.optLong("timestampMillis", 0L),
                            level = LogLevel.fromName(obj.optString("level", LogLevel.INFO.name)),
                            source = obj.optString("source", "CORE"),
                            message = msg
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun exportBackupJson(snapshot: BackupSnapshot): String {
        val root = JSONObject().apply {
            put("app", "Xtriotunnel App")
            put("schemaVersion", 1)
            put("exportedAtMillis", System.currentTimeMillis())
            put("activeServerId", snapshot.activeServerId)
            put("activeTweakId", snapshot.activeTweakId)
            put("settings", settingsToJson(snapshot.settings))
            val serversArray = JSONArray()
            snapshot.servers.forEach { serversArray.put(serverToJson(it)) }
            put("servers", serversArray)
            val tweaksArray = JSONArray()
            snapshot.tweaks.forEach { tweaksArray.put(tweakToJson(it)) }
            put("tweaks", tweaksArray)
            val appsArray = JSONArray()
            snapshot.splitApps.forEach { rule ->
                appsArray.put(
                    JSONObject().apply {
                        put("packageName", rule.packageName)
                        put("label", rule.label)
                        put("enabled", rule.enabled)
                    }
                )
            }
            put("splitApps", appsArray)
        }
        return root.toString(2)
    }

    fun parseBackupJson(raw: String): Result<BackupSnapshot> {
        return runCatching {
            val root = JSONObject(raw.trim())
            val serversArray = root.optJSONArray("servers") ?: JSONArray()
            val servers = buildList {
                for (i in 0 until serversArray.length()) {
                    val obj = serversArray.optJSONObject(i) ?: continue
                    serverFromJson(obj)?.let { add(it) }
                }
            }
            val tweaksArray = root.optJSONArray("tweaks") ?: JSONArray()
            val tweaks = buildList {
                for (i in 0 until tweaksArray.length()) {
                    val obj = tweaksArray.optJSONObject(i) ?: continue
                    tweakFromJson(obj)?.let { add(it) }
                }
            }
            val appsArray = root.optJSONArray("splitApps") ?: JSONArray()
            val splitApps = buildList {
                for (i in 0 until appsArray.length()) {
                    val obj = appsArray.optJSONObject(i) ?: continue
                    val pkg = obj.optString("packageName", "").trim()
                    if (pkg.isNotEmpty()) {
                        add(
                            SplitAppRule(
                                packageName = pkg,
                                label = obj.optString("label", pkg).ifBlank { pkg },
                                enabled = obj.optBoolean("enabled", false)
                            )
                        )
                    }
                }
            }
            val settingsObj = root.optJSONObject("settings")
            val settings = if (settingsObj != null) settingsFromJson(settingsObj) else AppSettings()
            if (servers.isEmpty() && tweaks.isEmpty()) {
                throw IllegalArgumentException("Backup JSON must include at least one server or tweak.")
            }
            BackupSnapshot(
                servers = servers,
                tweaks = tweaks,
                settings = settings,
                splitApps = splitApps,
                activeServerId = root.optString("activeServerId", servers.firstOrNull()?.id.orEmpty()),
                activeTweakId = root.optString("activeTweakId", tweaks.firstOrNull()?.id.orEmpty())
            )
        }
    }

    fun buildPayloadTemplate(state: PayloadBuilderState): String {
        val cleanHost = state.bugHost.trim().ifEmpty { "[host]" }
        val cleanPath = state.path.trim().let {
            when {
                it.isEmpty() -> "/"
                it.startsWith("/") -> it
                else -> "/$it"
            }
        }
        val sb = StringBuilder()
        if (state.dualConnect) {
            sb.append("CONNECT [host_port] [protocol][crlf][crlf]")
        }
        if (state.splitMode != SplitMode.NONE) {
            sb.append("GET http://").append(cleanHost).append("/ HTTP/1.1[crlf]")
            sb.append("Host: ").append(cleanHost).append("[crlf]")
            sb.append("[crlf]")
            sb.append(state.splitMode.token)
        }
        val target = if (state.method == "CONNECT") "[host_port]" else cleanPath
        sb.append(state.method).append(" ").append(target).append(" HTTP/1.1[crlf]")
        sb.append("Host: ").append(cleanHost).append("[crlf]")
        if (state.onlineHost) {
            sb.append("X-Online-Host: ").append(cleanHost).append("[crlf]")
        }
        if (state.forwardHost) {
            sb.append("X-Forward-Host: ").append(cleanHost).append("[crlf]")
        }
        if (state.reverseProxy) {
            sb.append("X-Forwarded-For: 127.0.0.1[crlf]")
        }
        if (state.webSocketUpgrade && state.method != "CONNECT") {
            sb.append("Upgrade: websocket[crlf]")
            sb.append(if (state.keepAlive) "Connection: Keep-Alive, Upgrade[crlf]" else "Connection: Upgrade[crlf]")
        } else if (state.keepAlive) {
            sb.append("Connection: Keep-Alive[crlf]")
        }
        if (state.userAgent) {
            sb.append("User-Agent: [ua][crlf]")
        }
        val extras = state.customHeaders.trim()
        if (extras.isNotEmpty()) {
            extras.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEach { line ->
                sb.append(line)
                if (!line.endsWith("[crlf]")) {
                    sb.append("[crlf]")
                }
            }
        }
        sb.append("[crlf]")
        return sb.toString()
    }

    fun validatePayload(template: String): PayloadValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val trimmed = template.trim()
        if (trimmed.isEmpty()) {
            errors.add("Payload template cannot be empty.")
            return PayloadValidationResult(false, errors, warnings)
        }
        val openBrackets = trimmed.count { it == '[' }
        val closeBrackets = trimmed.count { it == ']' }
        if (openBrackets != closeBrackets) {
            errors.add("Unbalanced placeholder brackets detected ($openBrackets '[' vs $closeBrackets ']').")
        }
        if (!trimmed.contains("[crlf]") && !trimmed.contains("[lf]")) {
            warnings.add("No [crlf] or [lf] line terminators found.")
        }
        if (!trimmed.endsWith("[crlf][crlf]") && !trimmed.endsWith("[lf][lf]")) {
            warnings.add("HTTP payloads normally end with [crlf][crlf] to terminate headers.")
        }
        val upper = trimmed.uppercase()
        val hasMethod = listOf("GET ", "POST ", "CONNECT ", "HEAD ", "PUT ", "OPTIONS ", "DNS-TUNNEL ")
            .any { upper.contains(it) }
        if (!hasMethod) {
            warnings.add("No standard request verb (GET, CONNECT, POST, etc.) detected.")
        }
        if (!upper.contains("HOST:") && !upper.contains("DNS-TUNNEL")) {
            warnings.add("Missing Host: header — some relays may reject the request.")
        }
        val badTokens = Regex("\\[([a-zA-Z0-9_]+)\\]").findAll(trimmed)
            .map { it.groupValues[1].lowercase() }
            .filter {
                it !in setOf(
                    "crlf", "cr", "lf", "host", "host_port", "port", "protocol",
                    "split", "instant_split", "delay_split", "ua", "raw"
                )
            }
            .distinct()
            .toList()
        if (badTokens.isNotEmpty()) {
            warnings.add("Custom/unknown tokens: ${badTokens.joinToString(", ") { "[$it]" }}")
        }
        return PayloadValidationResult(errors.isEmpty(), errors, warnings)
    }

    fun buildConfigUri(server: ServerProfile): String {
        val scheme = when (server.protocol) {
            TunnelProtocol.SSH_DIRECT -> "xtrio-ssh"
            TunnelProtocol.SSL_TLS -> "xtrio-tls"
            TunnelProtocol.WEBSOCKET -> "xtrio-ws"
            TunnelProtocol.VLESS -> "xtrio-vless"
            TunnelProtocol.VMESS -> "xtrio-vmess"
            TunnelProtocol.SLOW_DNS -> "xtrio-dns"
            TunnelProtocol.TROJAN -> "xtrio-trojan"
        }
        val encodedSni = server.sniHost.trim().ifEmpty { server.host }
        return "$scheme://${server.username}@${server.host}:${server.port}?sni=$encodedSni&path=${server.wsPath}&tls=${server.tlsVersion}#${server.regionCode}-${server.name.replace(" ", "_")}"
    }

    fun evaluateDiagnostics(
        server: ServerProfile?,
        tweak: PayloadTweak?,
        settings: AppSettings
    ): List<DiagnosticCheckResult> {
        val results = mutableListOf<DiagnosticCheckResult>()
        if (server == null) {
            results.add(
                DiagnosticCheckResult(
                    id = "diag-server",
                    title = "Active Server Profile",
                    detail = "No server selected. Pick or add a server profile.",
                    status = DiagnosticStatus.FAIL
                )
            )
        } else {
            val hostOk = isValidHost(server.host)
            results.add(
                DiagnosticCheckResult(
                    id = "diag-host",
                    title = "Server Endpoint Syntax",
                    detail = if (hostOk) {
                        "${server.host}:${server.port} (${server.protocol.shortCode}) is valid."
                    } else {
                        "Host '${server.host}' contains invalid hostname characters."
                    },
                    status = if (hostOk) DiagnosticStatus.PASS else DiagnosticStatus.FAIL
                )
            )
            val portStatus = when {
                server.port in 1..65535 && server.port == server.protocol.defaultPort -> DiagnosticStatus.PASS
                server.port in 1..65535 -> DiagnosticStatus.WARN
                else -> DiagnosticStatus.FAIL
            }
            results.add(
                DiagnosticCheckResult(
                    id = "diag-port",
                    title = "Port Alignment Check",
                    detail = when (portStatus) {
                        DiagnosticStatus.PASS -> "Port ${server.port} matches ${server.protocol.displayName} standard port."
                        DiagnosticStatus.WARN -> "Custom port ${server.port} (standard is ${server.protocol.defaultPort}). Ensure relay allows it."
                        DiagnosticStatus.FAIL -> "Port ${server.port} is out of valid range (1-65535)."
                    },
                    status = portStatus
                )
            )
            val sniNeeded = server.protocol.requiresSni
            val sniValue = tweak?.sniHost?.takeIf { settings.sniOverrideEnabled && it.isNotBlank() } ?: server.sniHost
            results.add(
                DiagnosticCheckResult(
                    id = "diag-sni",
                    title = "SNI / TLS Hostname",
                    detail = when {
                        !sniNeeded -> "Protocol ${server.protocol.shortCode} does not require SNI."
                        sniValue.isNotBlank() && isValidHost(sniValue) -> "Active SNI '$sniValue' looks properly formatted."
                        sniValue.isBlank() -> "No SNI set; handshake may fall back to raw host."
                        else -> "SNI '$sniValue' has unexpected formatting."
                    },
                    status = when {
                        !sniNeeded -> DiagnosticStatus.PASS
                        sniValue.isNotBlank() && isValidHost(sniValue) -> DiagnosticStatus.PASS
                        else -> DiagnosticStatus.WARN
                    }
                )
            )
        }

        if (settings.payloadInjectionEnabled) {
            if (tweak == null) {
                results.add(
                    DiagnosticCheckResult(
                        id = "diag-payload",
                        title = "Payload Template",
                        detail = "Payload injection is ON, but no tweak is active.",
                        status = DiagnosticStatus.WARN
                    )
                )
            } else {
                val validation = validatePayload(tweak.payloadTemplate)
                val status = when {
                    !validation.isValid -> DiagnosticStatus.FAIL
                    validation.warnings.isNotEmpty() -> DiagnosticStatus.WARN
                    else -> DiagnosticStatus.PASS
                }
                val message = when {
                    !validation.isValid -> validation.errors.first()
                    validation.warnings.isNotEmpty() -> validation.warnings.first()
                    else -> "'${tweak.name}' passed header and terminator validation."
                }
                results.add(
                    DiagnosticCheckResult(
                        id = "diag-payload",
                        title = "Payload Syntax Check",
                        detail = message,
                        status = status
                    )
                )
            }
        } else {
            results.add(
                DiagnosticCheckResult(
                    id = "diag-payload",
                    title = "Payload Injection",
                    detail = "Bypassed (direct connection profile mode).",
                    status = DiagnosticStatus.PASS
                )
            )
        }

        val dnsOk = isValidIpv4(settings.primaryDns) && isValidIpv4(settings.secondaryDns)
        results.add(
            DiagnosticCheckResult(
                id = "diag-dns",
                title = "DNS Resolver Integrity",
                detail = if (dnsOk) {
                    "Resolvers ${settings.primaryDns} / ${settings.secondaryDns} are valid IPv4 addresses."
                } else {
                    "Check DNS settings: expected valid IPv4 format."
                },
                status = if (dnsOk) DiagnosticStatus.PASS else DiagnosticStatus.FAIL
            )
        )

        val mtuStatus = if (settings.mtuSize in 1280..1500) DiagnosticStatus.PASS else DiagnosticStatus.WARN
        results.add(
            DiagnosticCheckResult(
                id = "diag-mtu",
                title = "MTU Frame Size",
                detail = "Configured MTU is ${settings.mtuSize} bytes (${if (settings.mtuSize <= 1420) "safe for tunneled overhead" else "watch for mobile fragmentation"}).",
                status = mtuStatus
            )
        )

        return results
    }

    fun calculateMtuEstimate(
        dataCapGb: Double,
        targetSpeedMbps: Double,
        overheadPercent: Double,
        protocol: TunnelProtocol
    ): MtuEstimate {
        val baseMtu = when (protocol) {
            TunnelProtocol.SLOW_DNS -> 1280
            TunnelProtocol.SSH_DIRECT -> 1440
            TunnelProtocol.WEBSOCKET, TunnelProtocol.VMESS, TunnelProtocol.VLESS -> 1400
            TunnelProtocol.SSL_TLS, TunnelProtocol.TROJAN -> 1420
        }
        val safeOverhead = overheadPercent.coerceIn(2.0, 40.0)
        val headerLoss = if (safeOverhead > 18.0) 80 else if (safeOverhead > 10.0) 40 else 0
        val recommended = max(1280, min(1500, baseMtu - headerLoss))
        val ipHeaderBytes = 40.0
        val efficiency = ((recommended - ipHeaderBytes) / recommended.toDouble()) * 100.0 * (1.0 - (safeOverhead / 100.0) * 0.25)
        val safeSpeed = max(0.5, targetSpeedMbps)
        val effectiveMbps = safeSpeed * (1.0 - safeOverhead / 100.0)
        val totalMegabits = max(0.0, dataCapGb) * 8_000.0
        val hours = if (effectiveMbps > 0.0) totalMegabits / (effectiveMbps * 3_600.0) else 0.0
        return MtuEstimate(
            recommendedMtu = recommended,
            payloadEfficiencyPercent = efficiency.coerceIn(50.0, 99.0),
            estimatedHours = hours,
            effectiveThroughputMbps = effectiveMbps.coerceAtLeast(0.1)
        )
    }
}
