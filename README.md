Anti-Theft Security App Android

A modern Android Anti-Theft Protection System built with Foreground Services, Sensors, and Smart Unlock Detection.

This app triggers an alarm when suspicious activity occurs—such as charger removal, phone removed from pocket, sudden motion/shake, or intruder unlock attempts.

Features Overview
1. Charger Removal Detection

Runs through a Foreground Service

Detects ACTION_POWER_DISCONNECTED

Triggers alarm sound + vibration instantly

Alarm only stops if:

Fingerprint unlock within 2 seconds

❗ Not stopped if unlock is PIN/Pattern (intruder)

2. Pocket Removal Detection

Uses Proximity Sensor

Detects if phone was inside pocket

After pocket detection:

Removing phone → Alarm starts

Includes 3-second grace period to avoid false triggers

3. Motion / Shake Detection

Uses Accelerometer sensor

Detects shake or abrupt movement

Threshold-based detection to minimize false alarms

2-second cooldown to avoid multiple triggers

4. Smart Unlock Logic (Fingerprint vs PIN/Pattern)

A powerful detection system that decides when to stop the alarm.

Event	Meaning	Behavior
Unlock within < 2 seconds	Fingerprint unlock	Alarm stops
Unlock after > 2 seconds	PIN/Pattern unlock	Alarm continues

App also checks for:

Biometric hardware

Fingerprint enrollment

Biometric authentication capability

Alarm System

Powered by AlarmHelper:

Looping alarm sound (MediaPlayer)

Continuous vibration waveform

Auto-cleans:

Receivers

MediaPlayer

Vibrator

Memory leaks (WeakReference used)

🏗️ Project Architecture
/services
    ├── PocketService.kt
    ├── ChargerService.kt
    └── MotionService.kt

/utils
    └── AlarmHelper.kt

MainActivity.kt

How It Works
harger Mode
Charger unplugged → AlarmHelper.startAlarm()
               ↓
User unlocks phone
               ↓
Fingerprint (< 2 sec) → Stop alarm
PIN/Pattern (> 2 sec) → Alarm continues

Pocket Mode
Proximity covered → phone inside pocket
Proximity uncovered → phone removed → ALARM

Motion Mode
Accelerometer detects movement > threshold → ALARM

Permissions Required
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_SPECIAL_USE" />
<uses-permission android:name="android.permission.VIBRATE" />
<uses-permission android:name="android.permission.WAKE_LOCK" />
<uses-permission android:name="android.permission.USE_BIOMETRIC" />
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />

