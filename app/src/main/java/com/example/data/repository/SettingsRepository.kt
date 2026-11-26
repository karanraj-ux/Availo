package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {

    companion object {
        val TARGET_NUMBERS = stringPreferencesKey("target_numbers")
        val SENDERS = stringPreferencesKey("senders")
        val KEYWORD_FILTER = stringPreferencesKey("keyword_filter")
        val FORWARD_PHONE = stringPreferencesKey("forward_phone")
        val ALLOW_EXTERNAL_AUTOMATION = booleanPreferencesKey("allow_external_automation")
        val AUTO_RESPOND_MISSED_CALL = booleanPreferencesKey("auto_respond_missed_call")
        val AUTO_REPLY_RESTRICTED_NUMBERS = stringPreferencesKey("auto_reply_restricted_numbers")
        val DND_BYPASS_ENABLED = booleanPreferencesKey("dnd_bypass_enabled")
        val DIVERT_ENABLED = booleanPreferencesKey("divert_enabled")
        val AUTO_RESPOND_SMS = booleanPreferencesKey("auto_respond_sms")
        val AUTO_RESPOND_WHATSAPP = booleanPreferencesKey("auto_respond_whatsapp")
        val SILENT_SWALLOW = booleanPreferencesKey("silent_swallow")
        val MASTER_KILL_SWITCH = booleanPreferencesKey("master_kill_switch")
        val HAS_SEEN_WELCOME = booleanPreferencesKey("has_seen_welcome")
        val HAS_SEEN_SHIELD_TOOLTIP = booleanPreferencesKey("has_seen_shield_tooltip")
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        val CALL_FORWARD_TARGET = stringPreferencesKey("call_forward_target")
        val VIP_DIVERT_NUMBER = stringPreferencesKey("vip_divert_number")
        
        val MERCHANT_KEYWORDS = stringPreferencesKey("merchant_keywords")
        val VIP_CALLERS = stringPreferencesKey("vip_callers")
        val AUTO_FORWARD_CALLS = booleanPreferencesKey("auto_forward_calls")
        val AUTO_FORWARD_DURATION = intPreferencesKey("auto_forward_duration")
        val ALERT_FORWARD_TARGET = booleanPreferencesKey("alert_forward_target")
        val OVERRIDE_DND = booleanPreferencesKey("override_dnd")
        val DND_TIMEFRAME_MINUTES = intPreferencesKey("dnd_timeframe_minutes")
        val DND_THRESHOLD_CALLS = intPreferencesKey("dnd_threshold_calls")
        val DETECT_BUSY = booleanPreferencesKey("detect_busy")
        val BUSY_REPLY_MSG = stringPreferencesKey("busy_reply_msg")
        val VIP_REPLY_MSG = stringPreferencesKey("vip_reply_msg")
        val STANDARD_REPLY_MSG = stringPreferencesKey("standard_reply_msg")
        val UNKNOWN_REPLY_MSG = stringPreferencesKey("unknown_reply_msg")
        val WHATSAPP_NUMBER_REPLIES = stringPreferencesKey("whatsapp_number_replies")
        val FALLBACK_REPLY_ALL_WHATSAPP = booleanPreferencesKey("fallback_reply_all_whatsapp")
        val FALLBACK_REPLY_ALL_SMS = booleanPreferencesKey("fallback_reply_all_sms")
        val ALLOW_GROUP_REPLIES = booleanPreferencesKey("allow_group_replies")
        val SELECTED_SIM_ID = stringPreferencesKey("selected_sim_id")
        val RECENT_WHATSAPP_CHATS = stringPreferencesKey("recent_whatsapp_chats")
        
        val SHOW_KJ_COMPANION = booleanPreferencesKey("show_kj_companion")
        val SHOW_CALLS = booleanPreferencesKey("show_calls")
        val GHOST_MODE_PAUSE_END_TIME = longPreferencesKey("ghost_mode_pause_end_time")
        val SHOW_SHIELD = booleanPreferencesKey("show_shield")
        val HAS_WELCOMED_KJ = booleanPreferencesKey("has_welcomed_kj")
        
        val WIDGET_RECENT_LOGS = booleanPreferencesKey("widget_recent_logs")
        val WIDGET_QUICK_CHAT = booleanPreferencesKey("widget_quick_chat")

        val AUTO_REPLY_ENABLED = booleanPreferencesKey("auto_reply_enabled")
        val BLOCK_SPAM_CALLS = booleanPreferencesKey("block_spam_calls")
        val GHOST_MODE = booleanPreferencesKey("ghost_mode")
        val CALENDAR_SYNC = booleanPreferencesKey("calendar_sync")
        val CALENDAR_GHOST_MODE_ACTIVE = booleanPreferencesKey("calendar_ghost_mode_active")
        val SMART_SPAM_READER = booleanPreferencesKey("smart_spam_reader")
        val SMS_FORWARDING_ENABLED = booleanPreferencesKey("sms_forwarding_enabled")
        val SMS_FORWARD_TARGET = stringPreferencesKey("sms_forward_target")
        val DND_BYPASS_RINGTONE_URI = stringPreferencesKey("dnd_bypass_ringtone_uri")
        val EXTRACT_OTPS = booleanPreferencesKey("extract_otps")
        val FORWARD_SERVICE_SMS_ONLY = booleanPreferencesKey("forward_service_sms_only")
        val ASSISTANT_NAME = stringPreferencesKey("assistant_name")
        val ASSISTANT_AVATAR = stringPreferencesKey("assistant_avatar")
        val APP_THEME = stringPreferencesKey("app_theme")
        val SPAM_BLOCKED_COUNT = intPreferencesKey("spam_blocked_count")
        val CUSTOM_SMS_RULES = stringPreferencesKey("custom_sms_rules")
        
        // Calendar Focus Sync rules (Schedule & Focus)
        val CALENDAR_SYNC_IDS = stringSetPreferencesKey("calendar_sync_ids")
        val CALENDAR_TRIGGER_KEYWORDS = stringPreferencesKey("calendar_trigger_keywords")
        
        // Auto-Reply Attached Files & Location
        val AUTO_REPLY_ATTACHED_FILE_NAME = stringPreferencesKey("auto_reply_attached_file_name")
        val AUTO_REPLY_ATTACHED_FILE_URL = stringPreferencesKey("auto_reply_attached_file_url")
        val AUTO_REPLY_ATTACH_LOCATION = booleanPreferencesKey("auto_reply_attach_location")
        val AUTO_REPLY_ATTACHED_FILE_TYPE = stringPreferencesKey("auto_reply_attached_file_type")
        
        // Location & Media Message Features
        val LOCATION_AUTO_SHARE_ENABLED = booleanPreferencesKey("location_auto_share_enabled")
        val SAVED_LOCATION_LINK = stringPreferencesKey("saved_location_link")
        val SAVED_LOCATION_NAME = stringPreferencesKey("saved_location_name")
        val PHOTO_LINK_URL = stringPreferencesKey("photo_link_url")
        val PHOTO_LINK_LABEL = stringPreferencesKey("photo_link_label")
        val QUICK_LINKS = stringPreferencesKey("quick_links")
        val APPEND_LOCATION_TO_VIP = booleanPreferencesKey("append_location_to_vip")
        val APPEND_LOCATION_TO_EMERGENCY = booleanPreferencesKey("append_location_to_emergency")
        
        // Sleep Settings
        val SLEEP_MODE_ENABLED = booleanPreferencesKey("sleep_mode_enabled")
        val SLEEP_GHOST_MODE_ACTIVE = booleanPreferencesKey("sleep_ghost_mode_active")
        val SLEEP_START_HOUR = intPreferencesKey("sleep_start_hour")
        val SLEEP_START_MINUTE = intPreferencesKey("sleep_start_minute")
        val SLEEP_END_HOUR = intPreferencesKey("sleep_end_hour")
        val SLEEP_END_MINUTE = intPreferencesKey("sleep_end_minute")

        // Starred Contacts Granular DND Bypass
        val ALLOWED_STARRED_DND_CONTACTS = stringPreferencesKey("allowed_starred_dnd_contacts")
        val STARRED_DND_SELECTION_MODE = stringPreferencesKey("starred_dnd_selection_mode")

        // Rate Limiting & Loop Defense
        val AUTO_REPLY_HOURLY_LIMIT_PER_CONTACT = intPreferencesKey("auto_reply_hourly_limit_per_contact")

        // Dual-SIM DND & Off-Hours Shield
        val SIM_DND_MODE = stringPreferencesKey("sim_dnd_mode") // "OFF", "SILENCE", "REJECT"
        val SIM_DND_TARGET_SLOT = intPreferencesKey("sim_dnd_target_slot") // 0 = SIM 1, 1 = SIM 2
        val SIM_DND_ALLOW_VIPS = booleanPreferencesKey("sim_dnd_allow_vips")

        // Auto-Off Countdown Timers & Smart [back_at] / Recap Tracking
        val AUTO_REPLY_AUTO_OFF_UNTIL = longPreferencesKey("auto_reply_auto_off_until")
        val GHOST_MODE_AUTO_OFF_UNTIL = longPreferencesKey("ghost_mode_auto_off_until")
        val FOCUS_SESSION_START_TIME = longPreferencesKey("focus_session_start_time")
        val CALENDAR_EVENT_END_TIME = longPreferencesKey("calendar_event_end_time")

        // Real-World Auto-Reply Controls (Audience Mode, Cooldown, Active Screen Check)
        val AUTO_REPLY_AUDIENCE_MODE = stringPreferencesKey("auto_reply_audience_mode") // "SAVED_CONTACTS", "RULES_ONLY", "EVERYONE"
        val AUTO_REPLY_COOLDOWN_MINUTES = intPreferencesKey("auto_reply_cooldown_minutes") // default 15 mins
        val SKIP_REPLY_WHEN_SCREEN_ON = booleanPreferencesKey("skip_reply_when_screen_on")
    }

    val preferencesFlow: Flow<Preferences> = context.dataStore.data

    val targetNumbers: Flow<String> = context.dataStore.data.map { it[TARGET_NUMBERS] ?: "" }
    val senders: Flow<String> = context.dataStore.data.map { it[SENDERS] ?: "" }
    val keywordFilter: Flow<String> = context.dataStore.data.map { it[KEYWORD_FILTER] ?: "" }
    val forwardPhone: Flow<String> = context.dataStore.data.map { it[FORWARD_PHONE] ?: "" }
    val allowExternalAutomation: Flow<Boolean> = context.dataStore.data.map { it[ALLOW_EXTERNAL_AUTOMATION] ?: false }
    val autoRespondMissedCall: Flow<Boolean> = context.dataStore.data.map { it[AUTO_RESPOND_MISSED_CALL] ?: false }
    val autoReplyRestrictedNumbers: Flow<String> = context.dataStore.data.map { it[AUTO_REPLY_RESTRICTED_NUMBERS] ?: "" }
    val autoRespondSms: Flow<Boolean> = context.dataStore.data.map { it[AUTO_RESPOND_SMS] ?: false }
    val autoRespondWhatsapp: Flow<Boolean> = context.dataStore.data.map { it[AUTO_RESPOND_WHATSAPP] ?: false }
    val silentSwallow: Flow<Boolean> = context.dataStore.data.map { it[SILENT_SWALLOW] ?: false }
    val masterKillSwitch: Flow<Boolean> = context.dataStore.data.map { it[MASTER_KILL_SWITCH] ?: false }
    val hasSeenWelcome: Flow<Boolean> = context.dataStore.data.map { it[HAS_SEEN_WELCOME] ?: false }
    val hasSeenShieldTooltip: Flow<Boolean> = context.dataStore.data.map { it[HAS_SEEN_SHIELD_TOOLTIP] ?: false }
    val onboardingComplete: Flow<Boolean> = context.dataStore.data.map { it[ONBOARDING_COMPLETE] ?: false }
    val callForwardTarget: Flow<String> = context.dataStore.data.map { it[CALL_FORWARD_TARGET] ?: "" }
    val vipDivertNumber: Flow<String> = context.dataStore.data.map { it[VIP_DIVERT_NUMBER] ?: "" }
    
    val merchantKeywords: Flow<String> = context.dataStore.data.map { it[MERCHANT_KEYWORDS] ?: "" }
        val vipCallers: Flow<String> = context.dataStore.data.map { it[VIP_CALLERS] ?: "" }
    val autoForwardCalls: Flow<Boolean> = context.dataStore.data.map { it[AUTO_FORWARD_CALLS] ?: false }
    val autoForwardDuration: Flow<Int> = context.dataStore.data.map { it[AUTO_FORWARD_DURATION] ?: 5 }
    val alertForwardTarget: Flow<Boolean> = context.dataStore.data.map { it[ALERT_FORWARD_TARGET] ?: false }
    val overrideDnd: Flow<Boolean> = context.dataStore.data.map { it[OVERRIDE_DND] ?: false }
    val dndTimeframeMinutes: Flow<Int> = context.dataStore.data.map { it[DND_TIMEFRAME_MINUTES] ?: 5 }
    val dndThresholdCalls: Flow<Int> = context.dataStore.data.map { it[DND_THRESHOLD_CALLS] ?: 2 }
    val detectBusy: Flow<Boolean> = context.dataStore.data.map { it[DETECT_BUSY] ?: false }
    val busyReplyMsg: Flow<String> = context.dataStore.data.map { it[BUSY_REPLY_MSG] ?: "I am currently in another call. I will call you back later." }
    val vipReplyMsg: Flow<String> = context.dataStore.data.map { it[VIP_REPLY_MSG] ?: "Hey, my phone is on silent. If this is an emergency (or if you are helping me find my phone), reply with the exact word URGENT and it will sound an alarm." }
    val standardReplyMsg: Flow<String> = context.dataStore.data.map { it[STANDARD_REPLY_MSG] ?: "Hi, I am currently focused or away. I will get back to you as soon as I can." }
    val unknownReplyMsg: Flow<String> = context.dataStore.data.map { it[UNKNOWN_REPLY_MSG] ?: "I do not accept direct calls from unknown numbers to prevent spam. If this is important, please message me." }
    val fallbackReplyAllWhatsapp: Flow<Boolean> = context.dataStore.data.map { it[FALLBACK_REPLY_ALL_WHATSAPP] ?: false }
    val fallbackReplyAllSms: Flow<Boolean> = context.dataStore.data.map { it[FALLBACK_REPLY_ALL_SMS] ?: false }
    val allowGroupReplies: Flow<Boolean> = context.dataStore.data.map { it[ALLOW_GROUP_REPLIES] ?: false }
    val selectedSimId: Flow<String?> = context.dataStore.data.map { it[SELECTED_SIM_ID] }
    
    val showKjCompanion: Flow<Boolean> = context.dataStore.data.map { it[SHOW_KJ_COMPANION] ?: true }
        val showCalls: Flow<Boolean> = context.dataStore.data.map { it[SHOW_CALLS] ?: true }
    val showShield: Flow<Boolean> = context.dataStore.data.map { it[SHOW_SHIELD] ?: true }
        
    val hasWelcomedKj: Flow<Boolean> = context.dataStore.data.map { it[HAS_WELCOMED_KJ] ?: false }
    
    val widgetRecentLogs: Flow<Boolean> = context.dataStore.data.map { it[WIDGET_RECENT_LOGS] ?: true }
    val widgetQuickChat: Flow<Boolean> = context.dataStore.data.map { it[WIDGET_QUICK_CHAT] ?: true }
    
    val autoReplyEnabled: Flow<Boolean> = context.dataStore.data.map { it[AUTO_REPLY_ENABLED] ?: false }
    val blockSpamCalls: Flow<Boolean> = context.dataStore.data.map { it[BLOCK_SPAM_CALLS] ?: false }
    val calendarSync: Flow<Boolean> = context.dataStore.data.map { it[CALENDAR_SYNC] ?: false }
    val calendarGhostModeActive: Flow<Boolean> = context.dataStore.data.map { it[CALENDAR_GHOST_MODE_ACTIVE] ?: false }
    val calendarSyncIds: Flow<Set<String>> = context.dataStore.data.map { it[CALENDAR_SYNC_IDS] ?: emptySet() }
    val calendarTriggerKeywords: Flow<String> = context.dataStore.data.map { it[CALENDAR_TRIGGER_KEYWORDS] ?: "meeting,interview,focus" }
    val ghostMode: Flow<Boolean> = context.dataStore.data.map { it[GHOST_MODE] ?: false }
    val smartSpamReader: Flow<Boolean> = context.dataStore.data.map { it[SMART_SPAM_READER] ?: false }
    val smsForwardingEnabled: Flow<Boolean> = context.dataStore.data.map { it[SMS_FORWARDING_ENABLED] ?: false }
    val smsForwardTarget: Flow<String> = context.dataStore.data.map { it[SMS_FORWARD_TARGET] ?: "" }
    val dndBypassRingtoneUri: Flow<String> = context.dataStore.data.map { it[DND_BYPASS_RINGTONE_URI] ?: "" }
    val extractOtps: Flow<Boolean> = context.dataStore.data.map { it[EXTRACT_OTPS] ?: false }
    val forwardServiceSmsOnly: Flow<Boolean> = context.dataStore.data.map { it[FORWARD_SERVICE_SMS_ONLY] ?: false }
    val assistantName: Flow<String> = context.dataStore.data.map { it[ASSISTANT_NAME] ?: "Shield" }
    val assistantAvatar: Flow<String> = context.dataStore.data.map { it[ASSISTANT_AVATAR] ?: "" }
    val appTheme: Flow<String> = context.dataStore.data.map { it[APP_THEME] ?: "system" }
    val spamBlockedCount: Flow<Int> = context.dataStore.data.map { it[SPAM_BLOCKED_COUNT] ?: 0 }
    val customSmsRules: Flow<String> = context.dataStore.data.map { it[CUSTOM_SMS_RULES] ?: "" }
    val autoReplyAttachedFileName: Flow<String> = context.dataStore.data.map { it[AUTO_REPLY_ATTACHED_FILE_NAME] ?: "" }
    val autoReplyAttachedFileUrl: Flow<String> = context.dataStore.data.map { it[AUTO_REPLY_ATTACHED_FILE_URL] ?: "" }
    val autoReplyAttachLocation: Flow<Boolean> = context.dataStore.data.map { it[AUTO_REPLY_ATTACH_LOCATION] ?: false }
    val autoReplyAttachedFileType: Flow<String> = context.dataStore.data.map { it[AUTO_REPLY_ATTACHED_FILE_TYPE] ?: "DOCUMENT" }
    val locationAutoShareEnabled: Flow<Boolean> = context.dataStore.data.map { it[LOCATION_AUTO_SHARE_ENABLED] ?: false }
    val savedLocationLink: Flow<String> = context.dataStore.data.map { it[SAVED_LOCATION_LINK] ?: "" }
    val savedLocationName: Flow<String> = context.dataStore.data.map { it[SAVED_LOCATION_NAME] ?: "" }
    val photoLinkUrl: Flow<String> = context.dataStore.data.map { it[PHOTO_LINK_URL] ?: "" }
    val photoLinkLabel: Flow<String> = context.dataStore.data.map { it[PHOTO_LINK_LABEL] ?: "Catalog / Media" }
    val quickLinks: Flow<String> = context.dataStore.data.map { it[QUICK_LINKS] ?: "" }
    val appendLocationToVip: Flow<Boolean> = context.dataStore.data.map { it[APPEND_LOCATION_TO_VIP] ?: false }
    val appendLocationToEmergency: Flow<Boolean> = context.dataStore.data.map { it[APPEND_LOCATION_TO_EMERGENCY] ?: true }
    
    val sleepModeEnabled: Flow<Boolean> = context.dataStore.data.map { it[SLEEP_MODE_ENABLED] ?: false }
    val sleepGhostModeActive: Flow<Boolean> = context.dataStore.data.map { it[SLEEP_GHOST_MODE_ACTIVE] ?: false }
    val sleepStartHour: Flow<Int> = context.dataStore.data.map { it[SLEEP_START_HOUR] ?: 22 } // 10 PM
    val sleepStartMinute: Flow<Int> = context.dataStore.data.map { it[SLEEP_START_MINUTE] ?: 0 }
    val sleepEndHour: Flow<Int> = context.dataStore.data.map { it[SLEEP_END_HOUR] ?: 7 } // 7 AM
    val sleepEndMinute: Flow<Int> = context.dataStore.data.map { it[SLEEP_END_MINUTE] ?: 0 }

    suspend fun incrementSpamBlockedCount() {
        context.dataStore.edit { prefs ->
            val current = prefs[SPAM_BLOCKED_COUNT] ?: 0
            prefs[SPAM_BLOCKED_COUNT] = current + 1
            cache[SPAM_BLOCKED_COUNT] = current + 1
        }
    }

    private val cache = java.util.concurrent.ConcurrentHashMap<Preferences.Key<*>, Any>()

    init {
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            try {
                context.dataStore.data.collect { prefs ->
                    val map = prefs.asMap()
                    val removed = cache.keys - map.keys
                    removed.forEach { cache.remove(it) }
                    map.forEach { (key, value) ->
                        cache[key] = value
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("SettingsRepository", "Error collecting dataStore in init", e)
            }
        }
    }

    private fun <T> getSync(key: Preferences.Key<T>, default: T): T {
        val cached = cache[key]
        if (cached != null) {
            @Suppress("UNCHECKED_CAST")
            return cached as T
        }
        return try {
            kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                val prefs = context.dataStore.data.first()
                prefs.asMap().forEach { (k, v) -> cache[k] = v }
                prefs[key] ?: default
            }
        } catch (e: Exception) {
            default
        }
    }

    fun getStringSync(key: Preferences.Key<String>, default: String = ""): String = getSync(key, default)

    fun getIntSync(key: Preferences.Key<Int>, default: Int = 0): Int = getSync(key, default)

    fun getBoolean(key: Preferences.Key<Boolean>, default: Boolean = false): Flow<Boolean> = context.dataStore.data.map { it[key] ?: default }
    fun getString(key: Preferences.Key<String>, default: String = ""): Flow<String> = context.dataStore.data.map { it[key] ?: default }
    fun getBooleanSync(key: Preferences.Key<Boolean>, default: Boolean = false): Boolean = getSync(key, default)

    fun getLongSync(key: Preferences.Key<Long>, default: Long = 0L): Long = getSync(key, default)

    fun getNumberReplyRulesSync(): List<NumberReplyRule> =
        parseNumberReplyRules(getStringSync(WHATSAPP_NUMBER_REPLIES, ""))

    suspend fun updateString(key: Preferences.Key<String>, value: String) {
        cache[key] = value
        context.dataStore.edit { it[key] = value }
        com.example.widget.WidgetUpdater.refreshAllWidgets(context)
    }
    
    suspend fun updateInt(key: Preferences.Key<Int>, value: Int) {
        cache[key] = value
        context.dataStore.edit { it[key] = value }
        com.example.widget.WidgetUpdater.refreshAllWidgets(context)
    }
    
    suspend fun updateBoolean(key: Preferences.Key<Boolean>, value: Boolean) {
        cache[key] = value
        context.dataStore.edit { it[key] = value }
        com.example.widget.WidgetUpdater.refreshAllWidgets(context)
    }

    suspend fun updateStringSet(key: Preferences.Key<Set<String>>, value: Set<String>) {
        cache[key] = value
        context.dataStore.edit { it[key] = value }
    }

    suspend fun updateLong(key: Preferences.Key<Long>, value: Long) {
        cache[key] = value
        context.dataStore.edit { it[key] = value }
        com.example.widget.WidgetUpdater.refreshAllWidgets(context)
    }
    
    suspend fun removeKey(key: Preferences.Key<*>) {
        cache.remove(key)
        context.dataStore.edit { it.remove(key) }
    }
    fun getDiscoveredWhatsAppChatsSync(): List<DiscoveredWhatsAppChat> {
        val json = getStringSync(RECENT_WHATSAPP_CHATS, "")
        return parseDiscoveredChats(json)
    }

    suspend fun recordDiscoveredWhatsAppChat(title: String, isGroup: Boolean, lastMessage: String = "") {
        if (title.isBlank()) return
        val current = getDiscoveredWhatsAppChatsSync().toMutableList()
        // Deduplicate: remove existing entry with same title & isGroup
        current.removeAll { it.title.equals(title.trim(), ignoreCase = true) && it.isGroup == isGroup }
        current.add(0, DiscoveredWhatsAppChat(
            title = title.trim(),
            isGroup = isGroup,
            lastMessage = lastMessage.take(100),
            timestamp = System.currentTimeMillis()
        ))
        // Keep up to 30 most recent
        val trimmed = current.take(30)
        updateString(RECENT_WHATSAPP_CHATS, discoveredChatsToJson(trimmed))
    }
}

/**
 * Represents a recently discovered WhatsApp contact or group intercepted via notifications.
 */
data class DiscoveredWhatsAppChat(
    val title: String,
    val isGroup: Boolean,
    val lastMessage: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

fun discoveredChatsToJson(chats: List<DiscoveredWhatsAppChat>): String {
    val arr = org.json.JSONArray()
    for (c in chats) {
        val obj = org.json.JSONObject()
        obj.put("title", c.title)
        obj.put("isGroup", c.isGroup)
        obj.put("lastMessage", c.lastMessage)
        obj.put("timestamp", c.timestamp)
        arr.put(obj)
    }
    return arr.toString()
}

fun parseDiscoveredChats(json: String): List<DiscoveredWhatsAppChat> {
    if (json.isBlank()) return emptyList()
    return try {
        val arr = org.json.JSONArray(json)
        List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            DiscoveredWhatsAppChat(
                title = obj.optString("title"),
                isGroup = obj.optBoolean("isGroup", false),
                lastMessage = obj.optString("lastMessage"),
                timestamp = obj.optLong("timestamp", System.currentTimeMillis())
            )
        }.filter { it.title.isNotBlank() }
    } catch (e: Exception) {
        emptyList()
    }
}

/**
 * Per-number or per-group rule: matches an incoming contact [number], [name], or group [name].
 *
 * @param number Phone number or unique target identifier
 * @param name Contact display name OR group name
 * @param action Rule action: "REPLY" (Auto-reply), "ALLOW" (VIP / unmuted), "IGNORE" (Silent drop)
 * @param replies List of sequential messages to dispatch if action is "REPLY"
 * @param isGroup If true, this rule specifically targets a WhatsApp Group matching [name] or [number]
 * @param replySms If true, this rule also applies to incoming SMS messages from [number]
 * @param alwaysActive If true, responds/applies daily even when Pause / Focus mode is idle
 */
data class NumberReplyRule(
    val number: String = "",
    val name: String = "",
    val action: String = ACTION_REPLY,
    val replies: List<String> = emptyList(),
    val isGroup: Boolean = false,
    val replySms: Boolean = true,
    val alwaysActive: Boolean = false
) {
    companion object {
        const val ACTION_REPLY = "REPLY"
        const val ACTION_ALLOW = "ALLOW"
        const val ACTION_IGNORE = "IGNORE"
    }
}

/** Digits-only phone normalization used for number matching. */
fun normalizePhoneDigits(input: String): String = input.filter { it.isDigit() }

fun numberReplyRulesToJson(rules: List<NumberReplyRule>): String {
    val arr = org.json.JSONArray()
    for (r in rules) {
        val obj = org.json.JSONObject()
        obj.put("number", r.number)
        obj.put("name", r.name)
        obj.put("action", r.action)
        obj.put("isGroup", r.isGroup)
        obj.put("replySms", r.replySms)
        obj.put("alwaysActive", r.alwaysActive)
        val ra = org.json.JSONArray()
        for (rep in r.replies) ra.put(rep)
        obj.put("replies", ra)
        arr.put(obj)
    }
    return arr.toString()
}

fun parseNumberReplyRules(json: String): List<NumberReplyRule> {
    if (json.isBlank()) return emptyList()
    return try {
        val arr = org.json.JSONArray(json)
        List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            val replies = mutableListOf<String>()
            val ra = obj.optJSONArray("replies")
            if (ra != null) {
                for (j in 0 until ra.length()) replies.add(ra.optString(j))
            }
            val rawAction = obj.optString("action", "")
            val resolvedAction = when {
                rawAction.isNotBlank() -> rawAction
                replies.isNotEmpty() -> NumberReplyRule.ACTION_REPLY
                else -> NumberReplyRule.ACTION_IGNORE
            }
            NumberReplyRule(
                number = obj.optString("number"),
                name = obj.optString("name"),
                action = resolvedAction,
                replies = replies.filter { it.isNotBlank() },
                isGroup = obj.optBoolean("isGroup", false),
                replySms = obj.optBoolean("replySms", true),
                alwaysActive = obj.optBoolean("alwaysActive", false)
            )
        }.filter { (it.number.isNotBlank() || it.name.isNotBlank()) && (it.action != NumberReplyRule.ACTION_REPLY || it.replies.isNotEmpty()) }
    } catch (e: Exception) {
        emptyList()
    }
}
