package com.ugi.gameintelligence.capture

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.util.DisplayMetrics
import android.view.WindowManager
import com.ugi.gameintelligence.ocr.OnDeviceTextRecognizer
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Runs a single user-consented MediaProjection session and samples frames locally.
 * Frames are processed transiently; no screenshot is saved or uploaded.
 */
class ScreenCaptureService : Service() {
    companion object {
        const val EXTRA_RESULT_CODE = "ugi.extra.RESULT_CODE"
        const val EXTRA_RESULT_DATA = "ugi.extra.RESULT_DATA"
        const val ACTION_STOP = "ugi.action.STOP_LIVE_OBSERVER"
        private const val CHANNEL_ID = "ugi_screen_capture"
        private const val NOTIFICATION_ID = 4107
        private const val SAMPLE_INTERVAL_MS = 1_500L
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var projection: MediaProjection? = null
    private var virtualDisplay: android.hardware.display.VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var projectionCallback: MediaProjection.Callback? = null
    private val stopped = AtomicBoolean(false)
    private val processing = AtomicBoolean(false)
    private val firstFrameReceived = AtomicBoolean(false)
    @Volatile private var lastSampleAt = 0L
    private var activeBitmap: Bitmap? = null
    private var activeRecognizer: OnDeviceTextRecognizer? = null
    @Volatile private var lastRecognizedResult: com.ugi.gameintelligence.ocr.RecognizedScreenText? = null

    private val firstFrameTimeout = Runnable {
        if (!firstFrameReceived.get() && !stopped.get()) {
            stopSession("No screen frame arrived. Please try again.")
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSession("Observation stopped by you.", preserveLastResult = true)
            return START_NOT_STICKY
        }
        createNotificationChannel()
        val stopIntent = Intent(this, ScreenCaptureService::class.java).setAction(ACTION_STOP)
        val stopPendingIntent = PendingIntent.getService(
            this,
            NOTIFICATION_ID + 1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("UGI live screen observation")
            .setContentText("On-device OCR is active. Stop whenever you want.")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_media_pause,
                    "Stop",
                    stopPendingIntent
                ).build()
            )
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, 0) ?: 0
        @Suppress("DEPRECATION")
        val resultData: Intent? = if (Build.VERSION.SDK_INT >= 33) {
            intent?.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            intent?.getParcelableExtra(EXTRA_RESULT_DATA)
        }
        if (resultCode == 0 || resultData == null) {
            stopSession("Screen capture permission data was missing.")
            return START_NOT_STICKY
        }
        try {
            beginLiveCapture(resultCode, resultData)
        } catch (error: Exception) {
            stopSession(error.message ?: "Could not start live screen observation.")
        }
        return START_NOT_STICKY
    }

    private fun beginLiveCapture(resultCode: Int, resultData: Intent) {
        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val mediaProjection = manager.getMediaProjection(resultCode, resultData)
            ?: throw IllegalStateException("Android did not provide screen capture access.")
        projection = mediaProjection

        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        (getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(metrics)
        val width = metrics.widthPixels
        val height = metrics.heightPixels
        val density = metrics.densityDpi
        require(width > 0 && height > 0) { "Invalid screen dimensions." }

        val reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 3)
        imageReader = reader
        val callback = object : MediaProjection.Callback() {
            override fun onStop() {
                stopSession("Android screen sharing was stopped.", preserveLastResult = true)
            }
        }
        projectionCallback = callback
        mediaProjection.registerCallback(callback, mainHandler)

        reader.setOnImageAvailableListener({ source ->
            if (stopped.get()) return@setOnImageAvailableListener
            val now = SystemClock.elapsedRealtime()
            if (now - lastSampleAt < SAMPLE_INTERVAL_MS || !processing.compareAndSet(false, true)) {
                source.acquireLatestImage()?.close()
                return@setOnImageAvailableListener
            }
            val image = source.acquireLatestImage()
            if (image == null) {
                processing.set(false)
                return@setOnImageAvailableListener
            }
            lastSampleAt = now
            firstFrameReceived.set(true)
            mainHandler.removeCallbacks(firstFrameTimeout)
            val bitmap = try {
                image.toBitmap()
            } catch (error: Exception) {
                image.close()
                processing.set(false)
                ScreenCaptureResultStore.publish(null, error.message ?: "Could not read the screen image.")
                return@setOnImageAvailableListener
            }
            image.close()
            runOcr(bitmap)
        }, mainHandler)

        virtualDisplay = mediaProjection.createVirtualDisplay(
            "UGI-Live-Observer",
            width,
            height,
            density,
            android.hardware.display.DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.surface,
            null,
            mainHandler
        ) ?: throw IllegalStateException("Could not create a screen capture surface.")

        mainHandler.postDelayed(firstFrameTimeout, 10_000L)
    }

    private fun Image.toBitmap(): Bitmap {
        val plane = planes.firstOrNull() ?: throw IllegalStateException("Screen image had no pixel plane.")
        val pixelStride = plane.pixelStride
        val rowStride = plane.rowStride
        if (pixelStride <= 0 || rowStride <= 0) throw IllegalStateException("Invalid screen image layout.")
        val paddedWidth = rowStride / pixelStride
        val padded = Bitmap.createBitmap(paddedWidth, height, Bitmap.Config.ARGB_8888)
        val buffer = plane.buffer
        buffer.rewind()
        padded.copyPixelsFromBuffer(buffer)
        val cropped = Bitmap.createBitmap(padded, 0, 0, width, height)
        if (cropped !== padded) padded.recycle()
        return cropped
    }

    private fun runOcr(bitmap: Bitmap) {
        if (stopped.get()) {
            bitmap.recycle()
            processing.set(false)
            return
        }
        val recognizer = OnDeviceTextRecognizer()
        activeBitmap = bitmap
        activeRecognizer = recognizer
        try {
            recognizer.recognizeStructured(
                InputImage.fromBitmap(bitmap, 0),
                onSuccess = { result ->
                    releaseActiveOcrResources()
                    processing.set(false)
                    if (!stopped.get()) {
                        lastRecognizedResult = result
                        ScreenCaptureResultStore.publish(result, null)
                    }
                },
                onFailure = { error ->
                    releaseActiveOcrResources()
                    processing.set(false)
                    if (!stopped.get()) {
                        ScreenCaptureResultStore.publish(null, error.message ?: "On-device text recognition failed.")
                    }
                }
            )
        } catch (error: Exception) {
            releaseActiveOcrResources()
            processing.set(false)
            if (!stopped.get()) ScreenCaptureResultStore.publish(null, error.message ?: "Could not process the captured image.")
        }
    }

    private fun releaseActiveOcrResources() {
        activeBitmap?.let { bitmap -> if (!bitmap.isRecycled) bitmap.recycle() }
        activeBitmap = null
        runCatching { activeRecognizer?.close() }
        activeRecognizer = null
    }

    private fun cleanupProjection() {
        mainHandler.removeCallbacks(firstFrameTimeout)
        imageReader?.setOnImageAvailableListener(null, null)
        virtualDisplay?.release()
        virtualDisplay = null
        imageReader?.close()
        imageReader = null
        projectionCallback?.let { callback -> runCatching { projection?.unregisterCallback(callback) } }
        projectionCallback = null
        runCatching { projection?.stop() }
        projection = null
    }

    private fun stopSession(message: String, preserveLastResult: Boolean = false) {
        if (!stopped.compareAndSet(false, true)) return
        cleanupProjection()
        // Do not recycle a bitmap or close ML Kit while its asynchronous task is
        // still reading it. Its completion callback owns that cleanup.
        if (!processing.get()) releaseActiveOcrResources()
        ScreenCaptureResultStore.publish(
            if (preserveLastResult) lastRecognizedResult else null,
            message,
            isStopped = true
        )
        stopService(Intent(this, FloatingObserverService::class.java))
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        if (!stopped.get()) stopSession("Live screen observation ended.", preserveLastResult = true)
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "UGI live screen observation",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}
