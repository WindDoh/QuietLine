package com.quietline.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import com.quietline.app.data.CallLogEntry
import com.quietline.app.data.QuietLineSettings
import com.quietline.app.data.QuietLineStore
import com.quietline.app.service.NotificationHelper
import com.quietline.app.ui.PermissionStatus
import com.quietline.app.ui.QuietLineApp
import com.quietline.app.ui.theme.QuietLineTheme

class MainActivity : ComponentActivity() {

    private lateinit var store: QuietLineStore

    private val settingsState = mutableStateOf(QuietLineSettings())
    private val permissionsState = mutableStateOf(
        PermissionStatus(
            hasCallScreeningRole = false,
            hasReadContacts = false,
            hasAnswerCalls = false,
            hasReadPhoneState = false,
            hasReadCallLog = false,
            hasNotifications = false,
            hasBatteryUnrestricted = false
        )
    )
    private val allowlistState = mutableStateOf<Set<String>>(emptySet())
    private val blocklistState = mutableStateOf<Set<String>>(emptySet())
    private val logsState = mutableStateOf<List<CallLogEntry>>(emptyList())

    private val roleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        refreshState()
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshState()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = QuietLineStore(applicationContext)
        NotificationHelper.ensureChannel(applicationContext)
        refreshState()

        setContent {
            QuietLineTheme {
                QuietLineApp(
                    settings = settingsState.value,
                    permissions = permissionsState.value,
                    allowlist = allowlistState.value,
                    blocklist = blocklistState.value,
                    logs = logsState.value,
                    onUpdateSettings = { updated ->
                        store.saveSettings(updated)
                        settingsState.value = updated
                    },
                    onRequestCallScreeningRole = { requestCallScreeningRole() },
                    onRequestPermissions = { requestMissingPermissions() },
                    onRequestBatteryUnrestricted = { requestBatteryUnrestricted() },
                    onAddAllowlist = { raw ->
                        if (store.addToAllowlist(raw)) {
                            allowlistState.value = store.loadAllowlist()
                        }
                    },
                    onRemoveAllowlist = { num ->
                        store.removeFromAllowlist(num)
                        allowlistState.value = store.loadAllowlist()
                    },
                    onAddBlocklist = { raw ->
                        if (store.addToBlocklist(raw)) {
                            blocklistState.value = store.loadBlocklist()
                        }
                    },
                    onRemoveBlocklist = { num ->
                        store.removeFromBlocklist(num)
                        blocklistState.value = store.loadBlocklist()
                    },
                    onClearLogs = {
                        store.clearLogs()
                        logsState.value = emptyList()
                    },
                    onRefreshState = { refreshState() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshState()
    }

    private fun refreshState() {
        settingsState.value = store.loadSettings()
        allowlistState.value = store.loadAllowlist()
        blocklistState.value = store.loadBlocklist()
        logsState.value = store.loadLogs()

        val roleManager = getSystemService(RoleManager::class.java)
        val hasScreeningRole = roleManager?.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) == true

        val hasNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            isGranted(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            true
        }

        val powerManager = getSystemService(PowerManager::class.java)
        val hasBatteryUnrestricted = powerManager?.isIgnoringBatteryOptimizations(packageName) == true

        permissionsState.value = PermissionStatus(
            hasCallScreeningRole = hasScreeningRole,
            hasReadContacts = isGranted(Manifest.permission.READ_CONTACTS),
            hasAnswerCalls = isGranted(Manifest.permission.ANSWER_PHONE_CALLS),
            hasReadPhoneState = isGranted(Manifest.permission.READ_PHONE_STATE),
            hasReadCallLog = isGranted(Manifest.permission.READ_CALL_LOG),
            hasNotifications = hasNotif,
            hasBatteryUnrestricted = hasBatteryUnrestricted
        )
    }

    private fun isGranted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

    private fun requestCallScreeningRole() {
        val roleManager = getSystemService(RoleManager::class.java) ?: return
        if (roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) &&
            !roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
        ) {
            val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
            roleLauncher.launch(intent)
        }
    }

    private fun requestMissingPermissions() {
        val requested = mutableListOf(
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.ANSWER_PHONE_CALLS,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_CALL_LOG
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requested.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        val missing = requested.filterNot { isGranted(it) }
        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    @SuppressLint("BatteryLife")
    private fun requestBatteryUnrestricted() {
        val powerManager = getSystemService(PowerManager::class.java) ?: return
        if (powerManager.isIgnoringBatteryOptimizations(packageName)) return

        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:$packageName")
        }
        runCatching { startActivity(intent) }.onFailure {
            runCatching {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        }
    }
}
