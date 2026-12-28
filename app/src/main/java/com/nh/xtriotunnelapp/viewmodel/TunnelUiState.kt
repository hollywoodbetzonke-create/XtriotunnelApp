package com.nh.xtriotunnelapp.viewmodel

import com.nh.xtriotunnelapp.model.AppSettings
import com.nh.xtriotunnelapp.model.ConnectionState
import com.nh.xtriotunnelapp.model.DiagnosticCheckResult
import com.nh.xtriotunnelapp.model.LogEntry
import com.nh.xtriotunnelapp.model.PayloadBuilderState
import com.nh.xtriotunnelapp.model.PayloadTweak
import com.nh.xtriotunnelapp.model.ServerProfile
import com.nh.xtriotunnelapp.model.SessionRecord
import com.nh.xtriotunnelapp.model.SplitAppRule
import com.nh.xtriotunnelapp.model.TrafficSample

data class TunnelUiState(
    val servers: List<ServerProfile> = emptyList(),
    val tweaks: List<PayloadTweak> = emptyList(),
    val logs: List<LogEntry> = emptyList(),
    val sessions: List<SessionRecord> = emptyList(),
    val splitApps: List<SplitAppRule> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val activeServerId: String = "",
    val activeTweakId: String = "",
    val connectionState: ConnectionState = ConnectionState.DISCONNECTED,
    val sessionDurationSeconds: Long = 0L,
    val sessionBytesDown: Long = 0L,
    val sessionBytesUp: Long = 0L,
    val currentDownMbps: Float = 0f,
    val currentUpMbps: Float = 0f,
    val peakDownMbps: Double = 0.0,
    val trafficSamples: List<TrafficSample> = List(24) { TrafficSample(0f, 0f) },
    val isPinging: Boolean = false,
    val isRunningDiagnostics: Boolean = false,
    val diagnostics: List<DiagnosticCheckResult> = emptyList(),
    val builderState: PayloadBuilderState = PayloadBuilderState(),
    val statusMessage: String? = null
) {
    val activeServer: ServerProfile?
        get() = servers.firstOrNull { it.id == activeServerId } ?: servers.firstOrNull()

    val activeTweak: PayloadTweak?
        get() = tweaks.firstOrNull { it.id == activeTweakId } ?: tweaks.firstOrNull()

    val totalRecordedBytesDown: Long
        get() = sessions.sumOf { it.bytesDown } + sessionBytesDown

    val totalRecordedBytesUp: Long
        get() = sessions.sumOf { it.bytesUp } + sessionBytesUp
}
