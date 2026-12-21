package com.cleaner.tiktokfollower

import android.content.Context

data class CleanerSettings(
    val targetCount: Int = 30,
    val minDelaySec: Int = 4,
    val maxDelaySec: Int = 8,
    val orderMode: String = ORDER_TOP,
    val whitelistRaw: String = "",
    val dryRun: Boolean = true,
    val sessionLimit: Int = 100,
    val cooldownMinutes: Int = 15,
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
    private const val KEY_DRY_RUN = "dry_run"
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
            dryRun = sp.getBoolean(KEY_DRY_RUN, true),
            sessionLimit = sp.getInt(KEY_SESSION_LIMIT, 100).coerceAtLeast(0),
            cooldownMinutes = sp.getInt(KEY_COOLDOWN_MINUTES, 15).coerceIn(0, 180),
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
            .putBoolean(KEY_DRY_RUN, s.dryRun)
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
}
