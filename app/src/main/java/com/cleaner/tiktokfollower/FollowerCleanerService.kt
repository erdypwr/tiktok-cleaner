package com.cleaner.tiktokfollower

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.graphics.Rect
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class FollowerCleanerService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var cleanerJob: Job? = null
    private var overlay: FloatingOverlayManager? = null
    @Volatile
    private var isPaused = false
    @Volatile
    private var pendingConfirm: CompletableDeferred<Boolean>? = null
    @Volatile
    private var pendingConfirmLabel: String? = null

    private val followingButtonKeywords = setOf(
        "mengikuti", "following", "teman", "friends", "diminta", "requested"
    )
    private val unfollowConfirmKeywords = listOf(
        "batal mengikuti", "berhenti mengikuti", "unfollow"
    )
    private val mutualKeywords = setOf(
        "teman", "friends", "saling mengikuti"
    )
    private val ignoreSubtitlePhrases = listOf(
        "postingan baru", "new post", "lihat etalase", "view showcase"
    )
    private val ignoreExactLabels = setOf(
        "mengikuti", "following", "ikuti", "follow", "teman", "friends", "diminta", "requested"
    )
    private val captchaKeywords = listOf(
        "verifikasi untuk melanjutkan",
        "verify to continue",
        "terlalu banyak percobaan",
        "too many attempts",
        "terlalu cepat",
        "too fast",
        "coba lagi nanti",
        "try again later",
        "geser puzzle",
        "drag the slider",
    )
    private val tikTokPackages = setOf(
        "com.ss.android.ugc.trill",
        "com.zhiliaoapp.musically",
    )
    private val listScreenTabKeywords = setOf(
        "mengikuti", "following"
    )
    private val listScreenSiblingMarkers = listOf(
        "pengikut", "followers", "teman", "friends", "cari", "search", "diurutkan", "kelola"
    )

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        overlay = FloatingOverlayManager(
            context = this,
            onStartClick = { startCleaning() },
            onPauseToggleClick = { togglePause() },
            onStopClick = { stopCleaning("Dihentikan pengguna") },
            onOpenAppClick = { openMainApp() },
            onCloseClick = { hideFloatingPanel() },
            onConfirmExecuteClick = { resolveConfirmation(true) },
            onConfirmSkipClick = { resolveConfirmation(false) },
        )
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    }

    override fun onInterrupt() {
        stopCleaning("Layanan terhenti")
    }

    override fun onDestroy() {
        super.onDestroy()
        stopCleaning("Layanan ditutup")
        overlay?.hide()
        scope.cancel()
        if (instance === this) instance = null
    }

    fun isRunning(): Boolean = cleanerJob?.isActive == true

    fun showFloatingPanel() {
        if (isRunning()) return
        val settings = CleanerConfig.load(this)
        overlay?.show(settings.targetCount)
    }

    fun hideFloatingPanel() {
        stopCleaning("Panel ditutup")
        overlay?.hide()
    }

    private fun openMainApp() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
        }
        startActivity(intent)
    }

    fun startCleaning() {
        if (cleanerJob?.isActive == true) return
        val initialRoot = rootInActiveWindow
        if (initialRoot == null || !isTikTokForeground(initialRoot)) {
            val msg = "⚠ Buka aplikasi TikTok di daftar Mengikuti dulu"
            overlay?.updateRunning(false)
            overlay?.updateLog(msg)
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            return
        }
        if (!isFollowingListScreen(initialRoot)) {
            val msg = "⚠ Bukan di halaman Mengikuti — buka tab Mengikuti dulu"
            overlay?.updateRunning(false)
            overlay?.updateLog(msg)
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            return
        }

        val settings = CleanerConfig.load(this)
        val isChecklistExec = CleanerConfig.isPendingChecklistExec(this)
        val isScanMode = !isChecklistExec && settings.scanChecklistMode

        val scannedAll = if (isChecklistExec) {
            CleanerConfig.loadScannedAccounts(this).toMutableList()
        } else {
            mutableListOf()
        }
        val selectedAccounts = if (isChecklistExec) scannedAll.filter { it.selected } else emptyList()
        if (isChecklistExec && selectedAccounts.isEmpty()) {
            CleanerConfig.setPendingChecklistExec(this, false)
            val msg = "Tidak ada akun yang dicentang untuk dieksekusi"
            overlay?.updateRunning(false)
            overlay?.updateLog(msg)
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            return
        }

        val selectedKeys = selectedAccounts.map { it.key }.toMutableSet()
        val selectedMatchKeys = selectedAccounts.mapNotNull { it.matchKey }.toMutableSet()
        val targetTotal = if (isChecklistExec) selectedAccounts.size else settings.targetCount
        val unlimited = !isChecklistExec && settings.targetCount == 0

        val whitelist = settings.whitelistSet()
        val usernameFilters = settings.usernameFilterList()
        val activeTargetKeywords = (followingButtonKeywords + settings.customMoreKeywords()).toSet()
        val activeConfirmKeywords = (unfollowConfirmKeywords + settings.customRemoveKeywords()).distinct()

        if (isScanMode) {
            CleanerConfig.clearScannedAccounts(this)
        } else {
            CleanerConfig.resetSessionStats(this)
        }

        val rememberedSkipped = if (!isChecklistExec && settings.rememberSkipped) {
            CleanerConfig.loadRememberedSkippedKeys(this).toMutableSet()
        } else {
            mutableSetOf()
        }

        isPaused = false
        overlay?.updateRunning(true)
        overlay?.updatePaused(false)
        overlay?.updateCounter(0, targetTotal)
        overlay?.updateStats(CleanerConfig.loadStats(this))
        val startMsg = when {
            isChecklistExec -> "Mulai eksekusi ${selectedAccounts.size} akun terpilih..."
            isScanMode -> "Mulai scan daftar Mengikuti..."
            else -> "Mulai unfollow..."
        }
        overlay?.updateLog(startMsg)

        cleanerJob = scope.launch {
            var removed = 0
            var sessionRemoved = 0
            val processedKeys = mutableSetOf<String>()
            if (rememberedSkipped.isNotEmpty()) {
                processedKeys.addAll(rememberedSkipped)
            }
            val scannedList = mutableListOf<ScannedAccount>()
            var emptyScrollCount = 0
            var wrongScreenCount = 0

            try {
                if (!isScanMode && !isChecklistExec) {
                    if (settings.orderMode == CleanerSettings.ORDER_BOTTOM) {
                        overlay?.updateLog("Mode Dari Bawah: scroll ke bawah dulu...")
                        preloadScroll(maxSwipes = 25, activeTargetKeywords = activeTargetKeywords)
                    } else if (settings.orderMode == CleanerSettings.ORDER_RANDOM) {
                        overlay?.updateLog("Mode Acak: scroll beberapa kali dulu...")
                        preloadScroll(maxSwipes = 4, activeTargetKeywords = activeTargetKeywords)
                    }
                }

                while (isActive && (unlimited || removed < targetTotal)) {
                    waitIfPaused()
                    if (!isActive) break

                    val root = rootInActiveWindow
                    if (root == null) {
                        overlay?.updateLog("Menunggu layar TikTok aktif...")
                        delayWithPause(1000)
                        continue
                    }

                    if (!isTikTokForeground(root) || !isFollowingListScreen(root)) {
                        wrongScreenCount += 1
                        if (wrongScreenCount >= 2) {
                            val msg = if (!isTikTokForeground(root)) {
                                "Keluar dari TikTok. Berhenti otomatis"
                            } else {
                                "Keluar dari halaman Mengikuti. Berhenti otomatis"
                            }
                            overlay?.updateLog(msg)
                            recordHistory("STOP: $msg")
                            break
                        }
                        overlay?.updateLog("Pastikan tetap di daftar Mengikuti TikTok...")
                        delayWithPause(900)
                        continue
                    }
                    wrongScreenCount = 0

                    if (hasCaptcha(root)) {
                        overlay?.updateLog("Terdeteksi captcha/limit! Berhenti otomatis")
                        recordHistory("STOP: Terdeteksi captcha/limit")
                        break
                    }

                    val candidates = collectFollowingButtons(root, activeTargetKeywords).filter { cand ->
                        cand.key !in processedKeys
                    }

                    if (candidates.isEmpty()) {
                        val scrollDown = isScanMode || isChecklistExec || settings.orderMode != CleanerSettings.ORDER_BOTTOM
                        performSwipe(scrollDown = scrollDown)
                        delayWithPause(if (isScanMode) 950L else 1300L)
                        emptyScrollCount += 1
                        if (emptyScrollCount >= 4) {
                            overlay?.updateLog(
                                if (isScanMode) "Scan selesai: ${scannedList.size} akun ditemukan"
                                else "Tidak ada tombol Mengikuti lain terdeteksi"
                            )
                            break
                        }
                        continue
                    }

                    emptyScrollCount = 0

                    val chosen = when {
                        isScanMode || isChecklistExec -> candidates.first()
                        settings.orderMode == CleanerSettings.ORDER_BOTTOM -> candidates.last()
                        settings.orderMode == CleanerSettings.ORDER_RANDOM -> candidates[Random.nextInt(candidates.size)]
                        else -> candidates.first()
                    }

                    processedKeys.add(chosen.key)

                    val label = chosen.displayLabel

                    if (isChecklistExec) {
                        val isTarget = chosen.key in selectedKeys ||
                            (chosen.matchKey != null && chosen.matchKey in selectedMatchKeys)
                        if (!isTarget) {
                            delayWithPause(60)
                            continue
                        }
                    } else {
                        if (chosen.matchKey != null && chosen.matchKey in whitelist) {
                            overlay?.updateLog("Lewati $label (whitelist)")
                            if (!isScanMode) {
                                recordHistory("LEWATI $label (whitelist)")
                                overlay?.updateStats(CleanerConfig.incrementStat(this@FollowerCleanerService, skipped = 1))
                            }
                            if (settings.rememberSkipped) {
                                rememberedSkipped.add(chosen.key)
                            }
                            delayWithPause(if (isScanMode) 60 else 400)
                            continue
                        }

                        if (settings.nonMutualOnly && chosen.isMutual) {
                            overlay?.updateLog("Lewati $label (teman/mutual)")
                            if (!isScanMode) {
                                recordHistory("LEWATI $label (mutual)")
                                overlay?.updateStats(CleanerConfig.incrementStat(this@FollowerCleanerService, skipped = 1))
                            }
                            if (settings.rememberSkipped) {
                                rememberedSkipped.add(chosen.key)
                            }
                            delayWithPause(if (isScanMode) 60 else 350)
                            continue
                        }

                        if (usernameFilters.isNotEmpty() &&
                            (chosen.matchKey == null || usernameFilters.none { chosen.matchKey.contains(it) })
                        ) {
                            overlay?.updateLog("Lewati $label (tidak cocok filter)")
                            if (settings.rememberSkipped) {
                                rememberedSkipped.add(chosen.key)
                            }
                            delayWithPause(if (isScanMode) 60 else 300)
                            continue
                        }
                    }

                    if (isScanMode) {
                        scannedList.add(
                            ScannedAccount(
                                key = chosen.key,
                                displayLabel = label,
                                matchKey = chosen.matchKey,
                                isMutual = chosen.isMutual,
                                selected = true,
                            )
                        )
                        removed += 1
                        overlay?.updateCounter(removed, targetTotal)
                        overlay?.updateLog("Scan: $label")
                        if (scannedList.size % 5 == 0) {
                            CleanerConfig.saveScannedAccounts(this@FollowerCleanerService, scannedList)
                        }
                        delayWithPause(70)
                        continue
                    }

                    waitIfPaused()
                    if (!isActive) break

                    if (settings.confirmBeforeDelete) {
                        val approved = askUserConfirmation(label)
                        waitIfPaused()
                        if (!isActive) break
                        if (!approved) {
                            overlay?.updateLog("Dilewati manual: $label")
                            recordHistory("LEWATI $label (manual)")
                            overlay?.updateStats(CleanerConfig.incrementStat(this@FollowerCleanerService, skipped = 1))
                            if (!isChecklistExec && settings.rememberSkipped) {
                                rememberedSkipped.add(chosen.key)
                            }
                            delayWithPause(300)
                            continue
                        }
                    }

                    val ok = performUnfollowOnNode(
                        targetNode = chosen.targetNode,
                        expectedKey = chosen.key,
                        expectedTopY = chosen.topY,
                        activeTargetKeywords = activeTargetKeywords,
                        activeConfirmKeywords = activeConfirmKeywords,
                    )
                    if (ok) {
                        removed += 1
                        sessionRemoved += 1
                        if (isChecklistExec) {
                            selectedKeys.remove(chosen.key)
                            if (chosen.matchKey != null) selectedMatchKeys.remove(chosen.matchKey)
                            scannedAll.removeAll {
                                it.key == chosen.key || (chosen.matchKey != null && it.matchKey == chosen.matchKey)
                            }
                            CleanerConfig.saveScannedAccounts(this@FollowerCleanerService, scannedAll)
                        }
                        overlay?.updateCounter(removed, targetTotal)
                        overlay?.updateStats(CleanerConfig.incrementStat(this@FollowerCleanerService, unfollow = 1))
                        overlay?.updateLog("Berhasil unfollow $label")
                        recordHistory("UNFOLLOW $label")
                    } else {
                        overlay?.updateStats(CleanerConfig.incrementStat(this@FollowerCleanerService, failed = 1))
                        overlay?.updateLog("Gagal/lewati $label")
                        recordHistory("GAGAL $label")
                    }

                    if (!isActive || (!unlimited && removed >= targetTotal)) break

                    if (settings.sessionLimit > 0 && sessionRemoved >= settings.sessionLimit) {
                        if (settings.cooldownMinutes <= 0) {
                            overlay?.updateLog("Batas sesi ${settings.sessionLimit} tercapai. Berhenti")
                            break
                        }
                        runCooldown(settings.cooldownMinutes)
                        sessionRemoved = 0
                        continue
                    }

                    val waitMs = Random.nextLong(
                        settings.minDelaySec * 1000L,
                        settings.maxDelaySec * 1000L + 1L,
                    )
                    overlay?.updateLog("Jeda ${"%.1f".format(waitMs / 1000.0)} detik...")
                    delayWithPause(waitMs)
                }

                if (!unlimited && removed >= targetTotal) {
                    overlay?.updateLog(
                        if (isScanMode) "Scan selesai! $removed akun siap dipilih di aplikasi"
                        else "Selesai! Target $removed akun tercapai"
                    )
                }
            } catch (_: CancellationException) {
            } catch (e: Exception) {
                overlay?.updateLog("Error: ${e.message ?: "tidak diketahui"}")
            } finally {
                if (isScanMode) {
                    CleanerConfig.saveScannedAccounts(this@FollowerCleanerService, scannedList)
                    if (scannedList.isNotEmpty()) {
                        recordHistory("SCAN ${scannedList.size} akun")
                    }
                }
                if (!isChecklistExec && settings.rememberSkipped) {
                    CleanerConfig.saveRememberedSkippedKeys(this@FollowerCleanerService, rememberedSkipped)
                }
                if (isChecklistExec) {
                    CleanerConfig.setPendingChecklistExec(this@FollowerCleanerService, false)
                    if (scannedAll.none { it.selected }) {
                        CleanerConfig.clearScannedAccounts(this@FollowerCleanerService)
                    }
                }
                isPaused = false
                overlay?.updateRunning(false)
            }
        }
    }

    fun togglePause() {
        if (cleanerJob?.isActive != true) return
        isPaused = !isPaused
        overlay?.updatePaused(isPaused)
        if (pendingConfirm != null) {
            if (isPaused) {
                overlay?.setConfirmationVisible(false)
                overlay?.updateLog("Dijeda. Tekan Lanjut untuk meneruskan")
            } else {
                overlay?.showConfirmation(pendingConfirmLabel ?: "akun")
            }
            return
        }
        overlay?.updateLog(
            if (isPaused) "Dijeda. Tekan Lanjut untuk meneruskan"
            else "Melanjutkan proses..."
        )
    }

    fun stopCleaning(reason: String) {
        isPaused = false
        pendingConfirmLabel = null
        pendingConfirm?.cancel()
        pendingConfirm = null
        cleanerJob?.cancel()
        cleanerJob = null
        overlay?.hideConfirmation()
        overlay?.updateRunning(false)
        overlay?.updateLog(reason)
    }

    private fun resolveConfirmation(approved: Boolean) {
        pendingConfirmLabel = null
        pendingConfirm?.complete(approved)
        pendingConfirm = null
        overlay?.hideConfirmation()
    }

    private suspend fun askUserConfirmation(label: String): Boolean {
        val deferred = CompletableDeferred<Boolean>()
        pendingConfirmLabel = label
        pendingConfirm = deferred
        overlay?.showConfirmation(label)
        return try {
            deferred.await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        } finally {
            pendingConfirmLabel = null
            pendingConfirm = null
            overlay?.hideConfirmation()
        }
    }

    private suspend fun waitIfPaused() {
        while (cleanerJob?.isActive == true && isPaused) {
            delay(350)
        }
    }

    private suspend fun delayWithPause(totalMs: Long) {
        var remaining = totalMs
        while (cleanerJob?.isActive == true && remaining > 0) {
            waitIfPaused()
            val step = minOf(remaining, 400L)
            delay(step)
            remaining -= step
        }
    }

    private suspend fun runCooldown(minutes: Int) {
        var remainingSec = minutes * 60
        while (cleanerJob?.isActive == true && remainingSec > 0) {
            waitIfPaused()
            val mm = remainingSec / 60
            val ss = remainingSec % 60
            overlay?.updateLog("Cooldown aman: sisa %02d:%02d".format(mm, ss))
            delay(1000)
            remainingSec -= 1
        }
    }

    private fun recordHistory(action: String) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        CleanerConfig.appendHistory(this, "[$time] $action")
    }

    private suspend fun preloadScroll(maxSwipes: Int, activeTargetKeywords: Set<String>) {
        var wrongScreenCount = 0
        var stagnantCount = 0
        for (i in 1..maxSwipes) {
            if (cleanerJob?.isActive != true) break
            waitIfPaused()
            val root = rootInActiveWindow ?: break
            if (!isTikTokForeground(root) || !isFollowingListScreen(root)) {
                wrongScreenCount += 1
                if (wrongScreenCount >= 2) break
                delayWithPause(900)
                continue
            }
            wrongScreenCount = 0
            if (hasCaptcha(root)) break
            val beforeSig = collectFollowingButtons(root, activeTargetKeywords)
                .map { "${it.key}@${it.topY}" }
            performSwipe(scrollDown = true, fastFling = true)
            overlay?.updateLog("Memuat daftar... ($i/$maxSwipes)")
            delayWithPause(900)

            val afterRoot = rootInActiveWindow ?: break
            val afterSig = collectFollowingButtons(afterRoot, activeTargetKeywords)
                .map { "${it.key}@${it.topY}" }
            if (afterSig.isNotEmpty() && afterSig == beforeSig) {
                stagnantCount += 1
                if (stagnantCount >= 2) {
                    overlay?.updateLog("Daftar sudah sampai paling bawah")
                    break
                }
            } else {
                stagnantCount = 0
            }
        }
    }

    private fun isTikTokForeground(root: AccessibilityNodeInfo): Boolean {
        val pkg = root.packageName?.toString() ?: return false
        return pkg in tikTokPackages
    }

    private fun isFollowingListScreen(root: AccessibilityNodeInfo): Boolean {
        val maxHeaderY = (resources.displayMetrics.heightPixels * 0.25f).toInt()
        val bounds = Rect()
        var hasFollowingTab = false
        var hasSiblingMarker = false
        for (n in flattenNodes(root)) {
            if (!n.isVisibleToUser) continue
            n.getBoundsInScreen(bounds)
            if (bounds.top >= maxHeaderY) continue
            val txt = ((n.text?.toString() ?: "") + " " + (n.contentDescription?.toString() ?: ""))
                .trim()
                .lowercase()
            if (txt.isEmpty()) continue
            if (listScreenTabKeywords.any { txt.contains(it) }) {
                hasFollowingTab = true
            }
            if (listScreenSiblingMarkers.any { txt.contains(it) }) {
                hasSiblingMarker = true
            }
            if (hasFollowingTab && hasSiblingMarker) return true
        }
        return false
    }

    private suspend fun performUnfollowOnNode(
        targetNode: AccessibilityNodeInfo,
        expectedKey: String,
        expectedTopY: Int,
        activeTargetKeywords: Set<String>,
        activeConfirmKeywords: List<String>,
    ): Boolean {
        if (!clickNodeOrParent(targetNode)) return false
        delay(650)

        val confirmRoot = rootInActiveWindow
        if (confirmRoot != null) {
            val confirmBtn = findExactNodeByKeywords(confirmRoot, activeConfirmKeywords)
            if (confirmBtn != null) {
                clickNodeOrParent(confirmBtn)
                delay(550)
            }
        }

        for (attempt in 0 until 2) {
            val postRoot = rootInActiveWindow ?: break
            if (hasCaptcha(postRoot)) return false
            val stillFollowing = collectFollowingButtons(postRoot, activeTargetKeywords).any {
                it.key == expectedKey && kotlin.math.abs(it.topY - expectedTopY) < 50
            }
            if (!stillFollowing) return true
            if (attempt == 0) delay(450)
        }
        return false
    }

    private data class CandidateRow(
        val key: String,
        val matchKey: String?,
        val displayLabel: String,
        val isMutual: Boolean,
        val targetNode: AccessibilityNodeInfo,
        val topY: Int,
    )

    private fun collectFollowingButtons(
        root: AccessibilityNodeInfo,
        activeTargetKeywords: Set<String>,
    ): List<CandidateRow> {
        val result = mutableListOf<CandidateRow>()
        val allNodes = flattenNodes(root)
        val seenCounts = mutableMapOf<String, Int>()
        val dm = resources.displayMetrics
        val minTopY = (dm.heightPixels * 0.23f).toInt()
        val minLeftX = (dm.widthPixels * 0.50f).toInt()
        val maxRightX = (dm.widthPixels * 0.94f).toInt()

        for (node in allNodes) {
            if (!node.isVisibleToUser) continue
            val desc = (node.contentDescription?.toString() ?: "").trim().lowercase()
            val text = (node.text?.toString() ?: "").trim().lowercase()

            val isTargetButton = text in activeTargetKeywords || desc in activeTargetKeywords
            if (!isTargetButton) continue

            val bounds = Rect()
            node.getBoundsInScreen(bounds)
            if (bounds.width() <= 0 || bounds.height() <= 0) continue
            if (bounds.centerY() < minTopY || bounds.left < minLeftX || bounds.right > maxRightX) continue

            val rowParent = findRowContainer(node, dm.widthPixels, dm.heightPixels)
            val accountName = extractAccountNameFromRow(rowParent, activeTargetKeywords)
            val matchKey = accountName?.removePrefix("@")?.lowercase()
            val displayLabel = accountName ?: "akun"
            val isMutual = text in mutualKeywords || desc in mutualKeywords || detectMutualInRow(rowParent)
            val baseKey = matchKey ?: "row_${bounds.top}_${bounds.left}"
            val idx = seenCounts.getOrDefault(baseKey, 0)
            seenCounts[baseKey] = idx + 1
            val key = if (idx == 0) baseKey else "${baseKey}#$idx"
            result.add(CandidateRow(key, matchKey, displayLabel, isMutual, node, bounds.top))
        }

        return result.sortedBy { it.topY }
    }

    private fun findRowContainer(
        node: AccessibilityNodeInfo,
        screenWidth: Int,
        screenHeight: Int,
    ): AccessibilityNodeInfo {
        var cur: AccessibilityNodeInfo = node
        var best: AccessibilityNodeInfo = node.parent ?: node
        val bounds = Rect()
        for (i in 0 until 6) {
            val parent = cur.parent ?: break
            if (parent.isScrollable) break
            parent.getBoundsInScreen(bounds)
            if (bounds.width() >= (screenWidth * 0.70f).toInt() &&
                bounds.height() in 1 until (screenHeight * 0.32f).toInt()
            ) {
                best = parent
                break
            }
            cur = parent
        }
        return best
    }

    private fun detectMutualInRow(row: AccessibilityNodeInfo): Boolean {
        val nodes = flattenNodes(row)
        for (n in nodes) {
            val txt = (n.text?.toString() ?: "").trim().lowercase()
            val desc = (n.contentDescription?.toString() ?: "").trim().lowercase()
            if (txt in mutualKeywords || desc in mutualKeywords) {
                return true
            }
        }
        return false
    }

    private fun extractAccountNameFromRow(
        row: AccessibilityNodeInfo,
        activeTargetKeywords: Set<String>,
    ): String? {
        val nodes = flattenNodes(row)
        var fallbackName: String? = null
        for (n in nodes) {
            val raw = n.text?.toString() ?: continue
            val txt = raw
                .replace(Regex("[\\u200B-\\u200F\\uFEFF]"), "")
                .replace('\u00A0', ' ')
                .replace(Regex("\\s+"), " ")
                .trim()
            if (txt.isEmpty()) continue
            val lower = txt.lowercase()
            if (lower in activeTargetKeywords || lower in ignoreExactLabels) continue
            if (ignoreSubtitlePhrases.any { lower.contains(it) }) continue

            val clean = txt.removePrefix("@")
            if (clean.length in 2..30 && Regex("^[a-zA-Z0-9._]+$").matches(clean)) {
                return if (txt.startsWith("@")) txt.lowercase() else clean
            }
            if (fallbackName == null && txt.length in 1..80) {
                fallbackName = txt
            }
        }
        return fallbackName
    }

    private fun hasCaptcha(root: AccessibilityNodeInfo): Boolean {
        val nodes = flattenNodes(root)
        for (n in nodes) {
            val txt = ((n.text?.toString() ?: "") + " " + (n.contentDescription?.toString() ?: "")).lowercase()
            if (captchaKeywords.any { txt.contains(it) }) return true
        }
        return false
    }

    private fun findExactNodeByKeywords(root: AccessibilityNodeInfo, keywords: List<String>): AccessibilityNodeInfo? {
        for (n in flattenNodes(root)) {
            if (!n.isVisibleToUser) continue
            val txt = (n.text?.toString() ?: "").trim().lowercase()
            if (txt in keywords) return n
        }
        return null
    }

    private fun clickNodeOrParent(node: AccessibilityNodeInfo): Boolean {
        var cur: AccessibilityNodeInfo? = node
        var depth = 0
        while (cur != null && depth < 5) {
            if (cur.isClickable) {
                return cur.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
            cur = cur.parent
            depth += 1
        }
        val bounds = Rect()
        node.getBoundsInScreen(bounds)
        if (bounds.width() > 0 && bounds.height() > 0) {
            val path = Path().apply {
                moveTo(bounds.exactCenterX(), bounds.exactCenterY())
            }
            val gesture = GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(path, 0, 80))
                .build()
            return dispatchGesture(gesture, null, null)
        }
        return false
    }

    private fun performSwipe(scrollDown: Boolean, fastFling: Boolean = false): Boolean {
        val dm = resources.displayMetrics
        val x = dm.widthPixels * 0.5f
        val startY = if (scrollDown) {
            dm.heightPixels * (if (fastFling) 0.86f else 0.78f)
        } else {
            dm.heightPixels * 0.34f
        }
        val endY = if (scrollDown) {
            dm.heightPixels * (if (fastFling) 0.20f else 0.34f)
        } else {
            dm.heightPixels * 0.78f
        }
        val durationMs = if (fastFling) 190L else 520L
        val path = Path().apply {
            moveTo(x, startY)
            lineTo(x, endY)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, durationMs))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    private fun flattenNodes(root: AccessibilityNodeInfo): List<AccessibilityNodeInfo> {
        val list = mutableListOf<AccessibilityNodeInfo>()
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.addLast(root)
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            list.add(node)
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.addLast(it) }
            }
        }
        return list
    }

    companion object {
        @Volatile
        var instance: FollowerCleanerService? = null
            private set
    }
}
