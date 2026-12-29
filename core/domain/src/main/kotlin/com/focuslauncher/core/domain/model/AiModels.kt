package com.focuslauncher.core.domain.model

import kotlinx.serialization.Serializable

/**
 * F17 — Configurable AI analysis or Companion Verification App backends.
 * 100% opt-in: remains DISABLED until user explicitly configures and consents.
 */
@Serializable
enum class AiBackendMode {
    DISABLED,
    BYOK_GEMINI,
    BYOK_OPENAI_COMPATIBLE,
    LOCAL_OLLAMA,
    COMPANION_VERIFICATION_APP
}

@Serializable
enum class AiAnalysisType {
    PROGRESS_REVIEW,
    PROOF_VERIFICATION
}

@Serializable
enum class VerificationVerdict {
    VERIFIED,
    NEEDS_MORE_EVIDENCE,
    INCONCLUSIVE
}

@Serializable
data class AiProviderConfig(
    val mode: AiBackendMode = AiBackendMode.DISABLED,
    val endpointUrl: String = "",
    val modelName: String = "",
    val companionPackageName: String = "",
    val redactSensitiveData: Boolean = true,
    val includeProofOcrText: Boolean = true,
    val includeNotesSummary: Boolean = true,
    val consentGranted: Boolean = false
) {
    val isReady: Boolean
        get() = consentGranted && when (mode) {
            AiBackendMode.DISABLED -> false
            AiBackendMode.BYOK_GEMINI -> modelName.isNotBlank()
            AiBackendMode.BYOK_OPENAI_COMPATIBLE -> endpointUrl.isNotBlank() && modelName.isNotBlank()
            AiBackendMode.LOCAL_OLLAMA -> endpointUrl.isNotBlank() && modelName.isNotBlank()
            AiBackendMode.COMPANION_VERIFICATION_APP -> companionPackageName.isNotBlank()
        }
}

@Serializable
data class ProgressSnapshot(
    val generatedAtEpochMs: Long,
    val periodDays: Int,
    val focusScorePercent: Int,
    val totalFocusMinutes: Int,
    val completedTasks: Int,
    val missedTasks: Int,
    val verifiedProofs: Int,
    val distractionBlocksTriggered: Int,
    val hiddenDistractionAppsCount: Int,
    val activeGoals: List<GoalSummary>,
    val recentNoteExcerpts: List<String> = emptyList()
)

@Serializable
data class ProofVerificationInput(
    val proofId: String,
    val goalTitle: String,
    val taskTitle: String,
    val proofLevel: ProofLevel,
    val redactedOcrOrNoteText: String,
    val activeDurationSec: Int,
    val screenOffSec: Int,
    val userInteractionCount: Int
)

@Serializable
data class AiAnalysisResult(
    val id: String,
    val createdAtEpochMs: Long,
    val analysisType: AiAnalysisType,
    val providerLabel: String,
    val verdict: VerificationVerdict,
    val confidenceScore: Int,
    val summary: String,
    val strengths: List<String>,
    val risks: List<String>,
    val nextActions: List<String>,
    val sanitizedPayloadPreview: String
)
