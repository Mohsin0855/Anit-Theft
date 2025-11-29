package com.example.anittheft.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.anittheft.R
import com.example.anittheft.utils.AlarmHelper

class PocketService : Service(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var proximitySensor: Sensor? = null
    private var isInPocket = false
    private var hasBeenInPocket = false
    private var startTime: Long = 0

    override fun onCreate() {
        super.onCreate()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        proximitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startTime = System.currentTimeMillis()
        startForeground(1, createNotification())

        proximitySensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        } ?: run {
            Log.e("PocketService", "Proximity sensor not available")
        }

        return START_STICKY
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            val distance = it.values[0]
            val maxRange = it.sensor.maximumRange

            val isCurrentlyCovered = distance < 5.0f

            Log.d("PocketService", "Proximity: $distance cm, maxRange: $maxRange, covered: $isCurrentlyCovered")

            val gracePeriodPassed = System.currentTimeMillis() - startTime > 3000

            if (!gracePeriodPassed) {

                if (isCurrentlyCovered) {
                    hasBeenInPocket = true
                    isInPocket = true
                }
                return
            }

            if (isCurrentlyCovered) {
                isInPocket = true
                hasBeenInPocket = true
                Log.d("PocketService", "Phone is IN pocket")
            } else {
                if (isInPocket && hasBeenInPocket) {
                    Log.d("PocketService", "Phone REMOVED from pocket - triggering alarm")
                    AlarmHelper.startAlarm(this)
                    isInPocket = false
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        Log.d("PocketService", "Sensor accuracy changed: $accuracy")
    }

    override fun onDestroy() {
        super.onDestroy()
        sensorManager.unregisterListener(this)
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
            .setContentText(getString(R.string.pocket_mode) + " " + getString(R.string.service_running))
            .setSmallIcon(R.mipmap.ic_launcher)
            .build()
    }
}