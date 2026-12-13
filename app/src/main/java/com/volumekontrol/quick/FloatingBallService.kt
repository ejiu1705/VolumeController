package com.volumekontrol.quick

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import kotlin.math.abs

/**
 * Layanan Bola Lintasan / Bola Mengambang (Floating Volume Ball).
 * - Ketuk: buka Panel Volume (atau slider sistem jika Mode Instan aktif).
 * - Seret: pindahkan ke sisi layar mana pun; otomatis menempel ke tepi kiri/kanan.
 */
class FloatingBallService : Service() {

    companion object {
        const val CHANNEL_ID = "volume_floating_ball_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_STOP = "com.volumekontrol.quick.ACTION_STOP_BALL"
    }

    private lateinit var windowManager: WindowManager
    private var ballView: View? = null
    private lateinit var layoutParams: WindowManager.LayoutParams

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) {
            PrefsHelper.setFloatingBallEnabled(this, false)
            stopSelf()
            return
        }

        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
        setupFloatingBall()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            PrefsHelper.setFloatingBallEnabled(this, false)
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    private fun setupFloatingBall() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val view = LayoutInflater.from(this).inflate(R.layout.view_floating_ball, null)
        ballView = view

        val (savedX, savedY) = PrefsHelper.getBallPosition(this)
        layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = savedX
            y = savedY
        }

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var isDragging = false

        view.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    v.alpha = 1.0f
                    initialX = layoutParams.x
                    initialY = layoutParams.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    isDragging = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (abs(dx) > 10 || abs(dy) > 10) {
                        isDragging = true
                    }
                    layoutParams.x = initialX + dx
                    layoutParams.y = initialY + dy
                    windowManager.updateViewLayout(v, layoutParams)
                    true
                }

                MotionEvent.ACTION_UP -> {
                    v.alpha = 0.78f
                    if (!isDragging) {
                        openVolumeControl()
                    } else {
                        snapToScreenEdge(v)
                    }
                    true
                }

                else -> false
            }
        }

        view.alpha = 0.78f
        windowManager.addView(view, layoutParams)
    }

    private fun snapToScreenEdge(view: View) {
        val metrics = resources.displayMetrics
        val screenWidth = metrics.widthPixels
        val marginPx = (8 * metrics.density).toInt()
        val viewWidth = view.width.coerceAtLeast((52 * metrics.density).toInt())

        layoutParams.x = if (layoutParams.x + viewWidth / 2 < screenWidth / 2) {
            marginPx
        } else {
            screenWidth - viewWidth - marginPx
        }
        layoutParams.y = layoutParams.y.coerceIn(
            (64 * metrics.density).toInt(),
            metrics.heightPixels - (120 * metrics.density).toInt()
        )
        windowManager.updateViewLayout(view, layoutParams)
        PrefsHelper.saveBallPosition(this, layoutParams.x, layoutParams.y)
    }

    private fun openVolumeControl() {
        val targetClass = if (PrefsHelper.isInstantSystemUi(this)) {
            InstantSystemVolumeActivity::class.java
        } else {
            VolumePanelActivity::class.java
        }
        val intent = Intent(this, targetClass).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        startActivity(intent)
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = getString(R.string.notif_channel_desc)
            setShowBadge(false)
        }
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, VolumePanelActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, FloatingBallService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_volume_tile)
            .setContentTitle(getString(R.string.notif_title))
            .setContentText(getString(R.string.notif_text))
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setContentIntent(openIntent)
            .addAction(0, getString(R.string.notif_action_stop), stopIntent)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        ballView?.let {
            if (it.isAttachedToWindow) {
                windowManager.removeView(it)
            }
        }
        ballView = null
    }
}
