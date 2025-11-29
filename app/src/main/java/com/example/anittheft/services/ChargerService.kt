package com.example.anittheft.services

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
import androidx.core.app.NotificationCompat
import com.example.anittheft.R
import com.example.anittheft.utils.AlarmHelper


class ChargerService : Service() {

    private val chargerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_POWER_DISCONNECTED) {
                AlarmHelper.startAlarm(context!!)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(2, createNotification())

        val filter = IntentFilter(Intent.ACTION_POWER_DISCONNECTED)
        registerReceiver(chargerReceiver, filter)

        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(chargerReceiver)
        } catch (e: IllegalArgumentException) {
            // Receiver not registered
        }
        AlarmHelper.stopAlarm()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    private fun createNotification(): Notification {
        val channelId = "AntiTheftChannel"
        val channelName = getString(R.string.notification_channel_name)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, channelName, NotificationManager.IMPORTANCE_LOW)
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }

        return NotificationCompat.Builder(this, channelId)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.charger_mode) + " " + getString(R.string.service_running))
            .setSmallIcon(R.mipmap.ic_launcher)
            .build()
    }
}