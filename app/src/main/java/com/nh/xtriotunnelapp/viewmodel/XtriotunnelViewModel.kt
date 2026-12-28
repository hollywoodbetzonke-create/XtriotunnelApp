package com.nh.xtriotunnelapp.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nh.xtriotunnelapp.data.SeedData
import com.nh.xtriotunnelapp.data.TunnelJsonCodec
import com.nh.xtriotunnelapp.data.TunnelPreferencesRepository
import com.nh.xtriotunnelapp.model.AppSettings
import com.nh.xtriotunnelapp.model.BackupSnapshot
import com.nh.xtriotunnelapp.model.ConnectionState
import com.nh.xtriotunnelapp.model.LogEntry
import com.nh.xtriotunnelapp.model.LogLevel
import com.nh.xtriotunnelapp.model.PayloadBuilderState
import com.nh.xtriotunnelapp.model.PayloadTweak
import com.nh.xtriotunnelapp.model.ProbeMode
import com.nh.xtriotunnelapp.model.ServerProfile
import com.nh.xtriotunnelapp.model.SessionRecord
import com.nh.xtriotunnelapp.model.SplitAppRule
import com.nh.xtriotunnelapp.model.TrafficSample
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.random.Random

class XtriotunnelViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = TunnelPreferencesRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(TunnelUiState())
    val uiState: StateFlow<TunnelUiState> = _uiState.asStateFlow()

    private var connectionJob: Job? = null
    private var telemetryJob: Job? = null
    private var sessionStartedAtMillis: Long = 0L

    init {
        val servers = repository.loadServers()
        val tweaks = repository.loadTweaks()
        val settings = repository.loadSettings()
        val sessions = repository.loadSessions()
        val splitApps = repository.loadSplitApps()
        val logs = repository.loadLogs()
        val activeServerId = repository.loadActiveServerId(servers.firstOrNull()?.id.orEmpty())
        val activeTweakId = repository.loadActiveTweakId(tweaks.firstOrNull()?.id.orEmpty())
        val initialServer = servers.firstOrNull { it.id == activeServerId } ?: servers.firstOrNull()
        val initialTweak = tweaks.firstOrNull { it.id == activeTweakId } ?: tweaks.firstOrNull()

        _uiState.value = TunnelUiState(
            servers = servers,
            tweaks = tweaks,
            logs = logs,
            sessions = sessions,
            splitApps = splitApps,
            settings = settings,
            activeServerId = initialServer?.id.orEmpty(),
            activeTweakId = initialTweak?.id.orEmpty(),
            diagnostics = TunnelJsonCodec.evaluateDiagnostics(initialServer, initialTweak, settings)
        )
    }

    fun consumeStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun postStatus(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    fun addLog(level: LogLevel, source: String, message: String) {
        val entry = LogEntry(
            id = "log-${UUID.randomUUID().toString().take(8)}",
            timestampMillis = System.currentTimeMillis(),
            level = level,
            source = source,
            message = message
        )
        _uiState.update { state ->
            val updated = (state.logs + entry).takeLast(200)
            repository.saveLogs(updated)
            state.copy(logs = updated)
        }
    }

    fun clearLogs() {
        val notice = LogEntry(
            id = "log-${UUID.randomUUID().toString().take(8)}",
            timestampMillis = System.currentTimeMillis(),
            level = LogLevel.INFO,
            source = "CONSOLE",
            message = "Console log cleared."
        )
        repository.saveLogs(listOf(notice))
        _uiState.update { it.copy(logs = listOf(notice), statusMessage = "Logs cleared") }
    }

    fun exportLogsText(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        return _uiState.value.logs.joinToString("\n") { entry ->
            "[${formatter.format(Date(entry.timestampMillis))}] [${entry.level.tag}] [${entry.source}] ${entry.message}"
        }
    }

    fun toggleConnection() {
        val current = _uiState.value.connectionState
        if (current.isActive) {
            disconnect(reason = "User requested disconnect.")
        } else {
            connect()
        }
    }

    fun connect(isReconnect: Boolean = false) {
        val state = _uiState.value
        val server = state.activeServer
        if (server == null) {
            postStatus("Select or add a server profile first.")
            addLog(LogLevel.WARN, "ENGINE", "Cannot connect: no server profile selected.")
            return
        }
        val tweak = state.activeTweak
        connectionJob?.cancel()
        telemetryJob?.cancel()
        connectionJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    connectionState = if (isReconnect) ConnectionState.RECONNECTING else ConnectionState.CONNECTING,
                    sessionDurationSeconds = 0L,
                    sessionBytesDown = 0L,
                    sessionBytesUp = 0L,
                    peakDownMbps = 0.0,
                    currentDownMbps = 0f,
                    currentUpMbps = 0f,
                    trafficSamples = List(24) { TrafficSample(0f, 0f) }
                )
            }
            addLog(
                LogLevel.CORE,
                "ENGINE",
                "${if (isReconnect) "Reconnecting" else "Starting local tunnel"} -> ${server.name} (${server.host}:${server.port}) [${server.protocol.shortCode}]"
            )
            delay(550L)

            if (state.settings.probeMode == ProbeMode.HYBRID_TCP_PROBE) {
                val tcpMs = probeTcpHost(server.host, server.port, 1200)
                if (tcpMs != null) {
                    addLog(LogLevel.INFO, "PROBE", "TCP socket reachable in ${tcpMs} ms.")
                } else {
                    addLog(LogLevel.WARN, "PROBE", "Host unreachable offline; falling back to local engine simulation.")
                }
            } else {
                addLog(LogLevel.DEBUG, "MODE", "Running in offline Local Simulator Engine mode.")
            }

            _uiState.update { it.copy(connectionState = ConnectionState.HANDSHAKING) }
            addLog(
                LogLevel.DEBUG,
                "TLS",
                "Preparing ${server.tlsVersion} handshake (MTU ${state.settings.mtuSize}, DNS ${state.settings.primaryDns})."
            )
            delay(480L)

            if (state.settings.payloadInjectionEnabled && tweak != null) {
                val validation = TunnelJsonCodec.validatePayload(tweak.payloadTemplate)
                if (!validation.isValid) {
                    addLog(LogLevel.ERROR, "PAYLOAD", validation.errors.first())
                } else {
                    addLog(LogLevel.INFO, "PAYLOAD", "Injected tweak '${tweak.name}' (${tweak.splitMode.label}).")
                    if (validation.warnings.isNotEmpty()) {
                        addLog(LogLevel.WARN, "PAYLOAD", validation.warnings.first())
                    }
                }
            }

            val sni = tweak?.sniHost?.takeIf { state.settings.sniOverrideEnabled && it.isNotBlank() } ?: server.sniHost
            if (sni.isNotBlank()) {
                addLog(LogLevel.DEBUG, "SNI", "SNI header bound to $sni")
            }
            if (state.settings.dnsGuardEnabled) {
                addLog(LogLevel.INFO, "DNS", "DNS Guard active (${state.settings.primaryDns} / ${state.settings.secondaryDns}).")
            }
            delay(420L)

            sessionStartedAtMillis = System.currentTimeMillis()
            _uiState.update { it.copy(connectionState = ConnectionState.CONNECTED) }
            addLog(LogLevel.CORE, "SESSION", "Connected to ${server.regionCode} · ${server.name} (simulated throughput active).")
            startTelemetryLoop(server)
        }
    }

    fun reconnect() {
        val state = _uiState.value
        if (state.connectionState == ConnectionState.CONNECTED) {
            recordCurrentSession()
        }
        connect(isReconnect = true)
    }

    fun disconnect(reason: String = "Tunnel closed.") {
        val wasConnected = _uiState.value.connectionState == ConnectionState.CONNECTED
        connectionJob?.cancel()
        telemetryJob?.cancel()
        connectionJob = null
        telemetryJob = null
        if (wasConnected) {
            recordCurrentSession()
        }
        _uiState.update {
            it.copy(
                connectionState = ConnectionState.DISCONNECTED,
                currentDownMbps = 0f,
                currentUpMbps = 0f,
                trafficSamples = List(24) { TrafficSample(0f, 0f) }
            )
        }
        addLog(LogLevel.INFO, "SESSION", reason)
    }

    private fun startTelemetryLoop(server: ServerProfile) {
        telemetryJob?.cancel()
        telemetryJob = viewModelScope.launch {
            val baseSpeed = max(6f, 42f - (server.loadPercent * 0.25f) - (server.pingMs * 0.08f))
            while (_uiState.value.connectionState == ConnectionState.CONNECTED) {
                delay(1000L)
                val downJitter = Random.nextFloat() * 14f - 5f
                val downMbps = (baseSpeed + downJitter).coerceIn(2.4f, 68.0f)
                val upMbps = (downMbps * (0.18f + Random.nextFloat() * 0.16f)).coerceIn(0.6f, 22.0f)
                val downBytesTick = ((downMbps * 1_000_000f) / 8f).toLong()
                val upBytesTick = ((upMbps * 1_000_000f) / 8f).toLong()

                _uiState.update { state ->
                    val newSamples = (state.trafficSamples.drop(1) + TrafficSample(downMbps, upMbps))
                    state.copy(
                        sessionDurationSeconds = state.sessionDurationSeconds + 1L,
                        sessionBytesDown = state.sessionBytesDown + downBytesTick,
                        sessionBytesUp = state.sessionBytesUp + upBytesTick,
                        currentDownMbps = downMbps,
                        currentUpMbps = upMbps,
                        peakDownMbps = max(state.peakDownMbps, downMbps.toDouble()),
                        trafficSamples = newSamples
                    )
                }
            }
        }
    }

    private fun recordCurrentSession() {
        val state = _uiState.value
        val server = state.activeServer ?: return
        if (state.sessionDurationSeconds < 2L) return
        val record = SessionRecord(
            id = "ses-${UUID.randomUUID().toString().take(8)}",
            serverName = server.name,
            regionCode = server.regionCode,
            protocol = server.protocol,
            startedAtMillis = if (sessionStartedAtMillis > 0L) sessionStartedAtMillis else System.currentTimeMillis(),
            durationSeconds = state.sessionDurationSeconds,
            bytesDown = state.sessionBytesDown,
            bytesUp = state.sessionBytesUp,
            peakDownMbps = state.peakDownMbps
        )
        _uiState.update { current ->
            val updated = (listOf(record) + current.sessions).take(50)
            repository.saveSessions(updated)
            current.copy(sessions = updated)
        }
    }

    fun selectServer(serverId: String) {
        val target = _uiState.value.servers.firstOrNull { it.id == serverId } ?: return
        repository.saveActiveServerId(target.id)
        _uiState.update { state ->
            state.copy(
                activeServerId = target.id,
                diagnostics = TunnelJsonCodec.evaluateDiagnostics(target, state.activeTweak, state.settings)
            )
        }
        addLog(LogLevel.INFO, "PROFILE", "Active server switched to ${target.name} (${target.protocol.shortCode}).")
        if (_uiState.value.connectionState == ConnectionState.CONNECTED) {
            postStatus("Switched to ${target.name}. Tap Reconnect to apply.")
        }
    }

    fun saveServer(profile: ServerProfile) {
        _uiState.update { state ->
            val exists = state.servers.any { it.id == profile.id }
            val updated = if (exists) {
                state.servers.map { if (it.id == profile.id) profile else it }
            } else {
                listOf(profile) + state.servers
            }
            repository.saveServers(updated)
            val newActiveId = state.activeServerId.ifBlank { profile.id }
            repository.saveActiveServerId(newActiveId)
            val activeSrv = updated.firstOrNull { it.id == newActiveId }
            state.copy(
                servers = updated,
                activeServerId = newActiveId,
                diagnostics = TunnelJsonCodec.evaluateDiagnostics(activeSrv, state.activeTweak, state.settings),
                statusMessage = if (exists) "Updated ${profile.name}" else "Added ${profile.name}"
            )
        }
        addLog(LogLevel.INFO, "SERVER", "Saved profile '${profile.name}' (${profile.host}:${profile.port}).")
    }

    fun duplicateServer(server: ServerProfile) {
        val copy = server.copy(
            id = "srv-${UUID.randomUUID().toString().take(8)}",
            name = "${server.name} Copy",
            isFavorite = false,
            updatedAtMillis = System.currentTimeMillis()
        )
        saveServer(copy)
    }

    fun deleteServer(serverId: String) {
        val state = _uiState.value
        val target = state.servers.firstOrNull { it.id == serverId } ?: return
        if (state.servers.size <= 1) {
            postStatus("Keep at least one server profile.")
            return
        }
        val updated = state.servers.filterNot { it.id == serverId }
        val newActive = if (state.activeServerId == serverId) updated.first().id else state.activeServerId
        repository.saveServers(updated)
        repository.saveActiveServerId(newActive)
        _uiState.update { current ->
            current.copy(
                servers = updated,
                activeServerId = newActive,
                diagnostics = TunnelJsonCodec.evaluateDiagnostics(
                    updated.firstOrNull { it.id == newActive },
                    current.activeTweak,
                    current.settings
                ),
                statusMessage = "Deleted ${target.name}"
            )
        }
        addLog(LogLevel.WARN, "SERVER", "Removed profile '${target.name}'.")
    }

    fun toggleServerFavorite(serverId: String) {
        _uiState.update { state ->
            val updated = state.servers.map {
                if (it.id == serverId) it.copy(isFavorite = !it.isFavorite) else it
            }
            repository.saveServers(updated)
            state.copy(servers = updated)
        }
    }

    fun importServersJson(raw: String): Result<Int> {
        val parsed = TunnelJsonCodec.decodeServers(raw)
        if (parsed.isEmpty()) {
            return Result.failure(IllegalArgumentException("No valid server objects found in JSON."))
        }
        _uiState.update { state ->
            val existingById = state.servers.associateBy { it.id }.toMutableMap()
            parsed.forEach { existingById[it.id] = it }
            val merged = existingById.values.sortedByDescending { it.updatedAtMillis }
            repository.saveServers(merged)
            val newActiveId = state.activeServerId.ifBlank { merged.first().id }
            state.copy(
                servers = merged,
                activeServerId = newActiveId,
                statusMessage = "Imported ${parsed.size} server profile(s)."
            )
        }
        addLog(LogLevel.INFO, "IMPORT", "Imported ${parsed.size} server profile(s) from JSON.")
        return Result.success(parsed.size)
    }

    fun exportAllServersJson(): String {
        return TunnelJsonCodec.encodeServers(_uiState.value.servers)
    }

    fun runPingChecks() {
        if (_uiState.value.isPinging) return
        val probeMode = _uiState.value.settings.probeMode
        viewModelScope.launch {
            _uiState.update { it.copy(isPinging = true) }
            addLog(
                LogLevel.INFO,
                "PING",
                "Running latency check across ${_uiState.value.servers.size} servers (${probeMode.label})."
            )
            val currentServers = _uiState.value.servers
            val updated = mutableListOf<ServerProfile>()
            for (server in currentServers) {
                val measured = if (probeMode == ProbeMode.HYBRID_TCP_PROBE) {
                    probeTcpHost(server.host, server.port, 900)
                } else {
                    null
                }
                val newPing = measured ?: (server.pingMs + Random.nextInt(-18, 22)).coerceIn(18, 260)
                val newLoad = (server.loadPercent + Random.nextInt(-8, 10)).coerceIn(12, 94)
                updated.add(server.copy(pingMs = newPing, loadPercent = newLoad))
                delay(90L)
            }
            repository.saveServers(updated)
            _uiState.update {
                it.copy(
                    servers = updated,
                    isPinging = false,
                    statusMessage = "Ping check complete (${updated.size} servers)"
                )
            }
            val best = updated.minByOrNull { it.pingMs }
            if (best != null) {
                addLog(LogLevel.INFO, "PING", "Lowest latency: ${best.name} (${best.pingMs} ms).")
            }
        }
    }

    private suspend fun probeTcpHost(host: String, port: Int, timeoutMs: Int): Int? {
        return withContext(Dispatchers.IO) {
            runCatching {
                val start = System.currentTimeMillis()
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(host, port), timeoutMs)
                }
                (System.currentTimeMillis() - start).toInt().coerceAtLeast(1)
            }.getOrNull()
        }
    }

    fun selectTweak(tweakId: String) {
        val target = _uiState.value.tweaks.firstOrNull { it.id == tweakId } ?: return
        repository.saveActiveTweakId(target.id)
        _uiState.update { state ->
            state.copy(
                activeTweakId = target.id,
                diagnostics = TunnelJsonCodec.evaluateDiagnostics(state.activeServer, target, state.settings),
                statusMessage = "Active tweak: ${target.name}"
            )
        }
        addLog(LogLevel.INFO, "TWEAK", "Selected payload tweak '${target.name}' (${target.protocol.shortCode}).")
    }

    fun saveTweak(tweak: PayloadTweak) {
        _uiState.update { state ->
            val exists = state.tweaks.any { it.id == tweak.id }
            val updated = if (exists) {
                state.tweaks.map { if (it.id == tweak.id) tweak else it }
            } else {
                listOf(tweak) + state.tweaks
            }
            repository.saveTweaks(updated)
            val newActiveId = state.activeTweakId.ifBlank { tweak.id }
            repository.saveActiveTweakId(newActiveId)
            state.copy(
                tweaks = updated,
                activeTweakId = newActiveId,
                diagnostics = TunnelJsonCodec.evaluateDiagnostics(
                    state.activeServer,
                    updated.firstOrNull { it.id == newActiveId },
                    state.settings
                ),
                statusMessage = if (exists) "Updated ${tweak.name}" else "Saved tweak ${tweak.name}"
            )
        }
        addLog(LogLevel.INFO, "TWEAK", "Saved tweak '${tweak.name}'.")
    }

    fun duplicateTweak(tweak: PayloadTweak) {
        val copy = tweak.copy(
            id = "twk-${UUID.randomUUID().toString().take(8)}",
            name = "${tweak.name} Copy",
            isFavorite = false,
            updatedAtMillis = System.currentTimeMillis()
        )
        saveTweak(copy)
    }

    fun deleteTweak(tweakId: String) {
        val state = _uiState.value
        val target = state.tweaks.firstOrNull { it.id == tweakId } ?: return
        if (state.tweaks.size <= 1) {
            postStatus("Keep at least one payload tweak.")
            return
        }
        val updated = state.tweaks.filterNot { it.id == tweakId }
        val newActive = if (state.activeTweakId == tweakId) updated.first().id else state.activeTweakId
        repository.saveTweaks(updated)
        repository.saveActiveTweakId(newActive)
        _uiState.update { current ->
            current.copy(
                tweaks = updated,
                activeTweakId = newActive,
                diagnostics = TunnelJsonCodec.evaluateDiagnostics(
                    current.activeServer,
                    updated.firstOrNull { it.id == newActive },
                    current.settings
                ),
                statusMessage = "Deleted ${target.name}"
            )
        }
        addLog(LogLevel.WARN, "TWEAK", "Removed tweak '${target.name}'.")
    }

    fun toggleTweakFavorite(tweakId: String) {
        _uiState.update { state ->
            val updated = state.tweaks.map {
                if (it.id == tweakId) it.copy(isFavorite = !it.isFavorite) else it
            }
            repository.saveTweaks(updated)
            state.copy(tweaks = updated)
        }
    }

    fun resetDefaultTweaks() {
        val defaults = SeedData.defaultTweaks()
        repository.saveTweaks(defaults)
        repository.saveActiveTweakId(defaults.first().id)
        _uiState.update { state ->
            state.copy(
                tweaks = defaults,
                activeTweakId = defaults.first().id,
                diagnostics = TunnelJsonCodec.evaluateDiagnostics(state.activeServer, defaults.first(), state.settings),
                statusMessage = "Default tweaks restored"
            )
        }
        addLog(LogLevel.INFO, "TWEAK", "Restored ${defaults.size} default payload tweaks.")
    }

    fun updateBuilderState(transform: (PayloadBuilderState) -> PayloadBuilderState) {
        _uiState.update { it.copy(builderState = transform(it.builderState)) }
    }

    fun saveBuilderAsTweak(name: String, networkTag: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            postStatus("Enter a tweak name first.")
            return
        }
        val state = _uiState.value.builderState
        val template = TunnelJsonCodec.buildPayloadTemplate(state)
        val protocol = if (state.webSocketUpgrade) {
            com.nh.xtriotunnelapp.model.TunnelProtocol.WEBSOCKET
        } else if (state.method == "CONNECT") {
            com.nh.xtriotunnelapp.model.TunnelProtocol.SSL_TLS
        } else {
            com.nh.xtriotunnelapp.model.TunnelProtocol.SSH_DIRECT
        }
        val tweak = PayloadTweak(
            id = "twk-${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            protocol = protocol,
            networkTag = networkTag.trim().ifEmpty { "Custom" },
            payloadTemplate = template,
            sniHost = state.bugHost.trim(),
            splitMode = state.splitMode,
            keepAlive = state.keepAlive,
            isFavorite = false,
            description = "Generated in Payload Builder (${state.method}, ${state.splitMode.label}).",
            updatedAtMillis = System.currentTimeMillis()
        )
        saveTweak(tweak)
        selectTweak(tweak.id)
    }

    fun runDiagnostics() {
        if (_uiState.value.isRunningDiagnostics) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRunningDiagnostics = true) }
            addLog(LogLevel.INFO, "DIAG", "Running local tunnel diagnostics suite...")
            delay(450L)
            val state = _uiState.value
            val results = TunnelJsonCodec.evaluateDiagnostics(state.activeServer, state.activeTweak, state.settings)
            _uiState.update {
                it.copy(
                    diagnostics = results,
                    isRunningDiagnostics = false,
                    statusMessage = "Diagnostics finished (${results.count { r -> r.status.name == "PASS" }}/${results.size} passed)"
                )
            }
            val passed = results.count { it.status.name == "PASS" }
            addLog(LogLevel.INFO, "DIAG", "Suite complete: $passed of ${results.size} checks passed.")
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        _uiState.update { state ->
            val updated = transform(state.settings)
            repository.saveSettings(updated)
            state.copy(
                settings = updated,
                diagnostics = TunnelJsonCodec.evaluateDiagnostics(state.activeServer, state.activeTweak, updated)
            )
        }
    }

    fun toggleDarkMode() {
        updateSettings { it.copy(darkMode = !it.darkMode) }
    }

    fun toggleSplitApp(packageName: String) {
        _uiState.update { state ->
            val updated = state.splitApps.map { rule ->
                if (rule.packageName == packageName) rule.copy(enabled = !rule.enabled) else rule
            }
            repository.saveSplitApps(updated)
            state.copy(splitApps = updated)
        }
    }

    fun addSplitApp(label: String, packageName: String): Boolean {
        val cleanPkg = packageName.trim()
        val cleanLabel = label.trim().ifEmpty { cleanPkg.substringAfterLast('.') }
        if (!TunnelJsonCodec.isValidPackageName(cleanPkg)) {
            postStatus("Enter a valid Android package name (e.g. com.example.app).")
            return false
        }
        val exists = _uiState.value.splitApps.any { it.packageName.equals(cleanPkg, ignoreCase = true) }
        if (exists) {
            postStatus("Package rule already exists.")
            return false
        }
        _uiState.update { state ->
            val updated = listOf(SplitAppRule(cleanPkg, cleanLabel, true)) + state.splitApps
            repository.saveSplitApps(updated)
            state.copy(splitApps = updated, statusMessage = "Added routing rule for $cleanLabel")
        }
        addLog(LogLevel.INFO, "ROUTING", "Added split-tunnel rule for $cleanPkg.")
        return true
    }

    fun removeSplitApp(packageName: String) {
        _uiState.update { state ->
            val updated = state.splitApps.filterNot { it.packageName == packageName }
            repository.saveSplitApps(updated)
            state.copy(splitApps = updated, statusMessage = "Removed $packageName")
        }
    }

    fun clearSessionHistory() {
        repository.saveSessions(emptyList())
        _uiState.update { it.copy(sessions = emptyList(), statusMessage = "Session history cleared") }
        addLog(LogLevel.INFO, "HISTORY", "Cleared recorded session history.")
    }

    fun exportBackupJson(): String {
        val state = _uiState.value
        return TunnelJsonCodec.exportBackupJson(
            BackupSnapshot(
                servers = state.servers,
                tweaks = state.tweaks,
                settings = state.settings,
                splitApps = state.splitApps,
                activeServerId = state.activeServerId,
                activeTweakId = state.activeTweakId
            )
        )
    }

    fun importBackupJson(raw: String): Result<String> {
        val parsed = TunnelJsonCodec.parseBackupJson(raw)
        return parsed.map { snapshot ->
            val servers = snapshot.servers.ifEmpty { _uiState.value.servers }
            val tweaks = snapshot.tweaks.ifEmpty { _uiState.value.tweaks }
            val apps = snapshot.splitApps.ifEmpty { _uiState.value.splitApps }
            val activeSrvId = servers.firstOrNull { it.id == snapshot.activeServerId }?.id ?: servers.first().id
            val activeTwkId = tweaks.firstOrNull { it.id == snapshot.activeTweakId }?.id ?: tweaks.first().id
            repository.saveServers(servers)
            repository.saveTweaks(tweaks)
            repository.saveSettings(snapshot.settings)
            repository.saveSplitApps(apps)
            repository.saveActiveServerId(activeSrvId)
            repository.saveActiveTweakId(activeTwkId)
            _uiState.update { state ->
                state.copy(
                    servers = servers,
                    tweaks = tweaks,
                    settings = snapshot.settings,
                    splitApps = apps,
                    activeServerId = activeSrvId,
                    activeTweakId = activeTwkId,
                    diagnostics = TunnelJsonCodec.evaluateDiagnostics(
                        servers.firstOrNull { it.id == activeSrvId },
                        tweaks.firstOrNull { it.id == activeTwkId },
                        snapshot.settings
                    ),
                    statusMessage = "Backup restored (${servers.size} servers, ${tweaks.size} tweaks)"
                )
            }
            addLog(LogLevel.CORE, "BACKUP", "Restored full JSON backup (${servers.size} servers, ${tweaks.size} tweaks).")
            "Restored ${servers.size} servers and ${tweaks.size} tweaks."
        }
    }

    fun resetAllSampleData() {
        disconnect(reason = "Resetting sample data.")
        val servers = SeedData.defaultServers()
        val tweaks = SeedData.defaultTweaks()
        val apps = SeedData.defaultSplitApps()
        val sessions = SeedData.defaultSessions()
        val logs = SeedData.welcomeLogs()
        val settings = AppSettings()
        repository.saveServers(servers)
        repository.saveTweaks(tweaks)
        repository.saveSplitApps(apps)
        repository.saveSessions(sessions)
        repository.saveLogs(logs)
        repository.saveSettings(settings)
        repository.saveActiveServerId(servers.first().id)
        repository.saveActiveTweakId(tweaks.first().id)
        _uiState.value = TunnelUiState(
            servers = servers,
            tweaks = tweaks,
            logs = logs,
            sessions = sessions,
            splitApps = apps,
            settings = settings,
            activeServerId = servers.first().id,
            activeTweakId = tweaks.first().id,
            diagnostics = TunnelJsonCodec.evaluateDiagnostics(servers.first(), tweaks.first(), settings),
            statusMessage = "Sample data restored"
        )
    }

    override fun onCleared() {
        connectionJob?.cancel()
        telemetryJob?.cancel()
        super.onCleared()
    }
}
