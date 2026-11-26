package com.example.calls

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telecom.Call
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.telephony.SubscriptionManager
import android.util.Log
import androidx.core.content.ContextCompat

data class SimCardInfo(
    val slotIndex: Int, // 0 for SIM 1, 1 for SIM 2
    val subscriptionId: Int,
    val displayName: String,
    val carrierName: String,
    val accountHandleId: String? = null
)

object SimSlotHelper {

    /**
     * Reads active SIM cards from Android's SubscriptionManager & TelecomManager.
     * Falls back to clean "SIM 1" and "SIM 2" descriptors if permission is not yet granted
     * or on single-SIM / emulator environments.
     */
    @Suppress("MissingPermission")
    fun getDetectedSimCards(context: Context): List<SimCardInfo> {
        val hasPhonePerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPhonePerm) {
            try {
                val subManager = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? SubscriptionManager
                val activeList = subManager?.activeSubscriptionInfoList
                if (!activeList.isNullOrEmpty()) {
                    return activeList.sortedBy { it.simSlotIndex }.map { info ->
                        val slot = info.simSlotIndex.coerceIn(0, 1)
                        val display = info.displayName?.toString()?.trim().orEmpty()
                        val carrier = info.carrierName?.toString()?.trim().orEmpty()
                        SimCardInfo(
                            slotIndex = slot,
                            subscriptionId = info.subscriptionId,
                            displayName = display.ifBlank { "SIM ${slot + 1}" },
                            carrierName = carrier.ifBlank { "Slot ${slot + 1}" },
                            accountHandleId = info.subscriptionId.toString()
                        )
                    }
                }
            } catch (e: Exception) {
                Log.w("SimSlotHelper", "Unable to query activeSubscriptionInfoList", e)
            }
        }

        // Default fallback representation for SIM 1 & SIM 2
        return listOf(
            SimCardInfo(slotIndex = 0, subscriptionId = 1, displayName = "SIM 1", carrierName = "Primary SIM"),
            SimCardInfo(slotIndex = 1, subscriptionId = 2, displayName = "SIM 2", carrierName = "Secondary / Work SIM")
        )
    }

    /**
     * Resolves which physical/eSIM slot (0 for SIM 1, 1 for SIM 2) an incoming Call belongs to
     * using Call.Details.accountHandle, SubscriptionManager, and TelecomManager.callCapablePhoneAccounts.
     */
    @Suppress("MissingPermission")
    fun resolveIncomingCallSimSlot(context: Context, callDetails: Call.Details): Int? {
        val handle: PhoneAccountHandle = callDetails.accountHandle ?: return null
        val rawId = handle.id ?: return null

        val hasPhonePerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPhonePerm) {
            try {
                val subManager = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? SubscriptionManager
                val activeSubs = subManager?.activeSubscriptionInfoList
                if (!activeSubs.isNullOrEmpty()) {
                    for (sub in activeSubs) {
                        val subIdStr = sub.subscriptionId.toString()
                        val iccId = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) sub.iccId.orEmpty() else ""
                        if (rawId == subIdStr ||
                            rawId.contains(subIdStr) ||
                            (iccId.isNotBlank() && rawId.contains(iccId, ignoreCase = true))
                        ) {
                            return sub.simSlotIndex
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w("SimSlotHelper", "Error matching subscription info for handle $rawId", e)
            }

            try {
                val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
                val accounts = telecomManager?.callCapablePhoneAccounts
                if (!accounts.isNullOrEmpty()) {
                    val idx = accounts.indexOfFirst { it.id == rawId }
                    if (idx >= 0) {
                        return idx
                    }
                }
            } catch (e: Exception) {
                Log.w("SimSlotHelper", "Error matching callCapablePhoneAccounts for handle $rawId", e)
            }
        }

        // Heuristic fallback for standard OEM handle IDs ("0", "1", "sim1", "sim2", "subId_1", etc.)
        val lower = rawId.lowercase()
        return when {
            lower == "0" || lower.endsWith("_0") || lower.contains("sim1") || lower.contains("slot0") -> 0
            lower == "1" || lower.endsWith("_1") || lower.contains("sim2") || lower.contains("slot1") -> 1
            else -> null
        }
    }
}
