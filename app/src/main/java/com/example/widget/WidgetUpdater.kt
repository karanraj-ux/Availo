package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build

object WidgetUpdater {

    /**
     * Immediately refreshes all active Availo home screen widgets (Command Center & Live Activity)
     * whenever any toggle changes in-app or any call/WhatsApp event is logged.
     */
    fun refreshAllWidgets(context: Context) {
        try {
            val appContext = context.applicationContext
            val appWidgetManager = AppWidgetManager.getInstance(appContext)

            val togglesIds = appWidgetManager.getAppWidgetIds(
                ComponentName(appContext, TogglesWidgetProvider::class.java)
            )
            for (id in togglesIds) {
                TogglesWidgetProvider.updateAppWidget(appContext, appWidgetManager, id)
            }

            val masterIds = appWidgetManager.getAppWidgetIds(
                ComponentName(appContext, MasterWidgetProvider::class.java)
            )
            for (id in masterIds) {
                MasterWidgetProvider.updateAppWidget(appContext, appWidgetManager, id)
            }
        } catch (_: Exception) {}
    }

    fun updateWidgetState(context: Context, mode: String, content: String) {
        val prefs = context.getSharedPreferences("widget_state", Context.MODE_PRIVATE)
        prefs.edit()
            .putString("mode", mode)
            .putString("content", content)
            .apply()
        refreshAllWidgets(context)
    }

    /**
     * Requests the Android launcher to pin the specified Availo widget directly to the Home Screen.
     * Returns true if the launcher supports 1-tap widget pinning.
     */
    fun requestPinWidget(context: Context, providerClass: Class<*>): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        return try {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            if (appWidgetManager.isRequestPinAppWidgetSupported) {
                val componentName = ComponentName(context, providerClass)
                appWidgetManager.requestPinAppWidget(componentName, null, null)
            } else {
                false
            }
        } catch (e: Exception) {
            false
        }
    }
}
