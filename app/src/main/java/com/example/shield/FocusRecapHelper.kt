package com.example.shield

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.ShieldApplication
import com.example.data.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object FocusRecapHelper {

    private const val RECAP_CHANNEL_ID = "availo_focus_recap"
    private const val RECAP_NOTIFICATION_ID = 9402

    /**
     * Replaces `[name]` and `[back_at]` placeholders in an auto-reply template with
     * the sender's clean name and the user's real expected return time.
     */
    fun formatSmartReply(
        context: Context,
        rawTemplate: String,
        senderTitle: String,
        settingsRepo: SettingsRepository
    ): String {
        val cleanName = senderTitle
            .substringBefore("(")
            .substringBefore(":")
            .trim()
            .ifBlank { "there" }

        val backAtStr = resolveBackAtTimeString(context, settingsRepo)

        return rawTemplate
            .replace("[name]", cleanName, ignoreCase = true)
            .replace("[back_at]", backAtStr, ignoreCase = true)
            .replace("[time]", backAtStr, ignoreCase = true)
    }

    /**
     * Resolves the user's expected return time from:
     * 1. Active Auto-Reply or Call Guard countdown timer
     * 2. Active Calendar Meeting end time
     * 3. Active Sleep Window wake-up time
     * 4. Fallback (+1 hour from now)
     */
    fun resolveBackAtTimeString(
        @Suppress("UNUSED_PARAMETER") context: Context,
        settingsRepo: SettingsRepository
    ): String {
        val now = System.currentTimeMillis()
        val fmt = SimpleDateFormat("h:mm a", Locale.getDefault())

        // 1. Check active countdown timers
        val autoReplyUntil = settingsRepo.getLongSync(SettingsRepository.AUTO_REPLY_AUTO_OFF_UNTIL, 0L)
        if (autoReplyUntil > now) {
            return fmt.format(Date(autoReplyUntil))
        }
        val ghostUntil = settingsRepo.getLongSync(SettingsRepository.GHOST_MODE_AUTO_OFF_UNTIL, 0L)
        if (ghostUntil > now) {
            return fmt.format(Date(ghostUntil))
        }

        // 2. Check active Calendar meeting end timestamp
        val calEventEnd = settingsRepo.getLongSync(SettingsRepository.CALENDAR_EVENT_END_TIME, 0L)
        if (calEventEnd > now) {
            return fmt.format(Date(calEventEnd))
        }

        // 3. Check Sleep schedule wake time if sleep mode is enabled
        val sleepEnabled = settingsRepo.getBooleanSync(SettingsRepository.SLEEP_MODE_ENABLED, false)
        if (sleepEnabled) {
            val wakeHour = settingsRepo.getIntSync(SettingsRepository.SLEEP_END_HOUR, 7)
            val wakeMin = settingsRepo.getIntSync(SettingsRepository.SLEEP_END_MINUTE, 0)
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, wakeHour)
                set(Calendar.MINUTE, wakeMin)
                set(Calendar.SECOND, 0)
            }
            return fmt.format(cal.time)
        }

        // 4. Default fallback: 1 hour from now
        return fmt.format(Date(now + 60 * 60 * 1000L))
    }

    /**
     * Queries local Room database logs since [sessionStartMs] and posts a single
     * summary notification if any calls were rejected or WhatsApp auto-replies were sent.
     */
    fun postRecapIfNeeded(context: Context, sessionStartMs: Long, reasonLabel: String = "Focus Session Ended") {
        val effectiveStart = if (sessionStartMs > 0L) sessionStartMs else (System.currentTimeMillis() - 8 * 3600 * 1000L)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as ShieldApplication
                val allLogs = app.container.smsRepository.getAllLogsSync()
                val sessionLogs = allLogs.filter { it.timestamp >= effectiveStart }
                if (sessionLogs.isEmpty()) return@launch

                val callsRejected = sessionLogs.count {
                    it.status.contains("REJECTED", true) ||
                            it.status.contains("DEFLECTED", true) ||
                            it.status.contains("BLOCKED", true) ||
                            it.status.contains("SILENCED", true)
                }
                val repliesSent = sessionLogs.count {
                    it.status.contains("REPLY", true) || it.status.contains("WHATSAPP", true)
                }
                val vipBypasses = sessionLogs.count {
                    it.status.contains("BYPASS", true) || it.status.contains("VIP", true) || it.status.contains("EMERGENCY", true)
                }

                if (callsRejected == 0 && repliesSent == 0 && vipBypasses == 0) return@launch

                val parts = buildList {
                    if (callsRejected > 0) add("$callsRejected ${if (callsRejected == 1) "call" else "calls"} screened")
                    if (repliesSent > 0) add("$repliesSent WhatsApp ${if (repliesSent == 1) "reply" else "replies"} sent")
                    if (vipBypasses > 0) add("$vipBypasses VIP ${if (vipBypasses == 1) "breakthrough" else "breakthroughs"}")
                }
                val summaryText = parts.joinToString(" • ")

                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val channel = NotificationChannel(
                        RECAP_CHANNEL_ID,
                        "Focus Session Recaps",
                        NotificationManager.IMPORTANCE_DEFAULT
                    ).apply {
                        description = "Summary of calls screened and WhatsApp replies sent while you were away"
                    }
                    nm.createNotificationChannel(channel)
                }

                val openIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    RECAP_NOTIFICATION_ID,
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val notif = NotificationCompat.Builder(context, RECAP_CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle("🛡️ $reasonLabel")
                    .setContentText(summaryText)
                    .setStyle(
                        NotificationCompat.BigTextStyle()
                            .bigText("$summaryText while protection was active. Tap to view full activity log in Availo.")
                    )
                    .setContentIntent(pendingIntent)
                    .setAutoCancel(true)
                    .build()

                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    androidx.core.content.ContextCompat.checkSelfPermission(
                        context,
                        android.Manifest.permission.POST_NOTIFICATIONS
                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                ) {
                    nm.notify(RECAP_NOTIFICATION_ID, notif)
                }
            } catch (e: Exception) {
                Log.e("FocusRecapHelper", "Failed to post focus recap notification", e)
            }
        }
    }
}
