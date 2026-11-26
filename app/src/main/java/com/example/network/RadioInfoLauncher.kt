package com.example.network

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast

object RadioInfoLauncher {

    /**
     * Direct explicit component targets for the hidden *#*#4636#*#* Radio / Phone Info menu
     * across AOSP, Pixel, Samsung, Xiaomi/HyperOS, OnePlus, Motorola, Asus, Sony, etc.
     */
    private val TARGET_COMPONENTS = listOf(
        ComponentName("com.android.settings", "com.android.settings.RadioInfo"),
        ComponentName("com.android.settings", "com.android.settings.TestingSettings"),
        ComponentName("com.android.settings", "com.android.settings.Settings\$TestingSettingsActivity"),
        ComponentName("com.android.settings", "com.android.settings.Settings\$RadioInfoActivity"),
        ComponentName("com.android.phone", "com.android.phone.settings.RadioInfo"),
        ComponentName("com.sec.android.app.servicemodeapp", "com.sec.android.app.servicemodeapp.ServiceModeApp"),
        ComponentName("com.sec.android.RilServiceModeApp", "com.sec.android.RilServiceModeApp.ServiceModeApp")
    )

    /**
     * Attempts to open the hidden RadioInfo testing menu directly via ComponentName,
     * without falling back immediately to the generic network settings.
     * Returns true if a RadioInfo activity was launched, false otherwise.
     */
    fun launchRadioInfo(context: Context): Boolean {
        for (comp in TARGET_COMPONENTS) {
            try {
                val intent = Intent().apply {
                    component = comp
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                context.startActivity(intent)
                return true
            } catch (e: SecurityException) {
                // OEM protected this specific component, continue trying others
                continue
            } catch (e: ActivityNotFoundException) {
                continue
            } catch (e: Exception) {
                continue
            }
        }
        return false
    }

    /**
     * Copies *#*#4636#*#* to clipboard and opens the phone dialer,
     * allowing the user to paste it in 1 second if their Android version restricts direct intent calls.
     */
    fun launchDialerWithCode(context: Context): Boolean {
        try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val clip = ClipData.newPlainText("Availo Secret Code", "*#*#4636#*#*")
            clipboard?.setPrimaryClip(clip)

            val intent = Intent(Intent.ACTION_DIAL).apply {
                data = Uri.parse("tel:" + Uri.encode("*#*#4636#*#*"))
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            Toast.makeText(context, "Code copied! Paste into dialer if needed: *#*#4636#*#*", Toast.LENGTH_LONG).show()
            return true
        } catch (e: Exception) {
            return false
        }
    }

    /**
     * Opens SIM & Mobile Network Settings directly.
     */
    fun launchNetworkSettings(context: Context): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_NETWORK_OPERATOR_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            try {
                val fallback = Intent(Settings.ACTION_WIRELESS_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(fallback)
                true
            } catch (ex: Exception) {
                false
            }
        }
    }
}
