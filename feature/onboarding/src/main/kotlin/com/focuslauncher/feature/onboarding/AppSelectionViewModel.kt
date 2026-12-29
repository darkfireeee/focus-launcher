package com.focuslauncher.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.focuslauncher.core.data.repository.LauncherAppsRepository
import com.focuslauncher.core.data.store.LauncherPreferencesStore
import com.focuslauncher.core.domain.model.AppVisibility
import com.focuslauncher.core.domain.model.LauncherAppItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppSelectionFilter {
    ALL,
    VISIBLE,
    HIDDEN,
    DISTRACTIONS
}

data class AppSelectionUiState(
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val filter: AppSelectionFilter = AppSelectionFilter.ALL,
    val allApps: List<LauncherAppItem> = emptyList(),
    val filteredApps: List<LauncherAppItem> = emptyList(),
    val pinnedCount: Int = 0,
    val visibleDrawerCount: Int = 0,
    val hiddenCount: Int = 0
)

/**
 * F16 — Drives both initial onboarding app visibility selection and post-setup modifications.
 */
class AppSelectionViewModel(
    private val appsRepository: LauncherAppsRepository,
    private val preferencesStore: LauncherPreferencesStore
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val filter = MutableStateFlow(AppSelectionFilter.ALL)
    private val isLoading = MutableStateFlow(true)
    private val draftVisibility = MutableStateFlow<Map<String, AppVisibility>>(emptyMap())

    val uiState: StateFlow<AppSelectionUiState> = combine(
        isLoading,
        searchQuery,
        filter,
        appsRepository.observeAllApps(),
        draftVisibility
    ) { loading, query, activeFilter, storedApps, drafts ->
        val merged = storedApps.map { app ->
            val override = drafts[app.identity.compositeKey]
            if (override != null) app.copy(visibility = override) else app
        }
        val filtered = merged.filter { app ->
            val matchesQuery = query.isBlank() ||
                app.label.contains(query, ignoreCase = true) ||
                app.packageName.contains(query, ignoreCase = true)
            val matchesFilter = when (activeFilter) {
                AppSelectionFilter.ALL -> true
                AppSelectionFilter.VISIBLE -> app.visibility != AppVisibility.HIDDEN_FROM_LAUNCHER
                AppSelectionFilter.HIDDEN -> app.visibility == AppVisibility.HIDDEN_FROM_LAUNCHER
                AppSelectionFilter.DISTRACTIONS -> app.isDistraction
            }
            matchesQuery && matchesFilter
        }
        AppSelectionUiState(
            isLoading = loading && merged.isEmpty(),
            searchQuery = query,
            filter = activeFilter,
            allApps = merged,
            filteredApps = filtered,
            pinnedCount = merged.count { it.visibility == AppVisibility.PINNED_HOME },
            visibleDrawerCount = merged.count { it.visibility == AppVisibility.VISIBLE_DRAWER },
            hiddenCount = merged.count { it.visibility == AppVisibility.HIDDEN_FROM_LAUNCHER }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppSelectionUiState()
    )

    init {
        refreshInstalledApps()
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            isLoading.value = true
            appsRepository.syncInstalledApps()
            isLoading.value = false
        }
    }

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onFilterChange(newFilter: AppSelectionFilter) {
        filter.value = newFilter
    }

    fun setAppVisibility(app: LauncherAppItem, visibility: AppVisibility) {
        val current = draftVisibility.value.toMutableMap()
        current[app.identity.compositeKey] = visibility
        draftVisibility.value = current
    }

    fun hideAllDetectedDistractions() {
        val current = draftVisibility.value.toMutableMap()
        uiState.value.allApps
            .filter { it.isDistraction }
            .forEach { app ->
                current[app.identity.compositeKey] = AppVisibility.HIDDEN_FROM_LAUNCHER
            }
        draftVisibility.value = current
    }

    fun saveSelection(completeOnboarding: Boolean, onSaved: () -> Unit) {
        viewModelScope.launch {
            val apps = uiState.value.allApps
            val pinned = apps.filter { it.visibility == AppVisibility.PINNED_HOME }
                .map { it.identity.compositeKey }.toSet()
            val drawer = apps.filter { it.visibility == AppVisibility.VISIBLE_DRAWER }
                .map { it.identity.compositeKey }.toSet()
            val distractions = apps.filter { it.isDistraction || it.visibility == AppVisibility.HIDDEN_FROM_LAUNCHER }
                .map { it.identity.compositeKey }.toSet()

            appsRepository.applyInitialSelection(
                pinnedKeys = pinned,
                visibleDrawerKeys = drawer,
                distractionKeys = distractions
            )
            draftVisibility.value = emptyMap()
            if (completeOnboarding) {
                preferencesStore.setOnboardingCompleted(true)
            }
            onSaved()
        }
    }

    class Factory(
        private val appsRepository: LauncherAppsRepository,
        private val preferencesStore: LauncherPreferencesStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AppSelectionViewModel(appsRepository, preferencesStore) as T
        }
    }
}
