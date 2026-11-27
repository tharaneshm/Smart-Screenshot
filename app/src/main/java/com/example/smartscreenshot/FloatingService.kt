package com.example.smartscreenshot

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.Toast

class FloatingService : Service() {
    private var windowManager: WindowManager? = null
    private var button: Button? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        button = Button(this).apply {
            text = "📷"
            textSize = 22f

            setOnClickListener {
                val launch = Intent(
                    this@FloatingService,
                    MainActivity::class.java
                ).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                    )
                    putExtra("start_capture", true)
                }
                startActivity(launch)
            }
        }

        val type = if (Build.VERSION.SDK_INT >= 26) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )

        params.gravity = Gravity.END or Gravity.CENTER_VERTICAL
        params.x = 18

        try {
            windowManager?.addView(button, params)
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Could not show floating button",
                Toast.LENGTH_SHORT
            ).show()
            stopSelf()
        }
    }

    override fun onDestroy() {
        try {
            if (button?.isAttachedToWindow == true) {
                windowManager?.removeView(button)
            }
        } catch (_: Exception) {
        }

        button = null
        super.onDestroy()
    }
}
