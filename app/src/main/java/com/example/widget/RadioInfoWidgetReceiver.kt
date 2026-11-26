package com.example.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.network.RadioInfoLauncher

class RadioInfoWidgetReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == RadioInfoWidgetProvider.ACTION_LAUNCH_RADIO) {
            RadioInfoLauncher.launchRadioInfo(context)
        }
    }
}
