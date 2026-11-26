package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ShieldApplication
import com.example.data.SmsLogEntity
import com.example.data.repository.SettingsRepository
import com.example.data.repository.numberReplyRulesToJson
import com.example.data.repository.parseNumberReplyRules
import com.example.ui.viewmodels.SettingsViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

@SuppressLint("BatteryLife")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val settingsRepository = (context.applicationContext as ShieldApplication).container.settingsRepository
    val viewModel: SettingsViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
        factory = SettingsViewModel.Factory(settingsRepository)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: android.net.Uri? ->
        uri?.let {
            val scope = CoroutineScope(Dispatchers.IO)
            scope.launch {
                try {
                    val inputStream = context.contentResolver.openInputStream(it)
                    val jsonString = inputStream?.bufferedReader()?.use { reader -> reader.readText() }
                    if (jsonString != null) {
                        val rootObj = JSONObject(jsonString)
                        val container = (context.applicationContext as ShieldApplication).container

                        val logsArray = rootObj.optJSONArray("logs")
                        if (logsArray != null) {
                            val smsRepo = container.smsRepository
                            for (i in 0 until logsArray.length()) {
                                val obj = logsArray.getJSONObject(i)
                                smsRepo.insertLog(
                                    SmsLogEntity(
                                        id = obj.optLong("id", 0),
                                        timestamp = obj.getLong("timestamp"),
                                        sender = obj.getString("sender"),
                                        message = obj.getString("message"),
                                        targetNumber = obj.optString("targetNumber", ""),
                                        status = obj.getString("status")
                                    )
                                )
                            }
                        }

                        val waRulesJson = rootObj.optString("whatsapp_number_replies", "")
                        if (waRulesJson.isNotBlank()) {
                            val parsedRules = parseNumberReplyRules(waRulesJson)
                            settingsRepository.updateString(
                                SettingsRepository.WHATSAPP_NUMBER_REPLIES,
                                numberReplyRulesToJson(parsedRules)
                            )
                        }

                        withContext(Dispatchers.Main) {
                            android.widget.Toast.makeText(context, "Backup successfully imported", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        android.widget.Toast.makeText(context, "Import failed: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Text(
            text = "Emergency Safety Nets",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        ListItem(
            headlineContent = { Text("Repeat Caller DND Bypass") },
            supportingContent = { Text("Allow persistent callers to ring loudly if they call 2 times within 5 minutes") },
            leadingContent = { Icon(Icons.Default.Repeat, contentDescription = null) },
            trailingContent = {
                Switch(
                    checked = uiState.overrideDnd,
                    onCheckedChange = { isChecked ->
                        viewModel.updateOverrideDnd(isChecked)
                    }
                )
            }
        )

        ListItem(
            headlineContent = { Text("#urgent WhatsApp Keyword Alarm") },
            supportingContent = { Text("Receiving 'URGENT' or '#urgent' on WhatsApp sounds a loud 15-second emergency alarm") },
            leadingContent = { Icon(Icons.Default.Warning, contentDescription = null) }
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

        Text(
            text = "Privacy & Data Management",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )

        Text(
            text = "All activity logs, preferences, and WhatsApp rules are stored locally and protected with hardware AES-256 SQLCipher encryption.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(8.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            border = androidx.compose.foundation.BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.38f)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Transparency: 100% On-Device Architecture",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "• Zero Internet Permission: Availo cannot transmit data off your device\n" +
                            "• Call Screening & Unknown Caller Reject: 100% Offline\n" +
                            "• Dual-SIM & Starred VIP DND Pinhole: 100% Offline\n" +
                            "• WhatsApp & Business Auto-Reply: Dispatched directly via Android Notification RemoteInput\n" +
                            "• Activity Logs & Rules: 100% Local (AES-256 SQLCipher + Android Keystore)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        val scope = rememberCoroutineScope()
        var privacyMessage by remember { mutableStateOf("") }
        var showExportWarning by remember { mutableStateOf(false) }

        if (privacyMessage.isNotBlank()) {
            Text(
                privacyMessage,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelSmall
            )
        }

        if (showExportWarning) {
            AlertDialog(
                onDismissRequest = { showExportWarning = false },
                title = { Text("Export Local Backup", color = MaterialTheme.colorScheme.error) },
                text = {
                    Text("Exporting creates a plain-text JSON file containing your activity logs and WhatsApp auto-reply rules. Keep this file safe.")
                },
                confirmButton = {
                    FilledTonalButton(
                        onClick = {
                            showExportWarning = false
                            scope.launch(Dispatchers.IO) {
                                val container = (context.applicationContext as ShieldApplication).container
                                val logs = container.smsRepository.getAllLogsSync()
                                val waRules = settingsRepository.getStringSync(SettingsRepository.WHATSAPP_NUMBER_REPLIES, "")

                                val rootObj = JSONObject()
                                val logsArray = JSONArray()
                                logs.forEach { log ->
                                    val obj = JSONObject()
                                    obj.put("id", log.id)
                                    obj.put("sender", log.sender)
                                    obj.put("message", log.message)
                                    obj.put("timestamp", log.timestamp)
                                    obj.put("targetNumber", log.targetNumber)
                                    obj.put("status", log.status)
                                    logsArray.put(obj)
                                }
                                rootObj.put("logs", logsArray)
                                rootObj.put("whatsapp_number_replies", waRules)

                                val jsonString = rootObj.toString(4)

                                withContext(Dispatchers.Main) {
                                    val sendIntent = Intent().apply {
                                        action = Intent.ACTION_SEND
                                        putExtra(Intent.EXTRA_TEXT, jsonString)
                                        type = "text/plain"
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Export Availo Backup"))
                                    privacyMessage = "Backup ready for export. No cloud transmission."
                                }
                            }
                        }
                    ) { Text("Export JSON") }
                },
                dismissButton = {
                    TextButton(onClick = { showExportWarning = false }) { Text("Cancel") }
                }
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(
                onClick = { showExportWarning = true },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
            ) {
                Text("Export")
            }

            FilledTonalButton(
                onClick = { importLauncher.launch("*/*") },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
            ) {
                Text("Import")
            }

            FilledTonalButton(
                onClick = {
                    scope.launch(Dispatchers.IO) {
                        val db = (context.applicationContext as ShieldApplication).container.database
                        db.clearAllTables()
                        withContext(Dispatchers.Main) {
                            privacyMessage = "All local activity logs permanently deleted."
                        }
                    }
                },
                modifier = Modifier.weight(1.3f),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
            ) {
                Text("Delete All")
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

        Text(
            text = "Open Source Community",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )

        Text(
            text = "Support the project. No ads, no telemetry, entirely open source.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = { uriHandler.openUri(com.example.config.AppConfig.getRepoUrl(context)) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Icon(Icons.Default.Code, contentDescription = "Source")
                Spacer(modifier = Modifier.width(4.dp))
                Text("GitHub")
            }

            FilledTonalButton(
                onClick = { uriHandler.openUri(com.example.config.AppConfig.getSponsorUrl(context)) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                )
            ) {
                Icon(Icons.Default.Favorite, contentDescription = "Donate")
                Spacer(modifier = Modifier.width(4.dp))
                Text("Donate")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = { uriHandler.openUri(com.example.config.AppConfig.getCoffeeUrl(context)) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Icon(Icons.Default.FavoriteBorder, contentDescription = "Coffee")
                Spacer(modifier = Modifier.width(4.dp))
                Text("Buy me a coffee", maxLines = 1)
            }

            FilledTonalButton(
                onClick = { uriHandler.openUri(com.example.config.AppConfig.getLiberapayUrl(context)) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Icon(Icons.Default.Star, contentDescription = "LiberaPay")
                Spacer(modifier = Modifier.width(4.dp))
                Text("LiberaPay", maxLines = 1)
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

        Text(
            text = "About & Legal",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { uriHandler.openUri(com.example.config.AppConfig.getPrivacyPolicyUrl(context)) }) {
                Text("Privacy")
            }
            TextButton(onClick = { uriHandler.openUri(com.example.config.AppConfig.getTermsUrl(context)) }) {
                Text("Terms")
            }
            TextButton(onClick = { uriHandler.openUri(com.example.config.AppConfig.getLicenseUrl(context)) }) {
                Text("License")
            }
        }
        Spacer(modifier = Modifier.height(30.dp))
    }
}

@Composable
fun TimePickerDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        dismissButton = {
            TextButton(onClick = onDismissRequest) { Text("Cancel") }
        },
        text = { content() }
    )
}
