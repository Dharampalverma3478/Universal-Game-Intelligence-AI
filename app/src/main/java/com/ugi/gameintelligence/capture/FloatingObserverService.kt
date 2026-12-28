package com.ugi.gameintelligence.capture

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.ugi.gameintelligence.ocr.RecognizedScreenText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Small, user-controlled on-screen observer panel. It only displays text produced
 * by the user's explicitly approved MediaProjection session.
 */
class FloatingObserverService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var resultJob: Job? = null
    private var windowManager: WindowManager? = null
    private var panel: LinearLayout? = null
    private var output: TextView? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setBackgroundColor(Color.argb(232, 20, 28, 40))
        }
        val heading = TextView(this).apply {
            text = "UGI • LIVE OBSERVER"
            setTextColor(Color.WHITE)
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
        }
        output = TextView(this).apply {
            text = "Waiting for the first screen reading…"
            setTextColor(Color.WHITE)
            textSize = 12f
            maxLines = 5
            setPadding(0, dp(6), 0, dp(6))
        }
        val stop = Button(this).apply {
            text = "STOP OBSERVATION"
            setOnClickListener {
                startService(Intent(this@FloatingObserverService, ScreenCaptureService::class.java).apply {
                    action = ScreenCaptureService.ACTION_STOP
                })
                stopSelf()
            }
        }
        root.addView(heading)
        root.addView(output)
        root.addView(stop)
        panel = root
        val params = WindowManager.LayoutParams(
            dp(260),
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = dp(10)
            y = dp(110)
        }
        runCatching { windowManager?.addView(root, params) }
            .onFailure { stopSelf() }

        resultJob = scope.launch {
            ScreenCaptureResultStore.result.collect { result ->
                val text = result?.recognized?.text
                val error = result?.error
                output?.text = when {
                    !error.isNullOrBlank() -> error
                    !text.isNullOrBlank() -> text.take(420)
                    else -> "Live observer active. Waiting for screen text…"
                }
            }
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        resultJob?.cancel()
        panel?.let { view -> runCatching { windowManager?.removeView(view) } }
        panel = null
        output = null
        scope.cancel()
        super.onDestroy()
    }
}
