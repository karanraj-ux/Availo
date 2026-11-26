package com.example.ui.screens

import kotlinx.coroutines.launch


import android.Manifest
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Quickreply
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.MainViewModel
import com.example.data.repository.NumberReplyRule
import com.example.ui.theme.ambientTopGlow
import com.example.ui.viewmodels.SettingsViewModel


@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConnectScreen(viewModel: MainViewModel) {
    AutoReplyTab(viewModel)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutoReplyTab(viewModel: MainViewModel) {

    val context = LocalContext.current
    val snackbarHostState = com.example.LocalSnackbarHostState.current
    var showPrivacyPledge by remember { mutableStateOf(false) }
    var showRuleDialog by remember { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<NumberReplyRule?>(null) }
    val scope = rememberCoroutineScope()
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory(
            (context.applicationContext as com.example.ShieldApplication).container.settingsRepository
        )
    )
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()

    val hasCallLogPerm = androidx.core.content.ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) == android.content.pm.PackageManager.PERMISSION_GRANTED
    val hasPhoneStatePerm = androidx.core.content.ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == android.content.pm.PackageManager.PERMISSION_GRANTED

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val callLogGranted = permissions[Manifest.permission.READ_CALL_LOG] == true
        val phoneStateGranted = permissions[Manifest.permission.READ_PHONE_STATE] == true
        
        if (callLogGranted || phoneStateGranted) {
            settingsViewModel.updateAutoRespondMissedCall(true)
        } else {
            settingsViewModel.updateAutoRespondMissedCall(false)
        }
    }

    if (showPrivacyPledge) {
        PrivacyPledgeDialog(
            onConfirm = {
                showPrivacyPledge = false
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.READ_CALL_LOG,
                        Manifest.permission.READ_PHONE_STATE
                    )
                )
            },
            onDismiss = {
                showPrivacyPledge = false
            }
        )
    }

    val contactPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickContact()) { uri ->
        if (uri != null) {
            scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val hasPhoneIndex = cursor.getColumnIndex(ContactsContract.Contacts.HAS_PHONE_NUMBER)
                            val idIndex = cursor.getColumnIndex(ContactsContract.Contacts._ID)
                            val nameIndex = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
                            
                            if (hasPhoneIndex >= 0 && idIndex >= 0) {
                                val hasPhone = cursor.getInt(hasPhoneIndex)
                                val name = if (nameIndex >= 0) cursor.getString(nameIndex) else "Unknown"
                                
                                if (hasPhone > 0) {
                                    val id = cursor.getString(idIndex)
                                    context.contentResolver.query(
                                        ContactsContract.CommonDataKinds.Phone.CONTENT_URI, 
                                        null, 
                                        ContactsContract.CommonDataKinds.Phone.CONTACT_ID + " = ?", 
                                        arrayOf(id), 
                                        null
                                    )?.use { phones ->
                                        if (phones.moveToFirst()) {
                                            val numIndex = phones.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                                            if (numIndex >= 0) {
                                                val number = phones.getString(numIndex)
                                                val currentList = settingsState.autoReplyRestrictedNumbers
                                                val newList = if (currentList.isEmpty()) name else "$currentList,$name"
                                                settingsViewModel.updateAutoReplyRestrictedNumbers(newList)
                                            }
                                        }
                                    }
                                } else {
                                    val currentList = settingsState.autoReplyRestrictedNumbers
                                    val newList = if (currentList.isEmpty()) name else "$currentList,$name"
                                    settingsViewModel.updateAutoReplyRestrictedNumbers(newList)
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(top = 16.dp, start = 24.dp, end = 24.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // 1. Top Section: WhatsApp Auto-Reply Main Toggle
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(6.dp, RoundedCornerShape(24.dp), spotColor = Color.Black.copy(alpha = 0.05f))
                    .border(
                        1.2.dp,
                        if (settingsState.autoRespondWhatsapp) Color(0xFF10B981).copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.38f),
                        RoundedCornerShape(24.dp)
                    ),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .then(
                            if (settingsState.autoRespondWhatsapp)
                                Modifier.ambientTopGlow(Color(0xFF10B981), alpha = 0.14f)
                            else Modifier
                        )
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(Color(0xFF25D366).copy(alpha = 0.15f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Quickreply, contentDescription = null, tint = Color(0xFF25D366))
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "WhatsApp & Business Auto-Reply",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                com.example.ui.theme.LivePulseDot(
                                    color = Color(0xFF25D366),
                                    isActive = settingsState.autoRespondWhatsapp
                                )
                            }
                            Text(
                                if (settingsState.autoRespondWhatsapp) "Active • Responds using on-device rules" else "Paused • Tap switch to activate",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (settingsState.autoRespondWhatsapp) Color(0xFF075E54) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settingsState.autoRespondWhatsapp,
                            onCheckedChange = { isChecked ->
                                val repo = (context.applicationContext as com.example.ShieldApplication).container.settingsRepository
                                if (isChecked) {
                                    scope.launch {
                                        repo.updateLong(
                                            com.example.data.repository.SettingsRepository.FOCUS_SESSION_START_TIME,
                                            System.currentTimeMillis()
                                        )
                                    }
                                    val notifEnabled = androidx.core.app.NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
                                    if (notifEnabled) {
                                        settingsViewModel.updateAutoRespondWhatsapp(true)
                                    } else {
                                        val intent = android.content.Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                        context.startActivity(intent)
                                        settingsViewModel.updateAutoRespondWhatsapp(true)
                                    }
                                } else {
                                    val startMs = repo.getLongSync(com.example.data.repository.SettingsRepository.FOCUS_SESSION_START_TIME, 0L)
                                    settingsViewModel.updateAutoRespondWhatsapp(false)
                                    settingsViewModel.setAutoReplyAutoOffMinutes(0)
                                    com.example.shield.FocusRecapHelper.postRecapIfNeeded(context, startMs, "WhatsApp Auto-Reply Ended")
                                }
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFF25D366))
                        )
                    }

                    // Auto-Off Countdown Pills (30m • 1h • 2h • Always)
                    if (settingsState.autoRespondWhatsapp) {
                        val now = System.currentTimeMillis()
                        val remainingMins = if (settingsState.autoReplyAutoOffUntil > now) {
                            ((settingsState.autoReplyAutoOffUntil - now) / 60000L).toInt().coerceAtLeast(1)
                        } else 0

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Auto-Off Timer:",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (remainingMins > 0) "Turns off in ${remainingMins}m" else "Until turned off",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF075E54),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    0 to "Always",
                                    30 to "30m",
                                    60 to "1h",
                                    120 to "2h"
                                ).forEach { (mins, label) ->
                                    val isSelected = if (mins == 0) remainingMins == 0 else remainingMins in (mins - 29)..mins
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            settingsViewModel.setAutoReplyAutoOffMinutes(mins)
                                            val msg = if (mins == 0) "Auto-Reply stays active until turned off" else "Auto-Reply will turn off in $label"
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        },
                                        label = {
                                            Text(
                                                label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

                    // Who Gets Auto-Replies? (3-Way Audience Selector)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Who Gets Auto-Replies?",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "SAVED_CONTACTS" to "Saved Contacts",
                                "RULES_ONLY" to "Rules Only",
                                "EVERYONE" to "Everyone 1-on-1"
                            ).forEach { (modeKey, modeLabel) ->
                                val selected = settingsState.autoReplyAudienceMode == modeKey
                                FilterChip(
                                    selected = selected,
                                    onClick = { settingsViewModel.updateAutoReplyAudienceMode(modeKey) },
                                    label = {
                                        Text(
                                            modeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                            }
                        }
                        Text(
                            text = when (settingsState.autoReplyAudienceMode) {
                                "RULES_ONLY" -> "Strict Whitelist: Replies ONLY to people & groups listed in your Targeted Rules below."
                                "EVERYONE" -> "Replies to all 1-on-1 chats (saved contacts + unsaved numbers). Groups stay silent unless in Targeted Rules."
                                else -> "Replies to saved phonebook contacts + Targeted Rules. Unknown numbers & general groups stay silent."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Skip Auto-Reply While Using Phone (Screen Unlocked)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Pause While Using Phone",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Don't send \"I'm away\" replies while your screen is unlocked",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settingsState.skipReplyWhenScreenOn,
                                onCheckedChange = { settingsViewModel.updateSkipReplyWhenScreenOn(it) }
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

                    // Default Away Message & Smart [name] / [back_at] Variables
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Default Away Message",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val previewBackAt = remember(
                                settingsState.autoReplyAutoOffUntil,
                                settingsState.ghostModeAutoOffUntil,
                                settingsState.sleepStartHour,
                                settingsState.sleepEndHour
                            ) {
                                val repo = (context.applicationContext as com.example.ShieldApplication).container.settingsRepository
                                com.example.shield.FocusRecapHelper.resolveBackAtTimeString(context, repo)
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF25D366).copy(alpha = 0.14f)
                            ) {
                                Text(
                                    "[back_at] = $previewBackAt",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF075E54),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                "💼 Meeting" to "Hi [name], I'm in a meeting until [back_at]. If urgent, reply URGENT.",
                                "🚗 Driving" to "Hi [name], I'm currently driving and will reply around [back_at].",
                                "🌙 Sleeping" to "Hi [name], my phone is on silent until [back_at]. Reply URGENT for emergencies.",
                                "🎯 Focus" to "Hi [name], I'm in deep work right now and will check messages at [back_at]."
                            ).forEach { (chipLabel, templateText) ->
                                SuggestionChip(
                                    onClick = { settingsViewModel.updateStandardReplyMsg(templateText) },
                                    label = { Text(chipLabel, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = settingsState.standardReplyMsg,
                            onValueChange = { settingsViewModel.updateStandardReplyMsg(it) },
                            label = { Text("Away Message Template") },
                            supportingText = {
                                Text("Smart tags: [name] inserts sender's name • [back_at] inserts your return time • || splits into 2 messages")
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            minLines = 2,
                            maxLines = 4
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AssistChip(
                                onClick = {
                                    settingsViewModel.updateStandardReplyMsg(
                                        (settingsState.standardReplyMsg.trimEnd() + " [name]").trim()
                                    )
                                },
                                label = { Text("+ [name]", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) },
                                shape = RoundedCornerShape(8.dp)
                            )
                            AssistChip(
                                onClick = {
                                    settingsViewModel.updateStandardReplyMsg(
                                        (settingsState.standardReplyMsg.trimEnd() + " [back_at]").trim()
                                    )
                                },
                                label = { Text("+ [back_at]", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) },
                                shape = RoundedCornerShape(8.dp)
                            )
                            AssistChip(
                                onClick = {
                                    settingsViewModel.updateStandardReplyMsg(
                                        (settingsState.standardReplyMsg.trimEnd() + " || Reply URGENT if it's an emergency.").trim()
                                    )
                                },
                                label = { Text("+ #urgent tip", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) },
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }
                }
            }
        }



        // 2. Targeted Auto-Reply Rules (Specific Contacts & WhatsApp Groups) - Primary Architecture
        item {
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(4.dp, RoundedCornerShape(24.dp), spotColor = Color.Black.copy(alpha = 0.06f))
                        .border(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.38f), RoundedCornerShape(24.dp)),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(androidx.compose.material.icons.Icons.AutoMirrored.Rounded.Rule, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        "Targeted Rules (Contacts & Groups)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        "Custom replies • Silent Ignore • VIP Chime",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Button(
                                onClick = { editingRule = null; showRuleDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Add Rule", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Rule", fontWeight = FontWeight.Bold)
                            }
                        }

                        Text(
                            "Create custom auto-replies, silent notification dismissal (Ignore), or silent-mode breakthrough (VIP Allow) for specific people or WhatsApp groups.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Quick Add Shortcuts Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AssistChip(
                                onClick = {
                                    editingRule = NumberReplyRule(
                                        name = "",
                                        number = "",
                                        isGroup = true,
                                        action = NumberReplyRule.ACTION_REPLY,
                                        replies = listOf("Hi [name], currently away until [back_at].")
                                    )
                                    showRuleDialog = true
                                },
                                label = { Text("+ WhatsApp Group", fontWeight = FontWeight.Bold) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Group, contentDescription = null, tint = Color(0xFF25D366), modifier = Modifier.size(16.dp))
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = Color(0xFF25D366).copy(alpha = 0.12f),
                                    labelColor = Color(0xFF075E54)
                                ),
                                border = BorderStroke(1.dp, Color(0xFF25D366).copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(10.dp)
                            )
                            AssistChip(
                                onClick = {
                                    editingRule = NumberReplyRule(
                                        name = "",
                                        number = "",
                                        isGroup = false,
                                        action = NumberReplyRule.ACTION_REPLY,
                                        replies = listOf("Hi [name], I'm busy until [back_at] and will reply soon.")
                                    )
                                    showRuleDialog = true
                                },
                                label = { Text("+ Phone Contact", fontWeight = FontWeight.Bold) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                    labelColor = MaterialTheme.colorScheme.primary
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                                shape = RoundedCornerShape(10.dp)
                            )
                        }

                        // Discovered Recent WhatsApp Chats Quick-Add Chips
                        val discoveredChats = settingsState.discoveredWhatsAppChats
                        if (discoveredChats.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    "Detected from WhatsApp (Tap to add rule):",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                androidx.compose.foundation.lazy.LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(discoveredChats.size) { idx ->
                                        val chat = discoveredChats[idx]
                                        SuggestionChip(
                                            onClick = {
                                                editingRule = NumberReplyRule(
                                                    name = chat.title,
                                                    number = chat.title,
                                                    isGroup = chat.isGroup,
                                                    action = NumberReplyRule.ACTION_REPLY,
                                                    replies = listOf("Hi [name], I'm unavailable until [back_at].")
                                                )
                                                showRuleDialog = true
                                            },
                                            label = {
                                                Text("+ ${chat.title.take(20)}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                            },
                                            icon = {
                                                Icon(
                                                    if (chat.isGroup) Icons.Rounded.Group else Icons.Rounded.Person,
                                                    contentDescription = null,
                                                    tint = if (chat.isGroup) Color(0xFF25D366) else MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        val numberRules = settingsState.numberReplyRules
                        if (numberRules.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .background(Color(0xFF25D366).copy(alpha = 0.15f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(androidx.compose.material.icons.Icons.AutoMirrored.Rounded.Rule, contentDescription = null, tint = Color(0xFF075E54), modifier = Modifier.size(24.dp))
                                    }
                                    Text(
                                        "No Targeted Rules Yet",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "Configure auto-reply messages or silence notifications for specific WhatsApp groups or individual contacts.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                editingRule = NumberReplyRule(
                                                    name = "",
                                                    number = "",
                                                    isGroup = true,
                                                    action = NumberReplyRule.ACTION_REPLY,
                                                    replies = listOf("Currently away in focus mode. Will get back shortly!")
                                                )
                                                showRuleDialog = true
                                            },
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFF25D366),
                                                contentColor = Color.White
                                            ),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("+ WhatsApp Rule", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                editingRule = null
                                                showRuleDialog = true
                                            },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("+ Contact Rule", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        } else {
                                numberRules.forEach { rule ->
                                    key(rule.number + rule.name + rule.action) {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .background(
                                                            when {
                                                                rule.action == NumberReplyRule.ACTION_IGNORE -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                                                                rule.isGroup -> Color(0xFF25D366).copy(alpha = 0.15f)
                                                                else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                                            },
                                                            CircleShape
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        when {
                                                            rule.action == NumberReplyRule.ACTION_IGNORE -> Icons.Rounded.Block
                                                            rule.isGroup -> Icons.Rounded.Group
                                                            else -> Icons.Rounded.Person
                                                        },
                                                        contentDescription = null,
                                                        tint = when {
                                                            rule.action == NumberReplyRule.ACTION_IGNORE -> MaterialTheme.colorScheme.error
                                                            rule.isGroup -> Color(0xFF25D366)
                                                            else -> MaterialTheme.colorScheme.primary
                                                        },
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Text(
                                                            if (rule.name.isNotBlank()) rule.name else rule.number,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        if (rule.name.isNotBlank() && rule.number.isNotBlank() && !rule.isGroup) {
                                                            Text(
                                                                " • ${rule.number}",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        modifier = Modifier.padding(vertical = 4.dp)
                                                    ) {
                                                        // Group or Contact Badge
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = if (rule.isGroup) Color(0xFF25D366).copy(alpha = 0.2f) else MaterialTheme.colorScheme.primaryContainer
                                                        ) {
                                                            Text(
                                                                if (rule.isGroup) "WhatsApp Group" else "Direct Contact",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (rule.isGroup) Color(0xFF075E54) else MaterialTheme.colorScheme.onPrimaryContainer,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                        // Action Badge
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = when (rule.action) {
                                                                NumberReplyRule.ACTION_IGNORE -> MaterialTheme.colorScheme.errorContainer
                                                                NumberReplyRule.ACTION_ALLOW -> MaterialTheme.colorScheme.tertiaryContainer
                                                                else -> MaterialTheme.colorScheme.secondaryContainer
                                                            }
                                                        ) {
                                                            Text(
                                                                when (rule.action) {
                                                                    NumberReplyRule.ACTION_IGNORE -> "🔕 Ignored"
                                                                    NumberReplyRule.ACTION_ALLOW -> "🔔 VIP Allow"
                                                                    else -> "💬 Auto-Reply"
                                                                },
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = when (rule.action) {
                                                                    NumberReplyRule.ACTION_IGNORE -> MaterialTheme.colorScheme.onErrorContainer
                                                                    NumberReplyRule.ACTION_ALLOW -> MaterialTheme.colorScheme.onTertiaryContainer
                                                                    else -> MaterialTheme.colorScheme.onSecondaryContainer
                                                                },
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                        if (rule.alwaysActive) {
                                                            Surface(
                                                                shape = RoundedCornerShape(6.dp),
                                                                color = MaterialTheme.colorScheme.surfaceVariant
                                                            ) {
                                                                Text(
                                                                    "Daily",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                    val statusDesc = when (rule.action) {
                                                        NumberReplyRule.ACTION_IGNORE -> "Silently ignored • Zero spam responses"
                                                        NumberReplyRule.ACTION_ALLOW -> "Allowed through silent & Focus modes"
                                                        else -> {
                                                            val preview = rule.replies.firstOrNull() ?: ""
                                                            "${rule.replies.size} ${if (rule.replies.size == 1) "reply" else "replies"}: ${preview.take(45)}${if (preview.length > 45) "…" else ""}"
                                                        }
                                                    }
                                                    Text(
                                                        statusDesc,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1
                                                    )
                                                }
                                                IconButton(onClick = { editingRule = rule; showRuleDialog = true }) {
                                                    Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.primary)
                                                }
                                                IconButton(onClick = {
                                                    settingsViewModel.setNumberReplyRules(numberRules.filterNot { 
                                                        (it.number == rule.number && it.name == rule.name) 
                                                    })
                                                }) {
                                                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (showRuleDialog) {
                        val base = editingRule
                        var dlgIsGroup by remember(base) { mutableStateOf(base?.isGroup ?: false) }
                        var dlgAction by remember(base) { mutableStateOf(base?.action ?: NumberReplyRule.ACTION_REPLY) }
                        var dlgName by remember(base) { mutableStateOf(base?.name ?: "") }
                        var dlgNumber by remember(base) { mutableStateOf(base?.number ?: "") }
                        var dlgAlwaysActive by remember(base) { mutableStateOf(base?.alwaysActive ?: false) }
                        var dlgReplySms by remember(base) { mutableStateOf(base?.replySms ?: true) }
                        var dlgReplies by remember(base) { mutableStateOf((base?.replies ?: emptyList()).ifEmpty { listOf("") }) }

                        val contactPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickContact()) { uri ->
                            if (uri != null) {
                                scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                    try {
                                        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                                            if (cursor.moveToFirst()) {
                                                val nameIndex = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
                                                if (nameIndex >= 0) {
                                                    val pickedName = cursor.getString(nameIndex) ?: ""
                                                    dlgName = pickedName
                                                }
                                                val idIndex = cursor.getColumnIndex(ContactsContract.Contacts._ID)
                                                val hasPhoneIndex = cursor.getColumnIndex(ContactsContract.Contacts.HAS_PHONE_NUMBER)
                                                if (idIndex >= 0 && hasPhoneIndex >= 0 && cursor.getInt(hasPhoneIndex) > 0) {
                                                    val contactId = cursor.getString(idIndex)
                                                    context.contentResolver.query(
                                                        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                                                        arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                                                        "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                                                        arrayOf(contactId),
                                                        null
                                                    )?.use { pCursor ->
                                                        if (pCursor.moveToFirst()) {
                                                            val numIdx = pCursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                                                            if (numIdx >= 0) {
                                                                dlgNumber = pCursor.getString(numIdx) ?: ""
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                    }
                                }
                            }
                        }

                        AlertDialog(
                            onDismissRequest = { showRuleDialog = false },
                            title = { 
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        if (dlgIsGroup) Icons.Rounded.Group else Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = if (dlgIsGroup) Color(0xFF25D366) else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        if (base == null) {
                                            if (dlgIsGroup) "Add WhatsApp Group Rule" else "Add Contact Rule"
                                        } else {
                                            if (dlgIsGroup) "Edit WhatsApp Group Rule" else "Edit Contact Rule"
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            },
                            text = {
                                Column(
                                    modifier = Modifier.verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Target Type Selector: Direct Contact vs WhatsApp Group
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilterChip(
                                            selected = !dlgIsGroup,
                                            onClick = { dlgIsGroup = false },
                                            label = { Text("Direct Contact") },
                                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                            modifier = Modifier.weight(1f)
                                        )
                                        FilterChip(
                                            selected = dlgIsGroup,
                                            onClick = { dlgIsGroup = true },
                                            label = { Text("WhatsApp Group") },
                                            leadingIcon = { Icon(Icons.Rounded.Group, contentDescription = null, tint = Color(0xFF25D366), modifier = Modifier.size(16.dp)) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    // Action Selector: Auto-Reply vs Ignore vs Allow
                                    Text("Rule Action:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FilterChip(
                                            selected = dlgAction == NumberReplyRule.ACTION_REPLY,
                                            onClick = { dlgAction = NumberReplyRule.ACTION_REPLY },
                                            label = { Text("Auto-Reply") },
                                            modifier = Modifier.weight(1f)
                                        )
                                        FilterChip(
                                            selected = dlgAction == NumberReplyRule.ACTION_IGNORE,
                                            onClick = { dlgAction = NumberReplyRule.ACTION_IGNORE },
                                            label = { Text("Ignore") },
                                            modifier = Modifier.weight(1f)
                                        )
                                        FilterChip(
                                            selected = dlgAction == NumberReplyRule.ACTION_ALLOW,
                                            onClick = { dlgAction = NumberReplyRule.ACTION_ALLOW },
                                            label = { Text("VIP Allow") },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    if (!dlgIsGroup) {
                                        OutlinedButton(
                                            onClick = { contactPickerLauncher.launch(null) },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Pick from Contacts")
                                        }
                                        OutlinedTextField(
                                            value = dlgName,
                                            onValueChange = { dlgName = it },
                                            label = { Text("Contact Name (optional)") },
                                            placeholder = { Text("e.g. Mom, Rahul") },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            singleLine = true
                                        )
                                        OutlinedTextField(
                                            value = dlgNumber,
                                            onValueChange = { dlgNumber = it },
                                            label = { Text("Phone Number") },
                                            placeholder = { Text("+91 98765 43210") },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            singleLine = true
                                        )

                                    } else {
                                        OutlinedTextField(
                                            value = dlgName,
                                            onValueChange = { dlgName = it },
                                            label = { Text("Exact WhatsApp Group Name") },
                                            placeholder = { Text("e.g. Family Group, Core Team") },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            singleLine = true
                                        )
                                        Text(
                                            "Quick Group Suggestions (Tap to fill):",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            listOf("Family", "Work", "Office Group", "Friends", "Project Team", "Society / Colony").forEach { grp ->
                                                SuggestionChip(
                                                    onClick = { dlgName = grp },
                                                    label = { Text(grp, style = MaterialTheme.typography.labelSmall) }
                                                )
                                            }
                                        }
                                        Text(
                                            if (dlgAction == NumberReplyRule.ACTION_IGNORE)
                                                "Messages in this group will be silenced with zero auto-reply spam."
                                            else
                                                "Availo will ONLY trigger when this specific group messages. All other groups stay silent.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                            .padding(10.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Daily Rule (Always Active)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                if (dlgAlwaysActive) "Applies daily even when Availo focus mode is off" else "Only applies during active Availo / Focus mode",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = dlgAlwaysActive,
                                            onCheckedChange = { dlgAlwaysActive = it }
                                        )
                                    }

                                    if (dlgAction == NumberReplyRule.ACTION_REPLY) {
                                        Text(
                                            "Quick Presets (Tap to use, fully editable):",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            val presets = listOf(
                                                "🚗 Driving" to "I am currently driving and will get back to you once I park safely.",
                                                "💼 In Meeting" to "In an important meeting right now. Will reply as soon as it ends.",
                                                "🌙 Resting" to "Phone is on silent. If this is an emergency, reply URGENT.",
                                                "🏃 Away" to "Stepped away from my phone. I'll get back to you shortly."
                                            )
                                            presets.forEach { (label, text) ->
                                                SuggestionChip(
                                                    onClick = {
                                                        dlgReplies = if (dlgReplies.isEmpty()) listOf(text) else {
                                                            dlgReplies.toMutableList().also { it[0] = text }
                                                        }
                                                    },
                                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                                )
                                            }
                                        }

                                        Text(
                                            "Custom Message (Type anything, change anytime):",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        dlgReplies.forEachIndexed { i, rep ->
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                OutlinedTextField(
                                                    value = rep,
                                                    onValueChange = { v ->
                                                        dlgReplies = dlgReplies.toMutableList().also { it[i] = v }
                                                    },
                                                    label = { Text("Reply ${i + 1}") },
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(12.dp),
                                                    minLines = 2,
                                                    maxLines = 4
                                                )
                                                if (dlgReplies.size > 1) {
                                                    IconButton(onClick = {
                                                        dlgReplies = dlgReplies.toMutableList().also { it.removeAt(i) }
                                                    }) {
                                                        Icon(Icons.Filled.Close, contentDescription = "Remove reply")
                                                    }
                                                }
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { dlgReplies = dlgReplies + "" },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Add another reply message", fontWeight = FontWeight.SemiBold)
                                        }
                                    } else if (dlgAction == NumberReplyRule.ACTION_IGNORE) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.Block, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    "No auto-replies will be sent. Incoming messages from this target will be muted and dismissed silently.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onErrorContainer
                                                )
                                            }
                                        }
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.Star, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    "VIP Priority: Messages and calls from this target will bypass silent mode and ring through.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                                )
                                            }
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        val cleanReplies = dlgReplies.map { it.trim() }.filter { it.isNotBlank() }
                                        val targetId = if (dlgIsGroup) dlgName.trim() else dlgNumber.trim().ifBlank { dlgName.trim() }
                                        val canSave = targetId.isNotBlank() &&
                                                (dlgAction != NumberReplyRule.ACTION_REPLY || cleanReplies.isNotEmpty())
                                        if (canSave) {
                                            val newRule = NumberReplyRule(
                                                number = targetId,
                                                name = dlgName.trim(),
                                                action = dlgAction,
                                                replies = if (dlgAction == NumberReplyRule.ACTION_REPLY) cleanReplies else emptyList(),
                                                isGroup = dlgIsGroup,
                                                replySms = dlgReplySms,
                                                alwaysActive = dlgAlwaysActive
                                            )
                                            settingsViewModel.setNumberReplyRules(
                                                settingsState.numberReplyRules.filterNot {
                                                    (base != null && it.number == base.number && it.name == base.name) ||
                                                    (!dlgIsGroup && it.number.equals(newRule.number, ignoreCase = true) && !it.isGroup) ||
                                                    (dlgIsGroup && it.name.equals(newRule.name, ignoreCase = true) && it.isGroup)
                                                } + newRule
                                            )
                                            showRuleDialog = false
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (dlgIsGroup) Color(0xFF25D366) else MaterialTheme.colorScheme.primary
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (base == null) "Save Rule" else "Update Rule", fontWeight = FontWeight.Bold)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showRuleDialog = false }) { Text("Cancel") }
                            }
                        )
                    }

                    // 3. Collapsible Advanced Settings (Cooldown, Rate Limits & Unlisted Senders)
                    var showAdvancedSettings by remember { mutableStateOf(false) }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(3.dp, RoundedCornerShape(20.dp), spotColor = Color.Black.copy(alpha = 0.06f))
                            .border(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.38f), RoundedCornerShape(20.dp)),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showAdvancedSettings = !showAdvancedSettings },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            "Cooldown & Advanced Rate Limits",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        val cooldownSummary = if (settingsState.autoReplyCooldownMinutes == 0) "Every message" else "${settingsState.autoReplyCooldownMinutes}m cooldown"
                                        Text(
                                            if (showAdvancedSettings) "Tap to collapse" else "$cooldownSummary • ${if (settingsState.autoReplyHourlyLimitPerContact == 0) "Unlimited" else "${settingsState.autoReplyHourlyLimitPerContact}/hr cap"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = if (showAdvancedSettings) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            AnimatedVisibility(visible = showAdvancedSettings) {
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

                                    // Per-Chat Cooldown (prevents replying 3 times in 10 seconds to multi-line texts)
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("Reply Cooldown per Person", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = Color(0xFF25D366).copy(alpha = 0.15f)
                                                ) {
                                                    Text(
                                                        text = if (settingsState.autoReplyCooldownMinutes == 0) "Every Msg" else "${settingsState.autoReplyCooldownMinutes} min",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF075E54),
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }

                                            Text(
                                                "When someone sends 3 quick texts in a row (\"Hey\", \"Free?\", \"Call me\"), reply once and wait before replying to them again.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )

                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                listOf(15 to "15m (Default)", 30 to "30m", 60 to "1h", 0 to "Every Msg").forEach { (mins, label) ->
                                                    val isSelected = settingsState.autoReplyCooldownMinutes == mins
                                                    FilterChip(
                                                        selected = isSelected,
                                                        onClick = { settingsViewModel.updateAutoReplyCooldownMinutes(mins) },
                                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Hourly reply limit stepper
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("Hourly Reply Cap per Person", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                                ) {
                                                    Text(
                                                        text = if (settingsState.autoReplyHourlyLimitPerContact == 0) "Unlimited" else "${settingsState.autoReplyHourlyLimitPerContact} / hr",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }

                                            Text(
                                                "Prevents message ping-pong loops with bots or active chats. Defaults to 3 per hour.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )

                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                listOf(1 to "1/hr", 3 to "3 (Default)", 5 to "5/hr", 0 to "No Limit").forEach { (limitVal, label) ->
                                                    val isSelected = settingsState.autoReplyHourlyLimitPerContact == limitVal
                                                    FilterChip(
                                                        selected = isSelected,
                                                        onClick = { settingsViewModel.updateAutoReplyHourlyLimitPerContact(limitVal) },
                                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Custom message for Unsaved / Unlisted numbers (when Audience is Everyone 1-on-1)
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("Reply to Unsaved Numbers (Everyone Mode)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                                    Text("Send away note to unsaved 1-on-1 chats", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                Switch(
                                                    checked = settingsState.autoReplyAudienceMode == "EVERYONE",
                                                    onCheckedChange = { enabled ->
                                                        settingsViewModel.updateAutoReplyAudienceMode(if (enabled) "EVERYONE" else "SAVED_CONTACTS")
                                                    }
                                                )
                                            }

                                            if (settingsState.autoReplyAudienceMode == "EVERYONE") {
                                                OutlinedTextField(
                                                    value = settingsState.unknownReplyMsg,
                                                    onValueChange = { settingsViewModel.updateUnknownReplyMsg(it) },
                                                    label = { Text("Unsaved Number Message (Optional)") },
                                                    placeholder = { Text("Leave blank to use Default Away Message") },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    shape = RoundedCornerShape(12.dp),
                                                    maxLines = 3
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        
    }
}

@Composable
fun PrivacyPledgeDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Privacy Pledge & Permissions", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Availo operates 100% on your device. We respect your privacy completely.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "To enable the WhatsApp Auto-Responder and VIP emergency caller screening, we check caller notifications and contact stars locally on your device.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "• Zero external network requests or tracking.\n• We DO NOT upload your contacts to cloud servers.\n• All screening & auto-reply decisions happen locally on-device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text("I Understand & Agree")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
