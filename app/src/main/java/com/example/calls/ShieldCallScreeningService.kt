package com.example.calls

import android.telecom.Call
import android.telecom.CallScreeningService
import android.util.Log
import com.example.ShieldApplication
import com.example.data.SmsLogEntity
import com.example.data.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ShieldCallScreeningService : CallScreeningService() {
    override fun onScreenCall(callDetails: Call.Details) {
        val number = callDetails.handle?.schemeSpecificPart
        Log.d("ShieldCallScreening", "Incoming call from: $number")
        if (number == null) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }

        if (callDetails.callDirection != Call.Details.DIRECTION_INCOMING) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            handleCall(number, callDetails)
        }
    }

    private suspend fun handleCall(number: String, callDetails: Call.Details) {
        val context = applicationContext
        val settingsRepo = (context as ShieldApplication).container.settingsRepository

        val isKillSwitchOn = settingsRepo.getBooleanSync(SettingsRepository.MASTER_KILL_SWITCH, false)
        if (isKillSwitchOn) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }

        val tier = CallHandlingManager.getRelationshipTier(context, number)
        val isVip = (tier == "Inner Circle") || CallHandlingManager.isRepeatedEmergencyCaller(context, number)
        val isSavedContact = (tier == "Standard" || tier == "Inner Circle")

        var ghostModeBase = settingsRepo.getBooleanSync(SettingsRepository.GHOST_MODE, false)
        val ghostAutoOffUntil = settingsRepo.getLongSync(SettingsRepository.GHOST_MODE_AUTO_OFF_UNTIL, 0L)
        val now = System.currentTimeMillis()
        if (ghostModeBase && ghostAutoOffUntil in 1..now) {
            ghostModeBase = false
            val startMs = settingsRepo.getLongSync(SettingsRepository.FOCUS_SESSION_START_TIME, 0L)
            settingsRepo.updateBoolean(SettingsRepository.GHOST_MODE, false)
            settingsRepo.updateLong(SettingsRepository.GHOST_MODE_AUTO_OFF_UNTIL, 0L)
            com.example.shield.FocusRecapHelper.postRecapIfNeeded(context, startMs, "Call Guard Timer Finished")
        }

        val ghostModePauseEndTime = settingsRepo.getLongSync(SettingsRepository.GHOST_MODE_PAUSE_END_TIME, 0L)
        val ghostMode = ghostModeBase && now > ghostModePauseEndTime

        // 1. Check Per-SIM DND / Work-SIM Shield first
        val simDndMode = settingsRepo.getStringSync(SettingsRepository.SIM_DND_MODE, "OFF")
        val simTargetSlot = settingsRepo.getIntSync(SettingsRepository.SIM_DND_TARGET_SLOT, 1)
        val simAllowVips = settingsRepo.getBooleanSync(SettingsRepository.SIM_DND_ALLOW_VIPS, true)

        var responseBuilder = CallResponse.Builder()
        var rejected = false
        var silenced = false

        if (simDndMode != "OFF") {
            val incomingSlot = SimSlotHelper.resolveIncomingCallSimSlot(context, callDetails)
            if (incomingSlot != null && incomingSlot == simTargetSlot) {
                val vipAllowedOnSim = simAllowVips && isVip
                if (!vipAllowedOnSim) {
                    val simLabel = "SIM ${simTargetSlot + 1}"
                    if (simDndMode == "REJECT") {
                        responseBuilder = responseBuilder
                            .setDisallowCall(true)
                            .setRejectCall(true)
                            .setSkipCallLog(false)
                            .setSkipNotification(true)
                        rejected = true
                        settingsRepo.incrementSpamBlockedCount()
                        logCall(number, "$simLabel DND active • Call rejected", "CALL_REJECTED")
                    } else if (simDndMode == "SILENCE") {
                        responseBuilder = responseBuilder.setSilenceCall(true)
                        silenced = true
                        logCall(number, "$simLabel DND active • Call silenced", "SIM_DND_SILENCED")
                    }
                }
            }
        }

        // 2. Check Global Unknown Callers Reject (Ghost Mode) if not already handled
        if (!rejected && !silenced && ghostMode && !isSavedContact && !isVip) {
            responseBuilder = responseBuilder
                .setDisallowCall(true)
                .setRejectCall(true)
                .setSkipCallLog(false)
                .setSkipNotification(true)
            rejected = true
            settingsRepo.incrementSpamBlockedCount()
            logCall(number, "Auto-rejected unknown caller", "CALL_REJECTED")
        }

        respondToCall(callDetails, responseBuilder.build())

        // Trigger DND audio bypass if caller is a Starred VIP or Repeated Emergency Caller
        if (!rejected && !silenced && isVip) {
            CallHandlingManager.handleIncomingCall(context, number)
        }
    }

    private suspend fun logCall(number: String, message: String, status: String) {
        try {
            val appDb = (applicationContext as ShieldApplication).container.database
            appDb.smsLogDao().insert(
                SmsLogEntity(
                    timestamp = System.currentTimeMillis(),
                    sender = number,
                    message = message,
                    targetNumber = "",
                    status = status
                )
            )
            com.example.widget.WidgetUpdater.refreshAllWidgets(applicationContext)
        } catch (e: Exception) {
            Log.e("ShieldCallScreening", "Failed to log call", e)
        }
    }
}
