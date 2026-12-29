package com.focuslauncher.feature.aiinsights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.focuslauncher.core.ai.AiSecretStore
import com.focuslauncher.core.ai.AiVerificationEngine
import com.focuslauncher.core.data.repository.FocusDashboardRepository
import com.focuslauncher.core.data.store.LauncherPreferencesStore
import com.focuslauncher.core.domain.model.AiAnalysisResult
import com.focuslauncher.core.domain.model.AiBackendMode
import com.focuslauncher.core.domain.model.AiProviderConfig
import com.focuslauncher.core.domain.model.ProofLevel
import com.focuslauncher.core.domain.model.ProofVerificationInput
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class AiInsightsUiState(
    val config: AiProviderConfig = AiProviderConfig(),
    val hasStoredApiKey: Boolean = false,
    val isRunningAnalysis: Boolean = false,
    val reports: List<AiAnalysisResult> = emptyList(),
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

/**
 * F17 — Manages BYOK AI API / Companion Verification App configuration and executes
 * privacy-sanitized progress reviews & proof verifications.
 */
class AiInsightsViewModel(
    private val preferencesStore: LauncherPreferencesStore,
    private val dashboardRepository: FocusDashboardRepository,
    private val aiEngine: AiVerificationEngine,
    private val secretStore: AiSecretStore
) : ViewModel() {

    private val isRunning = MutableStateFlow(false)
    private val hasApiKey = MutableStateFlow(secretStore.hasApiKey())
    private val statusMessage = MutableStateFlow<String?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<AiInsightsUiState> = combine(
        preferencesStore.preferences,
        dashboardRepository.observeAiReports(),
        hasApiKey,
        isRunning,
        statusMessage,
        errorMessage
    ) { values ->
        val prefs = values[0] as com.focuslauncher.core.data.store.LauncherPreferences
        @Suppress("UNCHECKED_CAST")
        val reports = values[1] as List<AiAnalysisResult>
        val keyPresent = values[2] as Boolean
        val running = values[3] as Boolean
        val status = values[4] as String?
        val error = values[5] as String?

        AiInsightsUiState(
            config = prefs.aiProviderConfig,
            hasStoredApiKey = keyPresent,
            isRunningAnalysis = running,
            reports = reports,
            statusMessage = status,
            errorMessage = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AiInsightsUiState(hasStoredApiKey = secretStore.hasApiKey())
    )

    fun saveConfiguration(
        mode: AiBackendMode,
        endpointUrl: String,
        modelName: String,
        companionPackageName: String,
        newApiKeyInput: String,
        redactSensitiveData: Boolean,
        includeProofOcrText: Boolean,
        includeNotesSummary: Boolean,
        consentGranted: Boolean
    ) {
        viewModelScope.launch {
            if (newApiKeyInput.isNotBlank()) {
                secretStore.saveApiKey(newApiKeyInput)
                hasApiKey.value = secretStore.hasApiKey()
            }
            val updated = AiProviderConfig(
                mode = mode,
                endpointUrl = endpointUrl.trim(),
                modelName = modelName.trim(),
                companionPackageName = companionPackageName.trim(),
                redactSensitiveData = redactSensitiveData,
                includeProofOcrText = includeProofOcrText,
                includeNotesSummary = includeNotesSummary,
                consentGranted = consentGranted
            )
            preferencesStore.saveAiProviderConfig(updated)
            errorMessage.value = null
            statusMessage.value = "Configuration IA enregistrée (${mode.name})."
        }
    }

    fun clearStoredApiKey() {
        secretStore.clearApiKey()
        hasApiKey.value = false
        statusMessage.value = "Clé API supprimée du coffre AndroidKeyStore."
    }

    fun runProgressAnalysis() {
        viewModelScope.launch {
            isRunning.value = true
            errorMessage.value = null
            statusMessage.value = null
            val snapshot = dashboardRepository.buildProgressSnapshot(periodDays = 7)
            val result = aiEngine.analyzeProgress(snapshot, uiState.value.config)
            result.fold(
                onSuccess = { report ->
                    dashboardRepository.saveAiReport(report)
                    statusMessage.value = "Analyse de l'avancement terminée (${report.providerLabel})."
                },
                onFailure = { err ->
                    errorMessage.value = err.message ?: "Erreur lors de l'analyse IA."
                }
            )
            isRunning.value = false
        }
    }

    fun runQuickProofVerification(taskTitle: String, proofText: String) {
        if (taskTitle.isBlank() || proofText.isBlank()) return
        viewModelScope.launch {
            isRunning.value = true
            errorMessage.value = null
            val input = ProofVerificationInput(
                proofId = UUID.randomUUID().toString(),
                goalTitle = "Objectif actif",
                taskTitle = taskTitle.trim(),
                proofLevel = ProofLevel.L1_NOTE_CHECKLIST,
                redactedOcrOrNoteText = proofText.trim(),
                activeDurationSec = 1800,
                screenOffSec = 0,
                userInteractionCount = 12
            )
            val result = aiEngine.verifyProof(input, uiState.value.config)
            result.fold(
                onSuccess = { report ->
                    dashboardRepository.saveAiReport(report)
                    statusMessage.value = "Preuve évaluée (${report.verdict.name}, confiance ${report.confidenceScore} %)."
                },
                onFailure = { err ->
                    errorMessage.value = err.message ?: "Erreur lors de la vérification de preuve."
                }
            )
            isRunning.value = false
        }
    }

    class Factory(
        private val preferencesStore: LauncherPreferencesStore,
        private val dashboardRepository: FocusDashboardRepository,
        private val aiEngine: AiVerificationEngine,
        private val secretStore: AiSecretStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AiInsightsViewModel(preferencesStore, dashboardRepository, aiEngine, secretStore) as T
        }
    }
}
