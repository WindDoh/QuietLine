package com.quietline.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PhoneDisabled
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quietline.app.data.CallAction
import com.quietline.app.data.CallLogEntry
import com.quietline.app.data.QuietLineSettings
import com.quietline.app.data.VerificationStatus
import com.quietline.app.domain.CallLogAnalytics
import com.quietline.app.domain.RepeatOffender
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PermissionStatus(
    val hasCallScreeningRole: Boolean,
    val hasReadContacts: Boolean,
    val hasReadPhoneState: Boolean,
    val hasReadCallLog: Boolean,
    val hasBatteryUnrestricted: Boolean
) {
    val allCoreGranted: Boolean
        get() = hasCallScreeningRole && hasReadContacts && hasReadPhoneState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuietLineApp(
    settings: QuietLineSettings,
    permissions: PermissionStatus,
    allowlist: Set<String>,
    blocklist: Set<String>,
    logs: List<CallLogEntry>,
    onUpdateSettings: (QuietLineSettings) -> Unit,
    onRequestCallScreeningRole: () -> Unit,
    onRequestPermissions: () -> Unit,
    onRequestBatteryUnrestricted: () -> Unit,
    onAddAllowlist: (String) -> Unit,
    onRemoveAllowlist: (String) -> Unit,
    onAddBlocklist: (String) -> Unit,
    onRemoveBlocklist: (String) -> Unit,
    onLookupNumber: (String) -> Unit,
    onClearLogs: () -> Unit,
    onRefreshState: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("QuietLine", fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    if (selectedTab == 2 && logs.isNotEmpty()) {
                        TextButton(onClick = onClearLogs) {
                            Text("Clear")
                        }
                    } else if (selectedTab == 0) {
                        TextButton(onClick = onRefreshState) {
                            Text("Refresh")
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Shield, contentDescription = "Status") },
                    label = { Text("Status") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Tune, contentDescription = "Rules") },
                    label = { Text("Rules") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.History, contentDescription = "Log") },
                    label = { Text("Log") }
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (selectedTab) {
                0 -> StatusTab(
                    settings = settings,
                    permissions = permissions,
                    logs = logs,
                    onToggleProtection = { enabled ->
                        onUpdateSettings(settings.copy(protectionEnabled = enabled))
                    },
                    onStartTemporaryAllow = { minutes ->
                        val until = System.currentTimeMillis() + minutes * 60_000L
                        onUpdateSettings(settings.copy(temporaryAllowUntilMs = until))
                    },
                    onCancelTemporaryAllow = {
                        onUpdateSettings(settings.copy(temporaryAllowUntilMs = 0L))
                    },
                    onRequestCallScreeningRole = onRequestCallScreeningRole,
                    onRequestPermissions = onRequestPermissions,
                    onRequestBatteryUnrestricted = onRequestBatteryUnrestricted
                )

                1 -> RulesTab(
                    settings = settings,
                    allowlist = allowlist,
                    blocklist = blocklist,
                    onUpdateSettings = onUpdateSettings,
                    onAddAllowlist = onAddAllowlist,
                    onRemoveAllowlist = onRemoveAllowlist,
                    onAddBlocklist = onAddBlocklist,
                    onRemoveBlocklist = onRemoveBlocklist
                )

                2 -> LogTab(
                    logs = logs,
                    onAllowNumber = onAddAllowlist,
                    onBlockNumber = onAddBlocklist,
                    onLookupNumber = onLookupNumber
                )
            }
        }
    }
}

@Composable
private fun StatusTab(
    settings: QuietLineSettings,
    permissions: PermissionStatus,
    logs: List<CallLogEntry>,
    onToggleProtection: (Boolean) -> Unit,
    onStartTemporaryAllow: (Int) -> Unit,
    onCancelTemporaryAllow: () -> Unit,
    onRequestCallScreeningRole: () -> Unit,
    onRequestPermissions: () -> Unit,
    onRequestBatteryUnrestricted: () -> Unit
) {
    val nowMs = System.currentTimeMillis()
    val tempAllowActive = settings.temporaryAllowUntilMs > nowMs
    val active = settings.protectionEnabled && permissions.allCoreGranted
    val blockedCount = logs.count { it.action == CallAction.REJECTED }
    val repeatAllowedCount = logs.count { it.action == CallAction.ALLOWED_REPEAT }
    val timeFormatter = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(Modifier.height(4.dp)) }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (active) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                active && tempAllowActive -> "Temporary Allow Active"
                                active -> "Protection Active"
                                !settings.protectionEnabled -> "Protection Paused"
                                else -> "Setup Required"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (active) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (tempAllowActive) {
                                "Allowing unknown calls until ${timeFormatter.format(Date(settings.temporaryAllowUntilMs))}"
                            } else {
                                "Silently declines unknown & hidden calls without answering"
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Switch(
                        checked = settings.protectionEnabled,
                        onCheckedChange = onToggleProtection
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Expecting a Call?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    if (tempAllowActive) {
                        val minutesLeft = ((settings.temporaryAllowUntilMs - nowMs) / 60_000L).coerceAtLeast(1)
                        Text(
                            text = "Unknown callers can ring through for about $minutesLeft more min (until ${timeFormatter.format(Date(settings.temporaryAllowUntilMs))}). Blocklist numbers stay blocked.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = onCancelTemporaryAllow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Resume Blocking Now")
                        }
                    } else {
                        Text(
                            text = "Temporarily allow unknown numbers to ring through, then resume automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onStartTemporaryAllow(15) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("15m")
                            }
                            OutlinedButton(
                                onClick = { onStartTemporaryAllow(30) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("30m")
                            }
                            OutlinedButton(
                                onClick = { onStartTemporaryAllow(60) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("1h")
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    modifier = Modifier.weight(1f),
                    label = "Total Declined",
                    value = blockedCount.toString()
                )
                StatCard(
                    modifier = Modifier.weight(1f),
                    label = "Repeat Allowed",
                    value = repeatAllowedCount.toString()
                )
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Setup Checklist",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(10.dp))
                    PermissionRow("Call Screening Role", permissions.hasCallScreeningRole)
                    PermissionRow("Read Contacts", permissions.hasReadContacts)
                    PermissionRow("Phone State", permissions.hasReadPhoneState)
                    PermissionRow("Call Log (helps read caller ID)", permissions.hasReadCallLog)
                    PermissionRow("Unrestricted Battery (prevents Samsung sleep)", permissions.hasBatteryUnrestricted)

                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!permissions.hasCallScreeningRole) {
                            Button(
                                onClick = onRequestCallScreeningRole,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Enable Screening")
                            }
                        }
                        if (!permissions.hasReadContacts ||
                            !permissions.hasReadPhoneState ||
                            !permissions.hasReadCallLog
                        ) {
                            OutlinedButton(
                                onClick = onRequestPermissions,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Grant Permissions")
                            }
                        }
                    }
                    if (!permissions.hasBatteryUnrestricted) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onRequestBatteryUnrestricted,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Allow Unrestricted Battery")
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "How QuietLine Works",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "When an unknown or private number calls, QuietLine silently declines it before your phone rings. Because it never answers the call, it will not interrupt active calls or VoIP meetings like Teams or Zoom.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Note: Declined calls may still be routed to your carrier's voicemail. You can always view declined calls and tap Always Allow in the Log tab.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun StatCard(modifier: Modifier, label: String, value: String) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PermissionRow(label: String, granted: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.Warning,
            contentDescription = null,
            tint = if (granted) Color(0xFF0F766E) else Color(0xFFD97706),
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = if (granted) "Ready" else "Needed",
            style = MaterialTheme.typography.labelMedium,
            color = if (granted) Color(0xFF0F766E) else Color(0xFFD97706)
        )
    }
}

@Composable
private fun RulesTab(
    settings: QuietLineSettings,
    allowlist: Set<String>,
    blocklist: Set<String>,
    onUpdateSettings: (QuietLineSettings) -> Unit,
    onAddAllowlist: (String) -> Unit,
    onRemoveAllowlist: (String) -> Unit,
    onAddBlocklist: (String) -> Unit,
    onRemoveBlocklist: (String) -> Unit
) {
    var allowInput by remember { mutableStateOf("") }
    var blockInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(Modifier.height(4.dp)) }

        item {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Screening Rules",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(8.dp))
                    ToggleRow(
                        title = "Block numbers not in Contacts",
                        subtitle = "Allows anyone saved in your phone contacts.",
                        checked = settings.blockNonContacts,
                        onCheckedChange = { onUpdateSettings(settings.copy(blockNonContacts = it)) }
                    )
                    ToggleRow(
                        title = "Block private / hidden numbers",
                        subtitle = "Declines restricted, unknown, and blank caller IDs.",
                        checked = settings.blockPrivateOrHidden,
                        onCheckedChange = { onUpdateSettings(settings.copy(blockPrivateOrHidden = it)) }
                    )
                    ToggleRow(
                        title = "Repeated caller bypass",
                        subtitle = "Allows a 2nd call within ${settings.repeatedCallerWindowMinutes} min for emergencies.",
                        checked = settings.repeatedCallerBypass,
                        onCheckedChange = { onUpdateSettings(settings.copy(repeatedCallerBypass = it)) }
                    )
                    ToggleRow(
                        title = "Hide declined calls from Call Log",
                        subtitle = "Keeps declined unknown callers out of your Phone app history.",
                        checked = settings.skipCallLogOnReject,
                        onCheckedChange = { onUpdateSettings(settings.copy(skipCallLogOnReject = it)) }
                    )
                }
            }
        }

        item {
            NumberListCard(
                title = "Allowlist (Always Allow)",
                placeholder = "+15551234567",
                input = allowInput,
                onInputChange = { allowInput = it },
                numbers = allowlist.sorted(),
                onAdd = {
                    if (allowInput.isNotBlank()) {
                        onAddAllowlist(allowInput)
                        allowInput = ""
                    }
                },
                onRemove = onRemoveAllowlist
            )
        }

        item {
            NumberListCard(
                title = "Blocklist (Always Block)",
                placeholder = "+15559876543",
                input = blockInput,
                onInputChange = { blockInput = it },
                numbers = blocklist.sorted(),
                onAdd = {
                    if (blockInput.isNotBlank()) {
                        onAddBlocklist(blockInput)
                        blockInput = ""
                    }
                },
                onRemove = onRemoveBlocklist
            )
        }

        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun NumberListCard(
    title: String,
    placeholder: String,
    input: String,
    onInputChange: (String) -> Unit,
    numbers: List<String>,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = input,
                    onValueChange = onInputChange,
                    placeholder = { Text(placeholder) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Button(onClick = onAdd) {
                    Icon(Icons.Default.Add, contentDescription = "Add")
                }
            }
            if (numbers.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                numbers.forEach { num ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(num, style = MaterialTheme.typography.bodyMedium)
                        IconButton(onClick = { onRemove(num) }) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Remove $num",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LogTab(
    logs: List<CallLogEntry>,
    onAllowNumber: (String) -> Unit,
    onBlockNumber: (String) -> Unit,
    onLookupNumber: (String) -> Unit
) {
    val formatter = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }
    var searchQuery by remember { mutableStateOf("") }
    var showRepeatOffenders by remember { mutableStateOf(false) }

    val filteredLogs = remember(logs, searchQuery) {
        CallLogAnalytics.filterLogs(logs, searchQuery)
    }
    val repeatOffenders = remember(filteredLogs) {
        CallLogAnalytics.groupRepeatOffenders(filteredLogs)
    }

    if (logs.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.PhoneDisabled,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "No screened calls yet",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Unknown callers declined by QuietLine will appear here with STIR/SHAKEN verification status.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search number, spoofed, verified...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !showRepeatOffenders,
                onClick = { showRepeatOffenders = false },
                label = { Text("Recent (${filteredLogs.size})") }
            )
            FilterChip(
                selected = showRepeatOffenders,
                onClick = { showRepeatOffenders = true },
                label = { Text("Repeat Offenders (${repeatOffenders.size})") }
            )
        }
        Spacer(Modifier.height(8.dp))

        if (!showRepeatOffenders) {
            if (filteredLogs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No calls match \"$searchQuery\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredLogs, key = { it.id }) { entry ->
                        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = entry.displayNumber,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    ActionBadge(entry.action)
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    VerificationBadge(entry.verificationStatus)
                                    Text(
                                        text = "${entry.reason.label} • ${formatter.format(Date(entry.timestampMs))}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (entry.detail.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = entry.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (entry.rawNumber.isNotBlank() && entry.action != CallAction.ALLOWED_REPEAT) {
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Button(
                                            onClick = { onAllowNumber(entry.rawNumber) },
                                            colors = ButtonDefaults.outlinedButtonColors()
                                        ) {
                                            Text("Allow")
                                        }
                                        TextButton(onClick = { onBlockNumber(entry.rawNumber) }) {
                                            Text("Block")
                                        }
                                        TextButton(onClick = { onLookupNumber(entry.rawNumber) }) {
                                            Text("Look Up")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(8.dp)) }
                }
            }
        } else {
            if (repeatOffenders.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No repeat offenders yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(repeatOffenders, key = { it.key }) { offender ->
                        RepeatOffenderCard(
                            offender = offender,
                            formattedTime = formatter.format(Date(offender.lastTimestampMs)),
                            onAllowNumber = onAllowNumber,
                            onBlockNumber = onBlockNumber,
                            onLookupNumber = onLookupNumber
                        )
                    }
                    item { Spacer(Modifier.height(8.dp)) }
                }
            }
        }
    }
}

@Composable
private fun RepeatOffenderCard(
    offender: RepeatOffender,
    formattedTime: String,
    onAllowNumber: (String) -> Unit,
    onBlockNumber: (String) -> Unit,
    onLookupNumber: (String) -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = offender.displayNumber,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFFEE2E2)
                ) {
                    Text(
                        text = "${offender.count}x declined",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFB91C1C),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VerificationBadge(offender.lastVerification)
                Text(
                    text = "Last: $formattedTime",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (offender.rawNumber.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Button(
                        onClick = { onAllowNumber(offender.rawNumber) },
                        colors = ButtonDefaults.outlinedButtonColors()
                    ) {
                        Text("Allow")
                    }
                    TextButton(onClick = { onBlockNumber(offender.rawNumber) }) {
                        Text("Block")
                    }
                    TextButton(onClick = { onLookupNumber(offender.rawNumber) }) {
                        Text("Look Up")
                    }
                }
            }
        }
    }
}

@Composable
private fun VerificationBadge(status: VerificationStatus) {
    val (bgColor, textColor) = when (status) {
        VerificationStatus.VERIFIED -> Color(0xFFCCFBF1) to Color(0xFF0F766E)
        VerificationStatus.FAILED -> Color(0xFFFECACA) to Color(0xFF991B1B)
        VerificationStatus.NOT_VERIFIED -> Color(0xFFE2E8F0) to Color(0xFF475569)
    }
    Surface(
        shape = CircleShape,
        color = bgColor
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun ActionBadge(action: CallAction) {
    val bgColor = when (action) {
        CallAction.ALLOWED_REPEAT, CallAction.ALLOWED -> Color(0xFFDBEAFE)
        CallAction.REJECTED -> Color(0xFFFEE2E2)
    }
    val textColor = when (action) {
        CallAction.ALLOWED_REPEAT, CallAction.ALLOWED -> Color(0xFF1D4ED8)
        CallAction.REJECTED -> Color(0xFFB91C1C)
    }
    Surface(
        shape = CircleShape,
        color = bgColor
    ) {
        Text(
            text = action.label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .background(bgColor)
                .padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
