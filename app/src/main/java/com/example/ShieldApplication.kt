package com.example

import android.app.Application
import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.di.AppContainer
import com.example.di.DefaultAppContainer
import com.example.shield.CalendarSyncWorker
import com.example.shield.SleepSyncWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.util.concurrent.TimeUnit

class ShieldApplication : Application() {
    lateinit var container: AppContainer
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        container = DefaultAppContainer(this)
        scheduleBackgroundSyncWorkers(this)
    }

    private fun createNotificationChannels() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val name = "VIP Call Alerts"
            val descriptionText = "Notifications for VIP DND bypass calls"
            val importance = android.app.NotificationManager.IMPORTANCE_HIGH
            val channel = android.app.NotificationChannel("vip_calls", name, importance).apply {
                description = descriptionText
                setBypassDnd(true)
            }
            val notificationManager: android.app.NotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            notificationManager.createNotificationChannel(channel)
            val generalChannel = android.app.NotificationChannel(
                "general",
                "General Notifications",
                android.app.NotificationManager.IMPORTANCE_DEFAULT
            )
            notificationManager.createNotificationChannel(generalChannel)
        }
    }

    companion object {
        private const val CALENDAR_WORK_NAME = "availo_calendar_focus_sync"
        private const val SLEEP_WORK_NAME = "availo_sleep_focus_sync"

        fun scheduleBackgroundSyncWorkers(context: Context) {
            try {
                val workManager = WorkManager.getInstance(context)
                val calendarRequest = PeriodicWorkRequestBuilder<CalendarSyncWorker>(15, TimeUnit.MINUTES).build()
                val sleepRequest = PeriodicWorkRequestBuilder<SleepSyncWorker>(15, TimeUnit.MINUTES).build()

                workManager.enqueueUniquePeriodicWork(
                    CALENDAR_WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    calendarRequest
                )
                workManager.enqueueUniquePeriodicWork(
                    SLEEP_WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    sleepRequest
                )
            } catch (e: Exception) {
                android.util.Log.e("ShieldApplication", "Failed to schedule PeriodicWork", e)
            }
        }

        fun triggerImmediateSync(context: Context) {
            try {
                val workManager = WorkManager.getInstance(context)
                workManager.enqueue(OneTimeWorkRequestBuilder<CalendarSyncWorker>().build())
                workManager.enqueue(OneTimeWorkRequestBuilder<SleepSyncWorker>().build())
            } catch (e: Exception) {
                android.util.Log.e("ShieldApplication", "Failed to trigger immediate sync", e)
            }
        }
    }
}
