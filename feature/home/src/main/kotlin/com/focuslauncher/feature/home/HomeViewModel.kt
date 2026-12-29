package com.focuslauncher.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.focuslauncher.core.control.FocusControlPlane
import com.focuslauncher.core.control.LaunchDecision
import com.focuslauncher.core.data.repository.FocusDashboardRepository
import com.focuslauncher.core.data.repository.LauncherAppsRepository
import com.focuslauncher.core.data.store.LauncherPreferences
import com.focuslauncher.core.data.store.LauncherPreferencesStore
import com.focuslauncher.core.domain.model.AppIdentity
import com.focuslauncher.core.domain.model.FocusPriority
import com.focuslauncher.core.domain.model.LauncherAppItem
import com.focuslauncher.core.domain.model.NowNextSchedule
import com.focuslauncher.core.domain.model.UiPresetId
import com.focuslauncher.core.uiengine.pack.FocusBindingsConfig
import com.focuslauncher.core.uiengine.pack.FocusPackCodec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val activePreset: UiPresetId = UiPresetId.PIXEL_M3E,
    val activePriority: FocusPriority = FocusPriority.P4_FREE_TIME,
    val pinnedApps: List<LauncherAppItem> = emptyList(),
    val visibleDrawerApps: List<LauncherAppItem> = emptyList(),
    val hiddenAppsCount: Int = 0,
    val nowNext: NowNextSchedule = NowNextSchedule(null, null, null, null, null),
    val drawerSearchQuery: String = "",
    val isDrawerOpen: Boolean = false,
    val launchFeedbackMessage: String? = null
)

class HomeViewModel(
    private val appsRepository: LauncherAppsRepository,
    private val dashboardRepository: FocusDashboardRepository,
    private val preferencesStore: LauncherPreferencesStore,
    private val controlPlane: FocusControlPlane
) : ViewModel() {

    private val drawerSearchQuery = MutableStateFlow("")
    private val isDrawerOpen = MutableStateFlow(false)
    private val launchFeedback = MutableStateFlow<String?>(null)

    private val nowNextFlow = dashboardRepository.observeNowNext(
        activePriority = preferencesStore.preferences.combine(controlPlane.activePriority) { prefs, _ ->
            prefs.activePriority
        }
    )

    val uiState: StateFlow<HomeUiState> = combine(
        preferencesStore.preferences,
        appsRepository.observePinnedHomeApps(),
        appsRepository.observeVisibleLauncherApps(),
        appsRepository.observeHiddenCount(),
        nowNextFlow,
        drawerSearchQuery,
        isDrawerOpen,
        launchFeedback
    ) { values ->
        val prefs = values[0] as LauncherPreferences
        @Suppress("UNCHECKED_CAST")
        val pinned = values[1] as List<LauncherAppItem>
        @Suppress("UNCHECKED_CAST")
        val visible = values[2] as List<LauncherAppItem>
        val hiddenCount = values[3] as Int
        val nowNext = values[4] as NowNextSchedule
        val query = values[5] as String
        val drawerOpen = values[6] as Boolean
        val feedback = values[7] as String?

        val bindings = FocusBindingsConfig(
            autoSwitchEnabled = prefs.autoContextSwitchEnabled,
            p1DeepFocusPreset = prefs.deepFocusPreset,
            p4FreeTimePreset = prefs.freeTimePreset
        )
        val resolvedPreset = FocusPackCodec.resolveActivePreset(
            priority = prefs.activePriority,
            bindings = bindings
        )
        val filteredVisible = if (query.isBlank()) {
            visible
        } else {
            visible.filter { it.label.contains(query, ignoreCase = true) }
        }

        HomeUiState(
            activePreset = resolvedPreset,
            activePriority = prefs.activePriority,
            pinnedApps = pinned,
            visibleDrawerApps = filteredVisible,
            hiddenAppsCount = hiddenCount,
            nowNext = nowNext,
            drawerSearchQuery = query,
            isDrawerOpen = drawerOpen,
            launchFeedbackMessage = feedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun toggleDeepFocus() {
        viewModelScope.launch {
            val next = if (uiState.value.activePriority == FocusPriority.P1_DEEP_FOCUS) {
                FocusPriority.P4_FREE_TIME
            } else {
                FocusPriority.P1_DEEP_FOCUS
            }
            preferencesStore.setActivePriority(next)
            controlPlane.setFocusPriority(next)
        }
    }

    fun setDrawerOpen(open: Boolean) {
        isDrawerOpen.value = open
        if (!open) drawerSearchQuery.value = ""
    }

    fun onDrawerSearchChange(query: String) {
        drawerSearchQuery.value = query
    }

    fun launchApp(identity: AppIdentity) {
        viewModelScope.launch {
            when (val decision = controlPlane.evaluateAppLaunch(identity)) {
                LaunchDecision.Allow -> {
                    val launched = appsRepository.launchApp(identity)
                    if (!launched) {
                        launchFeedback.value = "Impossible de lancer cette application."
                    }
                }
                is LaunchDecision.MindfulPause -> {
                    launchFeedback.value = "Pause consciente (${decision.delaySeconds}s) : ${decision.goalReminder}"
                }
                is LaunchDecision.Blocked -> {
                    launchFeedback.value = "Accès bloqué : ${decision.reason}"
                }
            }
        }
    }

    fun dismissFeedback() {
        launchFeedback.value = null
    }

    fun createQuickGoal(goalTitle: String, taskTitle: String) {
        if (goalTitle.isBlank() || taskTitle.isBlank()) return
        viewModelScope.launch {
            dashboardRepository.createQuickGoalAndTask(goalTitle, taskTitle)
        }
    }

    class Factory(
        private val appsRepository: LauncherAppsRepository,
        private val dashboardRepository: FocusDashboardRepository,
        private val preferencesStore: LauncherPreferencesStore,
        private val controlPlane: FocusControlPlane
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(appsRepository, dashboardRepository, preferencesStore, controlPlane) as T
        }
    }
}
