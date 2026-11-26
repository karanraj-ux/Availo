package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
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

class TogglesWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action !in setOf(
                ACTION_TOGGLE_MASTER,
                ACTION_TOGGLE_WA,
                ACTION_TOGGLE_GHOST,
                ACTION_TOGGLE_DND,
                ACTION_TOGGLE_PAUSE
            )
        ) return

        val pendingResult = goAsync()
        val settingsRepo = (context.applicationContext as ShieldApplication).container.settingsRepository

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val now = System.currentTimeMillis()
                when (action) {
                    ACTION_TOGGLE_MASTER, ACTION_TOGGLE_WA -> {
                        val current = settingsRepo.getBooleanSync(SettingsRepository.AUTO_RESPOND_WHATSAPP, false)
                        val next = !current
                        settingsRepo.updateBoolean(SettingsRepository.AUTO_RESPOND_WHATSAPP, next)
                        if (next) {
                            settingsRepo.updateLong(SettingsRepository.FOCUS_SESSION_START_TIME, now)
                        } else {
                            val startMs = settingsRepo.getLongSync(SettingsRepository.FOCUS_SESSION_START_TIME, 0L)
                            settingsRepo.updateLong(SettingsRepository.AUTO_REPLY_AUTO_OFF_UNTIL, 0L)
                            com.example.shield.FocusRecapHelper.postRecapIfNeeded(context, startMs, "WhatsApp Auto-Reply Ended")
                        }
                    }
                    ACTION_TOGGLE_GHOST -> {
                        val current = settingsRepo.getBooleanSync(SettingsRepository.GHOST_MODE, false)
                        val next = !current
                        settingsRepo.updateBoolean(SettingsRepository.GHOST_MODE, next)
                        if (next) {
                            settingsRepo.updateLong(SettingsRepository.FOCUS_SESSION_START_TIME, now)
                        } else {
                            settingsRepo.updateLong(SettingsRepository.GHOST_MODE_AUTO_OFF_UNTIL, 0L)
                        }
                    }
                    ACTION_TOGGLE_DND -> {
                        val currentMode = settingsRepo.getStringSync(SettingsRepository.SIM_DND_MODE, "OFF")
                        val nextMode = if (currentMode == "OFF") "SILENCE" else "OFF"
                        settingsRepo.updateString(SettingsRepository.SIM_DND_MODE, nextMode)
                    }
                    ACTION_TOGGLE_PAUSE -> {
                        // 1-Hour Deep Focus: activates both WA Auto-Reply and Call Guard for 60 minutes
                        val waUntil = settingsRepo.getLongSync(SettingsRepository.AUTO_REPLY_AUTO_OFF_UNTIL, 0L)
                        val is1hActive = waUntil > now
                        if (is1hActive) {
                            val startMs = settingsRepo.getLongSync(SettingsRepository.FOCUS_SESSION_START_TIME, 0L)
                            settingsRepo.updateBoolean(SettingsRepository.AUTO_RESPOND_WHATSAPP, false)
                            settingsRepo.updateBoolean(SettingsRepository.GHOST_MODE, false)
                            settingsRepo.updateLong(SettingsRepository.AUTO_REPLY_AUTO_OFF_UNTIL, 0L)
                            settingsRepo.updateLong(SettingsRepository.GHOST_MODE_AUTO_OFF_UNTIL, 0L)
                            com.example.shield.FocusRecapHelper.postRecapIfNeeded(context, startMs, "1h Focus Session Ended")
                        } else {
                            val until = now + 60 * 60_000L
                            settingsRepo.updateLong(SettingsRepository.FOCUS_SESSION_START_TIME, now)
                            settingsRepo.updateBoolean(SettingsRepository.AUTO_RESPOND_WHATSAPP, true)
                            settingsRepo.updateBoolean(SettingsRepository.GHOST_MODE, true)
                            settingsRepo.updateLong(SettingsRepository.AUTO_REPLY_AUTO_OFF_UNTIL, until)
                            settingsRepo.updateLong(SettingsRepository.GHOST_MODE_AUTO_OFF_UNTIL, until)
                        }
                    }
                }

                WidgetUpdater.refreshAllWidgets(context)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE_MASTER = "com.example.widget.ACTION_TOGGLE_MASTER"
        const val ACTION_TOGGLE_WA = "com.example.widget.ACTION_TOGGLE_WA"
        const val ACTION_TOGGLE_GHOST = "com.example.widget.ACTION_TOGGLE_GHOST"
        const val ACTION_TOGGLE_PAUSE = "com.example.widget.ACTION_TOGGLE_PAUSE"
        const val ACTION_TOGGLE_DND = "com.example.widget.ACTION_TOGGLE_DND"

        fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val settingsRepo = (context.applicationContext as ShieldApplication).container.settingsRepository
            val now = System.currentTimeMillis()
            val isWaOn = settingsRepo.getBooleanSync(SettingsRepository.AUTO_RESPOND_WHATSAPP, false)
            val isGhostOn = settingsRepo.getBooleanSync(SettingsRepository.GHOST_MODE, false)
            val simDndMode = settingsRepo.getStringSync(SettingsRepository.SIM_DND_MODE, "OFF")
            val simTargetSlot = settingsRepo.getIntSync(SettingsRepository.SIM_DND_TARGET_SLOT, 1)
            val isSimMuted = simDndMode != "OFF"

            val autoOffUntil = maxOf(
                settingsRepo.getLongSync(SettingsRepository.AUTO_REPLY_AUTO_OFF_UNTIL, 0L),
                settingsRepo.getLongSync(SettingsRepository.GHOST_MODE_AUTO_OFF_UNTIL, 0L)
            )
            val remainingMins = if ((isWaOn || isGhostOn) && autoOffUntil > now) {
                ((autoOffUntil - now) / 60_000L).toInt().coerceAtLeast(1)
            } else 0

            val activeCount = listOf(isWaOn, isGhostOn, isSimMuted).count { it }
            val views = RemoteViews(context.packageName, R.layout.widget_toggles)

            // Status Badge
            val statusText = when {
                remainingMins > 0 -> "● FOCUS (${remainingMins}m)"
                activeCount > 0 -> "● $activeCount ACTIVE"
                else -> "STANDBY"
            }
            views.setTextViewText(R.id.widget_status_badge, statusText)
            views.setInt(
                R.id.widget_status_badge,
                "setBackgroundResource",
                if (activeCount > 0) R.drawable.widget_pill_active else R.drawable.widget_pill_inactive
            )

            // 1. WhatsApp Auto-Reply Pill
            views.setTextViewText(R.id.btn_master, if (isWaOn) "💬 WA Reply\nACTIVE" else "💬 WA Reply\nOFF")
            views.setInt(
                R.id.btn_master,
                "setBackgroundResource",
                if (isWaOn) R.drawable.widget_pill_active else R.drawable.widget_pill_inactive
            )

            // 2. Call Guard Pill
            views.setTextViewText(R.id.btn_ghost, if (isGhostOn) "🛡️ Call Guard\nACTIVE" else "🛡️ Call Guard\nOFF")
            views.setInt(
                R.id.btn_ghost,
                "setBackgroundResource",
                if (isGhostOn) R.drawable.widget_pill_active else R.drawable.widget_pill_inactive
            )

            // 3. Work SIM DND Pill
            val simLabel = "SIM ${simTargetSlot + 1}"
            views.setTextViewText(
                R.id.btn_dnd,
                if (isSimMuted) "📱 $simLabel\n$simDndMode" else "📱 $simLabel\nOPEN"
            )
            views.setInt(
                R.id.btn_dnd,
                "setBackgroundResource",
                if (isSimMuted) R.drawable.widget_pill_active else R.drawable.widget_pill_inactive
            )

            // 4. 1-Hour Deep Focus Pill
            views.setTextViewText(
                R.id.btn_pause,
                if (remainingMins > 0) "⚡ Focus Timer\n${remainingMins}m LEFT" else "⚡ 1h Focus\nSTART"
            )
            views.setInt(
                R.id.btn_pause,
                "setBackgroundResource",
                if (remainingMins > 0) R.drawable.widget_pill_active else R.drawable.widget_pill_inactive
            )

            // Header opens MainActivity
            val openAppIntent = PendingIntent.getActivity(
                context,
                100,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_header, openAppIntent)

            // Pill broadcast actions
            views.setOnClickPendingIntent(R.id.btn_master, getPendingIntent(context, ACTION_TOGGLE_WA, 1))
            views.setOnClickPendingIntent(R.id.btn_ghost, getPendingIntent(context, ACTION_TOGGLE_GHOST, 2))
            views.setOnClickPendingIntent(R.id.btn_dnd, getPendingIntent(context, ACTION_TOGGLE_DND, 3))
            views.setOnClickPendingIntent(R.id.btn_pause, getPendingIntent(context, ACTION_TOGGLE_PAUSE, 4))

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun getPendingIntent(context: Context, action: String, requestCode: Int): PendingIntent {
            val intent = Intent(context, TogglesWidgetProvider::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
