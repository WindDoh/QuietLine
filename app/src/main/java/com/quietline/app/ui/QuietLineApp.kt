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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PhoneDisabled
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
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
import com.quietline.app.data.BlockingMode
import com.quietline.app.data.CallAction
import com.quietline.app.data.CallLogEntry
import com.quietline.app.data.QuietLineSettings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PermissionStatus(
    val hasCallScreeningRole: Boolean,
    val hasReadContacts: Boolean,
    val hasAnswerCalls: Boolean,
    val hasReadPhoneState: Boolean,
    val hasReadCallLog: Boolean,
    val hasNotifications: Boolean,
    val hasBatteryUnrestricted: Boolean
) {
    val allCoreGranted: Boolean
        get() = hasCallScreeningRole && hasReadContacts && hasAnswerCalls && hasReadPhoneState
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
                    onAllowNumber = onAddAllowlist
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
    onRequestCallScreeningRole: () -> Unit,
    onRequestPermissions: () -> Unit,
    onRequestBatteryUnrestricted: () -> Unit
) {
    val active = settings.protectionEnabled && permissions.allCoreGranted
    val blockedCount = logs.count {
        it.action == CallAction.ANSWERED_AND_HUNG_UP ||
            it.action == CallAction.REJECTED ||
            it.action == CallAction.FALLBACK_REJECTED
    }
    val stoppedVmCount = logs.count { it.action == CallAction.ANSWERED_AND_HUNG_UP }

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
                            text = if (settings.blockingMode == BlockingMode.ANSWER_AND_HANG_UP) {
                                "Mode: Answer & Hang Up (stops voicemail)"
                            } else {
                                "Mode: Reject Only (may go to voicemail)"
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    modifier = Modifier.weight(1f),
                    label = "Total Blocked",
                    value = blockedCount.toString()
                )
                StatCard(
                    modifier = Modifier.weight(1f),
                    label = "Voicemail Stopped",
                    value = stoppedVmCount.toString()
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
                    PermissionRow("Answer & End Calls (stops voicemail)", permissions.hasAnswerCalls)
                    PermissionRow("Phone State", permissions.hasReadPhoneState)
                    PermissionRow("Call Log (helps read caller ID)", permissions.hasReadCallLog)
                    PermissionRow("Notifications", permissions.hasNotifications)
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
                            !permissions.hasAnswerCalls ||
                            !permissions.hasReadPhoneState ||
                            !permissions.hasReadCallLog ||
                            !permissions.hasNotifications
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
                        text = "How Voicemail Blocking Works",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Android's standard Reject action sends a busy signal, which most carriers forward straight to voicemail. In Answer & Hang Up mode, QuietLine silences the ringer, briefly answers, and immediately hangs up so the carrier ends the call instead of sending it to voicemail.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Note: Some OEM skins restrict background call answering unless the app is also set as default dialer. If that happens, QuietLine falls back cleanly and logs the exact result in the Log tab.",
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
                        text = "Blocking Mode",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(8.dp))
                    BlockingMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onUpdateSettings(settings.copy(blockingMode = mode)) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            RadioButton(
                                selected = settings.blockingMode == mode,
                                onClick = { onUpdateSettings(settings.copy(blockingMode = mode)) }
                            )
                            Spacer(Modifier.width(4.dp))
                            Column {
                                Text(mode.displayName, fontWeight = FontWeight.Medium)
                                Text(
                                    mode.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (settings.blockingMode == BlockingMode.ANSWER_AND_HANG_UP) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        Text(
                            text = "Hang-up delay: ${settings.hangupDelayMs} ms",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Slightly longer delay (450 ms default) helps Verizon VoLTE/5G register the call as answered before disconnecting.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = settings.hangupDelayMs.toFloat(),
                            onValueChange = {
                                onUpdateSettings(settings.copy(hangupDelayMs = it.toInt()))
                            },
                            valueRange = 150f..800f,
                            steps = 12
                        )
                    }
                }
            }
        }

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
                        subtitle = "Blocks restricted, unknown, and blank caller IDs.",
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
                        title = "Notify when a call is blocked",
                        subtitle = "Shows a quiet notification with the action taken.",
                        checked = settings.notifyOnBlock,
                        onCheckedChange = { onUpdateSettings(settings.copy(notifyOnBlock = it)) }
                    )
                    if (settings.blockingMode == BlockingMode.REJECT_ONLY) {
                        ToggleRow(
                            title = "Hide blocked calls from Call Log",
                            subtitle = "Applies to Reject Only mode.",
                            checked = settings.skipCallLogOnReject,
                            onCheckedChange = { onUpdateSettings(settings.copy(skipCallLogOnReject = it)) }
                        )
                    }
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
    onAllowNumber: (String) -> Unit
) {
    val formatter = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }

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
                    text = "Unknown callers blocked by QuietLine will appear here with the exact action taken.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { Spacer(Modifier.height(4.dp)) }
        items(logs, key = { it.id }) { entry ->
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
                            fontWeight = FontWeight.SemiBold
                        )
                        ActionBadge(entry.action)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${entry.reason.label} • ${formatter.format(Date(entry.timestampMs))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (entry.detail.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = entry.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (entry.rawNumber.isNotBlank() && entry.action != CallAction.ALLOWED_REPEAT) {
                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = { onAllowNumber(entry.rawNumber) },
                            colors = ButtonDefaults.outlinedButtonColors()
                        ) {
                            Text("Always Allow")
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun ActionBadge(action: CallAction) {
    val bgColor = when (action) {
        CallAction.ANSWERED_AND_HUNG_UP -> Color(0xFFCCFBF1)
        CallAction.ALLOWED_REPEAT, CallAction.ALLOWED -> Color(0xFFDBEAFE)
        CallAction.FALLBACK_REJECTED -> Color(0xFFFEF3C7)
        else -> Color(0xFFFEE2E2)
    }
    val textColor = when (action) {
        CallAction.ANSWERED_AND_HUNG_UP -> Color(0xFF0F766E)
        CallAction.ALLOWED_REPEAT, CallAction.ALLOWED -> Color(0xFF1D4ED8)
        CallAction.FALLBACK_REJECTED -> Color(0xFFB45309)
        else -> Color(0xFFB91C1C)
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
