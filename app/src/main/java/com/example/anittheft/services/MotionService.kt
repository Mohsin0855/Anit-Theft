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
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.anittheft.R
import com.example.anittheft.utils.AlarmHelper
import kotlin.math.abs

class MotionService : Service(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var isMonitoring = false

    private var lastX = 0f
    private var lastY = 0f
    private var lastZ = 0f
    private var isFirstReading = true

    private val shakeThreshold = 8f
    private val handler = Handler(Looper.getMainLooper())
    private var lastShakeTime = 0L
    private val shakeCoolDown = 2000L

    override fun onCreate() {
        super.onCreate()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (accelerometer == null) {
            Log.e("MotionService", "Accelerometer not available!")
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(3, createNotification())

        handler.postDelayed({
            isMonitoring = true
            isFirstReading = true
            Log.d("MotionService", "Motion monitoring started")

            accelerometer?.let {
                sensorManager.registerListener(
                    this,
                    it,
                    SensorManager.SENSOR_DELAY_GAME
                )
            }
        }, 3000)

        return START_STICKY
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (!isMonitoring || event == null) return

        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        if (isFirstReading) {
            lastX = x
            lastY = y
            lastZ = z
            isFirstReading = false
            return
        }

        val deltaX = abs(lastX - x)
        val deltaY = abs(lastY - y)
        val deltaZ = abs(lastZ - z)

        val totalDelta = deltaX + deltaY + deltaZ

        Log.d("MotionService", "Motion delta: $totalDelta (threshold: $shakeThreshold)")
        lastX = x
        lastY = y
        lastZ = z

        val currentTime = System.currentTimeMillis()
        if (totalDelta > shakeThreshold) {
            if (currentTime - lastShakeTime > shakeCoolDown) {
                Log.d("MotionService", "SHAKE DETECTED! Delta: $totalDelta")
                lastShakeTime = currentTime

                if (!AlarmHelper.isAlarmRunning) {
                    AlarmHelper.startAlarm(this)
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        Log.d("MotionService", "Sensor accuracy: $accuracy")
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        sensorManager.unregisterListener(this)
        isMonitoring = false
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
            .setContentText(getString(R.string.motion_mode) + " " + getString(R.string.service_running))
            .setSmallIcon(R.mipmap.ic_launcher)
            .build()
    }
}