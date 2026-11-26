package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ReportsScreen(viewModel: MainViewModel) {
    val mainUiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedFilter by remember { mutableStateOf("ALL") }

    val filteredLogs = remember(mainUiState.recentLogs, selectedFilter) {
        when (selectedFilter) {
            "CALLS" -> mainUiState.recentLogs.filter { it.status.contains("SPAM", true) || it.status.contains("BLOCKED", true) || it.status.contains("DEFLECTED", true) || it.status.contains("CALL", true) }
            "REPLIES" -> mainUiState.recentLogs.filter { it.status.contains("REPLY", true) || it.status.contains("WHATSAPP", true) }
            "VIP" -> mainUiState.recentLogs.filter { it.status.contains("BYPASS", true) || it.status.contains("VIP", true) }
            else -> mainUiState.recentLogs
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(top = 16.dp, start = 20.dp, end = 20.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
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
                            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Activity Reports & Logs",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Real-time ledger of intercepted calls & WhatsApp auto-replies.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 2. Summary Counters
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val droppedCount = mainUiState.recentLogs.count {
                    it.status.contains("SPAM", true) ||
                            it.status.contains("DEFLECTED", true) ||
                            it.status.contains("REJECTED", true) ||
                            it.status.contains("BLOCKED", true)
                }
                val repliesCount = mainUiState.recentLogs.count {
                    it.status.contains("REPLY", true) || it.status.contains("WHATSAPP", true)
                }
                val vipCount = mainUiState.recentLogs.count {
                    it.status.contains("BYPASS", true) || it.status.contains("VIP", true) || it.status.contains("EMERGENCY", true)
                }

                StatCard(
                    title = "Calls Dropped",
                    value = droppedCount.toString(),
                    icon = Icons.Rounded.PhoneDisabled,
                    color = Color(0xFFE11D48),
                    modifier = Modifier.weight(1f),
                    onClick = { selectedFilter = "CALLS" }
                )
                StatCard(
                    title = "Replies Sent",
                    value = repliesCount.toString(),
                    icon = Icons.Rounded.Quickreply,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedFilter = "REPLIES" }
                )
                StatCard(
                    title = "VIP Bypasses",
                    value = vipCount.toString(),
                    icon = Icons.Rounded.Star,
                    color = Color(0xFFD97706),
                    modifier = Modifier.weight(1f),
                    onClick = { selectedFilter = "VIP" }
                )
            }
        }

        // 3. Filter Chips (Horizontally Scrollable Rectangular Pills)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(androidx.compose.foundation.rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "ALL" to "All Events",
                    "CALLS" to "Calls Screened",
                    "REPLIES" to "Auto-Replies",
                    "VIP" to "VIP Bypasses"
                ).forEach { (key, label) ->
                    val isSelected = selectedFilter == key
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedFilter = key },
                        shape = RoundedCornerShape(12.dp),
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    )
                }
            }
        }

        // 4. Log Items List
        if (filteredLogs.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Inbox, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(36.dp))
                        Text("No logs found for this filter", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Calls deflected or WhatsApp replies will appear here.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            items(filteredLogs) { log ->
                val isCallDrop = log.status.contains("SPAM", true) || log.status.contains("BLOCKED", true) || log.status.contains("DEFLECTED", true)
                val isVip = log.status.contains("BYPASS", true) || log.status.contains("VIP", true)

                val nodeColor = if (isCallDrop) Color(0xFFE11D48) else if (isVip) Color(0xFFD97706) else MaterialTheme.colorScheme.primary
                val nodeIcon = if (isCallDrop) Icons.Rounded.Block else if (isVip) Icons.Rounded.Star else Icons.Rounded.Quickreply

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(2.dp, RoundedCornerShape(16.dp), spotColor = Color.Black.copy(alpha = 0.05f))
                        .border(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(nodeColor.copy(alpha = 0.14f), CircleShape)
                                .border(1.dp, nodeColor.copy(alpha = 0.35f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(nodeIcon, contentDescription = null, tint = nodeColor, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = log.sender.ifBlank { "Unknown Caller / Contact" },
                                    style = MaterialTheme.typography.titleSmall,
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
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = log.message.ifBlank { log.status },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
