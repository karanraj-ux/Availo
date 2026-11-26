package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.MainViewModel
import com.example.ShieldApplication
import com.example.ui.viewmodels.SettingsViewModel
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DndScreen(@Suppress("UNUSED_PARAMETER") viewModel: MainViewModel) {
    val context = LocalContext.current
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory(
            (context.applicationContext as ShieldApplication).container.settingsRepository
        )
    )
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = com.example.LocalSnackbarHostState.current
    val scope = rememberCoroutineScope()
    var showStarredDialog by remember { mutableStateOf(false) }
    var showSleepStartPicker by remember { mutableStateOf(false) }
    var showSleepEndPicker by remember { mutableStateOf(false) }

    val notificationManager = remember {
        context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
    }
    val hasDndAccess = remember(notificationManager) {
        notificationManager.isNotificationPolicyAccessGranted
    }

    val callLogPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            settingsViewModel.updateOverrideDnd(true)
            scope.launch { snackbarHostState.showSnackbar("Repeated Call Emergency Ring enabled") }
        } else {
            settingsViewModel.updateOverrideDnd(false)
            scope.launch { snackbarHostState.showSnackbar("Call Log permission is required to detect 2 calls in 5 minutes") }
        }
    }

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            settingsViewModel.updateCalendarSync(true)
            ShieldApplication.triggerImmediateSync(context)
            scope.launch { snackbarHostState.showSnackbar("Calendar Focus Sync enabled") }
        } else {
            settingsViewModel.updateCalendarSync(false)
            scope.launch { snackbarHostState.showSnackbar("Calendar permission is required to detect busy meetings") }
        }
    }

    if (showStarredDialog) {
        StarredContactsDialog(
            currentAllowed = settingsState.allowedStarredDndContacts.ifBlank { settingsState.vipCallers },
            currentMode = settingsState.starredDndSelectionMode,
            onDismiss = { showStarredDialog = false },
            onSave = { newAllowed, newMode ->
                settingsViewModel.updateAllowedStarredDndContacts(newAllowed)
                settingsViewModel.updateStarredDndSelectionMode(newMode)
                settingsViewModel.updateVipCallers(newAllowed)
                scope.launch { snackbarHostState.showSnackbar("Starred VIP contacts list updated!") }
            }
        )
    }

    if (showSleepStartPicker) {
        val pickerState = rememberTimePickerState(
            initialHour = settingsState.sleepStartHour,
            initialMinute = settingsState.sleepStartMinute
        )
        TimePickerDialog(
            onDismissRequest = { showSleepStartPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        settingsViewModel.updateSleepStart(pickerState.hour, pickerState.minute)
                        ShieldApplication.triggerImmediateSync(context)
                        showSleepStartPicker = false
                    }
                ) { Text("Save") }
            }
        ) {
            TimePicker(state = pickerState)
        }
    }

    if (showSleepEndPicker) {
        val pickerState = rememberTimePickerState(
            initialHour = settingsState.sleepEndHour,
            initialMinute = settingsState.sleepEndMinute
        )
        TimePickerDialog(
            onDismissRequest = { showSleepEndPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        settingsViewModel.updateSleepEnd(pickerState.hour, pickerState.minute)
                        ShieldApplication.triggerImmediateSync(context)
                        showSleepEndPicker = false
                    }
                ) { Text("Save") }
            }
        ) {
            TimePicker(state = pickerState)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(top = 16.dp, start = 20.dp, end = 20.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // 1. Header Banner
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(4.dp, RoundedCornerShape(24.dp), spotColor = Color.Black.copy(alpha = 0.06f))
                    .border(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(
                    modifier = Modifier
                        .padding(20.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.DoNotDisturbOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "DND & VIP Pinhole",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Silence calls, but allow chosen family & emergencies to ring through.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }

        // 2. DND Permission Status Card
        if (!hasDndAccess) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(4.dp, RoundedCornerShape(20.dp), spotColor = Color.Black.copy(alpha = 0.05f)),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                "DND Policy Access Needed",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        Text(
                            "To bypass silent mode for your chosen VIPs during deep work or sleep, Availo needs Do Not Disturb access.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                        )
                        Button(
                            onClick = {
                                val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                }
                                context.startActivity(intent)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Grant DND Access")
                        }
                    }
                }
            }
        }

        // 3. Starred Contacts Selection Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(4.dp, RoundedCornerShape(24.dp), spotColor = Color.Black.copy(alpha = 0.05f))
                    .border(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.38f), RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(Color(0xFFEAB308).copy(alpha = 0.15f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFCA8A04), modifier = Modifier.size(24.dp))
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Starred VIP Contacts",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Rings through silent mode & WhatsApp voice/video calls",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Text(
                        "Stock Android allows either ALL starred contacts or none—and cannot unmute for a specific person's WhatsApp call. Availo lets you handpick who breaks through both cellular and WhatsApp calls.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp
                    )

                    Button(
                        onClick = { showStarredDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Manage Allowed Starred Contacts")
                    }
                }
            }
        }

        // 3B. Dual-SIM DND (Work SIM / Personal SIM Separation)
        item {
            var simRefreshTick by remember { mutableIntStateOf(0) }
            val phoneStatePermLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) {
                simRefreshTick++
            }
            val detectedSims = remember(simRefreshTick) {
                com.example.calls.SimSlotHelper.getDetectedSimCards(context)
            }
            val sim1Info = detectedSims.find { it.slotIndex == 0 }
            val sim2Info = detectedSims.find { it.slotIndex == 1 }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(4.dp, RoundedCornerShape(24.dp), spotColor = Color.Black.copy(alpha = 0.05f))
                    .border(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.38f), RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.SimCard,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Dual-SIM Work / Personal DND",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when (settingsState.simDndMode) {
                                    "SILENCE" -> "Silencing SIM ${settingsState.simDndTargetSlot + 1} • Other SIM rings normally"
                                    "REJECT" -> "Rejecting SIM ${settingsState.simDndTargetSlot + 1} • Other SIM rings normally"
                                    else -> "Off • Both SIM 1 & SIM 2 ring normally"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (settingsState.simDndMode != "OFF")
                                    MaterialTheme.colorScheme.primary
                                else
                                    MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        "Stock Android DND silences your entire phone at once. Choose a specific SIM (such as your Work SIM) to silence or reject after hours while your Personal SIM stays open.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp
                    )

                    // SIM Slot Selector (SIM 1 vs SIM 2)
                    Text(
                        "Target SIM Card:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val sim1Label = if (sim1Info != null && sim1Info.carrierName != "Primary SIM")
                            "SIM 1 (${sim1Info.carrierName})"
                        else
                            "SIM 1 (Primary)"
                        val sim2Label = if (sim2Info != null && sim2Info.carrierName != "Secondary / Work SIM")
                            "SIM 2 (${sim2Info.carrierName})"
                        else
                            "SIM 2 (Work)"

                        FilterChip(
                            selected = settingsState.simDndTargetSlot == 0,
                            onClick = { settingsViewModel.updateSimDndTargetSlot(0) },
                            label = { Text(sim1Label, maxLines = 1) },
                            leadingIcon = {
                                Icon(Icons.Rounded.SimCard, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        FilterChip(
                            selected = settingsState.simDndTargetSlot == 1,
                            onClick = { settingsViewModel.updateSimDndTargetSlot(1) },
                            label = { Text(sim2Label, maxLines = 1) },
                            leadingIcon = {
                                Icon(Icons.Rounded.SimCard, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    // Mode Selector (Off / Silence SIM / Reject SIM)
                    Text(
                        "Action for SIM ${settingsState.simDndTargetSlot + 1}:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "OFF" to "Ring Normal",
                            "SILENCE" to "Silence SIM",
                            "REJECT" to "Reject Calls"
                        ).forEach { (modeKey, modeLabel) ->
                            val isSelected = settingsState.simDndMode == modeKey
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    if (modeKey != "OFF" && ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.READ_PHONE_STATE
                                        ) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        phoneStatePermLauncher.launch(Manifest.permission.READ_PHONE_STATE)
                                    }
                                    settingsViewModel.updateSimDndMode(modeKey)
                                },
                                label = {
                                    Text(
                                        modeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }

                    if (settingsState.simDndMode != "OFF") {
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
                                        "Allow Starred VIPs on SIM ${settingsState.simDndTargetSlot + 1}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        "Starred VIPs & 2-call emergencies still ring through on this SIM",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = settingsState.simDndAllowVips,
                                    onCheckedChange = { settingsViewModel.updateSimDndAllowVips(it) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Repeated Call Emergency Breakthrough
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(4.dp, RoundedCornerShape(24.dp), spotColor = Color.Black.copy(alpha = 0.05f))
                    .border(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.38f), RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(MaterialTheme.colorScheme.tertiaryContainer, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.RingVolume, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(22.dp))
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Repeated Call Emergency Ring",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                if (settingsState.overrideDnd) "Active (2 calls within 5 mins)" else "Disabled",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (settingsState.overrideDnd) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settingsState.overrideDnd,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    val hasCallLog = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.READ_CALL_LOG
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasCallLog) {
                                        settingsViewModel.updateOverrideDnd(true)
                                    } else {
                                        callLogPermissionLauncher.launch(Manifest.permission.READ_CALL_LOG)
                                    }
                                } else {
                                    settingsViewModel.updateOverrideDnd(false)
                                }
                            }
                        )
                    }

                    Text(
                        "If the same person calls a second time within 5 minutes, their call automatically breaks through silent mode at full volume.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp
                    )
                }
            }
        }

        // 5. Sleep Schedule Auto-Protection
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(4.dp, RoundedCornerShape(24.dp), spotColor = Color.Black.copy(alpha = 0.05f))
                    .border(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.38f), RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    val timeLabel = String.format(
                        Locale.getDefault(),
                        "%02d:%02d – %02d:%02d",
                        settingsState.sleepStartHour,
                        settingsState.sleepStartMinute,
                        settingsState.sleepEndHour,
                        settingsState.sleepEndMinute
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Night Sleep Window",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                if (settingsState.sleepModeEnabled) "Active ($timeLabel)" else "Scheduled ($timeLabel • Off)",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (settingsState.sleepModeEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settingsState.sleepModeEnabled,
                            onCheckedChange = { enabled ->
                                settingsViewModel.updateSleepModeEnabled(enabled)
                                ShieldApplication.triggerImmediateSync(context)
                            }
                        )
                    }

                    Text(
                        "Automatically activates unknown-caller rejection during your sleep hours while still allowing your Starred VIPs to ring through.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showSleepStartPicker = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(String.format(Locale.getDefault(), "Start %02d:%02d", settingsState.sleepStartHour, settingsState.sleepStartMinute))
                        }
                        OutlinedButton(
                            onClick = { showSleepEndPicker = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.WbSunny, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(String.format(Locale.getDefault(), "Wake %02d:%02d", settingsState.sleepEndHour, settingsState.sleepEndMinute))
                        }
                    }
                }
            }
        }

        // 6. Calendar Meeting Auto-Silence
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(4.dp, RoundedCornerShape(24.dp), spotColor = Color.Black.copy(alpha = 0.05f))
                    .border(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.38f), RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Event, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(22.dp))
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Calendar Focus Sync",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                if (settingsState.calendarSync) "Syncing with Device Calendar" else "Disabled",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (settingsState.calendarSync) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settingsState.calendarSync,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    val hasCalPerm = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.READ_CALENDAR
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasCalPerm) {
                                        settingsViewModel.updateCalendarSync(true)
                                        ShieldApplication.triggerImmediateSync(context)
                                    } else {
                                        calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                                    }
                                } else {
                                    settingsViewModel.updateCalendarSync(false)
                                }
                            }
                        )
                    }

                    Text(
                        "Automatically activates focus protection during busy events on your calendar (e.g., Meeting, Interview, Focus) and restores normal mode when the event ends.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}
