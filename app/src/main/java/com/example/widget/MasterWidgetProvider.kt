package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.ShieldApplication
import com.example.data.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MasterWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                for (appWidgetId in appWidgetIds) {
                    updateAppWidgetSync(context, appWidgetManager, appWidgetId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            CoroutineScope(Dispatchers.IO).launch {
                updateAppWidgetSync(context, appWidgetManager, appWidgetId)
            }
        }

        private suspend fun updateAppWidgetSync(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
                try {
                    val app = context.applicationContext as ShieldApplication
                    val settingsRepo = app.container.settingsRepository
                    val recentLogs = app.container.smsRepository.getAllLogsSync()

                    val isWaOn = settingsRepo.getBooleanSync(SettingsRepository.AUTO_RESPOND_WHATSAPP, false)
                    val isGhostOn = settingsRepo.getBooleanSync(SettingsRepository.GHOST_MODE, false)

                    val callsDropped = maxOf(
                        settingsRepo.getIntSync(SettingsRepository.SPAM_BLOCKED_COUNT, 0),
                        recentLogs.count {
                            it.status.contains("REJECTED", true) ||
                                    it.status.contains("DEFLECTED", true) ||
                                    it.status.contains("BLOCKED", true)
                        }
                    )
                    val waReplies = recentLogs.count {
                        it.status.contains("REPLY", true) || it.status.contains("WHATSAPP", true)
                    }
                    val vipBypasses = recentLogs.count {
                        it.status.contains("BYPASS", true) || it.status.contains("VIP", true) || it.status.contains("EMERGENCY", true)
                    }

                    val latestLog = recentLogs.firstOrNull()
                    val latestSummary = if (latestLog != null) {
                        val timeStr = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(latestLog.timestamp))
                        "$timeStr • ${latestLog.sender.ifBlank { "Caller" }}: ${latestLog.message}"
                    } else {
                        "No recent intercepts • Tap to open Availo Command Center"
                    }

                    val views = RemoteViews(context.packageName, R.layout.widget_master)
                    views.setTextViewText(
                        R.id.widget_stats_row,
                        "$callsDropped Calls Dropped • $waReplies WA Replies • $vipBypasses VIP"
                    )
                    views.setTextViewText(R.id.widget_content, latestSummary)
                    views.setTextViewText(
                        R.id.widget_action_btn,
                        if (isWaOn) "💬 WA: ON" else if (isGhostOn) "🛡️ Calls: ON" else "WA: OFF"
                    )
                    views.setInt(
                        R.id.widget_action_btn,
                        "setBackgroundResource",
                        if (isWaOn || isGhostOn) R.drawable.widget_pill_active else R.drawable.widget_pill_inactive
                    )

                    // Tapping widget root opens MainActivity
                    val openIntent = Intent(context, MainActivity::class.java)
                    val openPending = PendingIntent.getActivity(
                        context,
                        appWidgetId,
                        openIntent,
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                    )
                    views.setOnClickPendingIntent(R.id.widget_root, openPending)
                    views.setOnClickPendingIntent(R.id.widget_content, openPending)

                    // Tapping action button toggles WA Auto-Reply directly
                    val toggleWaIntent = Intent(context, TogglesWidgetProvider::class.java).apply {
                        action = TogglesWidgetProvider.ACTION_TOGGLE_WA
                    }
                    val togglePending = PendingIntent.getBroadcast(
                        context,
                        201,
                        toggleWaIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_action_btn, togglePending)

                    appWidgetManager.updateAppWidget(appWidgetId, views)
                } catch (_: Exception) {}
        }
    }
}
