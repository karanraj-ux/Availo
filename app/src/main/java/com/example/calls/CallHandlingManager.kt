package com.example.calls

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import android.net.Uri
import android.telecom.TelecomManager
import android.util.Log
import com.example.data.SmsLogEntity
import com.example.data.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object CallHandlingManager {

    private var originalRingerMode: Int? = null
    private var originalVolume: Int? = null
    private var currentlyBypassedNumber: String? = null

    fun isRepeatedEmergencyCaller(context: Context, number: String): Boolean {
        val settingsRepo = (context.applicationContext as com.example.ShieldApplication).container.settingsRepository
        val overrideDnd = settingsRepo.getBooleanSync(SettingsRepository.OVERRIDE_DND, false)
        if (!overrideDnd) return false

        val thresholdCalls = settingsRepo.getIntSync(SettingsRepository.DND_THRESHOLD_CALLS, 2)
        val timeframeMinutes = settingsRepo.getIntSync(SettingsRepository.DND_TIMEFRAME_MINUTES, 5)

        if (androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.READ_CALL_LOG
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }

        return try {
            val projection = arrayOf(android.provider.CallLog.Calls.DATE, android.provider.CallLog.Calls.NUMBER)
            val cursor = context.contentResolver.query(
                android.provider.CallLog.Calls.CONTENT_URI,
                projection,
                null,
                null,
                android.provider.CallLog.Calls.DATE + " DESC LIMIT 20"
            )

            var recentCount = 1 // Count the current ringing call
            val now = System.currentTimeMillis()
            val timeLimit = now - (timeframeMinutes * 60 * 1000L)
            val cleanIncoming = number.replace(Regex("[^0-9]"), "")

            cursor?.use { c ->
                val dateIdx = c.getColumnIndex(android.provider.CallLog.Calls.DATE)
                val numberIdx = c.getColumnIndex(android.provider.CallLog.Calls.NUMBER)

                while (c.moveToNext()) {
                    val callDate = c.getLong(dateIdx)
                    if (callDate < timeLimit) break

                    val callNumber = c.getString(numberIdx) ?: ""
                    val cleanCall = callNumber.replace(Regex("[^0-9]"), "")
                    if (cleanCall.isNotEmpty() && cleanIncoming.isNotEmpty()) {
                        val matches = cleanCall == cleanIncoming ||
                                (cleanCall.length >= 7 && cleanIncoming.length >= 7 && cleanCall.takeLast(10) == cleanIncoming.takeLast(10))
                        if (matches) {
                            recentCount++
                        }
                    }
                }
            }
            recentCount >= thresholdCalls
        } catch (e: Exception) {
            Log.e("CallHandlingManager", "Failed to check call log for repeated caller", e)
            false
        }
    }

    fun handleIncomingCall(context: Context, number: String) {
        val settingsRepo = (context.applicationContext as com.example.ShieldApplication).container.settingsRepository

        val isKillSwitchOn = settingsRepo.getBooleanSync(SettingsRepository.MASTER_KILL_SWITCH, false)
        if (isKillSwitchOn) return

        val tier = getRelationshipTier(context, number)
        val isRepeatEmergency = isRepeatedEmergencyCaller(context, number)
        val isVip = (tier == "Inner Circle") || isRepeatEmergency
        val isSavedContact = (tier == "Standard" || tier == "Inner Circle")

        val ghostModeBase = settingsRepo.getBooleanSync(SettingsRepository.GHOST_MODE, false)
        val ghostModePauseEndTime = settingsRepo.getLongSync(SettingsRepository.GHOST_MODE_PAUSE_END_TIME, 0L)
        val ghostMode = ghostModeBase && System.currentTimeMillis() > ghostModePauseEndTime

        if (ghostMode && !isSavedContact && !isVip) {
            Log.d("CallHandlingManager", "Auto Call Reject active. Rejecting unsaved call from $number.")
            rejectCall(context)
            CoroutineScope(Dispatchers.IO).launch {
                settingsRepo.incrementSpamBlockedCount()
                try {
                    val appDb = (context.applicationContext as com.example.ShieldApplication).container.database
                    appDb.smsLogDao().insert(
                        SmsLogEntity(
                            timestamp = System.currentTimeMillis(),
                            sender = number,
                            message = "Auto-rejected unknown caller",
                            targetNumber = "",
                            status = "CALL_REJECTED"
                        )
                    )
                } catch (e: Exception) {
                    Log.e("CallHandlingManager", "Failed to log rejected call", e)
                }
            }
            return
        }

        if (isVip) {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val currentMode = audioManager.ringerMode
            if (currentMode != AudioManager.RINGER_MODE_NORMAL) {
                try {
                    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    val canBypass = android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.M ||
                            notificationManager.isNotificationPolicyAccessGranted

                    if (canBypass) {
                        originalRingerMode = currentMode
                        originalVolume = audioManager.getStreamVolume(AudioManager.STREAM_RING)

                        audioManager.ringerMode = AudioManager.RINGER_MODE_NORMAL
                        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_RING)
                        audioManager.setStreamVolume(AudioManager.STREAM_RING, maxVol, 0)

                        currentlyBypassedNumber = number
                        Log.d("CallHandlingManager", "VIP DND Bypass activated for: $number")

                        CoroutineScope(Dispatchers.IO).launch {
                            try {
                                val appDb = (context.applicationContext as com.example.ShieldApplication).container.database
                                appDb.smsLogDao().insert(
                                    SmsLogEntity(
                                        timestamp = System.currentTimeMillis(),
                                        sender = number,
                                        message = if (isRepeatEmergency && tier != "Inner Circle")
                                            "Repeated Call Emergency Breakthrough"
                                        else
                                            "Starred VIP Call Breakthrough",
                                        targetNumber = "",
                                        status = "DND_BYPASS"
                                    )
                                )
                            } catch (e: Exception) {
                                Log.e("CallHandlingManager", "Failed to log VIP breakthrough", e)
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.e("CallHandlingManager", "Failed to bypass Silent Mode for VIP", e)
                }
            }
        }
    }

    fun bypassSilentForWhatsAppVip(context: Context, callerName: String) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val currentMode = audioManager.ringerMode
        try {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val canBypass = android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.M ||
                    notificationManager.isNotificationPolicyAccessGranted

            if (canBypass) {
                if (currentMode != AudioManager.RINGER_MODE_NORMAL) {
                    originalRingerMode = currentMode
                    originalVolume = audioManager.getStreamVolume(AudioManager.STREAM_RING)
                    audioManager.ringerMode = AudioManager.RINGER_MODE_NORMAL
                }
                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_RING)
                audioManager.setStreamVolume(AudioManager.STREAM_RING, maxVol, 0)
                currentlyBypassedNumber = callerName
                Log.d("CallHandlingManager", "WhatsApp Starred VIP DND Bypass activated for: $callerName")
            }

            val settingsRepo = (context.applicationContext as com.example.ShieldApplication).container.settingsRepository
            val customRingtoneUri = settingsRepo.getStringSync(SettingsRepository.DND_BYPASS_RINGTONE_URI, "")
            val alertUri = if (customRingtoneUri.isNotBlank()) {
                Uri.parse(customRingtoneUri)
            } else {
                android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_RINGTONE)
                    ?: android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_ALARM)
            }
            if (alertUri != null) {
                val ringtone = android.media.RingtoneManager.getRingtone(context, alertUri)
                ringtone?.play()
                CoroutineScope(Dispatchers.IO).launch {
                    delay(25000)
                    try {
                        if (ringtone?.isPlaying == true) {
                            ringtone.stop()
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    restoreAudioState(context)
                }
            }
        } catch (e: Exception) {
            Log.e("CallHandlingManager", "Failed to bypass Silent Mode for WhatsApp VIP", e)
        }
    }

    fun restoreAudioState(context: Context) {
        if (currentlyBypassedNumber != null) {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

            try {
                if (originalRingerMode != null && originalRingerMode != AudioManager.RINGER_MODE_NORMAL) {
                    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    val canRestore = android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.M ||
                            notificationManager.isNotificationPolicyAccessGranted

                    if (canRestore) {
                        audioManager.ringerMode = originalRingerMode!!
                        originalVolume?.let { audioManager.setStreamVolume(AudioManager.STREAM_RING, it, 0) }
                    }
                } else {
                    audioManager.adjustStreamVolume(AudioManager.STREAM_RING, AudioManager.ADJUST_UNMUTE, 0)
                    originalVolume?.let { audioManager.setStreamVolume(AudioManager.STREAM_RING, it, 0) }
                }
            } catch (e: Exception) {
                Log.e("CallHandlingManager", "Failed to restore audio state", e)
            }

            originalVolume = null
            originalRingerMode = null
            currentlyBypassedNumber = null
            Log.d("CallHandlingManager", "Restored audio state after call.")
        }
    }

    fun handleMissedCall(context: Context, @Suppress("UNUSED_PARAMETER") number: String) {
        restoreAudioState(context)
    }

    fun handleCallAnswered(context: Context, @Suppress("UNUSED_PARAMETER") number: String) {
        restoreAudioState(context)
    }

    fun isNumberInContacts(context: Context, number: String): Boolean {
        if (androidx.core.app.ActivityCompat.checkSelfPermission(
                context,
                android.Manifest.permission.READ_CONTACTS
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return try {
            val uri = Uri.withAppendedPath(android.provider.ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
            val cursor = context.contentResolver.query(uri, arrayOf(android.provider.ContactsContract.PhoneLookup._ID), null, null, null)
            val exists = cursor?.moveToFirst() == true
            cursor?.close()
            exists
        } catch (e: Exception) {
            Log.e("CallHandlingManager", "Failed to check contacts", e)
            false
        }
    }

    private fun isStarredContact(context: Context, number: String): Boolean {
        if (androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.READ_CONTACTS
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return try {
            val uri = Uri.withAppendedPath(android.provider.ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
            val projection = arrayOf(android.provider.ContactsContract.PhoneLookup.STARRED)
            var isStarred = false
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val starredIndex = cursor.getColumnIndex(android.provider.ContactsContract.PhoneLookup.STARRED)
                    if (starredIndex >= 0) {
                        isStarred = cursor.getInt(starredIndex) == 1
                    }
                }
            }
            isStarred
        } catch (e: Exception) {
            Log.e("CallHandlingManager", "Failed to check starred status", e)
            false
        }
    }

    private fun isStarredAndAllowed(context: Context, number: String): Boolean {
        if (!isStarredContact(context, number)) return false
        val settingsRepo = (context.applicationContext as com.example.ShieldApplication).container.settingsRepository
        val mode = settingsRepo.getStringSync(SettingsRepository.STARRED_DND_SELECTION_MODE, "SELECTED_STARRED")
        if (mode == "ALL_STARRED") {
            return true
        }

        val allowedString = settingsRepo.getStringSync(SettingsRepository.ALLOWED_STARRED_DND_CONTACTS, "")
        if (allowedString.isBlank()) {
            return false
        }
        val cleanNumber = number.filter { it.isDigit() }
        val entries = allowedString.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        return entries.any { entry ->
            val cleanEntry = entry.filter { it.isDigit() }
            if (cleanEntry.isNotEmpty() && cleanNumber.isNotEmpty()) {
                cleanEntry == cleanNumber ||
                        (cleanEntry.length >= 7 && cleanNumber.length >= 7 && cleanEntry.takeLast(10) == cleanNumber.takeLast(10))
            } else false
        }
    }

    fun alertVipMessageIfNeeded(context: Context, senderName: String) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (audioManager.ringerMode == AudioManager.RINGER_MODE_NORMAL) {
            return // Phone is already in normal ring mode, default WhatsApp chime plays
        }
        try {
            val alertUri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
                ?: android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_RINGTONE)
            if (alertUri != null) {
                val ringtone = android.media.RingtoneManager.getRingtone(context, alertUri)
                ringtone?.let {
                    it.audioAttributes = android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    it.play()
                    CoroutineScope(Dispatchers.IO).launch {
                        delay(4000)
                        try {
                            if (it.isPlaying) it.stop()
                        } catch (_: Exception) {}
                    }
                }
            }
            Log.d("CallHandlingManager", "Played VIP message breakthrough chime for $senderName")
        } catch (e: Exception) {
            Log.e("CallHandlingManager", "Failed to play VIP message breakthrough chime", e)
        }
    }

    fun getRelationshipTier(context: Context, number: String): String {
        val settingsRepo = (context.applicationContext as com.example.ShieldApplication).container.settingsRepository
        val vipCallersString = settingsRepo.getStringSync(SettingsRepository.VIP_CALLERS, "")
        val cleanIncoming = number.replace(Regex("[^0-9]"), "")

        if (vipCallersString.isNotBlank() && cleanIncoming.isNotEmpty()) {
            val vips = vipCallersString.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            val isExplicitVip = vips.any { vip ->
                val cleanVip = vip.filter { it.isDigit() }
                if (cleanVip.isNotEmpty()) {
                    cleanVip == cleanIncoming || (cleanVip.length >= 7 && cleanIncoming.length >= 7 && cleanVip.takeLast(10) == cleanIncoming.takeLast(10))
                } else false
            }
            if (isExplicitVip) return "Inner Circle"
        }

        // Also check Targeted Rules with ACTION_ALLOW (VIP Allow)
        if (cleanIncoming.isNotEmpty()) {
            val allowRules = settingsRepo.getNumberReplyRulesSync().filter {
                !it.isGroup && it.action == com.example.data.repository.NumberReplyRule.ACTION_ALLOW
            }
            val matchesAllowRule = allowRules.any { rule ->
                val ruleDigits = rule.number.filter { it.isDigit() }
                ruleDigits.length >= 7 && cleanIncoming.length >= 7 &&
                        (ruleDigits.endsWith(cleanIncoming.takeLast(10)) || cleanIncoming.endsWith(ruleDigits.takeLast(10)))
            }
            if (matchesAllowRule) return "Inner Circle"
        }

        if (isStarredAndAllowed(context, number)) {
            return "Inner Circle"
        }

        if (isNumberInContacts(context, number)) {
            return "Standard"
        }

        return "Unknown"
    }

    fun isNumberVip(context: Context, number: String): Boolean {
        return getRelationshipTier(context, number) == "Inner Circle"
    }

    fun rejectCall(context: Context) {
        try {
            val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            if (androidx.core.app.ActivityCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.ANSWER_PHONE_CALLS
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                @Suppress("DEPRECATION") telecomManager.endCall()
            }
        } catch (e: Exception) {
            Log.e("CallHandlingManager", "Failed to reject call", e)
        }
    }
}
