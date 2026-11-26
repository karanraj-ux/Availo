package com.example.shield

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.data.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class BotInterpretationResult(
    val replyText: String,
    val commandType: String,
    val triggeredEmergencyAlert: Boolean = false
)

object WhatsAppBotInterpreter {

    private const val EMERGENCY_CHANNEL_ID = "emergency_urgent_alerts"
    private const val TAG = "WhatsAppBotInterpreter"

    fun interpretMessage(
        context: Context,
        sender: String,
        messageText: String,
        @Suppress("UNUSED_PARAMETER") settingsRepo: SettingsRepository
    ): BotInterpretationResult? {
        val trimmed = messageText.trim()
        val lower = trimmed.lowercase()

        // Emergency Protocol: #urgent, URGENT, or EMERGENCY
        val isUrgentCommand = lower == "#urgent" || lower.startsWith("#urgent ") ||
                lower == "#emergency" || lower.startsWith("#emergency ") ||
                trimmed.equals("URGENT", ignoreCase = false) ||
                trimmed.equals("EMERGENCY", ignoreCase = false) ||
                trimmed.contains("URGENT!!")

        if (isUrgentCommand) {
            triggerUrgentAlarm(context, sender, trimmed)
            return BotInterpretationResult(
                replyText = "⚠️ [EMERGENCY ALERT DELIVERED]\nYour urgent message bypassed silent mode and sounded the phone alarm. The user has been notified with high priority.",
                commandType = "URGENT",
                triggeredEmergencyAlert = true
            )
        }

        return null
    }

    private fun triggerUrgentAlarm(context: Context, sender: String, originalMessage: String) {
        Log.w(TAG, "URGENT keyword received from $sender! Triggering full emergency alarm & DND bypass.")

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // 1. Maximize Alarm Audio Stream Volume
                val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
                audioManager.setStreamVolume(AudioManager.STREAM_ALARM, maxVolume, 0)

                // 2. Play Alarm Sound for 15 seconds
                val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                val ringtone = RingtoneManager.getRingtone(context, alarmUri)
                ringtone?.let {
                    it.audioAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    it.play()

                    launch {
                        delay(15000)
                        try {
                            if (it.isPlaying) it.stop()
                        } catch (e: Exception) {
                            Log.e(TAG, "Error stopping ringtone", e)
                        }
                    }
                }

                // 3. Trigger Emergency Vibration Pattern
                try {
                    val pattern = longArrayOf(0, 600, 200, 600, 200, 1000)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                        vm?.defaultVibrator?.vibrate(VibrationEffect.createWaveform(pattern, -1))
                    } else {
                        @Suppress("DEPRECATION")
                        val vib = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            vib?.vibrate(VibrationEffect.createWaveform(pattern, -1))
                        } else {
                            @Suppress("DEPRECATION")
                            vib?.vibrate(pattern, -1)
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Vibration failed", e)
                }

                // 4. Post High Priority Notification
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val channel = NotificationChannel(
                        EMERGENCY_CHANNEL_ID,
                        "Emergency Alerts",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "High-priority alarms from verified contacts & urgent keywords"
                        enableVibration(true)
                        enableLights(true)
                    }
                    nm.createNotificationChannel(channel)
                }

                val notif = NotificationCompat.Builder(context, EMERGENCY_CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.ic_dialog_alert)
                    .setContentTitle("🚨 EMERGENCY ALERT: $sender")
                    .setContentText(originalMessage)
                    .setStyle(
                        NotificationCompat.BigTextStyle()
                            .bigText("Emergency command received via WhatsApp from $sender:\n\n$originalMessage")
                    )
                    .setPriority(NotificationCompat.PRIORITY_MAX)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setAutoCancel(true)
                    .build()

                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    androidx.core.content.ContextCompat.checkSelfPermission(
                        context,
                        android.Manifest.permission.POST_NOTIFICATIONS
                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                ) {
                    nm.notify(sender.hashCode(), notif)
                }

            } catch (e: Exception) {
                Log.e(TAG, "Failed to execute emergency alarm protocol", e)
            }
        }
    }
}
