package com.cleaner.tiktokfollower

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.card.MaterialCardView
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var tvAccessStatus: TextView
    private lateinit var tvOverlayStatus: TextView
    private lateinit var btnEnableAccess: MaterialCardView
    private lateinit var btnEnableOverlay: MaterialCardView
    private lateinit var etTargetCount: EditText
    private lateinit var etMinDelay: EditText
    private lateinit var etMaxDelay: EditText
    private lateinit var etWhitelist: EditText
    private lateinit var cbScanChecklist: MaterialSwitch
    private lateinit var cbConfirmBeforeDelete: MaterialSwitch
    private lateinit var etSessionLimit: EditText
    private lateinit var etCooldownMinutes: EditText
    private lateinit var cbNonMutualOnly: MaterialSwitch
    private lateinit var cbRememberSkipped: MaterialSwitch
    private lateinit var tvStatSessionUnfollow: TextView
    private lateinit var tvStatSessionSkipped: TextView
    private lateinit var tvStatSessionFailed: TextView
    private lateinit var tvStatTotalUnfollow: TextView
    private lateinit var tvStatTotalSkipped: TextView
    private lateinit var tvStatTotalFailed: TextView
    private lateinit var btnResetStats: MaterialButton
    private lateinit var etUsernameFilter: EditText
    private lateinit var etCustomMoreKeywords: EditText
    private lateinit var etCustomRemoveKeywords: EditText
    private lateinit var tvHistoryLog: TextView
    private lateinit var rgOrderMode: MaterialButtonToggleGroup
    private lateinit var rbTop: MaterialButton
    private lateinit var rbRandom: MaterialButton
    private lateinit var rbBottom: MaterialButton
    private lateinit var btnHeaderUpdate: MaterialButton
    private lateinit var cardUpdateBanner: View
    private lateinit var tvUpdateTitle: TextView
    private lateinit var tvUpdateSubtitle: TextView
    private lateinit var btnBannerUpdate: MaterialButton
    private lateinit var btnBannerDismiss: View
    private lateinit var layoutUpdatePrompt: View
    private lateinit var layoutUpdateProgress: View
    private lateinit var tvDownloadStatus: TextView
    private lateinit var tvDownloadPercent: TextView
    private lateinit var pbUpdateProgress: ProgressBar
    private lateinit var tvDownloadBytes: TextView
    private lateinit var btnCancelDownload: View
    private lateinit var tvAppVersion: TextView
    private lateinit var btnCheckUpdate: MaterialButton
    private lateinit var tvTargetEstimate: TextView
    private lateinit var tvDelayWarning: TextView
    private lateinit var btnSpeedSlow: MaterialButton
    private lateinit var btnSpeedNormal: MaterialButton
    private lateinit var btnSpeedFast: MaterialButton
    private lateinit var cardScanChecklist: MaterialCardView
    private lateinit var tvScanSummary: TextView
    private lateinit var btnClearScan: MaterialButton
    private lateinit var tvScanEmpty: TextView
    private lateinit var layoutScanContent: View
    private lateinit var etScanSearch: EditText
    private lateinit var btnScanSelectAll: MaterialButton
    private lateinit var btnScanUnselectAll: MaterialButton
    private lateinit var btnScanToWhitelist: MaterialButton
    private lateinit var rvScanChecklist: RecyclerView
    private lateinit var btnExecuteChecklist: MaterialButton
    private lateinit var btnFilterAll: MaterialButton
    private lateinit var btnFilterUnfollow: MaterialButton
    private lateinit var btnFilterSkip: MaterialButton
    private lateinit var btnFilterFail: MaterialButton

    private val uiScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var latestUpdateInfo: AppUpdateInfo? = null
    private var activeHistoryFilter: String = "ALL"
    private val scannedAccounts = mutableListOf<ScannedAccount>()
    private var scanSearchQuery: String = ""
    private lateinit var scanAdapter: ScanChecklistAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvAccessStatus = findViewById(R.id.tvAccessStatus)
        tvOverlayStatus = findViewById(R.id.tvOverlayStatus)
        btnEnableAccess = findViewById(R.id.btnEnableAccess)
        btnEnableOverlay = findViewById(R.id.btnEnableOverlay)
        etTargetCount = findViewById(R.id.etTargetCount)
        etMinDelay = findViewById(R.id.etMinDelay)
        etMaxDelay = findViewById(R.id.etMaxDelay)
        etWhitelist = findViewById(R.id.etWhitelist)
        cbScanChecklist = findViewById(R.id.cbScanChecklist)
        cbConfirmBeforeDelete = findViewById(R.id.cbConfirmBeforeDelete)
        etSessionLimit = findViewById(R.id.etSessionLimit)
        etCooldownMinutes = findViewById(R.id.etCooldownMinutes)
        cbNonMutualOnly = findViewById(R.id.cbNonMutualOnly)
        cbRememberSkipped = findViewById(R.id.cbRememberSkipped)
        tvStatSessionUnfollow = findViewById(R.id.tvStatSessionUnfollow)
        tvStatSessionSkipped = findViewById(R.id.tvStatSessionSkipped)
        tvStatSessionFailed = findViewById(R.id.tvStatSessionFailed)
        tvStatTotalUnfollow = findViewById(R.id.tvStatTotalUnfollow)
        tvStatTotalSkipped = findViewById(R.id.tvStatTotalSkipped)
        tvStatTotalFailed = findViewById(R.id.tvStatTotalFailed)
        btnResetStats = findViewById(R.id.btnResetStats)
        etUsernameFilter = findViewById(R.id.etUsernameFilter)
        etCustomMoreKeywords = findViewById(R.id.etCustomMoreKeywords)
        etCustomRemoveKeywords = findViewById(R.id.etCustomRemoveKeywords)
        tvHistoryLog = findViewById(R.id.tvHistoryLog)
        rgOrderMode = findViewById(R.id.rgOrderMode)
        rbTop = findViewById(R.id.rbTop)
        rbRandom = findViewById(R.id.rbRandom)
        rbBottom = findViewById(R.id.rbBottom)
        btnHeaderUpdate = findViewById(R.id.btnHeaderUpdate)
        cardUpdateBanner = findViewById(R.id.cardUpdateBanner)
        tvUpdateTitle = findViewById(R.id.tvUpdateTitle)
        tvUpdateSubtitle = findViewById(R.id.tvUpdateSubtitle)
        btnBannerUpdate = findViewById(R.id.btnBannerUpdate)
        btnBannerDismiss = findViewById(R.id.btnBannerDismiss)
        layoutUpdatePrompt = findViewById(R.id.layoutUpdatePrompt)
        layoutUpdateProgress = findViewById(R.id.layoutUpdateProgress)
        tvDownloadStatus = findViewById(R.id.tvDownloadStatus)
        tvDownloadPercent = findViewById(R.id.tvDownloadPercent)
        pbUpdateProgress = findViewById(R.id.pbUpdateProgress)
        tvDownloadBytes = findViewById(R.id.tvDownloadBytes)
        btnCancelDownload = findViewById(R.id.btnCancelDownload)
        tvAppVersion = findViewById(R.id.tvAppVersion)
        btnCheckUpdate = findViewById(R.id.btnCheckUpdate)
        tvTargetEstimate = findViewById(R.id.tvTargetEstimate)
        tvDelayWarning = findViewById(R.id.tvDelayWarning)
        btnSpeedSlow = findViewById(R.id.btnSpeedSlow)
        btnSpeedNormal = findViewById(R.id.btnSpeedNormal)
        btnSpeedFast = findViewById(R.id.btnSpeedFast)
        cardScanChecklist = findViewById(R.id.cardScanChecklist)
        tvScanSummary = findViewById(R.id.tvScanSummary)
        btnClearScan = findViewById(R.id.btnClearScan)
        tvScanEmpty = findViewById(R.id.tvScanEmpty)
        layoutScanContent = findViewById(R.id.layoutScanContent)
        etScanSearch = findViewById(R.id.etScanSearch)
        btnScanSelectAll = findViewById(R.id.btnScanSelectAll)
        btnScanUnselectAll = findViewById(R.id.btnScanUnselectAll)
        btnScanToWhitelist = findViewById(R.id.btnScanToWhitelist)
        rvScanChecklist = findViewById(R.id.rvScanChecklist)
        btnExecuteChecklist = findViewById(R.id.btnExecuteChecklist)
        btnFilterAll = findViewById(R.id.btnFilterAll)
        btnFilterUnfollow = findViewById(R.id.btnFilterUnfollow)
        btnFilterSkip = findViewById(R.id.btnFilterSkip)
        btnFilterFail = findViewById(R.id.btnFilterFail)

        loadSettingsToUI()
        updateOrderButtonStyles(rgOrderMode.checkedButtonId)
        rgOrderMode.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) updateOrderButtonStyles(checkedId)
        }

        btnSpeedSlow.setOnClickListener { applySpeedPreset(6, 10) }
        btnSpeedNormal.setOnClickListener { applySpeedPreset(4, 8) }
        btnSpeedFast.setOnClickListener { applySpeedPreset(2, 4) }

        findViewById<Button>(R.id.btnTargetMinus).setOnClickListener {
            val cur = etTargetCount.text.toString().trim().toIntOrNull() ?: 30
            etTargetCount.setText((cur - 10).coerceAtLeast(0).toString())
        }
        findViewById<Button>(R.id.btnTargetPlus).setOnClickListener {
            val cur = etTargetCount.text.toString().trim().toIntOrNull() ?: 0
            etTargetCount.setText((cur + 10).toString())
        }
        scanAdapter = ScanChecklistAdapter { key, checked ->
            val idx = scannedAccounts.indexOfFirst { it.key == key }
            if (idx >= 0) {
                scannedAccounts[idx] = scannedAccounts[idx].copy(selected = checked)
                CleanerConfig.saveScannedAccounts(this, scannedAccounts)
                updateScanSummaryUI()
            }
        }
        rvScanChecklist.layoutManager = LinearLayoutManager(this)
        rvScanChecklist.adapter = scanAdapter

        cbScanChecklist.setOnCheckedChangeListener { _, _ ->
            saveSettingsFromUI()
            refreshScanChecklist()
        }

        cbRememberSkipped.setOnCheckedChangeListener { _, isChecked ->
            if (!isChecked) {
                CleanerConfig.clearRememberedSkippedKeys(this)
            }
            saveSettingsFromUI()
        }

        btnResetStats.setOnClickListener {
            CleanerConfig.resetAllStats(this)
            refreshStatsUI()
            Toast.makeText(this, "Statistik direset", Toast.LENGTH_SHORT).show()
        }

        etScanSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                scanSearchQuery = s?.toString()?.trim()?.lowercase() ?: ""
                renderScanList()
            }
        })

        btnScanSelectAll.setOnClickListener { setAllScanSelection(true) }
        btnScanUnselectAll.setOnClickListener { setAllScanSelection(false) }
        btnScanToWhitelist.setOnClickListener { moveUncheckedToWhitelist() }
        btnClearScan.setOnClickListener {
            CleanerConfig.clearScannedAccounts(this)
            scannedAccounts.clear()
            refreshScanChecklist()
            Toast.makeText(this, "Hasil scan dihapus", Toast.LENGTH_SHORT).show()
        }
        btnExecuteChecklist.setOnClickListener {
            val selectedCount = scannedAccounts.count { it.selected }
            if (selectedCount <= 0) {
                Toast.makeText(this, "Centang minimal 1 akun terlebih dahulu", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            CleanerConfig.saveScannedAccounts(this, scannedAccounts)
            CleanerConfig.setPendingChecklistExec(this, true)
            launchTikTokWithOverlay()
        }

        btnFilterAll.setOnClickListener { setHistoryFilter("ALL") }
        btnFilterUnfollow.setOnClickListener { setHistoryFilter("UNFOLLOW") }
        btnFilterSkip.setOnClickListener { setHistoryFilter("LEWATI") }
        btnFilterFail.setOnClickListener { setHistoryFilter("GAGAL") }

        val estimateWatcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                updateEstimateAndWarnings()
            }
        }
        etTargetCount.addTextChangedListener(estimateWatcher)
        etMinDelay.addTextChangedListener(estimateWatcher)
        etMaxDelay.addTextChangedListener(estimateWatcher)
        updateEstimateAndWarnings()

        findViewById<Button>(R.id.btnPreset10).setOnClickListener { etTargetCount.setText("10") }
        findViewById<Button>(R.id.btnPreset50).setOnClickListener { etTargetCount.setText("50") }
        findViewById<Button>(R.id.btnPreset100).setOnClickListener { etTargetCount.setText("100") }
        findViewById<Button>(R.id.btnPreset500).setOnClickListener { etTargetCount.setText("500") }
        findViewById<Button>(R.id.btnPresetAll).setOnClickListener { etTargetCount.setText("0") }

        btnEnableAccess.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        btnEnableOverlay.setOnClickListener {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName"),
            )
            startActivity(intent)
        }

        findViewById<Button>(R.id.btnSaveAndOpenTikTok).setOnClickListener {
            CleanerConfig.setPendingChecklistExec(this, false)
            launchTikTokWithOverlay()
        }

        findViewById<Button>(R.id.btnHideOverlay).setOnClickListener {
            FollowerCleanerService.instance?.hideFloatingPanel()
            Toast.makeText(this, "Panel mengambang disembunyikan", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnCopyHistory).setOnClickListener {
            val log = CleanerConfig.loadHistory(this)
            if (log.isBlank()) {
                Toast.makeText(this, "Belum ada aktivitas tercatat", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("Tiktok Cleaner Log", log))
            Toast.makeText(this, "Riwayat disalin", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnClearHistory).setOnClickListener {
            CleanerConfig.clearHistory(this)
            refreshHistoryLog()
            Toast.makeText(this, "Riwayat dihapus", Toast.LENGTH_SHORT).show()
        }

        val svHistoryLog = findViewById<View>(R.id.svHistoryLog)
        svHistoryLog.setOnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_DOWN || event.action == MotionEvent.ACTION_MOVE) {
                v.parent.requestDisallowInterceptTouchEvent(true)
            }
            false
        }

        val tvAdvancedToggle = findViewById<TextView>(R.id.tvAdvancedToggle)
        val layoutAdvancedContent = findViewById<View>(R.id.layoutAdvancedContent)
        if (etUsernameFilter.text.isNotBlank() ||
            etCustomMoreKeywords.text.isNotBlank() ||
            etCustomRemoveKeywords.text.isNotBlank()
        ) {
            layoutAdvancedContent.visibility = View.VISIBLE
            tvAdvancedToggle.text = "▾ Pengaturan Lanjutan (Aktif)"
        }
        tvAdvancedToggle.setOnClickListener {
            val expanding = layoutAdvancedContent.visibility != View.VISIBLE
            layoutAdvancedContent.visibility = if (expanding) View.VISIBLE else View.GONE
            tvAdvancedToggle.text = if (expanding) {
                "▾ Pengaturan Lanjutan (Opsional)"
            } else {
                "▸ Pengaturan Lanjutan (Opsional)"
            }
        }

        val (_, verName) = UpdateChecker.getCurrentVersion(this)
        tvAppVersion.text = "Versi $verName"

        btnHeaderUpdate.setOnClickListener {
            latestUpdateInfo?.let { showUpdateDialog(it) }
        }
        btnBannerUpdate.setOnClickListener {
            latestUpdateInfo?.let { showUpdateDialog(it) }
        }
        btnBannerDismiss.setOnClickListener {
            cardUpdateBanner.visibility = View.GONE
        }
        btnCheckUpdate.setOnClickListener {
            runUpdateCheck(force = true)
        }
        showWhatsNewIfNeeded()
        runUpdateCheck(force = false)
    }

    override fun onDestroy() {
        super.onDestroy()
        uiScope.cancel()
    }

    override fun onResume() {
        super.onResume()
        refreshPermissionStatus()
        refreshHistoryLog()
        refreshScanChecklist()
        refreshStatsUI()
    }

    override fun onPause() {
        super.onPause()
        saveSettingsFromUI()
    }

    private fun loadSettingsToUI() {
        val s = CleanerConfig.load(this)
        etTargetCount.setText(s.targetCount.toString())
        etMinDelay.setText(s.minDelaySec.toString())
        etMaxDelay.setText(s.maxDelaySec.toString())
        etWhitelist.setText(s.whitelistRaw)
        cbScanChecklist.isChecked = s.scanChecklistMode
        cbConfirmBeforeDelete.isChecked = s.confirmBeforeDelete
        etSessionLimit.setText(s.sessionLimit.toString())
        etCooldownMinutes.setText(s.cooldownMinutes.toString())
        cbNonMutualOnly.isChecked = s.nonMutualOnly
        cbRememberSkipped.isChecked = s.rememberSkipped
        etUsernameFilter.setText(s.usernameFilterRaw)
        etCustomMoreKeywords.setText(s.customMoreKeywordsRaw)
        etCustomRemoveKeywords.setText(s.customRemoveKeywordsRaw)
        refreshHistoryLog()
        when (s.orderMode) {
            CleanerSettings.ORDER_RANDOM -> rgOrderMode.check(R.id.rbRandom)
            CleanerSettings.ORDER_BOTTOM -> rgOrderMode.check(R.id.rbBottom)
            else -> rgOrderMode.check(R.id.rbTop)
        }
        updateOrderButtonStyles(rgOrderMode.checkedButtonId)
        updateEstimateAndWarnings()
        refreshScanChecklist()
        refreshStatsUI()
    }

    private fun saveSettingsFromUI() {
        val target = etTargetCount.text.toString().trim().toIntOrNull() ?: 30
        val minD = etMinDelay.text.toString().trim().toIntOrNull() ?: 4
        val maxD = etMaxDelay.text.toString().trim().toIntOrNull() ?: 8
        val sessionLimit = etSessionLimit.text.toString().trim().toIntOrNull() ?: 125
        val cooldownMinutes = etCooldownMinutes.text.toString().trim().toIntOrNull() ?: 5
        val order = when (rgOrderMode.checkedButtonId) {
            R.id.rbRandom -> CleanerSettings.ORDER_RANDOM
            R.id.rbBottom -> CleanerSettings.ORDER_BOTTOM
            else -> CleanerSettings.ORDER_TOP
        }
        CleanerConfig.save(
            this,
            CleanerSettings(
                targetCount = target,
                minDelaySec = minD,
                maxDelaySec = maxD,
                orderMode = order,
                whitelistRaw = etWhitelist.text.toString(),
                scanChecklistMode = cbScanChecklist.isChecked,
                rememberSkipped = cbRememberSkipped.isChecked,
                confirmBeforeDelete = cbConfirmBeforeDelete.isChecked,
                sessionLimit = sessionLimit,
                cooldownMinutes = cooldownMinutes,
                nonMutualOnly = cbNonMutualOnly.isChecked,
                usernameFilterRaw = etUsernameFilter.text.toString(),
                customMoreKeywordsRaw = etCustomMoreKeywords.text.toString(),
                customRemoveKeywordsRaw = etCustomRemoveKeywords.text.toString(),
            ),
        )
    }

    private fun applySpeedPreset(minSec: Int, maxSec: Int) {
        etMinDelay.setText(minSec.toString())
        etMaxDelay.setText(maxSec.toString())
        updateEstimateAndWarnings()
    }

    private fun updateEstimateAndWarnings() {
        val target = etTargetCount.text.toString().trim().toIntOrNull() ?: 0
        val minD = (etMinDelay.text.toString().trim().toIntOrNull() ?: 4).coerceAtLeast(1)
        val maxD = (etMaxDelay.text.toString().trim().toIntOrNull() ?: 8).coerceAtLeast(minD)

        tvDelayWarning.visibility = if (minD < 4) View.VISIBLE else View.GONE

        val activePreset = when {
            minD == 6 && maxD == 10 -> btnSpeedSlow
            minD == 4 && maxD == 8 -> btnSpeedNormal
            minD == 2 && maxD == 4 -> btnSpeedFast
            else -> null
        }
        for (btn in listOf(btnSpeedSlow, btnSpeedNormal, btnSpeedFast)) {
            val isSelected = btn == activePreset
            btn.setStrokeColorResource(if (isSelected) R.color.accent_cyan else R.color.border_dark)
            btn.setTextColor(
                ContextCompat.getColor(
                    this,
                    if (isSelected) R.color.accent_cyan else R.color.text_secondary
                )
            )
        }

        if (target <= 0) {
            tvTargetEstimate.text = "⏱ Estimasi selesai: menyesuaikan jumlah akun"
            return
        }
        val avgSec = (minD + maxD) / 2.0
        val totalSec = (target * avgSec).toInt()
        val estimateText = when {
            totalSec < 60 -> "~$totalSec detik"
            totalSec < 3600 -> "~${(totalSec + 30) / 60} menit"
            else -> {
                val hrs = totalSec / 3600
                val mins = (totalSec % 3600) / 60
                if (mins > 0) "~$hrs jam $mins menit" else "~$hrs jam"
            }
        }
        tvTargetEstimate.text = "⏱ Estimasi selesai: $estimateText (jeda $minD–$maxD dtk)"
    }

    private fun updateOrderButtonStyles(checkedId: Int) {
        val buttons = listOf(rbTop, rbRandom, rbBottom)
        for (btn in buttons) {
            val selected = btn.id == checkedId
            btn.setBackgroundColor(
                ContextCompat.getColor(this, if (selected) R.color.border_dark else R.color.bg_dark)
            )
            btn.setTextColor(
                ContextCompat.getColor(this, if (selected) R.color.accent_cyan else R.color.text_secondary)
            )
        }
    }

    private fun setHistoryFilter(filter: String) {
        activeHistoryFilter = filter
        val mapping = listOf(
            "ALL" to btnFilterAll,
            "UNFOLLOW" to btnFilterUnfollow,
            "LEWATI" to btnFilterSkip,
            "GAGAL" to btnFilterFail,
        )
        for ((key, btn) in mapping) {
            val active = key == filter
            btn.setStrokeColorResource(if (active) R.color.accent_cyan else R.color.border_dark)
            btn.setTextColor(
                ContextCompat.getColor(this, if (active) R.color.accent_cyan else R.color.text_secondary)
            )
        }
        refreshHistoryLog()
    }

    private fun refreshHistoryLog() {
        val log = CleanerConfig.loadHistory(this)
        if (log.isBlank()) {
            tvHistoryLog.text = "Belum ada aktivitas tercatat"
            return
        }
        val filtered = when (activeHistoryFilter) {
            "UNFOLLOW" -> log.lines().filter { it.contains("UNFOLLOW") || it.contains("SCAN") }
            "LEWATI" -> log.lines().filter { it.contains("LEWATI") }
            "GAGAL" -> log.lines().filter { it.contains("GAGAL") || it.contains("STOP") }
            else -> log.lines()
        }
        tvHistoryLog.text = if (filtered.isEmpty()) {
            "Tidak ada catatan untuk filter ini"
        } else {
            filtered.joinToString("\n")
        }
    }

    private fun isAccessibilityEnabledInSettings(): Boolean {
        val enabled = Settings.Secure.getInt(
            contentResolver,
            Settings.Secure.ACCESSIBILITY_ENABLED,
            0
        ) == 1
        if (!enabled) return false
        val services = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val fullName = "$packageName/${FollowerCleanerService::class.java.name}"
        val shortName = "$packageName/.${FollowerCleanerService::class.java.simpleName}"
        return services.split(':').any {
            it.equals(fullName, ignoreCase = true) || it.equals(shortName, ignoreCase = true)
        }
    }

    private fun refreshPermissionStatus() {
        val serviceConnected = FollowerCleanerService.instance != null
        val enabledInSettings = isAccessibilityEnabledInSettings()
        val overlayActive = Settings.canDrawOverlays(this)

        tvAccessStatus.text = when {
            serviceConnected -> "● Aktif"
            enabledInSettings -> "● Perlu Restart"
            else -> "● Belum Aktif"
        }
        tvAccessStatus.setTextColor(
            ContextCompat.getColor(this, if (serviceConnected) R.color.accent_cyan else R.color.accent_pink)
        )
        btnEnableAccess.strokeColor = ContextCompat.getColor(
            this,
            if (serviceConnected) R.color.accent_cyan else R.color.border_dark
        )

        tvOverlayStatus.text = if (overlayActive) {
            "● Aktif"
        } else {
            "● Belum Aktif"
        }
        tvOverlayStatus.setTextColor(
            ContextCompat.getColor(this, if (overlayActive) R.color.accent_cyan else R.color.accent_pink)
        )
        btnEnableOverlay.strokeColor = ContextCompat.getColor(
            this,
            if (overlayActive) R.color.accent_cyan else R.color.border_dark
        )
    }

    private fun runUpdateCheck(force: Boolean) {
        if (force) {
            btnCheckUpdate.isEnabled = false
            btnCheckUpdate.text = "Memeriksa..."
        }
        uiScope.launch {
            try {
                when (val result = UpdateChecker.checkForUpdate(this@MainActivity, force = force)) {
                    is UpdateCheckResult.Available -> {
                        latestUpdateInfo = result.info
                        btnHeaderUpdate.text = "↑ v${result.info.versionName}"
                        btnHeaderUpdate.visibility = View.VISIBLE
                        tvUpdateTitle.text = "Pembaruan Tersedia (v${result.info.versionName})"
                        tvUpdateSubtitle.text = result.info.changelog.replace("\n", " • ")
                        if (force) {
                            showUpdateDialog(result.info)
                        }
                    }
                    is UpdateCheckResult.UpToDate -> {
                        if (force) {
                            Toast.makeText(
                                this@MainActivity,
                                "Aplikasi sudah versi terbaru (v${result.currentVersionName})",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                    is UpdateCheckResult.Failed -> {
                        if (force) {
                            Toast.makeText(this@MainActivity, result.reason, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            } finally {
                if (force) {
                    btnCheckUpdate.isEnabled = true
                    btnCheckUpdate.text = "Cek Pembaruan"
                }
            }
        }
    }

    private fun showWhatsNewIfNeeded() {
        if (!UpdateChecker.shouldShowWhatsNew(this)) return
        val (_, verName) = UpdateChecker.getCurrentVersion(this)
        val notes = UpdateChecker.getWhatsNewText(this)
        UpdateChecker.markWhatsNewSeen(this)
        MaterialAlertDialogBuilder(this)
            .setTitle("Apa yang Baru di v$verName")
            .setMessage(notes)
            .setPositiveButton("Mengerti", null)
            .show()
    }

    private fun showUpdateDialog(info: AppUpdateInfo) {
        val builder = MaterialAlertDialogBuilder(this)
            .setTitle("Pembaruan v${info.versionName}")
            .setMessage(info.changelog)
            .setPositiveButton("Unduh di Browser") { _, _ ->
                openDownloadUrl(info.apkUrl)
            }
            .setNegativeButton("Nanti", null)
        if (!info.isMandatory) {
            builder.setNeutralButton("Lewati Versi") { _, _ ->
                UpdateChecker.skipVersion(this, info.versionCode)
                btnHeaderUpdate.visibility = View.GONE
                cardUpdateBanner.visibility = View.GONE
            }
        }
        builder.show()
    }

    private fun openDownloadUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            Toast.makeText(this, "Tidak dapat membuka browser untuk mengunduh", Toast.LENGTH_SHORT).show()
        }
    }

    private fun launchTikTokWithOverlay() {
        saveSettingsFromUI()
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Aktifkan izin Panel Mengambang terlebih dahulu", Toast.LENGTH_SHORT).show()
            return
        }
        val service = FollowerCleanerService.instance
        if (service == null) {
            val msg = if (isAccessibilityEnabledInSettings()) {
                "Aksesibilitas aktif di sistem tapi belum tersambung. Matikan lalu nyalakan lagi di menu Aksesibilitas"
            } else {
                "Aktifkan layanan Aksesibilitas terlebih dahulu"
            }
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
            return
        }

        if (service.isRunning()) {
            Toast.makeText(
                this,
                "Proses masih berjalan — hentikan dulu untuk menerapkan pengaturan baru",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            service.showFloatingPanel()
        }
        openTikTokApp()
    }

    private fun refreshStatsUI() {
        val stats = CleanerConfig.loadStats(this)
        tvStatSessionUnfollow.text = stats.sessionUnfollow.toString()
        tvStatSessionSkipped.text = stats.sessionSkipped.toString()
        tvStatSessionFailed.text = stats.sessionFailed.toString()
        tvStatTotalUnfollow.text = "Total: ${stats.totalUnfollow}"
        tvStatTotalSkipped.text = "Total: ${stats.totalSkipped}"
        tvStatTotalFailed.text = "Total: ${stats.totalFailed}"
    }

    private fun refreshScanChecklist() {
        scannedAccounts.clear()
        scannedAccounts.addAll(CleanerConfig.loadScannedAccounts(this))
        val shouldShow = cbScanChecklist.isChecked || scannedAccounts.isNotEmpty()
        cardScanChecklist.visibility = if (shouldShow) View.VISIBLE else View.GONE
        if (!shouldShow) return

        val hasItems = scannedAccounts.isNotEmpty()
        tvScanEmpty.visibility = if (hasItems) View.GONE else View.VISIBLE
        layoutScanContent.visibility = if (hasItems) View.VISIBLE else View.GONE
        btnClearScan.visibility = if (hasItems) View.VISIBLE else View.GONE
        updateScanSummaryUI()
        renderScanList()
    }

    private fun renderScanList() {
        val visible = if (scanSearchQuery.isEmpty()) {
            scannedAccounts.toList()
        } else {
            scannedAccounts.filter {
                it.displayLabel.lowercase().contains(scanSearchQuery) ||
                    (it.matchKey?.contains(scanSearchQuery) == true)
            }
        }
        scanAdapter.submitList(visible)
    }

    private fun updateScanSummaryUI() {
        val total = scannedAccounts.size
        val selected = scannedAccounts.count { it.selected }
        tvScanSummary.text = "$selected/$total dipilih"
        btnExecuteChecklist.text = "Eksekusi Terpilih ($selected)"
        btnExecuteChecklist.isEnabled = selected > 0
    }

    private fun setAllScanSelection(selected: Boolean) {
        val query = scanSearchQuery
        for (i in scannedAccounts.indices) {
            val item = scannedAccounts[i]
            val matches = query.isEmpty() ||
                item.displayLabel.lowercase().contains(query) ||
                (item.matchKey?.contains(query) == true)
            if (matches) {
                scannedAccounts[i] = item.copy(selected = selected)
            }
        }
        CleanerConfig.saveScannedAccounts(this, scannedAccounts)
        updateScanSummaryUI()
        renderScanList()
    }

    private fun moveUncheckedToWhitelist() {
        val unchecked = scannedAccounts.filter { !it.selected }
        if (unchecked.isEmpty()) {
            Toast.makeText(this, "Tidak ada akun yang tidak dicentang", Toast.LENGTH_SHORT).show()
            return
        }
        val existingSet = CleanerConfig.load(this).whitelistSet()
        val toAdd = unchecked.map { it.displayLabel.trim() }
            .filter { it.isNotEmpty() && it.removePrefix("@").lowercase() !in existingSet }
            .distinct()
        if (toAdd.isNotEmpty()) {
            val currentRaw = etWhitelist.text.toString().trim()
            val merged = if (currentRaw.isEmpty()) {
                toAdd.joinToString(", ")
            } else {
                "$currentRaw, ${toAdd.joinToString(", ")}"
            }
            etWhitelist.setText(merged)
            saveSettingsFromUI()
        }
        scannedAccounts.removeAll { !it.selected }
        CleanerConfig.saveScannedAccounts(this, scannedAccounts)
        refreshScanChecklist()
        Toast.makeText(this, "${unchecked.size} akun dipindahkan ke Whitelist", Toast.LENGTH_SHORT).show()
    }

    private fun openTikTokApp() {
        val packages = listOf("com.ss.android.ugc.trill", "com.zhiliaoapp.musically")
        for (pkg in packages) {
            val launchIntent = packageManager.getLaunchIntentForPackage(pkg)
            if (launchIntent != null) {
                startActivity(launchIntent)
                return
            }
        }
        Toast.makeText(this, "Aplikasi TikTok tidak ditemukan di HP ini", Toast.LENGTH_LONG).show()
    }

    private class ScanChecklistAdapter(
        private val onToggle: (String, Boolean) -> Unit,
    ) : RecyclerView.Adapter<ScanChecklistAdapter.VH>() {

        private val items = mutableListOf<ScannedAccount>()

        fun submitList(newItems: List<ScannedAccount>) {
            items.clear()
            items.addAll(newItems)
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_scan_account, parent, false)
            return VH(view)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            holder.cb.setOnCheckedChangeListener(null)
            holder.cb.isChecked = item.selected
            holder.tvName.text = item.displayLabel
            holder.tvMutual.visibility = if (item.isMutual) View.VISIBLE else View.GONE
            holder.cb.setOnCheckedChangeListener { _, isChecked ->
                onToggle(item.key, isChecked)
            }
            holder.itemView.setOnClickListener {
                holder.cb.isChecked = !holder.cb.isChecked
            }
        }

        override fun getItemCount(): Int = items.size

        class VH(view: View) : RecyclerView.ViewHolder(view) {
            val cb: MaterialCheckBox = view.findViewById(R.id.cbScanItem)
            val tvName: TextView = view.findViewById(R.id.tvScanItemName)
            val tvMutual: TextView = view.findViewById(R.id.tvScanItemMutual)
        }
    }
}
