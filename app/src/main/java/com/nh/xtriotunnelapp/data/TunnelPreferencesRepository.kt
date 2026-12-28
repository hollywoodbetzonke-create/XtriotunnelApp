package com.nh.xtriotunnelapp.data

import android.content.Context
import android.content.SharedPreferences
import com.nh.xtriotunnelapp.model.AppSettings
import com.nh.xtriotunnelapp.model.LogEntry
import com.nh.xtriotunnelapp.model.PayloadTweak
import com.nh.xtriotunnelapp.model.ServerProfile
import com.nh.xtriotunnelapp.model.SessionRecord
import com.nh.xtriotunnelapp.model.SplitAppRule
import org.json.JSONObject

class TunnelPreferencesRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadServers(): List<ServerProfile> {
        val raw = prefs.getString(KEY_SERVERS, null)
        if (raw == null) {
            val seeded = SeedData.defaultServers()
            saveServers(seeded)
            return seeded
        }
        val parsed = TunnelJsonCodec.decodeServers(raw)
        return parsed.ifEmpty { SeedData.defaultServers() }
    }

    fun saveServers(servers: List<ServerProfile>) {
        prefs.edit().putString(KEY_SERVERS, TunnelJsonCodec.encodeServers(servers)).apply()
    }

    fun loadTweaks(): List<PayloadTweak> {
        val raw = prefs.getString(KEY_TWEAKS, null)
        if (raw == null) {
            val seeded = SeedData.defaultTweaks()
            saveTweaks(seeded)
            return seeded
        }
        val parsed = TunnelJsonCodec.decodeTweaks(raw)
        return parsed.ifEmpty { SeedData.defaultTweaks() }
    }

    fun saveTweaks(tweaks: List<PayloadTweak>) {
        prefs.edit().putString(KEY_TWEAKS, TunnelJsonCodec.encodeTweaks(tweaks)).apply()
    }

    fun loadSettings(): AppSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return AppSettings()
        return runCatching { TunnelJsonCodec.settingsFromJson(JSONObject(raw)) }
            .getOrDefault(AppSettings())
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_SETTINGS, TunnelJsonCodec.settingsToJson(settings).toString())
            .apply()
    }

    fun loadSessions(): List<SessionRecord> {
        val raw = prefs.getString(KEY_SESSIONS, null)
        if (raw == null) {
            val seeded = SeedData.defaultSessions()
            saveSessions(seeded)
            return seeded
        }
        return TunnelJsonCodec.decodeSessions(raw)
    }

    fun saveSessions(sessions: List<SessionRecord>) {
        prefs.edit().putString(KEY_SESSIONS, TunnelJsonCodec.encodeSessions(sessions.take(50))).apply()
    }

    fun loadSplitApps(): List<SplitAppRule> {
        val raw = prefs.getString(KEY_SPLIT_APPS, null)
        if (raw == null) {
            val seeded = SeedData.defaultSplitApps()
            saveSplitApps(seeded)
            return seeded
        }
        val parsed = TunnelJsonCodec.decodeSplitApps(raw)
        return parsed.ifEmpty { SeedData.defaultSplitApps() }
    }

    fun saveSplitApps(rules: List<SplitAppRule>) {
        prefs.edit().putString(KEY_SPLIT_APPS, TunnelJsonCodec.encodeSplitApps(rules)).apply()
    }

    fun loadLogs(): List<LogEntry> {
        val raw = prefs.getString(KEY_LOGS, null)
        if (raw == null) {
            val seeded = SeedData.welcomeLogs()
            saveLogs(seeded)
            return seeded
        }
        return TunnelJsonCodec.decodeLogs(raw).ifEmpty { SeedData.welcomeLogs() }
    }

    fun saveLogs(logs: List<LogEntry>) {
        prefs.edit().putString(KEY_LOGS, TunnelJsonCodec.encodeLogs(logs.takeLast(200))).apply()
    }

    fun loadActiveServerId(fallback: String): String {
        return prefs.getString(KEY_ACTIVE_SERVER_ID, fallback).orEmpty().ifBlank { fallback }
    }

    fun saveActiveServerId(id: String) {
        prefs.edit().putString(KEY_ACTIVE_SERVER_ID, id).apply()
    }

    fun loadActiveTweakId(fallback: String): String {
        return prefs.getString(KEY_ACTIVE_TWEAK_ID, fallback).orEmpty().ifBlank { fallback }
    }

    fun saveActiveTweakId(id: String) {
        prefs.edit().putString(KEY_ACTIVE_TWEAK_ID, id).apply()
    }

    companion object {
        const val PREFS_NAME = "xtriotunnel_prefs_v1"
        const val KEY_SERVERS = "servers_json"
        const val KEY_TWEAKS = "tweaks_json"
        const val KEY_SETTINGS = "settings_json"
        const val KEY_SESSIONS = "sessions_json"
        const val KEY_SPLIT_APPS = "split_apps_json"
        const val KEY_LOGS = "logs_json"
        const val KEY_ACTIVE_SERVER_ID = "active_server_id"
        const val KEY_ACTIVE_TWEAK_ID = "active_tweak_id"
    }
}
