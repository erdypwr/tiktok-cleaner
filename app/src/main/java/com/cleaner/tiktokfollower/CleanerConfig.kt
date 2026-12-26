package com.cleaner.tiktokfollower

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class ScannedAccount(
    val key: String,
    val displayLabel: String,
    val matchKey: String?,
    val isMutual: Boolean,
    val selected: Boolean = true,
)

data class CleanerStats(
    val sessionUnfollow: Int = 0,
    val sessionSkipped: Int = 0,
    val sessionFailed: Int = 0,
    val totalUnfollow: Int = 0,
    val totalSkipped: Int = 0,
    val totalFailed: Int = 0,
)

data class CleanerSettings(
    val targetCount: Int = 30,
    val minDelaySec: Int = 4,
    val maxDelaySec: Int = 8,
    val orderMode: String = ORDER_TOP,
    val whitelistRaw: String = "",
    val scanChecklistMode: Boolean = false,
    val rememberSkipped: Boolean = false,
    val sessionLimit: Int = 125,
    val cooldownMinutes: Int = 5,
    val nonMutualOnly: Boolean = false,
    val usernameFilterRaw: String = "",
    val customMoreKeywordsRaw: String = "",
    val customRemoveKeywordsRaw: String = "",
    val confirmBeforeDelete: Boolean = false,
) {
    fun whitelistSet(): Set<String> {
        return parseUsernameList(whitelistRaw).toSet()
    }

    fun usernameFilterList(): List<String> {
        return parseUsernameList(usernameFilterRaw)
    }

    fun customMoreKeywords(): List<String> {
        return parseKeywordList(customMoreKeywordsRaw)
    }

    fun customRemoveKeywords(): List<String> {
        return parseKeywordList(customRemoveKeywordsRaw)
    }

    private fun parseUsernameList(raw: String): List<String> {
        return raw
            .split(",", "\n")
            .map { normalizeAccountText(it).removePrefix("@").lowercase() }
            .filter { it.isNotEmpty() }
    }

    private fun normalizeAccountText(raw: String): String {
        return raw
            .replace(Regex("[\\u200B-\\u200F\\uFEFF]"), "")
            .replace('\u00A0', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun parseKeywordList(raw: String): List<String> {
        return raw
            .split(",", "\n")
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
    }

    companion object {
        const val ORDER_TOP = "top"
        const val ORDER_RANDOM = "random"
        const val ORDER_BOTTOM = "bottom"
    }
}

object CleanerConfig {
    private const val PREF_NAME = "tt_follower_cleaner_prefs"
    private const val KEY_TARGET = "target_count"
    private const val KEY_MIN_DELAY = "min_delay"
    private const val KEY_MAX_DELAY = "max_delay"
    private const val KEY_ORDER = "order_mode"
    private const val KEY_WHITELIST = "whitelist_raw"
    private const val KEY_SCAN_CHECKLIST = "scan_checklist_mode"
    private const val KEY_REMEMBER_SKIPPED = "remember_skipped"
    private const val KEY_SKIPPED_KEYS = "remembered_skipped_keys_json"
    private const val KEY_STAT_S_UNFOLLOW = "stat_session_unfollow"
    private const val KEY_STAT_S_SKIPPED = "stat_session_skipped"
    private const val KEY_STAT_S_FAILED = "stat_session_failed"
    private const val KEY_STAT_T_UNFOLLOW = "stat_total_unfollow"
    private const val KEY_STAT_T_SKIPPED = "stat_total_skipped"
    private const val KEY_STAT_T_FAILED = "stat_total_failed"
    private const val KEY_SCANNED_ACCOUNTS = "scanned_accounts_json"
    private const val KEY_PENDING_CHECKLIST_EXEC = "pending_checklist_exec"
    private const val KEY_SESSION_LIMIT = "session_limit"
    private const val KEY_COOLDOWN_MINUTES = "cooldown_minutes"
    private const val KEY_NON_MUTUAL_ONLY = "non_mutual_only"
    private const val KEY_USERNAME_FILTER = "username_filter_raw"
    private const val KEY_CUSTOM_MORE = "custom_more_keywords"
    private const val KEY_CUSTOM_REMOVE = "custom_remove_keywords"
    private const val KEY_CONFIRM_BEFORE_DELETE = "confirm_before_delete"
    private const val KEY_HISTORY_LOG = "history_log"
    private const val KEY_OVERLAY_X = "overlay_x"
    private const val KEY_OVERLAY_Y = "overlay_y"
    private const val MAX_HISTORY_LINES = 200

    fun load(context: Context): CleanerSettings {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val minD = sp.getInt(KEY_MIN_DELAY, 4).coerceIn(2, 60)
        val maxD = sp.getInt(KEY_MAX_DELAY, 8).coerceIn(minD + 1, 120)
        return CleanerSettings(
            targetCount = sp.getInt(KEY_TARGET, 30).coerceAtLeast(0),
            minDelaySec = minD,
            maxDelaySec = maxD,
            orderMode = sp.getString(KEY_ORDER, CleanerSettings.ORDER_TOP) ?: CleanerSettings.ORDER_TOP,
            whitelistRaw = sp.getString(KEY_WHITELIST, "") ?: "",
            scanChecklistMode = sp.getBoolean(KEY_SCAN_CHECKLIST, false),
            rememberSkipped = sp.getBoolean(KEY_REMEMBER_SKIPPED, false),
            sessionLimit = sp.getInt(KEY_SESSION_LIMIT, 125).coerceAtLeast(0),
            cooldownMinutes = sp.getInt(KEY_COOLDOWN_MINUTES, 5).coerceIn(0, 180),
            nonMutualOnly = sp.getBoolean(KEY_NON_MUTUAL_ONLY, false),
            usernameFilterRaw = sp.getString(KEY_USERNAME_FILTER, "") ?: "",
            customMoreKeywordsRaw = sp.getString(KEY_CUSTOM_MORE, "") ?: "",
            customRemoveKeywordsRaw = sp.getString(KEY_CUSTOM_REMOVE, "") ?: "",
            confirmBeforeDelete = sp.getBoolean(KEY_CONFIRM_BEFORE_DELETE, false),
        )
    }

    fun save(context: Context, s: CleanerSettings) {
        val minD = s.minDelaySec.coerceIn(2, 60)
        val maxD = s.maxDelaySec.coerceIn(minD + 1, 120)
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_TARGET, s.targetCount.coerceAtLeast(0))
            .putInt(KEY_MIN_DELAY, minD)
            .putInt(KEY_MAX_DELAY, maxD)
            .putString(KEY_ORDER, s.orderMode)
            .putString(KEY_WHITELIST, s.whitelistRaw)
            .putBoolean(KEY_SCAN_CHECKLIST, s.scanChecklistMode)
            .putBoolean(KEY_REMEMBER_SKIPPED, s.rememberSkipped)
            .putInt(KEY_SESSION_LIMIT, s.sessionLimit.coerceAtLeast(0))
            .putInt(KEY_COOLDOWN_MINUTES, s.cooldownMinutes.coerceIn(0, 180))
            .putBoolean(KEY_NON_MUTUAL_ONLY, s.nonMutualOnly)
            .putString(KEY_USERNAME_FILTER, s.usernameFilterRaw)
            .putString(KEY_CUSTOM_MORE, s.customMoreKeywordsRaw)
            .putString(KEY_CUSTOM_REMOVE, s.customRemoveKeywordsRaw)
            .putBoolean(KEY_CONFIRM_BEFORE_DELETE, s.confirmBeforeDelete)
            .apply()
    }

    fun appendHistory(context: Context, entry: String) {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val existing = sp.getString(KEY_HISTORY_LOG, "") ?: ""
        val lines = if (existing.isBlank()) mutableListOf() else existing.lines().toMutableList()
        lines.add(0, entry)
        val trimmed = lines.take(MAX_HISTORY_LINES).joinToString("\n")
        sp.edit().putString(KEY_HISTORY_LOG, trimmed).apply()
    }

    fun loadHistory(context: Context): String {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_HISTORY_LOG, "") ?: ""
    }

    fun clearHistory(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_HISTORY_LOG)
            .apply()
    }

    fun loadOverlayPosition(context: Context): Pair<Int, Int> {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return Pair(sp.getInt(KEY_OVERLAY_X, 24), sp.getInt(KEY_OVERLAY_Y, 220))
    }

    fun saveOverlayPosition(context: Context, x: Int, y: Int) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_OVERLAY_X, x)
            .putInt(KEY_OVERLAY_Y, y)
            .apply()
    }

    fun loadScannedAccounts(context: Context): List<ScannedAccount> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SCANNED_ACCOUNTS, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val result = mutableListOf<ScannedAccount>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val key = obj.optString("key", "")
                val label = obj.optString("label", "")
                if (key.isEmpty() || label.isEmpty()) continue
                val matchKey = if (obj.isNull("matchKey")) null else obj.optString("matchKey", "")
                    .takeIf { it.isNotEmpty() }
                result.add(
                    ScannedAccount(
                        key = key,
                        displayLabel = label,
                        matchKey = matchKey,
                        isMutual = obj.optBoolean("mutual", false),
                        selected = obj.optBoolean("selected", true),
                    )
                )
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveScannedAccounts(context: Context, list: List<ScannedAccount>) {
        val arr = JSONArray()
        for (item in list) {
            val obj = JSONObject()
                .put("key", item.key)
                .put("label", item.displayLabel)
                .put("mutual", item.isMutual)
                .put("selected", item.selected)
            if (item.matchKey != null) {
                obj.put("matchKey", item.matchKey)
            }
            arr.put(obj)
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SCANNED_ACCOUNTS, arr.toString())
            .apply()
    }

    fun clearScannedAccounts(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_SCANNED_ACCOUNTS)
            .putBoolean(KEY_PENDING_CHECKLIST_EXEC, false)
            .apply()
    }

    fun isPendingChecklistExec(context: Context): Boolean {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_PENDING_CHECKLIST_EXEC, false)
    }

    fun setPendingChecklistExec(context: Context, pending: Boolean) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PENDING_CHECKLIST_EXEC, pending)
            .apply()
    }

    fun loadStats(context: Context): CleanerStats {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return CleanerStats(
            sessionUnfollow = sp.getInt(KEY_STAT_S_UNFOLLOW, 0).coerceAtLeast(0),
            sessionSkipped = sp.getInt(KEY_STAT_S_SKIPPED, 0).coerceAtLeast(0),
            sessionFailed = sp.getInt(KEY_STAT_S_FAILED, 0).coerceAtLeast(0),
            totalUnfollow = sp.getInt(KEY_STAT_T_UNFOLLOW, 0).coerceAtLeast(0),
            totalSkipped = sp.getInt(KEY_STAT_T_SKIPPED, 0).coerceAtLeast(0),
            totalFailed = sp.getInt(KEY_STAT_T_FAILED, 0).coerceAtLeast(0),
        )
    }

    fun resetSessionStats(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_STAT_S_UNFOLLOW, 0)
            .putInt(KEY_STAT_S_SKIPPED, 0)
            .putInt(KEY_STAT_S_FAILED, 0)
            .apply()
    }

    fun resetAllStats(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_STAT_S_UNFOLLOW, 0)
            .putInt(KEY_STAT_S_SKIPPED, 0)
            .putInt(KEY_STAT_S_FAILED, 0)
            .putInt(KEY_STAT_T_UNFOLLOW, 0)
            .putInt(KEY_STAT_T_SKIPPED, 0)
            .putInt(KEY_STAT_T_FAILED, 0)
            .apply()
    }

    fun incrementStat(
        context: Context,
        unfollow: Int = 0,
        skipped: Int = 0,
        failed: Int = 0,
    ): CleanerStats {
        val cur = loadStats(context)
        val updated = CleanerStats(
            sessionUnfollow = cur.sessionUnfollow + unfollow,
            sessionSkipped = cur.sessionSkipped + skipped,
            sessionFailed = cur.sessionFailed + failed,
            totalUnfollow = cur.totalUnfollow + unfollow,
            totalSkipped = cur.totalSkipped + skipped,
            totalFailed = cur.totalFailed + failed,
        )
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_STAT_S_UNFOLLOW, updated.sessionUnfollow)
            .putInt(KEY_STAT_S_SKIPPED, updated.sessionSkipped)
            .putInt(KEY_STAT_S_FAILED, updated.sessionFailed)
            .putInt(KEY_STAT_T_UNFOLLOW, updated.totalUnfollow)
            .putInt(KEY_STAT_T_SKIPPED, updated.totalSkipped)
            .putInt(KEY_STAT_T_FAILED, updated.totalFailed)
            .apply()
        return updated
    }

    fun loadRememberedSkippedKeys(context: Context): Set<String> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SKIPPED_KEYS, "") ?: ""
        if (raw.isBlank()) return emptySet()
        return try {
            val arr = JSONArray(raw)
            val result = mutableSetOf<String>()
            for (i in 0 until arr.length()) {
                val key = arr.optString(i, "")
                if (key.isNotEmpty()) result.add(key)
            }
            result
        } catch (_: Exception) {
            emptySet()
        }
    }

    fun saveRememberedSkippedKeys(context: Context, keys: Set<String>) {
        val arr = JSONArray()
        keys.take(2000).forEach { arr.put(it) }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SKIPPED_KEYS, arr.toString())
            .apply()
    }

    fun clearRememberedSkippedKeys(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_SKIPPED_KEYS)
            .apply()
    }
}
