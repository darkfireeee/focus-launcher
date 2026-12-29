package com.focuslauncher.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focuslauncher.core.domain.model.FocusPriority
import com.focuslauncher.core.domain.model.LauncherAppItem
import com.focuslauncher.core.domain.model.NowNextSchedule
import com.focuslauncher.core.uiengine.theme.LocalFocusUiTokens
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenAppVisibilityManager: () -> Unit,
    onOpenAiInsights: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val tokens = LocalFocusUiTokens.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showAddGoalDialog by remember { mutableStateOf(false) }

    var currentTimeLabel by remember { mutableStateOf(formatClockNow()) }
    var currentDateLabel by remember { mutableStateOf(formatDateNow()) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTimeLabel = formatClockNow()
            currentDateLabel = formatDateNow()
            delay(15_000L)
        }
    }

    LaunchedEffect(state.launchFeedbackMessage) {
        state.launchFeedbackMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissFeedback()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = if (tokens.isPaperEInk) {
            MaterialTheme.colorScheme.background
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (state.isDrawerOpen) {
                FilteredAppDrawerOverlay(
                    visibleApps = state.visibleDrawerApps,
                    hiddenCount = state.hiddenAppsCount,
                    query = state.drawerSearchQuery,
                    onQueryChange = viewModel::onDrawerSearchChange,
                    onLaunch = {
                        viewModel.setDrawerOpen(false)
                        viewModel.launchApp(it.identity)
                    },
                    onManageApps = {
                        viewModel.setDrawerOpen(false)
                        onOpenAppVisibilityManager()
                    },
                    onClose = { viewModel.setDrawerOpen(false) }
                )
            } else if (tokens.isPaperEInk) {
                PaperEInkHomeCanvas(
                    clockLabel = currentTimeLabel,
                    dateLabel = currentDateLabel,
                    nowNext = state.nowNext,
                    pinnedApps = state.pinnedApps,
                    hiddenCount = state.hiddenAppsCount,
                    onLaunch = { viewModel.launchApp(it.identity) },
                    onToggleFocus = viewModel::toggleDeepFocus,
                    onOpenDrawer = { viewModel.setDrawerOpen(true) },
                    onOpenAppManager = onOpenAppVisibilityManager,
                    onOpenAiInsights = onOpenAiInsights,
                    onAddGoalClick = { showAddGoalDialog = true }
                )
            } else {
                PixelM3EHomeCanvas(
                    clockLabel = currentTimeLabel,
                    dateLabel = currentDateLabel,
                    nowNext = state.nowNext,
                    pinnedApps = state.pinnedApps,
                    hiddenCount = state.hiddenAppsCount,
                    onLaunch = { viewModel.launchApp(it.identity) },
                    onToggleFocus = viewModel::toggleDeepFocus,
                    onOpenDrawer = { viewModel.setDrawerOpen(true) },
                    onOpenAppManager = onOpenAppVisibilityManager,
                    onOpenAiInsights = onOpenAiInsights,
                    onAddGoalClick = { showAddGoalDialog = true }
                )
            }
        }
    }

    if (showAddGoalDialog) {
        QuickGoalDialog(
            onDismiss = { showAddGoalDialog = false },
            onSave = { goal, task ->
                viewModel.createQuickGoal(goal, task)
                showAddGoalDialog = false
            }
        )
    }
}

@Composable
private fun PaperEInkHomeCanvas(
    clockLabel: String,
    dateLabel: String,
    nowNext: NowNextSchedule,
    pinnedApps: List<LauncherAppItem>,
    hiddenCount: Int,
    onLaunch: (LauncherAppItem) -> Unit,
    onToggleFocus: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenAppManager: () -> Unit,
    onOpenAiInsights: () -> Unit,
    onAddGoalClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "DEEP FOCUS · PAPER E-INK",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                TextButton(onClick = onToggleFocus) {
                    Text("Quitter Focus")
                }
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = clockLabel,
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
            )

            Spacer(Modifier.height(20.dp))

            NowNextCard(
                nowNext = nowNext,
                isPaper = true,
                onAddGoalClick = onAddGoalClick
            )
        }

        Column(modifier = Modifier.weight(1f).padding(vertical = 16.dp)) {
            Text(
                text = "Applications essentielles",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(Modifier.height(8.dp))
            if (pinnedApps.isEmpty()) {
                Text(
                    text = "Aucune app épinglée. Ouvrez « Mes apps » pour en choisir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(pinnedApps, key = { it.identity.compositeKey }) { app ->
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onLaunch(app) }
                                .padding(vertical = 4.dp)
                        )
                    }
                }
            }
        }

        Column {
            Text(
                text = "$hiddenCount apps de distraction masquées hors de vue",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(onClick = onOpenDrawer) { Text("Tiroir") }
                OutlinedButton(onClick = onOpenAppManager) { Text("Mes apps") }
                OutlinedButton(onClick = onOpenAiInsights) { Text("IA") }
            }
        }
    }
}

@Composable
private fun PixelM3EHomeCanvas(
    clockLabel: String,
    dateLabel: String,
    nowNext: NowNextSchedule,
    pinnedApps: List<LauncherAppItem>,
    hiddenCount: Int,
    onLaunch: (LauncherAppItem) -> Unit,
    onToggleFocus: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenAppManager: () -> Unit,
    onOpenAiInsights: () -> Unit,
    onAddGoalClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = clockLabel,
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(onClick = onToggleFocus) {
                    Icon(Icons.Default.SelfImprovement, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Deep Focus")
                }
            }

            Spacer(Modifier.height(14.dp))

            NowNextCard(
                nowNext = nowNext,
                isPaper = false,
                onAddGoalClick = onAddGoalClick
            )

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = onOpenAppManager,
                    leadingIcon = { Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text("Mes apps ($hiddenCount masquées)") }
                )
                AssistChip(
                    onClick = onOpenAiInsights,
                    leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text("Analyse IA") }
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            contentPadding = PaddingValues(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(pinnedApps, key = { it.identity.compositeKey }) { app ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable { onLaunch(app) }
                        .padding(4.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(54.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = app.label.take(2).uppercase(Locale.getDefault()),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenDrawer)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Search, contentDescription = null)
                    Spacer(Modifier.size(10.dp))
                    Text(
                        text = "Ouvrir mes apps visibles...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(Icons.Default.Apps, contentDescription = "Tiroir")
            }
        }
    }
}

@Composable
private fun NowNextCard(
    nowNext: NowNextSchedule,
    isPaper: Boolean,
    onAddGoalClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isPaper) {
                MaterialTheme.colorScheme.surfaceVariant
            } else {
                MaterialTheme.colorScheme.primaryContainer
            }
        ),
        border = if (isPaper) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (nowNext.activeFocusPriority == FocusPriority.P1_DEEP_FOCUS) {
                        "MAINTENANT · SESSION PROTEGEE"
                    } else {
                        "AT-A-GLANCE · OBJECTIF DU JOUR"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onAddGoalClick, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Add, contentDescription = "Ajouter objectif")
                }
            }

            Text(
                text = nowNext.currentBlockTitle
                    ?: nowNext.currentGoalTitle
                    ?: "Définissez votre objectif prioritaire (+)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            val subtitle = buildString {
                if (nowNext.currentEndTimeLabel != null) {
                    append("Fin prévue à ${nowNext.currentEndTimeLabel}")
                }
                if (nowNext.nextBlockTitle != null) {
                    if (isNotEmpty()) append(" · ")
                    append("Suivant : ${nowNext.nextBlockTitle}")
                    if (nowNext.nextStartTimeLabel != null) append(" (${nowNext.nextStartTimeLabel})")
                }
            }
            if (subtitle.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun FilteredAppDrawerOverlay(
    visibleApps: List<LauncherAppItem>,
    hiddenCount: Int,
    query: String,
    onQueryChange: (String) -> Unit,
    onLaunch: (LauncherAppItem) -> Unit,
    onManageApps: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Apps visibles (${visibleApps.size})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Row {
                TextButton(onClick = onManageApps) {
                    Text("Modifier ($hiddenCount masquées)")
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Fermer le tiroir")
                }
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            placeholder = { Text("Filtrer parmi vos apps autorisées...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))

        if (visibleApps.isEmpty()) {
            Text(
                text = "Aucune application visible ne correspond. Vous pouvez ajuster votre liste dans « Modifier ».",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(visibleApps, key = { it.identity.compositeKey }) { app ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onLaunch(app) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(app.label, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    app.category.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickGoalDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var goalTitle by remember { mutableStateOf("") }
    var taskTitle by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nouvel Objectif & Tâche") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = goalTitle,
                    onValueChange = { goalTitle = it },
                    label = { Text("Objectif (ex. Réussir l'examen)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = taskTitle,
                    onValueChange = { taskTitle = it },
                    label = { Text("Tâche immédiate (ex. 45 min chapitre 3)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(goalTitle, taskTitle) },
                enabled = goalTitle.isNotBlank() && taskTitle.isNotBlank()
            ) {
                Text("Créer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}

private fun formatClockNow(): String =
    LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))

private fun formatDateNow(): String =
    LocalDateTime.now().format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH))
