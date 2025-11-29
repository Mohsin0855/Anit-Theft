package com.example.anittheft.utils

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.biometric.BiometricManager

object AlarmHelper {
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    var isAlarmRunning = false

    private var screenOffTime = 0L
    private var screenOnTime = 0L
    private var screenReceiver: BroadcastReceiver? = null
    private var activeContext: java.lang.ref.WeakReference<Context>? = null

    private var wasScreenOff = false

    fun startAlarm(context: Context) {
        if (isAlarmRunning) return

        try {
            isAlarmRunning = true
            activeContext = java.lang.ref.WeakReference(context)
            wasScreenOff = false

            screenReceiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    when (intent?.action) {
                        Intent.ACTION_SCREEN_OFF -> {
                            wasScreenOff = true
                            screenOffTime = System.currentTimeMillis()
                            Log.d("AlarmHelper", "Screen turned OFF at: $screenOffTime")
                        }
                        Intent.ACTION_SCREEN_ON -> {
                            screenOnTime = System.currentTimeMillis()
                            Log.d("AlarmHelper", "Screen turned ON at: $screenOnTime")
                        }
                        Intent.ACTION_USER_PRESENT -> {
                            val unlockTime = System.currentTimeMillis()
                            val unlockDuration = if (screenOnTime > 0) unlockTime - screenOnTime else 0L

                            Log.d("AlarmHelper", "Device UNLOCKED at: $unlockTime")
                            Log.d("AlarmHelper", "Unlock duration: ${unlockDuration}ms, wasScreenOff = $wasScreenOff")

                            if (wasScreenOff && unlockDuration < 2000) {
                                Log.d("AlarmHelper", "Fast unlock detected (${unlockDuration}ms) - likely fingerprint")

                                if (isBiometricAvailable(context)) {
                                    Log.d("AlarmHelper", "Biometric is available - STOPPING ALARM")
                                    stopAlarm()
                                } else {
                                    Log.d("AlarmHelper", "Biometric not available - alarm continues")
                                }
                            } else if (wasScreenOff) {
                                Log.d("AlarmHelper", "Slow unlock (${unlockDuration}ms) - likely PIN/Pattern - alarm continues")
                            }

                            wasScreenOff = false
                            screenOffTime = 0L
                            screenOnTime = 0L
                        }
                    }
                }
            }

            val filter = android.content.IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            }
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(screenReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                context.registerReceiver(screenReceiver, filter)
            }

            // Vibration
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vibratorManager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 500, 500), 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 500, 500), 0)
            }

            // Sound
            val notification = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

            mediaPlayer = MediaPlayer().apply {
                setDataSource(context, notification)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                isLooping = true
                prepare()
                start()
            }

        } catch (e: Exception) {
            Log.e("AlarmHelper", "Error starting alarm", e)
            stopAlarm()
        }
    }

    private fun isBiometricAvailable(context: Context): Boolean {
        return try {
            val biometricManager = BiometricManager.from(context)
            val canAuthenticate = biometricManager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.BIOMETRIC_WEAK
            )
            canAuthenticate == BiometricManager.BIOMETRIC_SUCCESS
        } catch (e: Exception) {
            Log.e("AlarmHelper", "Error checking biometric", e)
            false
        }
    }

    fun stopAlarm() {
        isAlarmRunning = false
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null

            vibrator?.cancel()
            vibrator = null

            val context = activeContext?.get()
            if (screenReceiver != null && context != null) {
                try {
                    context.unregisterReceiver(screenReceiver)
                } catch (e: IllegalArgumentException) {

                }
            }
            screenReceiver = null
            activeContext = null
            wasScreenOff = false
            screenOffTime = 0L
            screenOnTime = 0L
        } catch (e: Exception) {
            Log.e("AlarmHelper", "Error stopping alarm", e)
        }
    }
}