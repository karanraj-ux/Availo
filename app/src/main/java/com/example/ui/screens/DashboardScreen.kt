package com.example.ui.screens

import android.Manifest
import android.app.NotificationManager
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.example.MainViewModel
import com.example.Screen
import com.example.ShieldApplication
import com.example.data.repository.SettingsRepository
import com.example.network.RadioInfoLauncher
import com.example.ui.theme.LivePulseDot
import com.example.ui.theme.ambientTopGlow
import com.example.ui.theme.fluidClickable
import com.example.ui.viewmodels.SettingsViewModel
import com.example.widget.MasterWidgetProvider
import com.example.widget.TogglesWidgetProvider
import com.example.widget.WidgetUpdater
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    viewModel: MainViewModel,
    navController: NavHostController,
    @Suppress("UNUSED_PARAMETER") windowSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact
) {
    val context = LocalContext.current
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory(
            (context.applicationContext as ShieldApplication).container.settingsRepository
        )
    )
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val mainUiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = com.example.LocalSnackbarHostState.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Live system permission checks refreshed whenever user returns from Settings
    var permissionRefreshTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionRefreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val hasDndAccess = remember(permissionRefreshTick) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.isNotificationPolicyAccessGranted
    }

    val hasNotificationListener = remember(permissionRefreshTick) {
        val enabledListeners = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: ""
        enabledListeners.contains(context.packageName)
    }

    val hasCallScreeningRole = remember(permissionRefreshTick) {
        val hasRuntimePerms = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.ANSWER_PHONE_CALLS) == PackageManager.PERMISSION_GRANTED
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = context.getSystemService(Context.ROLE_SERVICE) as RoleManager
            rm.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) && hasRuntimePerms
        } else {
            hasRuntimePerms
        }
    }

    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        permissionRefreshTick++
    }

    val runtimePermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        permissionRefreshTick++
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = context.getSystemService(Context.ROLE_SERVICE) as RoleManager
            if (!rm.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) {
                roleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
            }
        }
    }

    val callsDroppedCount = remember(mainUiState.recentLogs, settingsState.spamBlockedCount) {
        val logCount = mainUiState.recentLogs.count {
            it.status.contains("REJECTED", true) ||
                    it.status.contains("DEFLECTED", true) ||
                    it.status.contains("BLOCKED", true) ||
                    it.status.contains("SPAM", true)
        }
        maxOf(logCount, settingsState.spamBlockedCount)
    }

    val repliesSentCount = remember(mainUiState.recentLogs) {
        mainUiState.recentLogs.count {
            it.status.contains("REPLY", true) || it.status.contains("WHATSAPP", true)
        }
    }

    val vipBypassCount = remember(mainUiState.recentLogs) {
        mainUiState.recentLogs.count {
            it.status.contains("BYPASS", true) || it.status.contains("VIP", true) || it.status.contains("EMERGENCY", true)
        }
    }

    val now = System.currentTimeMillis()
    val isPaused = settingsState.ghostModePauseEndTime > now
    val allowedVipCount = remember(settingsState.allowedStarredDndContacts, settingsState.vipCallers) {
        val raw = settingsState.allowedStarredDndContacts.ifBlank { settingsState.vipCallers }
        raw.split(",").map { it.trim() }.count { it.isNotEmpty() }
    }

    val focusRemainingMins = remember(settingsState.autoReplyAutoOffUntil, settingsState.ghostModeAutoOffUntil, settingsState.autoRespondWhatsapp, settingsState.ghostMode) {
        val maxUntil = maxOf(settingsState.autoReplyAutoOffUntil, settingsState.ghostModeAutoOffUntil)
        if ((settingsState.autoRespondWhatsapp || settingsState.ghostMode) && maxUntil > now) {
            ((maxUntil - now) / 60_000L).toInt().coerceAtLeast(1)
        } else 0
    }

    LazyColumn(
        contentPadding = PaddingValues(top = 16.dp, start = 18.dp, end = 18.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // 1. Command Center Status Banner (Architect Slate / Obsidian Glass)
        item {
            val allPermissionsReady = hasDndAccess && hasNotificationListener && hasCallScreeningRole
            val activeShieldsCount = listOf(
                settingsState.autoRespondWhatsapp,
                settingsState.ghostMode && !isPaused,
                settingsState.simDndMode != "OFF",
                settingsState.overrideDnd
            ).count { it }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(4.dp, RoundedCornerShape(22.dp), spotColor = Color.Black.copy(alpha = 0.08f))
                    .border(
                        1.2.dp,
                        if (allPermissionsReady) Color(0xFF10B981).copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.38f),
                        RoundedCornerShape(22.dp)
                    ),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .ambientTopGlow(
                            color = if (allPermissionsReady) Color(0xFF10B981) else MaterialTheme.colorScheme.primary,
                            alpha = 0.14f
                        )
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .background(
                                    if (allPermissionsReady) Color(0xFF10B981).copy(alpha = 0.15f)
                                    else MaterialTheme.colorScheme.primaryContainer,
                                    RoundedCornerShape(14.dp)
                                )
                                .border(
                                    1.dp,
                                    if (allPermissionsReady) Color(0xFF10B981).copy(alpha = 0.35f)
                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                    RoundedCornerShape(14.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (allPermissionsReady) Icons.Rounded.VerifiedUser else Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = if (allPermissionsReady) Color(0xFF10B981) else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (allPermissionsReady) "Availo Command Center" else "System Setup Readiness",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                LivePulseDot(
                                    color = if (activeShieldsCount > 0) Color(0xFF10B981) else MaterialTheme.colorScheme.primary,
                                    isActive = activeShieldsCount > 0
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (allPermissionsReady) {
                                    if (activeShieldsCount > 0) "$activeShieldsCount Active Shields • 100% On-Device • Zero Cloud"
                                    else "All Permissions Ready • Tap any Quick Toggle below"
                                } else {
                                    "Grant any missing Android access below so all 4 shields can operate."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (!allPermissionsReady) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PermissionCheckRow(
                                label = "DND & Silent Mode Override",
                                granted = hasDndAccess,
                                onClick = {
                                    context.startActivity(
                                        Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                        }
                                    )
                                }
                            )
                            PermissionCheckRow(
                                label = "Call Screening & Contacts",
                                granted = hasCallScreeningRole,
                                onClick = {
                                    val perms = buildList {
                                        add(Manifest.permission.READ_CONTACTS)
                                        add(Manifest.permission.ANSWER_PHONE_CALLS)
                                        add(Manifest.permission.READ_PHONE_STATE)
                                        add(Manifest.permission.READ_CALL_LOG)
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            add(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    }.toTypedArray()
                                    runtimePermLauncher.launch(perms)
                                }
                            )
                            PermissionCheckRow(
                                label = "WhatsApp Notification Quick-Reply",
                                granted = hasNotificationListener,
                                onClick = {
                                    context.startActivity(
                                        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                        }
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        // 1B. Instant Fluid Quick-Toggles Deck (Synced with Home Screen Widget)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Instant Focus Deck",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                    ) {
                        Text(
                            text = "Synced with Home Widget",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FluidQuickToggleTile(
                        title = "WA Auto-Reply",
                        status = if (settingsState.autoRespondWhatsapp) "ACTIVE" else "OFF",
                        isActive = settingsState.autoRespondWhatsapp,
                        icon = Icons.Rounded.Quickreply,
                        accentColor = Color(0xFF10B981),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val next = !settingsState.autoRespondWhatsapp
                            val repo = (context.applicationContext as ShieldApplication).container.settingsRepository
                            if (next) {
                                scope.launch { repo.updateLong(SettingsRepository.FOCUS_SESSION_START_TIME, System.currentTimeMillis()) }
                                if (!hasNotificationListener) {
                                    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                                }
                                settingsViewModel.updateAutoRespondWhatsapp(true)
                                scope.launch { snackbarHostState.showSnackbar("WhatsApp Auto-Reply enabled") }
                            } else {
                                val startMs = repo.getLongSync(SettingsRepository.FOCUS_SESSION_START_TIME, 0L)
                                settingsViewModel.updateAutoRespondWhatsapp(false)
                                settingsViewModel.setAutoReplyAutoOffMinutes(0)
                                com.example.shield.FocusRecapHelper.postRecapIfNeeded(context, startMs, "WhatsApp Auto-Reply Ended")
                                scope.launch { snackbarHostState.showSnackbar("WhatsApp Auto-Reply paused") }
                            }
                        }
                    )

                    FluidQuickToggleTile(
                        title = "Call Guard",
                        status = if (settingsState.ghostMode && !isPaused) "BLOCKING" else "OFF",
                        isActive = settingsState.ghostMode && !isPaused,
                        icon = Icons.Rounded.PhoneDisabled,
                        accentColor = Color(0xFFF43F5E),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val next = !settingsState.ghostMode
                            if (next && !hasCallScreeningRole) {
                                runtimePermLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.READ_CONTACTS,
                                        Manifest.permission.ANSWER_PHONE_CALLS,
                                        Manifest.permission.READ_PHONE_STATE,
                                        Manifest.permission.READ_CALL_LOG
                                    )
                                )
                            }
                            settingsViewModel.updateGhostMode(next)
                            if (!next) settingsViewModel.setGhostModeAutoOffMinutes(0)
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (next) "Call Guard: Rejecting unknown numbers" else "Call Guard turned off"
                                )
                            }
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val isSimMuted = settingsState.simDndMode != "OFF"
                    FluidQuickToggleTile(
                        title = "SIM ${settingsState.simDndTargetSlot + 1} DND",
                        status = if (isSimMuted) settingsState.simDndMode else "RING NORMAL",
                        isActive = isSimMuted,
                        icon = Icons.Rounded.SimCard,
                        accentColor = Color(0xFF0284C7),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val nextMode = if (isSimMuted) "OFF" else "SILENCE"
                            settingsViewModel.updateSimDndMode(nextMode)
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (nextMode != "OFF") "SIM ${settingsState.simDndTargetSlot + 1} silenced (other SIM stays open)"
                                    else "Both SIM 1 & SIM 2 ringing normally"
                                )
                            }
                        }
                    )

                    val is1hFocusActive = focusRemainingMins > 0
                    FluidQuickToggleTile(
                        title = "1h Deep Focus",
                        status = if (is1hFocusActive) "${focusRemainingMins}m LEFT" else "1-TAP START",
                        isActive = is1hFocusActive,
                        icon = Icons.Rounded.Bolt,
                        accentColor = Color(0xFFD97706),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val repo = (context.applicationContext as ShieldApplication).container.settingsRepository
                            if (is1hFocusActive) {
                                val startMs = repo.getLongSync(SettingsRepository.FOCUS_SESSION_START_TIME, 0L)
                                settingsViewModel.updateAutoRespondWhatsapp(false)
                                settingsViewModel.updateGhostMode(false)
                                settingsViewModel.setAutoReplyAutoOffMinutes(0)
                                settingsViewModel.setGhostModeAutoOffMinutes(0)
                                com.example.shield.FocusRecapHelper.postRecapIfNeeded(context, startMs, "1h Focus Session Ended")
                                scope.launch { snackbarHostState.showSnackbar("1-Hour Deep Focus ended") }
                            } else {
                                scope.launch { repo.updateLong(SettingsRepository.FOCUS_SESSION_START_TIME, System.currentTimeMillis()) }
                                settingsViewModel.updateAutoRespondWhatsapp(true)
                                settingsViewModel.updateGhostMode(true)
                                settingsViewModel.setAutoReplyAutoOffMinutes(60)
                                settingsViewModel.setGhostModeAutoOffMinutes(60)
                                scope.launch { snackbarHostState.showSnackbar("⚡ 1h Deep Focus active (WA Reply + Call Guard)") }
                            }
                        }
                    )
                }
            }
        }

        // 2. Live Counters Row (Tap any counter to open Reports)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCard(
                    title = "Calls Dropped",
                    value = callsDroppedCount.toString(),
                    icon = Icons.Rounded.PhoneDisabled,
                    color = Color(0xFFE11D48),
                    modifier = Modifier.weight(1f),
                    onClick = { navController.navigate(Screen.Reports.route) }
                )
                StatCard(
                    title = "WA Replies",
                    value = repliesSentCount.toString(),
                    icon = Icons.Rounded.Quickreply,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    onClick = { navController.navigate(Screen.Reports.route) }
                )
                StatCard(
                    title = "VIP Ring-Through",
                    value = vipBypassCount.toString(),
                    icon = Icons.Rounded.Star,
                    color = Color(0xFFD97706),
                    modifier = Modifier.weight(1f),
                    onClick = { navController.navigate(Screen.Reports.route) }
                )
            }
        }

        // 2B. Home Screen Widgets Studio (With Live Mini-Preview & 1-Tap Pin)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(4.dp, RoundedCornerShape(22.dp), spotColor = Color.Black.copy(alpha = 0.08f))
                    .border(
                        1.2.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.38f),
                        RoundedCornerShape(22.dp)
                    ),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .ambientTopGlow(MaterialTheme.colorScheme.primary, alpha = 0.12f)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(11.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), RoundedCornerShape(11.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Widgets,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    "Home Screen Widgets",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Control WA Reply, Call Guard & SIM DND from your wallpaper",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Mini Live Widget Preview Strip (Shows live state of the 4 widget pills)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF0F172A),
                        border = BorderStroke(1.dp, Color(0xFF334155))
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WidgetMiniChip("WA Reply", settingsState.autoRespondWhatsapp, Color(0xFF10B981))
                            WidgetMiniChip("Calls", settingsState.ghostMode && !isPaused, Color(0xFFF43F5E))
                            WidgetMiniChip("SIM ${settingsState.simDndTargetSlot + 1}", settingsState.simDndMode != "OFF", Color(0xFF38BDF8))
                            WidgetMiniChip("1h Focus", focusRemainingMins > 0, Color(0xFFFBBF24))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                WidgetUpdater.refreshAllWidgets(context)
                                val pinned = WidgetUpdater.requestPinWidget(context, TogglesWidgetProvider::class.java)
                                if (!pinned) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Long-press your Home Screen -> Widgets -> Availo Command")
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Pin Toggles",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        FilledTonalButton(
                            onClick = {
                                WidgetUpdater.refreshAllWidgets(context)
                                val pinned = WidgetUpdater.requestPinWidget(context, MasterWidgetProvider::class.java)
                                if (!pinned) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Long-press your Home Screen -> Widgets -> Availo Live Shield")
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Analytics, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Pin Live Feed",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 3. Live Protection Pillars (Quick-Jump Cards — zero duplicate toggles)
        item {
            Text(
                text = "Active Protection Pillars",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Pillar A: DND & VIP Pinhole -> jumps to Screen.Dnd
        item {
            val dndSubStatus = buildList {
                if (settingsState.starredDndSelectionMode == "ALL_STARRED") add("All Starred VIPs")
                else add("$allowedVipCount Chosen VIPs")
                if (settingsState.simDndMode != "OFF") {
                    val modeText = if (settingsState.simDndMode == "REJECT") "Rejected" else "Silenced"
                    add("SIM ${settingsState.simDndTargetSlot + 1} $modeText")
                }
                if (settingsState.overrideDnd) add("2-Call Emergency Ring ON")
                if (settingsState.calendarSync) add("Calendar Sync ON")
                if (settingsState.sleepModeEnabled) add("Sleep Schedule ON")
            }.joinToString(" • ")

            val isDndPillarActive = settingsState.overrideDnd ||
                    settingsState.calendarSync ||
                    settingsState.sleepModeEnabled ||
                    settingsState.simDndMode != "OFF"

            PillarOverviewCard(
                title = "DND & Starred VIP Pinhole",
                badgeText = if (isDndPillarActive) "Active" else "Configured",
                isActive = isDndPillarActive || allowedVipCount > 0,
                subtitle = dndSubStatus,
                description = "Silence or reject a specific Work SIM (SIM 1 / SIM 2), allow handpicked Starred VIPs, and let 2-call emergencies break through.",
                icon = Icons.Rounded.DoNotDisturbOn,
                accentColor = Color(0xFFD97706),
                actionLabel = "Configure DND & VIPs",
                onClick = {
                    navController.navigate(Screen.Dnd.route) {
                        popUpTo(navController.graph.startDestinationRoute ?: "dashboard") { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }

        // Pillar B: Call & Network Shield -> jumps to Screen.CallGuard
        item {
            val callStatusLabel = when {
                isPaused -> "Paused (1h Delivery Window)"
                settingsState.ghostMode -> "Rejecting Unknown Callers"
                else -> "Normal Ringing"
            }

            PillarOverviewCard(
                title = "Call Guard & Internet-Only Radio",
                badgeText = if (settingsState.ghostMode && !isPaused) "Rejecting Unknown" else if (isPaused) "Paused 1h" else "Standby",
                isActive = settingsState.ghostMode && !isPaused,
                subtitle = callStatusLabel,
                description = "Silently drops unsaved numbers before your phone rings, plus 1-tap Airplane Mode 4G/5G Radio Info launcher.",
                icon = Icons.Rounded.PhoneDisabled,
                accentColor = Color(0xFFE11D48),
                actionLabel = "Open Call & Radio Controls",
                secondaryActionLabel = "Radio Info",
                onSecondaryClick = {
                    val ok = RadioInfoLauncher.launchRadioInfo(context)
                    if (!ok) {
                        RadioInfoLauncher.launchDialerWithCode(context)
                        scope.launch { snackbarHostState.showSnackbar("Opened Dialer with *#*#4636#*#*") }
                    }
                },
                onClick = {
                    navController.navigate(Screen.CallGuard.route) {
                        popUpTo(navController.graph.startDestinationRoute ?: "dashboard") { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }

        // Pillar C: WhatsApp & Business Auto-Responder -> jumps to Screen.Connect
        item {
            val groupRulesCount = settingsState.numberReplyRules.count { it.isGroup }
            val contactRulesCount = settingsState.numberReplyRules.count { !it.isGroup }
            val waSubtitle = buildList {
                add(if (settingsState.autoRespondWhatsapp) "Auto-Reply ON" else "Auto-Reply OFF")
                add("${settingsState.autoReplyCooldownMinutes}m Cooldown")
                add("$contactRulesCount Contact Rules")
                add("$groupRulesCount Group Rules")
            }.joinToString(" • ")

            PillarOverviewCard(
                title = "WhatsApp & Business Auto-Reply",
                badgeText = if (settingsState.autoRespondWhatsapp) "Active" else "Off",
                isActive = settingsState.autoRespondWhatsapp,
                subtitle = waSubtitle,
                description = "Replies 100% on-device with smart [name] & [back_at] tags, per-chat cooldown, and #urgent emergency alarm.",
                icon = Icons.Rounded.Quickreply,
                accentColor = Color(0xFF10B981),
                actionLabel = "Manage Templates & Rules",
                onClick = {
                    navController.navigate(Screen.Connect.route) {
                        popUpTo(navController.graph.startDestinationRoute ?: "dashboard") { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }

        // 4. Recent Activity Stream (Links directly to Screen.Reports)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Interceptions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(
                    onClick = {
                        navController.navigate(Screen.Reports.route) {
                            popUpTo(navController.graph.startDestinationRoute ?: "dashboard") { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                ) {
                    Text("View All Reports", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }

            if (mainUiState.recentLogs.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    mainUiState.recentLogs.take(5).forEach { log ->
                        val isSpamOrReject = log.status.contains("SPAM", ignoreCase = true) ||
                                log.status.contains("BLOCKED", ignoreCase = true) ||
                                log.status.contains("REJECTED", ignoreCase = true) ||
                                log.status.contains("DEFLECTED", ignoreCase = true)
                        val isAutoReply = log.status.contains("REPLY", ignoreCase = true) ||
                                log.status.contains("WHATSAPP", ignoreCase = true)
                        val nodeColor = when {
                            isSpamOrReject -> Color(0xFFE11D48)
                            isAutoReply -> Color(0xFF10B981)
                            else -> Color(0xFFD97706)
                        }
                        val nodeIcon = when {
                            isSpamOrReject -> Icons.Rounded.Block
                            isAutoReply -> Icons.Rounded.Quickreply
                            else -> Icons.Rounded.Star
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(2.dp, RoundedCornerShape(16.dp), spotColor = Color.Black.copy(alpha = 0.05f))
                                .border(
                                    1.2.dp,
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                    RoundedCornerShape(16.dp)
                                )
                                .fluidClickable {
                                    navController.navigate(Screen.Reports.route) {
                                        popUpTo(navController.graph.startDestinationRoute ?: "dashboard") { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(14.dp)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(nodeColor.copy(alpha = 0.14f), CircleShape)
                                        .border(1.dp, nodeColor.copy(alpha = 0.35f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(nodeIcon, contentDescription = null, tint = nodeColor, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = log.sender.ifBlank { "Unknown Caller" },
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        val timeFormatted = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(log.timestamp))
                                        Text(
                                            text = timeFormatted,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = log.message.ifBlank { log.status },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.2.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                            RoundedCornerShape(16.dp)
                        ),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                "No Recent Intercepts Yet",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Rejected unknown calls, WhatsApp auto-replies, and Starred VIP breakthroughs will appear here live.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetMiniChip(
    label: String,
    isActive: Boolean,
    accentColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .background(
                if (isActive) accentColor.copy(alpha = 0.22f) else Color(0xFF1E293B),
                RoundedCornerShape(8.dp)
            )
            .border(
                1.dp,
                if (isActive) accentColor.copy(alpha = 0.65f) else Color(0xFF334155),
                RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(if (isActive) accentColor else Color(0xFF64748B), CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            fontWeight = FontWeight.Bold,
            color = if (isActive) Color.White else Color(0xFF94A3B8),
            maxLines = 1
        )
    }
}

@Composable
private fun FluidQuickToggleTile(
    title: String,
    status: String,
    isActive: Boolean,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (isActive) accentColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tileBgColor"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isActive) accentColor.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.38f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tileBorderColor"
    )

    Surface(
        modifier = modifier
            .shadow(if (isActive) 5.dp else 2.dp, RoundedCornerShape(18.dp), spotColor = Color.Black.copy(alpha = 0.08f))
            .border(1.2.dp, borderColor, RoundedCornerShape(18.dp))
            .fluidClickable(pressedScale = 0.96f, onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = bgColor
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 13.dp, vertical = 13.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            if (isActive) accentColor.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceVariant,
                            RoundedCornerShape(10.dp)
                        )
                        .border(
                            1.dp,
                            if (isActive) accentColor.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                            RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isActive) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = status,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isActive) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
            LivePulseDot(color = accentColor, isActive = isActive, size = 7.dp)
        }
    }
}

@Composable
private fun PermissionCheckRow(
    label: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = if (granted) Color(0xFF10B981).copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(
            1.dp,
            if (granted) Color(0xFF10B981).copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = if (granted) Color(0xFF10B981) else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (!granted) {
                Button(
                    onClick = onClick,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text("Grant", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF10B981).copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "READY",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF059669),
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PillarOverviewCard(
    title: String,
    badgeText: String,
    isActive: Boolean,
    subtitle: String,
    description: String,
    icon: ImageVector,
    accentColor: Color,
    actionLabel: String,
    secondaryActionLabel: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(22.dp), spotColor = Color.Black.copy(alpha = 0.07f))
            .border(
                1.2.dp,
                if (isActive) accentColor.copy(alpha = 0.50f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.38f),
                RoundedCornerShape(22.dp)
            )
            .fluidClickable { onClick() },
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .ambientTopGlow(accentColor, alpha = if (isActive) 0.14f else 0.08f)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(accentColor.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                        .border(1.dp, accentColor.copy(alpha = 0.32f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(22.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isActive) accentColor.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        1.dp,
                        if (isActive) accentColor.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LivePulseDot(color = accentColor, isActive = isActive, size = 6.dp)
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isActive) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onClick,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        actionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                if (secondaryActionLabel != null && onSecondaryClick != null) {
                    OutlinedButton(
                        onClick = onSecondaryClick,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    ) {
                        Icon(Icons.Rounded.SignalCellularAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(secondaryActionLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = modifier
            .shadow(3.dp, RoundedCornerShape(18.dp), spotColor = Color.Black.copy(alpha = 0.07f))
            .border(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.38f), RoundedCornerShape(18.dp))
            .then(if (onClick != null) Modifier.fluidClickable { onClick() } else Modifier)
            .semantics { contentDescription = "$title is $value" },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .ambientTopGlow(color, alpha = 0.12f)
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(color.copy(alpha = 0.14f), RoundedCornerShape(9.dp))
                    .border(1.dp, color.copy(alpha = 0.32f), RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(17.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
