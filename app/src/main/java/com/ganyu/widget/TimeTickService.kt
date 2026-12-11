package com.ganyu.widget

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.IBinder

class TimeTickService : Service() {

    private val timeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            GanyuWidgetProvider.updateAllWidgets(context)
        }
    }

    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        registerReceiver(timeReceiver, filter)
        GanyuWidgetProvider.updateAllWidgets(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        GanyuWidgetProvider.updateAllWidgets(this)
        return START_STICKY
    }

    override fun onDestroy() {
        unregisterReceiver(timeReceiver)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundNotification() {
        val channelId = "ganyu_widget_sync"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Обновление времени виджета",
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }

        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
                .setContentTitle("Ganyu Liyue Widget")
                .setContentText("Синхронизация времени суток")
                .setSmallIcon(android.R.drawable.ic_menu_recent_history)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("Ganyu Liyue Widget")
                .setSmallIcon(android.R.drawable.ic_menu_recent_history)
                .build()
        }

        startForeground(101, notification)
    }
}
