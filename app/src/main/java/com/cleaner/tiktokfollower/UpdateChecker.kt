package com.cleaner.tiktokfollower

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val changelog: String,
    val apkUrl: String,
    val isMandatory: Boolean = false,
)

sealed class UpdateCheckResult {
    data class Available(val info: AppUpdateInfo) : UpdateCheckResult()
    data class UpToDate(val currentVersionName: String) : UpdateCheckResult()
    data class Failed(val reason: String) : UpdateCheckResult()
}

object UpdateChecker {
    const val UPDATE_MANIFEST_URL =
        "https://raw.githubusercontent.com/erdypwr/tiktok-cleaner/main/version.json"

    private const val PREF_NAME = "tt_update_prefs"
    private const val KEY_LAST_CHECK_MS = "last_check_ms"
    private const val KEY_SKIPPED_VERSION = "skipped_version_code"
    private const val KEY_CACHED_JSON = "cached_update_json"
    private const val KEY_LAST_SEEN_VERSION = "last_seen_version_code"
    private const val AUTO_CHECK_INTERVAL_MS = 6L * 60L * 60L * 1000L
    private const val TIMEOUT_MS = 4500

    fun getCurrentVersion(context: Context): Pair<Int, String> {
        return try {
            val pInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pInfo.longVersionCode.toInt()
            } else {
                @Suppress("DEPRECATION")
                pInfo.versionCode
            }
            Pair(code, pInfo.versionName ?: "1.0.0")
        } catch (_: Exception) {
            Pair(1, "1.0.0")
        }
    }

    fun skipVersion(context: Context, versionCode: Int) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_SKIPPED_VERSION, versionCode)
            .apply()
    }

    fun shouldShowWhatsNew(context: Context): Boolean {
        val (currentCode, _) = getCurrentVersion(context)
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val lastSeen = sp.getInt(KEY_LAST_SEEN_VERSION, -1)
        return lastSeen < currentCode
    }

    fun markWhatsNewSeen(context: Context) {
        val (currentCode, _) = getCurrentVersion(context)
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_LAST_SEEN_VERSION, currentCode)
            .apply()
    }

    fun getWhatsNewText(context: Context): String {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val cached = sp.getString(KEY_CACHED_JSON, null)
        val (currentCode, _) = getCurrentVersion(context)
        if (!cached.isNullOrBlank()) {
            val parsed = parseManifest(cached)
            if (parsed != null && parsed.versionCode == currentCode && parsed.changelog.isNotBlank()) {
                return parsed.changelog
            }
        }
        return "• Deteksi langsung tombol Mengikuti\n" +
            "• Scroll 44% lebih presisi tanpa ada baris terlewat\n" +
            "• Tombol ⚙ kembali ke aplikasi & simpan posisi panel\n" +
            "• Cek pembaruan in-app dengan progress unduhan"
    }

    suspend fun checkForUpdate(context: Context, force: Boolean = false): UpdateCheckResult {
        val (currentCode, currentName) = getCurrentVersion(context)
        if (UPDATE_MANIFEST_URL.contains("USERNAME/REPO")) {
            return if (force) {
                UpdateCheckResult.Failed("URL manifest pembaruan belum dikonfigurasi")
            } else {
                UpdateCheckResult.UpToDate(currentName)
            }
        }

        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val lastCheck = sp.getLong(KEY_LAST_CHECK_MS, 0L)
        val skippedCode = sp.getInt(KEY_SKIPPED_VERSION, -1)

        if (!force && now - lastCheck < AUTO_CHECK_INTERVAL_MS) {
            val cached = sp.getString(KEY_CACHED_JSON, null)
            if (!cached.isNullOrBlank()) {
                val parsed = parseManifest(cached)
                if (parsed != null && parsed.versionCode > currentCode) {
                    if (parsed.isMandatory || parsed.versionCode != skippedCode) {
                        return UpdateCheckResult.Available(parsed)
                    }
                }
                return UpdateCheckResult.UpToDate(currentName)
            }
        }

        val rawJson = withContext(Dispatchers.IO) {
            fetchManifestJson(UPDATE_MANIFEST_URL)
        } ?: return UpdateCheckResult.Failed("Tidak dapat terhubung ke server pembaruan")

        val parsed = parseManifest(rawJson)
            ?: return UpdateCheckResult.Failed("Format info pembaruan tidak valid")

        sp.edit()
            .putLong(KEY_LAST_CHECK_MS, now)
            .putString(KEY_CACHED_JSON, rawJson)
            .apply()

        if (parsed.versionCode > currentCode) {
            if (force || parsed.isMandatory || parsed.versionCode != skippedCode) {
                return UpdateCheckResult.Available(parsed)
            }
        }
        return UpdateCheckResult.UpToDate(currentName)
    }

    private fun fetchManifestJson(urlStr: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun parseManifest(raw: String): AppUpdateInfo? {
        return try {
            val obj = JSONObject(raw)
            val code = obj.optInt("versionCode", -1)
            val name = obj.optString("versionName", "").trim()
            val apkUrl = obj.optString("apkUrl", "").trim()
            val changelog = obj.optString("changelog", "Perbaikan dan peningkatan stabilitas").trim()
            val mandatory = obj.optBoolean("mandatory", false)
            if (code <= 0 || name.isEmpty() || !apkUrl.startsWith("https://")) {
                null
            } else {
                AppUpdateInfo(
                    versionCode = code,
                    versionName = name,
                    changelog = changelog,
                    apkUrl = apkUrl,
                    isMandatory = mandatory,
                )
            }
        } catch (_: Exception) {
            null
        }
    }
}
