package com.focuslauncher.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import com.focuslauncher.core.domain.model.AppCategory
import com.focuslauncher.core.domain.model.FocusPriority
import com.focuslauncher.core.domain.model.LauncherAppItem
import com.focuslauncher.core.domain.model.NowNextSchedule
import com.focuslauncher.core.domain.model.UiPresetId
import com.focuslauncher.core.uiengine.theme.LocalFocusUiTokens
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class HomeNavCallbacks(
    val onOpenAgenda: () -> Unit,
    val onOpenProofsNotes: () -> Unit,
    val onOpenAppVisibilityManager: () -> Unit,
    val onOpenAiInsights: () -> Unit,
    val onOpenSystemStudio: () -> Unit
)

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    nav: HomeNavCallbacks
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var currentTimeLabel by remember { mutableStateOf(formatClockNow()) }
    var currentDateLabel by remember { mutableStateOf(formatDateNow()) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTimeLabel = formatClockNow()
            currentDateLabel = formatDateNow()
            delay(15_000L)
        }
    }

    HomeContent(
        state = state,
        clockLabel = currentTimeLabel,
        dateLabel = currentDateLabel,
        nav = nav,
        onToggleDeepFocus = viewModel::toggleDeepFocus,
        onSetDrawerOpen = viewModel::setDrawerOpen,
        onDrawerSearchChange = viewModel::onDrawerSearchChange,
        onLaunchApp = { viewModel.launchApp(it.identity) },
        onDismissFeedback = viewModel::dismissFeedback,
        onCreateQuickGoal = viewModel::createQuickGoal
    )
}

@Composable
fun HomeContent(
    state: HomeUiState,
    clockLabel: String,
    dateLabel: String,
    nav: HomeNavCallbacks = HomeNavCallbacks({}, {}, {}, {}, {}),
    onToggleDeepFocus: () -> Unit = {},
    onSetDrawerOpen: (Boolean) -> Unit = {},
    onDrawerSearchChange: (String) -> Unit = {},
    onLaunchApp: (LauncherAppItem) -> Unit = {},
    onDismissFeedback: () -> Unit = {},
    onCreateQuickGoal: (String, String) -> Unit = { _, _ -> }
) {
    val tokens = LocalFocusUiTokens.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showAddGoalDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.launchFeedbackMessage) {
        state.launchFeedbackMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            onDismissFeedback()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = when (tokens.activePreset) {
            UiPresetId.PAPER_EINK -> MaterialTheme.colorScheme.background
            UiPresetId.SMART_LAUNCHER_6_PRO -> MaterialTheme.colorScheme.background.copy(alpha = 0.86f)
            UiPresetId.FOCUS_NIAGARA -> MaterialTheme.colorScheme.background.copy(alpha = 0.90f)
            UiPresetId.PIXEL_M3E -> MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
        },
        contentColor = MaterialTheme.colorScheme.onBackground
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (state.isDrawerOpen) {
                CategorizedFilteredAppDrawer(
                    visibleApps = state.visibleDrawerApps,
                    hiddenCount = state.hiddenAppsCount,
                    query = state.drawerSearchQuery,
                    categorizedMode = state.activePreset == UiPresetId.SMART_LAUNCHER_6_PRO,
                    onQueryChange = onDrawerSearchChange,
                    onLaunch = {
                        onSetDrawerOpen(false)
                        onLaunchApp(it)
                    },
                    onManageApps = {
                        onSetDrawerOpen(false)
                        nav.onOpenAppVisibilityManager()
                    },
                    onClose = { onSetDrawerOpen(false) }
                )
            } else {
                when (state.activePreset) {
                    UiPresetId.PAPER_EINK -> PaperEInkHomeCanvas(
                        clockLabel = clockLabel,
                        dateLabel = dateLabel,
                        nowNext = state.nowNext,
                        pinnedApps = state.pinnedApps,
                        hiddenCount = state.hiddenAppsCount,
                        onLaunch = onLaunchApp,
                        onToggleFocus = onToggleDeepFocus,
                        onOpenDrawer = { onSetDrawerOpen(true) },
                        nav = nav,
                        onAddGoalClick = { showAddGoalDialog = true }
                    )

                    UiPresetId.FOCUS_NIAGARA -> FocusNiagaraHomeCanvas(
                        clockLabel = clockLabel,
                        dateLabel = dateLabel,
                        nowNext = state.nowNext,
                        pinnedApps = state.pinnedApps,
                        visibleApps = state.visibleDrawerApps,
                        hiddenCount = state.hiddenAppsCount,
                        onLaunch = onLaunchApp,
                        onToggleFocus = onToggleDeepFocus,
                        nav = nav,
                        onAddGoalClick = { showAddGoalDialog = true }
                    )

                    UiPresetId.SMART_LAUNCHER_6_PRO -> SmartLauncher6ProCanvas(
                        clockLabel = clockLabel,
                        dateLabel = dateLabel,
                        nowNext = state.nowNext,
                        pinnedApps = state.pinnedApps,
                        hiddenCount = state.hiddenAppsCount,
                        onLaunch = onLaunchApp,
                        onToggleFocus = onToggleDeepFocus,
                        onOpenDrawer = { onSetDrawerOpen(true) },
                        nav = nav,
                        onAddGoalClick = { showAddGoalDialog = true }
                    )

                    UiPresetId.PIXEL_M3E -> PixelM3EHomeCanvas(
                        clockLabel = clockLabel,
                        dateLabel = dateLabel,
                        nowNext = state.nowNext,
                        pinnedApps = state.pinnedApps,
                        hiddenCount = state.hiddenAppsCount,
                        onLaunch = onLaunchApp,
                        onToggleFocus = onToggleDeepFocus,
                        onOpenDrawer = { onSetDrawerOpen(true) },
                        nav = nav,
                        onAddGoalClick = { showAddGoalDialog = true }
                    )
                }
            }
        }
    }

    if (showAddGoalDialog) {
        QuickGoalDialog(
            onDismiss = { showAddGoalDialog = false },
            onSave = { goal, task ->
                onCreateQuickGoal(goal, task)
                showAddGoalDialog = false
            }
        )
    }
}

@Composable
private fun FocusNiagaraHomeCanvas(
    clockLabel: String,
    dateLabel: String,
    nowNext: NowNextSchedule,
    pinnedApps: List<LauncherAppItem>,
    visibleApps: List<LauncherAppItem>,
    hiddenCount: Int,
    onLaunch: (LauncherAppItem) -> Unit,
    onToggleFocus: () -> Unit,
    nav: HomeNavCallbacks,
    onAddGoalClick: () -> Unit
) {
    var selectedLetter by remember { mutableStateOf<Char?>(null) }
    val letters = remember(visibleApps) {
        visibleApps.mapNotNull { it.label.firstOrNull()?.uppercaseChar() }.distinct().sorted()
    }
    val shownList = remember(selectedLetter, pinnedApps, visibleApps) {
        if (selectedLetter == null) {
            pinnedApps.ifEmpty { visibleApps.take(8) }
        } else {
            visibleApps.filter { it.label.firstOrNull()?.uppercaseChar() == selectedLetter }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 22.dp, end = 8.dp, top = 16.dp, bottom = 14.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(clockLabel, style = MaterialTheme.typography.displayLarge)
                        Text(dateLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                    }
                    FilledTonalButton(onClick = onToggleFocus) { Text("Focus") }
                }
                Spacer(Modifier.height(12.dp))
                NowNextCard(nowNext = nowNext, isPaper = false, onAddGoalClick = onAddGoalClick)
                Spacer(Modifier.height(8.dp))
                QuickHubBar(nav = nav, hiddenCount = hiddenCount)
            }

            Column(modifier = Modifier.weight(1f).padding(vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (selectedLetter == null) "Favoris Niagara" else "Lettre « $selectedLetter »",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (selectedLetter != null) {
                        TextButton(onClick = { selectedLetter = null }) { Text("Favoris") }
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(shownList, key = { it.identity.compositeKey }) { app ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onLaunch(app) }
                                .padding(vertical = 4.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = app.label.take(1).uppercase(),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Ambidextrous Niagara Wave Alphabet Rail
        LazyColumn(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .width(34.dp)
                .fillMaxHeight()
        ) {
            item {
                Text(
                    text = "★",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selectedLetter == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .clickable { selectedLetter = null }
                        .padding(vertical = 4.dp)
                )
            }
            items(letters) { ch ->
                Text(
                    text = ch.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selectedLetter == ch) FontWeight.ExtraBold else FontWeight.Normal,
                    color = if (selectedLetter == ch) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .clickable { selectedLetter = ch }
                        .padding(vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun SmartLauncher6ProCanvas(
    clockLabel: String,
    dateLabel: String,
    nowNext: NowNextSchedule,
    pinnedApps: List<LauncherAppItem>,
    hiddenCount: Int,
    onLaunch: (LauncherAppItem) -> Unit,
    onToggleFocus: () -> Unit,
    onOpenDrawer: () -> Unit,
    nav: HomeNavCallbacks,
    onAddGoalClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("SMART LAUNCHER 6 PRO · AMBIENT GLASS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(clockLabel, style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.onSurface)
                            Text(dateLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        FilledTonalButton(onClick = onToggleFocus) { Text("Focus", maxLines = 1) }
                    }
                    Spacer(Modifier.height(10.dp))
                    NowNextCard(nowNext = nowNext, isPaper = false, onAddGoalClick = onAddGoalClick)
                }
            }
            Spacer(Modifier.height(10.dp))
            QuickHubBar(nav = nav, hiddenCount = hiddenCount)
        }

        // Smart Launcher Arch / Flower Icon Group (ergonomic thumb reach)
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f),
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 12.dp)
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                contentPadding = PaddingValues(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(pinnedApps, key = { it.identity.compositeKey }) { app ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onLaunch(app) }
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = app.label.take(2).uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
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
                    Spacer(Modifier.width(10.dp))
                    Text("Tiroir auto-catégorisé (apps visibles)...")
                }
                Icon(Icons.Default.Apps, contentDescription = "Catégories")
            }
        }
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
    nav: HomeNavCallbacks,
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
                TextButton(onClick = onToggleFocus) { Text("Quitter Focus") }
            }
            Text(clockLabel, style = MaterialTheme.typography.displayLarge)
            Text(dateLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.height(16.dp))
            NowNextCard(nowNext = nowNext, isPaper = true, onAddGoalClick = onAddGoalClick)
        }

        Column(modifier = Modifier.weight(1f).padding(vertical = 14.dp)) {
            Text(
                text = "Applications essentielles",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(Modifier.height(6.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(pinnedApps, key = { it.identity.compositeKey }) { app ->
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onLaunch(app) }
                            .padding(vertical = 4.dp)
                    )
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
            QuickHubBar(nav = nav, hiddenCount = hiddenCount, onOpenDrawer = onOpenDrawer)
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
    nav: HomeNavCallbacks,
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
                    Text(clockLabel, style = MaterialTheme.typography.displayLarge)
                    Text(dateLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                FilledTonalButton(onClick = onToggleFocus) {
                    Icon(Icons.Default.SelfImprovement, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Deep Focus")
                }
            }
            Spacer(Modifier.height(14.dp))
            NowNextCard(nowNext = nowNext, isPaper = false, onAddGoalClick = onAddGoalClick)
            Spacer(Modifier.height(10.dp))
            QuickHubBar(nav = nav, hiddenCount = hiddenCount)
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
                    Text("Ouvrir mes apps visibles...", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.Default.Apps, contentDescription = "Tiroir")
            }
        }
    }
}

@Composable
private fun QuickHubBar(
    nav: HomeNavCallbacks,
    hiddenCount: Int,
    onOpenDrawer: (() -> Unit)? = null
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (onOpenDrawer != null) {
            item {
                AssistChip(
                    onClick = onOpenDrawer,
                    leadingIcon = { Icon(Icons.Default.Apps, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Tiroir") }
                )
            }
        }
        item {
            AssistChip(
                onClick = nav.onOpenAgenda,
                leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("Agenda & Alarmes") }
            )
        }
        item {
            AssistChip(
                onClick = nav.onOpenProofsNotes,
                leadingIcon = { Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("Preuves & Notes") }
            )
        }
        item {
            AssistChip(
                onClick = nav.onOpenAiInsights,
                leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("IA") }
            )
        }
        item {
            AssistChip(
                onClick = nav.onOpenAppVisibilityManager,
                leadingIcon = { Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("Apps ($hiddenCount masquées)") }
            )
        }
        item {
            AssistChip(
                onClick = nav.onOpenSystemStudio,
                leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("Studio & Contrôle") }
            )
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
            containerColor = if (isPaper) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primaryContainer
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
                        "MAINTENANT · SESSION PROTÉGÉE"
                    } else {
                        "AT-A-GLANCE · OBJECTIF ACTIF"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onAddGoalClick, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Add, contentDescription = "Ajouter objectif")
                }
            }
            Text(
                text = nowNext.currentBlockTitle ?: nowNext.currentGoalTitle ?: "Définissez votre objectif prioritaire (+)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            val subtitle = buildString {
                if (nowNext.currentEndTimeLabel != null) append("Fin prévue à ${nowNext.currentEndTimeLabel}")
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
private fun CategorizedFilteredAppDrawer(
    visibleApps: List<LauncherAppItem>,
    hiddenCount: Int,
    query: String,
    categorizedMode: Boolean,
    onQueryChange: (String) -> Unit,
    onLaunch: (LauncherAppItem) -> Unit,
    onManageApps: () -> Unit,
    onClose: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf<AppCategory?>(null) }
    val categories = remember(visibleApps) { visibleApps.map { it.category }.distinct().sortedBy { it.name } }
    val displayed = remember(visibleApps, selectedCategory) {
        if (selectedCategory == null) visibleApps else visibleApps.filter { it.category == selectedCategory }
    }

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
            Text("Apps visibles (${displayed.size})", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Row {
                TextButton(onClick = onManageApps) { Text("Modifier ($hiddenCount masquées)") }
                IconButton(onClick = onClose) { Icon(Icons.Default.Close, contentDescription = "Fermer") }
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            placeholder = { Text("Rechercher parmi vos apps visibles...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (categorizedMode && categories.size > 1) {
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("Toutes") }
                    )
                }
                items(categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.name) }
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(displayed, key = { it.identity.compositeKey }) { app ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onLaunch(app) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(app.label, style = MaterialTheme.typography.titleMedium)
                            Text(app.category.name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            ) { Text("Créer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}

private fun formatClockNow(): String =
    LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))

private fun formatDateNow(): String =
    LocalDateTime.now().format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH))
