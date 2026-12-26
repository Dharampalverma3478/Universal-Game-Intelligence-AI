package com.ugi.gameintelligence.capture

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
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
import android.util.DisplayMetrics
import android.view.Display
import android.view.WindowManager
import com.ugi.gameintelligence.ocr.OnDeviceTextRecognizer
import com.ugi.gameintelligence.ocr.RecognizedScreenText
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Captures one frame only after Android's MediaProjection consent activity returns OK.
 * The image is processed on-device and is never written to disk.
 */
class ScreenCaptureService : Service() {
    companion object {
        const val EXTRA_RESULT_CODE = "ugi.extra.RESULT_CODE"
        const val EXTRA_RESULT_DATA = "ugi.extra.RESULT_DATA"
        @Volatile
        var resultCallback: ((RecognizedScreenText?, String?) -> Unit)? = null

        private const val CHANNEL_ID = "ugi_screen_capture"
        private const val NOTIFICATION_ID = 4107
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var projection: MediaProjection? = null
    private var virtualDisplay: android.hardware.display.VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var projectionCallback: MediaProjection.Callback? = null
    private val finished = AtomicBoolean(false)
    private val frameReceived = AtomicBoolean(false)
    private var activeBitmap: Bitmap? = null
    private var activeRecognizer: OnDeviceTextRecognizer? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createNotificationChannel()
        val notification = Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("UGI screen analysis")
            .setContentText("Reading one screen frame on this device")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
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
            finishWithError("Screen capture permission data was missing.")
            return START_NOT_STICKY
        }

        try {
            beginOneShotCapture(resultCode, resultData)
        } catch (error: Exception) {
            finishWithError(error.message ?: "Could not start screen capture.")
        }
        return START_NOT_STICKY
    }

    private fun beginOneShotCapture(resultCode: Int, resultData: Intent) {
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
        if (width <= 0 || height <= 0) throw IllegalStateException("Invalid screen dimensions.")

        val reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        imageReader = reader

        val callback = object : MediaProjection.Callback() {
            override fun onStop() {
                if (!finished.get() && !frameReceived.get()) finishWithError("Screen capture was stopped.")
            }
        }
        projectionCallback = callback
        mediaProjection.registerCallback(callback, mainHandler)

        reader.setOnImageAvailableListener({ source ->
            if (finished.get()) return@setOnImageAvailableListener
            val image = source.acquireLatestImage() ?: return@setOnImageAvailableListener
            if (!frameReceived.compareAndSet(false, true)) {
                image.close()
                return@setOnImageAvailableListener
            }
            val bitmap = try {
                image.toBitmap()
            } catch (error: Exception) {
                image.close()
                finishWithError(error.message ?: "Could not read the screen image.")
                return@setOnImageAvailableListener
            }
            image.close()
            cleanupProjection()
            runOcr(bitmap)
        }, mainHandler)

        virtualDisplay = mediaProjection.createVirtualDisplay(
            "UGI-OneShot-Capture",
            width,
            height,
            density,
            android.hardware.display.DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.surface,
            null,
            mainHandler
        ) ?: throw IllegalStateException("Could not create a screen capture surface.")

        mainHandler.postDelayed({
            if (!finished.get()) finishWithError("No screen frame arrived. Please try again.")
        }, 5000L)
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
        if (finished.get()) {
            bitmap.recycle()
            return
        }
        val recognizer = OnDeviceTextRecognizer()
        activeBitmap = bitmap
        activeRecognizer = recognizer
        try {
            recognizer.recognizeStructured(
                InputImage.fromBitmap(bitmap, 0),
                onSuccess = { result ->
                    if (finished.get()) {
                        releaseActiveOcrResources()
                    } else {
                        releaseActiveOcrResources()
                        finishWithText(result)
                    }
                },
                onFailure = { error ->
                    if (finished.get()) {
                        releaseActiveOcrResources()
                    } else {
                        releaseActiveOcrResources()
                        finishWithError(error.message ?: "On-device text recognition failed.")
                    }
                }
            )
        } catch (error: Exception) {
            releaseActiveOcrResources()
            finishWithError(error.message ?: "Could not process the captured image.")
        }
    }

    private fun releaseActiveOcrResources() {
        activeBitmap?.let { bitmap ->
            if (!bitmap.isRecycled) bitmap.recycle()
        }
        activeBitmap = null
        runCatching { activeRecognizer?.close() }
        activeRecognizer = null
    }

    private fun cleanupProjection() {
        mainHandler.removeCallbacksAndMessages(null)
        imageReader?.setOnImageAvailableListener(null, null)
        virtualDisplay?.release()
        virtualDisplay = null
        imageReader?.close()
        imageReader = null
        projectionCallback?.let { callback ->
            runCatching { projection?.unregisterCallback(callback) }
        }
        projectionCallback = null
        runCatching { projection?.stop() }
        projection = null
    }

    private fun finishWithText(result: RecognizedScreenText) {
        if (!finished.compareAndSet(false, true)) return
        cleanupProjection()
        deliver(result, null)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun finishWithError(message: String) {
        if (!finished.compareAndSet(false, true)) return
        cleanupProjection()
        deliver(null, message)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun deliver(result: RecognizedScreenText?, error: String?) {
        val callback = resultCallback
        resultCallback = null
        mainHandler.post { callback?.invoke(result, error) }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "One-time screen analysis",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        if (finished.compareAndSet(false, true)) {
            cleanupProjection()
            releaseActiveOcrResources()
            deliver(null, "Screen analysis was interrupted. Please try again.")
        }
        super.onDestroy()
    }
}
