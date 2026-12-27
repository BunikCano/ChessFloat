package com.chessfloat

import android.app.*
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.*
import android.view.WindowManager
import android.widget.TextView

class OverlayBubbleService : Service() {

    private lateinit var windowManager: WindowManager
    private var bubbleView: TextView? = null
    private lateinit var params: WindowManager.LayoutParams

    companion object {
        const val ACTION_STOP = "com.chessfloat.STOP_BUBBLE"
        private const val CHANNEL_ID = "chessfloat_bubble"
        private const val NOTIFICATION_ID = 1001
    }

    override fun onCreate() {
        super.onCreate()

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        createNotification()
        createBubble()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        return START_STICKY
    }

    private fun createNotification() {

        val channel = NotificationChannel(
            CHANNEL_ID,
            "ChessFloat Baloncuk",
            NotificationManager.IMPORTANCE_LOW
        )

        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)

        val stopIntent = Intent(this, OverlayBubbleService::class.java)
        stopIntent.action = ACTION_STOP

        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )

        val notification = Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("ChessFloat")
            .setContentText("Yüzen baloncuk etkin.")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setOngoing(true)
            .addAction(
                Notification.Action.Builder(
                    null,
                    "Baloncuğu kapat",
                    stopPendingIntent
                ).build()
            )
            .build()

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createBubble() {

        if (!android.provider.Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        val bubble = TextView(this).apply {
            text = "♟"
            textSize = 27f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER

            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.rgb(35, 110, 180))
                setStroke(3, Color.WHITE)
            }
        }

        params = WindowManager.LayoutParams(
            60,
            60,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )

        params.gravity = Gravity.TOP or Gravity.START
        params.x = 20
        params.y = 300

        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop

        bubble.setOnTouchListener { _, event ->

            when (event.action) {

                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {

                    val dx = event.rawX - touchX
                    val dy = event.rawY - touchY

                    if (kotlin.math.abs(dx) > touchSlop ||
                        kotlin.math.abs(dy) > touchSlop) {
                        moved = true
                    }

                    params.x = startX + dx.toInt()
                    params.y = startY + dy.toInt()

                    windowManager.updateViewLayout(bubble, params)
                    true
                }

                MotionEvent.ACTION_UP -> {

                    if (!moved) {
                        val openIntent = Intent(
                            this,
                            MainActivity::class.java
                        )

                        openIntent.addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                Intent.FLAG_ACTIVITY_SINGLE_TOP
                        )

                        startActivity(openIntent)
                    }

                    true
                }

                else -> false
            }
        }

        bubbleView = bubble
        windowManager.addView(bubble, params)
    }

    override fun onDestroy() {

        bubbleView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }

        bubbleView = null

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }
}