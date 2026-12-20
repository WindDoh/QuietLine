package com.quietline.app.data

import android.content.Context
import android.content.SharedPreferences
import com.quietline.app.domain.PhoneNumberUtils
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class QuietLineStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSettings(): QuietLineSettings {
        val modeName = prefs.getString(KEY_BLOCKING_MODE, BlockingMode.ANSWER_AND_HANG_UP.name)
        val mode = BlockingMode.entries.firstOrNull { it.name == modeName }
            ?: BlockingMode.ANSWER_AND_HANG_UP
        return QuietLineSettings(
            protectionEnabled = prefs.getBoolean(KEY_PROTECTION_ENABLED, true),
            blockingMode = mode,
            hangupDelayMs = prefs.getInt(KEY_HANGUP_DELAY_MS, 450).coerceIn(100, 1000),
            blockNonContacts = prefs.getBoolean(KEY_BLOCK_NON_CONTACTS, true),
            blockPrivateOrHidden = prefs.getBoolean(KEY_BLOCK_PRIVATE, true),
            repeatedCallerBypass = prefs.getBoolean(KEY_REPEATED_BYPASS, true),
            repeatedCallerWindowMinutes = prefs.getInt(KEY_REPEATED_WINDOW_MIN, 5).coerceIn(1, 30),
            skipCallLogOnReject = prefs.getBoolean(KEY_SKIP_CALL_LOG, false),
            notifyOnBlock = prefs.getBoolean(KEY_NOTIFY_ON_BLOCK, true)
        )
    }

    fun saveSettings(settings: QuietLineSettings) {
        prefs.edit()
            .putBoolean(KEY_PROTECTION_ENABLED, settings.protectionEnabled)
            .putString(KEY_BLOCKING_MODE, settings.blockingMode.name)
            .putInt(KEY_HANGUP_DELAY_MS, settings.hangupDelayMs)
            .putBoolean(KEY_BLOCK_NON_CONTACTS, settings.blockNonContacts)
            .putBoolean(KEY_BLOCK_PRIVATE, settings.blockPrivateOrHidden)
            .putBoolean(KEY_REPEATED_BYPASS, settings.repeatedCallerBypass)
            .putInt(KEY_REPEATED_WINDOW_MIN, settings.repeatedCallerWindowMinutes)
            .putBoolean(KEY_SKIP_CALL_LOG, settings.skipCallLogOnReject)
            .putBoolean(KEY_NOTIFY_ON_BLOCK, settings.notifyOnBlock)
            .apply()
    }

    fun loadAllowlist(): Set<String> = prefs.getStringSet(KEY_ALLOWLIST, emptySet())?.toSet() ?: emptySet()

    fun addToAllowlist(rawNumber: String): Boolean {
        val norm = PhoneNumberUtils.normalize(rawNumber)
        if (norm.isEmpty()) return false
        val updated = loadAllowlist().toMutableSet().apply { add(norm) }
        prefs.edit().putStringSet(KEY_ALLOWLIST, updated).apply()
        return true
    }

    fun removeFromAllowlist(number: String) {
        val updated = loadAllowlist().toMutableSet().apply { remove(number) }
        prefs.edit().putStringSet(KEY_ALLOWLIST, updated).apply()
    }

    fun loadBlocklist(): Set<String> = prefs.getStringSet(KEY_BLOCKLIST, emptySet())?.toSet() ?: emptySet()

    fun addToBlocklist(rawNumber: String): Boolean {
        val norm = PhoneNumberUtils.normalize(rawNumber)
        if (norm.isEmpty()) return false
        val updated = loadBlocklist().toMutableSet().apply { add(norm) }
        prefs.edit().putStringSet(KEY_BLOCKLIST, updated).apply()
        return true
    }

    fun removeFromBlocklist(number: String) {
        val updated = loadBlocklist().toMutableSet().apply { remove(number) }
        prefs.edit().putStringSet(KEY_BLOCKLIST, updated).apply()
    }

    fun getLastCallTimestamp(rawNumber: String?): Long? {
        val norm = PhoneNumberUtils.normalize(rawNumber)
        if (norm.isEmpty()) return null
        val json = prefs.getString(KEY_RECENT_CALLERS, null) ?: return null
        return runCatching {
            val obj = JSONObject(json)
            if (obj.has(norm)) obj.getLong(norm) else null
        }.getOrNull()
    }

    fun recordCallTimestamp(rawNumber: String?, timestampMs: Long) {
        val norm = PhoneNumberUtils.normalize(rawNumber)
        if (norm.isEmpty()) return
        val obj = runCatching {
            JSONObject(prefs.getString(KEY_RECENT_CALLERS, null) ?: "{}")
        }.getOrElse { JSONObject() }

        // Prune entries older than 60 minutes to keep prefs small
        val cutoff = timestampMs - 60 * 60_000L
        val keysToRemove = mutableListOf<String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            if (obj.optLong(key, 0L) < cutoff) keysToRemove.add(key)
        }
        keysToRemove.forEach { obj.remove(it) }

        obj.put(norm, timestampMs)
        prefs.edit().putString(KEY_RECENT_CALLERS, obj.toString()).apply()
    }

    fun loadLogs(): List<CallLogEntry> {
        val raw = prefs.getString(KEY_CALL_LOGS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val reason = ScreeningReason.entries.firstOrNull { it.name == o.optString("reason") }
                        ?: ScreeningReason.NOT_IN_CONTACTS
                    val action = CallAction.entries.firstOrNull { it.name == o.optString("action") }
                        ?: CallAction.REJECTED
                    add(
                        CallLogEntry(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            rawNumber = o.optString("rawNumber"),
                            displayNumber = o.optString("displayNumber"),
                            timestampMs = o.optLong("timestampMs"),
                            reason = reason,
                            action = action,
                            detail = o.optString("detail")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun appendLog(entry: CallLogEntry) {
        val existing = loadLogs().toMutableList()
        existing.add(0, entry)
        val trimmed = existing.take(MAX_LOG_ENTRIES)
        val arr = JSONArray()
        trimmed.forEach { e ->
            arr.put(
                JSONObject()
                    .put("id", e.id)
                    .put("rawNumber", e.rawNumber)
                    .put("displayNumber", e.displayNumber)
                    .put("timestampMs", e.timestampMs)
                    .put("reason", e.reason.name)
                    .put("action", e.action.name)
                    .put("detail", e.detail)
            )
        }
        prefs.edit().putString(KEY_CALL_LOGS, arr.toString()).apply()
    }

    fun clearLogs() {
        prefs.edit().remove(KEY_CALL_LOGS).apply()
    }

    companion object {
        private const val PREFS_NAME = "quietline_prefs"
        private const val KEY_PROTECTION_ENABLED = "protection_enabled"
        private const val KEY_BLOCKING_MODE = "blocking_mode"
        private const val KEY_HANGUP_DELAY_MS = "hangup_delay_ms"
        private const val KEY_BLOCK_NON_CONTACTS = "block_non_contacts"
        private const val KEY_BLOCK_PRIVATE = "block_private"
        private const val KEY_REPEATED_BYPASS = "repeated_bypass"
        private const val KEY_REPEATED_WINDOW_MIN = "repeated_window_min"
        private const val KEY_SKIP_CALL_LOG = "skip_call_log"
        private const val KEY_NOTIFY_ON_BLOCK = "notify_on_block"
        private const val KEY_ALLOWLIST = "allowlist"
        private const val KEY_BLOCKLIST = "blocklist"
        private const val KEY_RECENT_CALLERS = "recent_callers"
        private const val KEY_CALL_LOGS = "call_logs"
        private const val MAX_LOG_ENTRIES = 200
    }
}
