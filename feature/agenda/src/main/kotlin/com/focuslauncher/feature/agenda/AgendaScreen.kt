package com.focuslauncher.feature.agenda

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focuslauncher.core.data.db.entity.TimeBlockEntity
import com.focuslauncher.core.domain.model.TimezonePolicy
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgendaScreen(
    viewModel: AgendaViewModel,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AgendaContent(
        state = state,
        onNavigateBack = onNavigateBack,
        onAnnounceBriefing = viewModel::announceMorningBriefing,
        onTriggerTestAlarm = viewModel::triggerTestHardAlarmIn5Seconds,
        onMarkCompleted = viewModel::markBlockCompleted,
        onDeleteBlock = viewModel::deleteBlock,
        onCreateBlock = { goal, task, h, m, dur, tz, alarm ->
            viewModel.createPlannedBlockWithAlarm(goal, task, h, m, dur, tz, alarm)
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgendaContent(
    state: AgendaUiState,
    onNavigateBack: () -> Unit = {},
    onAnnounceBriefing: () -> Unit = {},
    onTriggerTestAlarm: () -> Unit = {},
    onMarkCompleted: (TimeBlockEntity) -> Unit = {},
    onDeleteBlock: (TimeBlockEntity) -> Unit = {},
    onCreateBlock: (String, String, Int, Int, Int, TimezonePolicy, Boolean) -> Unit = { _, _, _, _, _, _, _ -> }
) {
    var showCreateDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Agenda Annoncé & Alarmes") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showCreateDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Planifier un créneau")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Planning du ${state.selectedDateIso}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${state.todayBlocks.size} créneaux · ${state.totalPlannedDeepWorkMinutes} min de concentration planifiées",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = onAnnounceBriefing,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.RecordVoiceOver, contentDescription = null)
                                Spacer(Modifier.padding(3.dp))
                                Text("Briefing vocal")
                            }
                            OutlinedButton(
                                onClick = onTriggerTestAlarm,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Alarm, contentDescription = null)
                                Spacer(Modifier.padding(3.dp))
                                Text("Test Alarme 5s")
                            }
                        }
                    }
                }
            }

            if (state.capacityGuardrailWarning) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null)
                            Text(
                                text = "Garde-fou capacité : plus de 6 h de Deep Work planifiées aujourd'hui. Allégez pour éviter la surcharge.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            state.statusBanner?.let { banner ->
                item {
                    Text(
                        text = banner,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (state.todayBlocks.isEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "Votre timeline du jour est prête",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Appuyez sur « + » pour planifier une tâche liée à un objectif avec une vraie alarme plein écran (USAGE_ALARM).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(state.todayBlocks, key = { it.id }) { block ->
                    TimeBlockCard(
                        block = block,
                        onComplete = { onMarkCompleted(block) },
                        onDelete = { onDeleteBlock(block) }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateBlockDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { goal, task, hour, minute, duration, tzPolicy, hardAlarm ->
                onCreateBlock(goal, task, hour, minute, duration, tzPolicy, hardAlarm)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun TimeBlockCard(
    block: TimeBlockEntity,
    onComplete: () -> Unit,
    onDelete: () -> Unit
) {
    val startH = block.localStartMinutes / 60
    val startM = block.localStartMinutes % 60
    val endTotal = block.localStartMinutes + block.localDurationMinutes
    val endH = (endTotal / 60) % 24
    val endM = endTotal % 60

    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "%02d:%02d – %02d:%02d · %s".format(startH, startM, endH, endM, block.status),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = block.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${block.localDurationMinutes} min · Fuseau ${block.timezonePolicy}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row {
                if (block.status != "COMPLETED") {
                    IconButton(onClick = onComplete) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "Terminer")
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Supprimer")
                }
            }
        }
    }
}

@Composable
private fun CreateBlockDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, Int, Int, Int, TimezonePolicy, Boolean) -> Unit
) {
    val defaultTime = LocalTime.now().plusMinutes(5)
    var goalTitle by remember { mutableStateOf("") }
    var taskTitle by remember { mutableStateOf("") }
    var hourText by remember { mutableStateOf(defaultTime.hour.toString()) }
    var minuteText by remember { mutableStateOf(defaultTime.minute.toString()) }
    var durationText by remember { mutableStateOf("45") }
    var tzPolicy by remember { mutableStateOf(TimezonePolicy.FLOATING_LOCAL) }
    var enableHardAlarm by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Planifier un créneau Focus") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = goalTitle,
                    onValueChange = { goalTitle = it },
                    label = { Text("Objectif (ex. Projet Android)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = taskTitle,
                    onValueChange = { taskTitle = it },
                    label = { Text("Tâche exacte (ex. Coder le module VPN)") },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hourText,
                        onValueChange = { hourText = it.filter(Char::isDigit).take(2) },
                        label = { Text("Heure") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minuteText,
                        onValueChange = { minuteText = it.filter(Char::isDigit).take(2) },
                        label = { Text("Min") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Durée (m)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = tzPolicy == TimezonePolicy.FLOATING_LOCAL,
                        onClick = { tzPolicy = TimezonePolicy.FLOATING_LOCAL },
                        label = { Text("Heure locale") }
                    )
                    FilterChip(
                        selected = tzPolicy == TimezonePolicy.FIXED_INSTANT,
                        onClick = { tzPolicy = TimezonePolicy.FIXED_INSTANT },
                        label = { Text("Instant UTC") }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Sonner une vraie alarme plein écran", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = enableHardAlarm, onCheckedChange = { enableHardAlarm = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(
                        goalTitle,
                        taskTitle,
                        hourText.toIntOrNull() ?: defaultTime.hour,
                        minuteText.toIntOrNull() ?: defaultTime.minute,
                        durationText.toIntOrNull() ?: 45,
                        tzPolicy,
                        enableHardAlarm
                    )
                },
                enabled = taskTitle.isNotBlank()
            ) {
                Text("Planifier")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}
