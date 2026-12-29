package com.focuslauncher.feature.onboarding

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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focuslauncher.core.domain.model.AppVisibility
import com.focuslauncher.core.domain.model.LauncherAppItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSelectionScreen(
    viewModel: AppSelectionViewModel,
    isInitialOnboarding: Boolean,
    onCompleted: () -> Unit,
    onNavigateBack: (() -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AppSelectionContent(
        state = state,
        isInitialOnboarding = isInitialOnboarding,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onFilterChange = viewModel::onFilterChange,
        onSetAppVisibility = viewModel::setAppVisibility,
        onHideAllDistractions = viewModel::hideAllDetectedDistractions,
        onSave = {
            viewModel.saveSelection(
                completeOnboarding = isInitialOnboarding,
                onSaved = onCompleted
            )
        },
        onNavigateBack = onNavigateBack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSelectionContent(
    state: AppSelectionUiState,
    isInitialOnboarding: Boolean,
    onSearchQueryChange: (String) -> Unit = {},
    onFilterChange: (AppSelectionFilter) -> Unit = {},
    onSetAppVisibility: (LauncherAppItem, AppVisibility) -> Unit = { _, _ -> },
    onHideAllDistractions: () -> Unit = {},
    onSave: () -> Unit = {},
    onNavigateBack: (() -> Unit)? = null
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isInitialOnboarding) {
                            "Choisir mes apps visibles"
                        } else {
                            "Gérer la visibilité des apps"
                        }
                    )
                },
                navigationIcon = {
                    if (!isInitialOnboarding && onNavigateBack != null) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                        }
                    }
                }
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Button(
                    onClick = onSave,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Check, contentDescription = null)
                    Spacer(Modifier.padding(4.dp))
                    Text(
                        if (isInitialOnboarding) {
                            "Valider ma sélection (${state.pinnedCount + state.visibleDrawerCount} visibles)"
                        } else {
                            "Enregistrer les modifications"
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Moins de tentation visuelle = plus de concentration",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Choisissez les apps à garder sur l'accueil ou dans le tiroir. Les autres restent masquées (sans être désinstallées) et modifiables à tout moment.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${state.pinnedCount} accueil · ${state.visibleDrawerCount} tiroir · ${state.hiddenCount} masquées",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        OutlinedButton(onClick = onHideAllDistractions) {
                            Text("Masquer distractions")
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchQueryChange,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text("Rechercher une application...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = state.filter == AppSelectionFilter.ALL,
                        onClick = { onFilterChange(AppSelectionFilter.ALL) },
                        label = { Text("Toutes (${state.allApps.size})") }
                    )
                }
                item {
                    FilterChip(
                        selected = state.filter == AppSelectionFilter.VISIBLE,
                        onClick = { onFilterChange(AppSelectionFilter.VISIBLE) },
                        label = { Text("Visibles (${state.pinnedCount + state.visibleDrawerCount})") }
                    )
                }
                item {
                    FilterChip(
                        selected = state.filter == AppSelectionFilter.HIDDEN,
                        onClick = { onFilterChange(AppSelectionFilter.HIDDEN) },
                        label = { Text("Masquées (${state.hiddenCount})") }
                    )
                }
                item {
                    FilterChip(
                        selected = state.filter == AppSelectionFilter.DISTRACTIONS,
                        onClick = { onFilterChange(AppSelectionFilter.DISTRACTIONS) },
                        label = { Text("Distractions") }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            if (state.isLoading) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(8.dp))
                    Text("Analyse des applications installées...")
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = state.filteredApps,
                        key = { it.identity.compositeKey }
                    ) { app ->
                        AppVisibilityRow(
                            app = app,
                            onSelectVisibility = { vis -> onSetAppVisibility(app, vis) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppVisibilityRow(
    app: LauncherAppItem,
    onSelectVisibility: (AppVisibility) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (app.visibility == AppVisibility.HIDDEN_FROM_LAUNCHER) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(app.category.name)
                            if (app.isDistraction) append(" · Distraction détectée")
                            if (app.userSerialNumber != 0L) append(" · Profil #${app.userSerialNumber}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            val options = listOf(
                Triple(AppVisibility.PINNED_HOME, "Accueil", Icons.Default.PushPin),
                Triple(AppVisibility.VISIBLE_DRAWER, "Tiroir", Icons.Default.Visibility),
                Triple(AppVisibility.HIDDEN_FROM_LAUNCHER, "Masquée", Icons.Default.VisibilityOff)
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                options.forEachIndexed { index, (vis, label, icon) ->
                    SegmentedButton(
                        selected = app.visibility == vis,
                        onClick = { onSelectVisibility(vis) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                        icon = { Icon(icon, contentDescription = null) },
                        label = { Text(label, maxLines = 1) }
                    )
                }
            }
        }
    }
}
