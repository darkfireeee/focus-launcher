package com.focuslauncher.app

import android.app.admin.DevicePolicyManager
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focuslauncher.core.data.store.LauncherPreferences
import com.focuslauncher.core.domain.model.UiPresetId
import com.focuslauncher.core.uiengine.pack.FocusBindingsConfig
import com.focuslauncher.core.uiengine.pack.FocusPackCodec
import com.focuslauncher.core.uiengine.pack.FocusPackV1
import com.focuslauncher.core.uiengine.pack.LayoutSnapshot
import com.focuslauncher.system.blocker.EnforcementEngine
import com.focuslauncher.system.blocker.FocusAccessibilityService
import com.focuslauncher.system.blocker.FocusNotificationListener
import com.focuslauncher.system.blocker.FocusVpnService
import com.focuslauncher.system.blocker.StrictModeAdminReceiver
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SystemControlStudioScreen(
    container: FocusAppContainer,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs by container.preferencesStore.preferences.collectAsStateWithLifecycle(
        initialValue = LauncherPreferences()
    )
    val bridge = container.blockerRuntimeBridge

    var shortsSurgery by remember { mutableStateOf(bridge.isShortsSurgeryEnabled()) }
    var notifBatching by remember { mutableStateOf(bridge.isNotificationBatchingEnabled()) }
    var vpnActive by remember { mutableStateOf(FocusVpnService.isRunning || bridge.isVpnFirewallRequested()) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var showPackJsonDialog by remember { mutableStateOf(false) }
    var showEmergencyDialog by remember { mutableStateOf(false) }
    var showDigestDialog by remember { mutableStateOf(false) }

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        scope.launch {
            val blocked = container.database.appTagMappingDao().getDistractionOrHiddenAppsOnce()
                .map { it.packageName }.toSet()
            if (blocked.isEmpty()) {
                statusMessage = "Ajoutez/masquez au moins une app de distraction dans « Mes apps » avant d'activer le pare-feu VPN."
                vpnActive = false
            } else {
                bridge.startOrStopVpnService(enable = true, blockedPackages = blocked)
                vpnActive = true
                statusMessage = "Pare-feu VPN local activé sur ${blocked.size} apps de distraction."
            }
        }
    }

    val roleHomeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        statusMessage = "Paramètre lanceur par défaut mis à jour."
    }

    val presets = listOf(
        UiPresetId.PIXEL_M3E to "Pixel M3E",
        UiPresetId.SMART_LAUNCHER_6_PRO to "Smart Launcher 6 Pro",
        UiPresetId.FOCUS_NIAGARA to "Focus Niagara",
        UiPresetId.PAPER_EINK to "Paper / Calm E-Ink"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Studio UI & Contrôle Système") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            statusMessage?.let { msg ->
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(msg, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            // 1. UI Studio — 4 Morphable Presets & .focuspack.json
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("1. Studio UI — 4 Presets Morphables", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Preset Temps Libre (P4) :", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(presets) { (id, label) ->
                                FilterChip(
                                    selected = prefs.freeTimePreset == id,
                                    onClick = { scope.launch { container.preferencesStore.setFreeTimePreset(id) } },
                                    label = { Text(label) }
                                )
                            }
                        }

                        Text("Preset Deep Focus (P1) :", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(presets) { (id, label) ->
                                FilterChip(
                                    selected = prefs.deepFocusPreset == id,
                                    onClick = { scope.launch { container.preferencesStore.setDeepFocusPreset(id) } },
                                    label = { Text(label) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Bascule contextuelle auto (P0→P4)", style = MaterialTheme.typography.bodySmall)
                            Switch(
                                checked = prefs.autoContextSwitchEnabled,
                                onCheckedChange = { enabled ->
                                    scope.launch { container.preferencesStore.setAutoContextSwitch(enabled) }
                                }
                            )
                        }

                        OutlinedButton(
                            onClick = { showPackJsonDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Code, contentDescription = null)
                            Spacer(Modifier.padding(4.dp))
                            Text("Exporter / Voir .focuspack.json v1")
                        }
                    }
                }
            }

            // 2. System Control Services (Permissions & Toggles)
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("2. Applications & Services Système de Contrôle", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                        PermissionActionRow(
                            title = "Lanceur par défaut (ROLE_HOME)",
                            active = isDefaultHomeApp(context),
                            buttonLabel = "Définir",
                            onClick = {
                                val rm = context.getSystemService(RoleManager::class.java)
                                if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                                    roleHomeLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_HOME))
                                } else {
                                    runCatching { context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
                                }
                            }
                        )

                        PermissionActionRow(
                            title = "Alarmes Exactes (Vraie Alarme :alarm)",
                            active = container.alarmScheduler.canScheduleExactAlarms(),
                            buttonLabel = "Autoriser",
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                                data = Uri.parse("package:${context.packageName}")
                                            }
                                        )
                                    }
                                }
                            }
                        )

                        PermissionActionRow(
                            title = "Service d'Accessibilité (Blocage Lancement + Shorts)",
                            active = FocusAccessibilityService.instance != null,
                            buttonLabel = "Activer",
                            onClick = {
                                runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                            }
                        )

                        PermissionActionRow(
                            title = "Batching Notifications (coupe les push FCM)",
                            active = FocusNotificationListener.isConnected,
                            buttonLabel = "Activer",
                            onClick = {
                                runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                            }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Pare-feu Réseau Local VPN (:vpn)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("Coupe Internet uniquement pour les distractions (zéro serveur externe)", style = MaterialTheme.typography.bodySmall)
                            }
                            Switch(
                                checked = vpnActive,
                                onCheckedChange = { wantOn ->
                                    if (wantOn) {
                                        val prep = VpnService.prepare(context)
                                        if (prep != null) {
                                            vpnPermissionLauncher.launch(prep)
                                        } else {
                                            scope.launch {
                                                val blocked = container.database.appTagMappingDao().getDistractionOrHiddenAppsOnce()
                                                    .map { it.packageName }.toSet()
                                                if (blocked.isEmpty()) {
                                                    statusMessage = "Aucune app de distraction masquée à bloquer sur le réseau."
                                                    vpnActive = false
                                                } else {
                                                    bridge.startOrStopVpnService(enable = true, blockedPackages = blocked)
                                                    vpnActive = true
                                                    statusMessage = "Pare-feu VPN actif (${blocked.size} apps)."
                                                }
                                            }
                                        }
                                    } else {
                                        bridge.startOrStopVpnService(enable = false, blockedPackages = emptySet())
                                        vpnActive = false
                                        statusMessage = "Pare-feu VPN désactivé."
                                    }
                                }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Chirurgie Shorts / Reels / Spotlight (Mode 4)", style = MaterialTheme.typography.bodySmall)
                            Switch(
                                checked = shortsSurgery,
                                onCheckedChange = {
                                    shortsSurgery = it
                                    bridge.setShortsSurgeryEnabled(it)
                                }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Mettre les notifs de distraction en digest batché", style = MaterialTheme.typography.bodySmall)
                            Switch(
                                checked = notifBatching,
                                onCheckedChange = {
                                    notifBatching = it
                                    bridge.setNotificationBatchingEnabled(it)
                                }
                            )
                        }

                        OutlinedButton(
                            onClick = { showDigestDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Voir le digest des notifications interceptées (${FocusNotificationListener.batchedDigest.size})")
                        }
                    }
                }
            }

            // 3. Anti-Tamper Escalation (Tier 1 -> Tier 3) & Emergency Valve
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val isOwner = container.deviceOwnerController.isDeviceOwner()
                        val isAdmin = container.deviceOwnerController.isDeviceAdminActive()
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Shield, contentDescription = null)
                            Text(
                                text = when {
                                    isOwner -> "Niveau actif : Tier 3 (Device Owner OS)"
                                    isAdmin -> "Niveau actif : Tier 1+ (Admin anti-désinstallation)"
                                    else -> "Niveau actif : Tier 1 (Standard sans ADB)"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (!isAdmin) {
                            OutlinedButton(
                                onClick = {
                                    val comp = ComponentName(context, StrictModeAdminReceiver::class.java)
                                    val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                                        putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, comp)
                                        putExtra(
                                            DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                                            "Protège Focus Launcher contre la désinstallation impulsive."
                                        )
                                    }
                                    runCatching { context.startActivity(intent) }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Security, contentDescription = null)
                                Spacer(Modifier.padding(4.dp))
                                Text("Activer la protection Admin Appareil")
                            }
                        }

                        Text(
                            text = "Tier 3 Device Owner (optionnel via PC) :\nadb shell dpm set-device-owner ${context.packageName}/com.focuslauncher.system.blocker.StrictModeAdminReceiver",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            onClick = { showEmergencyDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null)
                            Spacer(Modifier.padding(4.dp))
                            Text("Valve d'urgence (Pause 5 min avec motif)")
                        }
                    }
                }
            }
        }
    }

    if (showPackJsonDialog) {
        val pack = FocusPackV1(
            freeLayout = LayoutSnapshot(presetId = prefs.freeTimePreset),
            focusLayout = LayoutSnapshot(presetId = prefs.deepFocusPreset, columns = 1, showAppIcons = false, showClockPoster = true),
            focusBindings = FocusBindingsConfig(
                autoSwitchEnabled = prefs.autoContextSwitchEnabled,
                p1DeepFocusPreset = prefs.deepFocusPreset,
                p4FreeTimePreset = prefs.freeTimePreset
            )
        )
        AlertDialog(
            onDismissRequest = { showPackJsonDialog = false },
            title = { Text("Export .focuspack.json v1") },
            text = { Text(FocusPackCodec.encode(pack), style = MaterialTheme.typography.bodySmall) },
            confirmButton = { TextButton(onClick = { showPackJsonDialog = false }) { Text("Fermer") } }
        )
    }

    if (showDigestDialog) {
        val digest = FocusNotificationListener.batchedDigest.toList()
        AlertDialog(
            onDismissRequest = { showDigestDialog = false },
            title = { Text("Digest Notifications (${digest.size})") },
            text = {
                if (digest.isEmpty()) {
                    Text("Aucune notification de distraction mise en pause pour l'instant.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        digest.take(10).forEach { item ->
                            Text("• ${item.title} : ${item.text}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    FocusNotificationListener.batchedDigest.clear()
                    showDigestDialog = false
                }) { Text("Tout effacer") }
            },
            dismissButton = { TextButton(onClick = { showDigestDialog = false }) { Text("Fermer") } }
        )
    }

    if (showEmergencyDialog) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showEmergencyDialog = false },
            title = { Text("Valve d'urgence (5 min)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Expliquez précisément pourquoi vous devez suspendre temporairement le blocage (minimum 20 caractères) :")
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Motif obligatoire (${reason.trim().length}/20)") },
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            container.controlPlane.triggerEmergencySafeAccess(reason.trim())
                            vpnActive = false
                            statusMessage = "Valve d'urgence activée pour 5 minutes."
                        }
                        showEmergencyDialog = false
                    },
                    enabled = EnforcementEngine.validateEmergencyValveReason(reason)
                ) { Text("Autoriser 5 min") }
            },
            dismissButton = { TextButton(onClick = { showEmergencyDialog = false }) { Text("Annuler") } }
        )
    }
}

@Composable
private fun PermissionActionRow(
    title: String,
    active: Boolean,
    buttonLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (active) {
                Icon(Icons.Default.CheckCircle, contentDescription = "Actif", tint = MaterialTheme.colorScheme.primary)
            }
            Text(
                text = if (active) "$title (Actif)" else title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
            )
        }
        OutlinedButton(onClick = onClick) { Text(buttonLabel) }
    }
}

private fun isDefaultHomeApp(context: Context): Boolean {
    val rm = context.getSystemService(RoleManager::class.java)
    return rm?.isRoleHeld(RoleManager.ROLE_HOME) == true
}
