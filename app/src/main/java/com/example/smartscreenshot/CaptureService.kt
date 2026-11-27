package com.example.smartscreenshot

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.*
import android.provider.MediaStore
import android.content.ContentValues
import android.view.WindowManager
import android.util.DisplayMetrics
import android.widget.Toast

class CaptureService : Service() {

    companion object {
        const val EXTRA_RESULT_CODE = "resultCode"
        const val EXTRA_RESULT_DATA = "resultData"
        private const val CHANNEL_ID = "capture_channel"
    }

    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private var worker: HandlerThread? = null
    private var finished = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        createNotificationChannel()

        val notification = Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("Smart Screenshot")
            .setContentText("Capturing screen")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .build()

        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(
                71,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(71, notification)
        }

        val resultCode =
            intent?.getIntExtra(EXTRA_RESULT_CODE, 0) ?: 0

        val data = getResultIntent(intent)

        if (data == null || resultCode == 0) {
            stopSelf()
            return START_NOT_STICKY
        }

        try {
            val manager = getSystemService(
                MEDIA_PROJECTION_SERVICE
            ) as MediaProjectionManager

            projection = manager.getMediaProjection(resultCode, data)

            startCapture()

        } catch (e: Exception) {
            showMessage("Capture failed: ${e.message}")
            finishCapture()
        }

        return START_NOT_STICKY
    }

    @Suppress("DEPRECATION")
    private fun getResultIntent(intent: Intent?): Intent? {
        return if (Build.VERSION.SDK_INT >= 33) {
            intent?.getParcelableExtra(
                EXTRA_RESULT_DATA,
                Intent::class.java
            )
        } else {
            intent?.getParcelableExtra(EXTRA_RESULT_DATA)
        }
    }

    private fun startCapture() {

        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val metrics = DisplayMetrics()

        @Suppress("DEPRECATION")
        wm.defaultDisplay.getRealMetrics(metrics)

        val width = metrics.widthPixels
        val height = metrics.heightPixels
        val density = metrics.densityDpi

        worker = HandlerThread("ScreenshotWorker").also {
            it.start()
        }

        val handler = Handler(worker!!.looper)

        reader = ImageReader.newInstance(
            width,
            height,
            PixelFormat.RGBA_8888,
            2
        )

        projection?.registerCallback(
            object : MediaProjection.Callback() {
                override fun onStop() {
                    finishCapture()
                }
            },
            handler
        )

        display = projection?.createVirtualDisplay(
            "SmartScreenshot",
            width,
            height,
            density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader!!.surface,
            null,
            handler
        )

        reader?.setOnImageAvailableListener(
            { imageReader ->

                if (finished) return@setOnImageAvailableListener

                val image = imageReader.acquireLatestImage()
                    ?: return@setOnImageAvailableListener

                try {
                    val plane = image.planes[0]
                    val buffer = plane.buffer

                    val pixelStride = plane.pixelStride
                    val rowStride = plane.rowStride
                    val rowPadding =
                        rowStride - pixelStride * width

                    val paddedWidth =
                        width + rowPadding / pixelStride

                    val paddedBitmap = Bitmap.createBitmap(
                        paddedWidth,
                        height,
                        Bitmap.Config.ARGB_8888
                    )

                    paddedBitmap.copyPixelsFromBuffer(buffer)

                    val bitmap = Bitmap.createBitmap(
                        paddedBitmap,
                        0,
                        0,
                        width,
                        height
                    )

                    paddedBitmap.recycle()

                    saveScreenshot(bitmap)
                    bitmap.recycle()

                } catch (e: Exception) {
                    showMessage("Image error: ${e.message}")
                } finally {
                    image.close()
                    finishCapture()
                }
            },
            handler
        )
    }

    private fun saveScreenshot(bitmap: Bitmap) {

        val values = ContentValues().apply {
            put(
                MediaStore.Images.Media.DISPLAY_NAME,
                "SmartScreenshot_${System.currentTimeMillis()}.png"
            )

            put(
                MediaStore.Images.Media.MIME_TYPE,
                "image/png"
            )

            if (Build.VERSION.SDK_INT >= 29) {
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "Pictures/SmartScreenshot"
                )

                put(
                    MediaStore.Images.Media.IS_PENDING,
                    1
                )
            }
        }

        val uri = contentResolver.insert(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            values
        ) ?: throw Exception("Cannot create screenshot")

        contentResolver.openOutputStream(uri).use { output ->

            if (output == null ||
                !bitmap.compress(
                    Bitmap.CompressFormat.PNG,
                    100,
                    output
                )
            ) {
                throw Exception("Cannot save PNG")
            }
        }

        if (Build.VERSION.SDK_INT >= 29) {
            val done = ContentValues().apply {
                put(MediaStore.Images.Media.IS_PENDING, 0)
            }

            contentResolver.update(uri, done, null, null)
        }

        showMessage("Screenshot saved successfully!")
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Screenshot Capture",
                NotificationManager.IMPORTANCE_LOW
            )

            val manager = getSystemService(
                NOTIFICATION_SERVICE
            ) as NotificationManager

            manager.createNotificationChannel(channel)
        }
    }

    private fun showMessage(message: String) {
        Handler(mainLooper).post {
            Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun finishCapture() {
        if (finished) return
        finished = true

        display?.release()
        display = null

        reader?.close()
        reader = null

        projection?.stop()
        projection = null

        worker?.quitSafely()
        worker = null

        if (Build.VERSION.SDK_INT >= 24) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }

        stopSelf()
    }

    override fun onDestroy() {
        finishCapture()
        super.onDestroy()
    }
}
