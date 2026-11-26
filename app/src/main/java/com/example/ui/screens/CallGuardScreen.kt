package com.example.ui.screens

import android.Manifest
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.MainViewModel
import com.example.network.RadioInfoLauncher
import com.example.ui.theme.ambientTopGlow
import com.example.ui.viewmodels.SettingsViewModel
import kotlinx.coroutines.launch

@Composable
fun CallGuardScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory(
            (context.applicationContext as com.example.ShieldApplication).container.settingsRepository
        )
    )
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = com.example.LocalSnackbarHostState.current
    val scope = rememberCoroutineScope()

    val ghostModePermissionsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val contactsGranted = permissions[Manifest.permission.READ_CONTACTS] == true
        val phoneGranted = permissions[Manifest.permission.ANSWER_PHONE_CALLS] == true
        if (contactsGranted && phoneGranted) {
            settingsViewModel.updateGhostMode(true)
            scope.launch { snackbarHostState.showSnackbar("Auto Call Reject Active") }
        } else {
            settingsViewModel.updateGhostMode(false)
            scope.launch { snackbarHostState.showSnackbar("Contacts & Phone permissions needed to screen calls") }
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
                    .border(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.38f), RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.padding(20.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.PhoneDisabled,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Call & Network Shield",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Auto reject unsaved callers & activate Airplane Mode internet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 2. Auto Call Reject Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(4.dp, RoundedCornerShape(24.dp), spotColor = Color.Black.copy(alpha = 0.05f))
                    .border(
                        1.2.dp,
                        if (settingsState.ghostMode) MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.38f),
                        RoundedCornerShape(24.dp)
                    ),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .then(
                            if (settingsState.ghostMode)
                                Modifier.ambientTopGlow(MaterialTheme.colorScheme.error, alpha = 0.14f)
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
                                .size(42.dp)
                                .background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Block, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(22.dp))
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "Auto Call Reject",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                com.example.ui.theme.LivePulseDot(
                                    color = MaterialTheme.colorScheme.error,
                                    isActive = settingsState.ghostMode
                                )
                            }
                            Text(
                                if (settingsState.ghostMode) "Active • Dropping unsaved calls" else "Off • Normal ringing",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (settingsState.ghostMode) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settingsState.ghostMode,
                            onCheckedChange = { isChecked ->
                                if (isChecked) {
                                    ghostModePermissionsLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.READ_CONTACTS,
                                            Manifest.permission.ANSWER_PHONE_CALLS
                                        )
                                    )
                                } else {
                                    val repo = (context.applicationContext as com.example.ShieldApplication).container.settingsRepository
                                    val startMs = repo.getLongSync(com.example.data.repository.SettingsRepository.FOCUS_SESSION_START_TIME, 0L)
                                    settingsViewModel.updateGhostMode(false)
                                    settingsViewModel.setGhostModeAutoOffMinutes(0)
                                    com.example.shield.FocusRecapHelper.postRecapIfNeeded(context, startMs, "Call Guard Ended")
                                }
                            }
                        )
                    }

                    Text(
                        "Automatically disconnects calls from unsaved numbers and telemarketers before your phone rings. Only your saved contacts and VIPs can reach you.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp
                    )

                    if (settingsState.ghostMode) {
                        val now = System.currentTimeMillis()
                        val remainingMins = if (settingsState.ghostModeAutoOffUntil > now) {
                            ((settingsState.ghostModeAutoOffUntil - now) / 60000L).toInt().coerceAtLeast(1)
                        } else 0

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                    color = MaterialTheme.colorScheme.primary,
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
                                            settingsViewModel.setGhostModeAutoOffMinutes(mins)
                                            val msg = if (mins == 0) "Call Reject set to stay on until turned off" else "Call Reject will auto-turn off in $label"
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

                        OutlinedButton(
                            onClick = {
                                settingsViewModel.pauseGhostMode(60 * 60 * 1000L)
                                scope.launch { snackbarHostState.showSnackbar("Call rejection paused for 1 hour") }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pause 1 Hour (Deliveries / Rides)")
                        }
                    }
                }
            }
        }

        // 3. Internet-Only (Switched Off) Mode / Radio Power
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
                                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.SignalCellularAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Internet-Only (Switched Off) Mode",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Mobile Data ON • Callers hear 'Switched Off'",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Text(
                        "Play online games, stream, or study with high-speed 4G/5G internet while all incoming cellular calls are blocked with a 'Switched Off / Not Reachable' announcement.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("3 Easy Steps:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "1. Turn ON Airplane Mode in device settings.\n" +
                                "2. Tap 'Launch Radio Info' below.\n" +
                                "3. Toggle 'Mobile Radio Power' to ON.\n" +
                                "✨ Enjoy full internet with zero phone calls!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 18.sp
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val ok = RadioInfoLauncher.launchRadioInfo(context)
                                if (!ok) {
                                    RadioInfoLauncher.launchDialerWithCode(context)
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.FlashOn, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Launch Radio Info")
                        }

                        OutlinedButton(
                            onClick = {
                                RadioInfoLauncher.launchDialerWithCode(context)
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("*#*#4636#*#*", fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Widgets,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Available as 1-tap Home Screen Widget & Quick Tile",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
