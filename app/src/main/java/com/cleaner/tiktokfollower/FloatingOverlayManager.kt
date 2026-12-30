package com.cleaner.tiktokfollower

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView

class FloatingOverlayManager(
    private val context: Context,
    private val onStartClick: () -> Unit,
    private val onPauseToggleClick: () -> Unit,
    private val onStopClick: () -> Unit,
    private val onOpenAppClick: () -> Unit,
    private val onCloseClick: () -> Unit,
    private val onConfirmExecuteClick: () -> Unit,
    private val onConfirmSkipClick: () -> Unit,
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var overlayView: View? = null

    private var layoutFull: View? = null
    private var layoutMini: View? = null
    private var tvCounter: TextView? = null
    private var tvMiniCounter: TextView? = null
    private var tvStats: TextView? = null
    private var tvLog: TextView? = null
    private var btnStart: Button? = null
    private var btnPause: Button? = null
    private var btnStop: Button? = null
    private var btnMinimize: View? = null
    private var btnMiniPause: TextView? = null
    private var btnMiniStop: TextView? = null
    private var btnMiniExpand: View? = null
    private var btnOpenApp: View? = null
    private var btnClose: View? = null
    private var layoutConfirm: View? = null
    private var btnConfirmExecute: Button? = null
    private var btnConfirmSkip: Button? = null

    fun show(initialTarget: Int) {
        if (!Settings.canDrawOverlays(context)) return
        mainHandler.post {
            if (overlayView != null) {
                updateCounter(0, initialTarget)
                return@post
            }

            val view = LayoutInflater.from(context).inflate(R.layout.overlay_controls, null)
            layoutFull = view.findViewById(R.id.layoutOverlayFull)
            layoutMini = view.findViewById(R.id.layoutOverlayMini)
            tvCounter = view.findViewById(R.id.tvOverlayCounter)
            tvMiniCounter = view.findViewById(R.id.tvMiniCounter)
            tvStats = view.findViewById(R.id.tvOverlayStats)
            tvLog = view.findViewById(R.id.tvOverlayLog)
            btnStart = view.findViewById(R.id.btnOverlayStart)
            btnPause = view.findViewById(R.id.btnOverlayPause)
            btnStop = view.findViewById(R.id.btnOverlayStop)
            btnMinimize = view.findViewById(R.id.btnOverlayMinimize)
            btnMiniPause = view.findViewById(R.id.btnMiniPause)
            btnMiniStop = view.findViewById(R.id.btnMiniStop)
            btnMiniExpand = view.findViewById(R.id.btnMiniExpand)
            btnOpenApp = view.findViewById(R.id.btnOverlayOpenApp)
            btnClose = view.findViewById(R.id.btnOverlayClose)
            layoutConfirm = view.findViewById(R.id.layoutOverlayConfirm)
            btnConfirmExecute = view.findViewById(R.id.btnOverlayConfirmExecute)
            btnConfirmSkip = view.findViewById(R.id.btnOverlayConfirmSkip)

            btnStart?.setOnClickListener { onStartClick() }
            btnPause?.setOnClickListener { onPauseToggleClick() }
            btnStop?.setOnClickListener { onStopClick() }
            btnMiniPause?.setOnClickListener { onPauseToggleClick() }
            btnMiniStop?.setOnClickListener { onStopClick() }
            btnMinimize?.setOnClickListener { setMiniMode(true) }
            btnMiniExpand?.setOnClickListener { setMiniMode(false) }
            btnOpenApp?.setOnClickListener { onOpenAppClick() }
            btnClose?.setOnClickListener { onCloseClick() }
            btnConfirmExecute?.setOnClickListener { onConfirmExecuteClick() }
            btnConfirmSkip?.setOnClickListener { onConfirmSkipClick() }

            val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }

            val (savedX, savedY) = CleanerConfig.loadOverlayPosition(context)
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                layoutType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = savedX
                y = savedY
            }

            var initX = 0
            var initY = 0
            var touchX = 0f
            var touchY = 0f
            view.setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initX = params.x
                        initY = params.y
                        touchX = event.rawX
                        touchY = event.rawY
                        false
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = initX + (event.rawX - touchX).toInt()
                        params.y = initY + (event.rawY - touchY).toInt()
                        windowManager.updateViewLayout(view, params)
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        CleanerConfig.saveOverlayPosition(context, params.x, params.y)
                        false
                    }
                    else -> false
                }
            }

            windowManager.addView(view, params)
            overlayView = view
            updateCounter(0, initialTarget)
            updateStats(CleanerConfig.loadStats(context))
        }
    }

    fun hide() {
        mainHandler.post {
            overlayView?.let {
                try {
                    windowManager.removeView(it)
                } catch (_: Exception) {
                }
            }
            overlayView = null
            layoutFull = null
            layoutMini = null
            tvCounter = null
            tvMiniCounter = null
            tvStats = null
            tvLog = null
            btnStart = null
            btnPause = null
            btnStop = null
            btnMinimize = null
            btnMiniPause = null
            btnMiniStop = null
            btnMiniExpand = null
            btnOpenApp = null
            btnClose = null
            layoutConfirm = null
            btnConfirmExecute = null
            btnConfirmSkip = null
        }
    }

    private fun setMiniMode(mini: Boolean) {
        mainHandler.post {
            layoutFull?.visibility = if (mini) View.GONE else View.VISIBLE
            layoutMini?.visibility = if (mini) View.VISIBLE else View.GONE
        }
    }

    fun updateRunning(running: Boolean) {
        mainHandler.post {
            btnStart?.isEnabled = !running
            btnPause?.isEnabled = running
            btnMiniPause?.isEnabled = running
            btnMiniStop?.isEnabled = running
            if (!running) {
                btnPause?.text = "Jeda"
                btnMiniPause?.text = "⏸"
                layoutConfirm?.visibility = View.GONE
            }
            btnStop?.isEnabled = running
        }
    }

    fun showConfirmation(accountLabel: String) {
        mainHandler.post {
            setMiniMode(false)
            tvLog?.text = "Target: $accountLabel — Eksekusi atau Lewati?"
            layoutConfirm?.visibility = View.VISIBLE
        }
    }

    fun hideConfirmation() {
        mainHandler.post {
            layoutConfirm?.visibility = View.GONE
        }
    }

    fun setConfirmationVisible(visible: Boolean) {
        mainHandler.post {
            layoutConfirm?.visibility = if (visible) View.VISIBLE else View.GONE
        }
    }

    fun updatePaused(paused: Boolean) {
        mainHandler.post {
            btnPause?.text = if (paused) "Lanjut" else "Jeda"
            btnMiniPause?.text = if (paused) "▶" else "⏸"
        }
    }

    fun updateCounter(removed: Int, target: Int) {
        mainHandler.post {
            val targetStr = if (target == 0) "Semua" else target.toString()
            val text = "$removed / $targetStr"
            tvCounter?.text = text
            tvMiniCounter?.text = text
        }
    }

    fun updateLog(message: String) {
        mainHandler.post {
            tvLog?.text = message
        }
    }

    fun updateStats(stats: CleanerStats) {
        mainHandler.post {
            tvStats?.text = "Unfollow ${stats.sessionUnfollow} · Lewati ${stats.sessionSkipped} · Gagal ${stats.sessionFailed}"
        }
    }
}
