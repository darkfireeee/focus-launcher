package com.focuslauncher.core.ai

import android.content.Context
import android.net.Uri
import android.os.Bundle
import com.focuslauncher.core.domain.model.AiAnalysisResult
import com.focuslauncher.core.domain.model.AiAnalysisType
import com.focuslauncher.core.domain.model.AiBackendMode
import com.focuslauncher.core.domain.model.AiProviderConfig
import com.focuslauncher.core.domain.model.ProgressSnapshot
import com.focuslauncher.core.domain.model.ProofVerificationInput
import com.focuslauncher.core.domain.model.VerificationVerdict
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.UUID
import java.util.concurrent.TimeUnit

@Serializable
internal data class StructuredAiJsonResponse(
    val verdict: String = "INCONCLUSIVE",
    val confidenceScore: Int = 70,
    val summary: String = "",
    val strengths: List<String> = emptyList(),
    val risks: List<String> = emptyList(),
    val nextActions: List<String> = emptyList()
)

/**
 * F17 — Unified AI & Companion Verification Engine.
 * Supports:
 * 1. Offline local heuristic analysis (0 network, works immediately).
 * 2. BYOK Gemini API (x-goog-api-key header).
 * 3. BYOK OpenAI-compatible API (OpenAI, Mistral, Groq, OpenRouter, LiteLLM).
 * 4. Local Ollama server on LAN (100% private).
 * 5. External Companion Verification App via Android ContentResolver.call() contract.
 */
class AiVerificationEngine(
    private val context: Context,
    private val secretStore: AiSecretStore,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun analyzeProgress(
        snapshot: ProgressSnapshot,
        config: AiProviderConfig
    ): Result<AiAnalysisResult> = withContext(Dispatchers.IO) {
        val sanitized = PayloadRedactor.sanitizeSnapshot(
            snapshot = snapshot,
            redactSensitive = config.redactSensitiveData,
            includeNotes = config.includeNotesSummary
        )
        val previewJson = json.encodeToString(sanitized)

        if (config.mode == AiBackendMode.DISABLED || !config.consentGranted) {
            return@withContext Result.success(
                runLocalHeuristicProgressAnalysis(sanitized, previewJson)
            )
        }

        val prompt = buildProgressPrompt(previewJson)
        dispatchToProvider(
            config = config,
            analysisType = AiAnalysisType.PROGRESS_REVIEW,
            prompt = prompt,
            sanitizedPreview = previewJson
        )
    }

    suspend fun verifyProof(
        input: ProofVerificationInput,
        config: AiProviderConfig
    ): Result<AiAnalysisResult> = withContext(Dispatchers.IO) {
        val sanitized = PayloadRedactor.sanitizeProofInput(
            input = input,
            redactSensitive = config.redactSensitiveData,
            includeOcrText = config.includeProofOcrText
        )
        val previewJson = json.encodeToString(sanitized)

        if (config.mode == AiBackendMode.DISABLED || !config.consentGranted) {
            return@withContext Result.success(
                runLocalHeuristicProofCheck(sanitized, previewJson)
            )
        }

        val prompt = buildProofPrompt(previewJson)
        dispatchToProvider(
            config = config,
            analysisType = AiAnalysisType.PROOF_VERIFICATION,
            prompt = prompt,
            sanitizedPreview = previewJson
        )
    }

    private fun dispatchToProvider(
        config: AiProviderConfig,
        analysisType: AiAnalysisType,
        prompt: String,
        sanitizedPreview: String
    ): Result<AiAnalysisResult> = runCatching {
        when (config.mode) {
            AiBackendMode.DISABLED -> error("AI backend is disabled")
            AiBackendMode.BYOK_GEMINI -> callGemini(config, analysisType, prompt, sanitizedPreview)
            AiBackendMode.BYOK_OPENAI_COMPATIBLE -> callOpenAiCompatible(config, analysisType, prompt, sanitizedPreview)
            AiBackendMode.LOCAL_OLLAMA -> callLocalOllama(config, analysisType, prompt, sanitizedPreview)
            AiBackendMode.COMPANION_VERIFICATION_APP -> callCompanionApp(config, analysisType, sanitizedPreview)
        }
    }

    private fun callGemini(
        config: AiProviderConfig,
        analysisType: AiAnalysisType,
        prompt: String,
        sanitizedPreview: String
    ): AiAnalysisResult {
        val apiKey = secretStore.readApiKey()?.takeIf { it.isNotBlank() }
            ?: error("Clé API Gemini manquante dans le coffre sécurisé.")
        val model = config.modelName.ifBlank { "gemini-2.5-flash" }
        val baseUrl = config.endpointUrl.ifBlank { "https://generativelanguage.googleapis.com" }.trimEnd('/')
        val url = "$baseUrl/v1beta/models/$model:generateContent"

        val bodyJson = buildJsonObject {
            put("contents", buildJsonArray {
                add(buildJsonObject {
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", prompt) })
                    })
                })
            })
            put("generationConfig", buildJsonObject {
                put("responseMimeType", "application/json")
            })
        }

        val req = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .post(bodyJson.toString().toRequestBody(jsonMediaType))
            .build()

        val rawResponse = httpClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("Gemini HTTP ${resp.code}: ${body.take(200)}")
            body
        }

        val root = json.parseToJsonElement(rawResponse).jsonObject
        val text = root["candidates"]?.jsonArray?.firstOrNull()
            ?.jsonObject?.get("content")?.jsonObject
            ?.get("parts")?.jsonArray?.firstOrNull()
            ?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull
            ?: error("Réponse Gemini vide.")

        return parseStructuredModelText(
            rawModelText = text,
            analysisType = analysisType,
            providerLabel = "Gemini ($model)",
            sanitizedPreview = sanitizedPreview
        )
    }

    private fun callOpenAiCompatible(
        config: AiProviderConfig,
        analysisType: AiAnalysisType,
        prompt: String,
        sanitizedPreview: String
    ): AiAnalysisResult {
        val apiKey = secretStore.readApiKey()?.takeIf { it.isNotBlank() }
            ?: error("Clé API manquante pour l'endpoint OpenAI-compatible.")
        val baseUrl = config.endpointUrl.ifBlank { "https://api.openai.com" }.trimEnd('/')
        val url = if (baseUrl.endsWith("/chat/completions")) baseUrl else "$baseUrl/v1/chat/completions"
        val model = config.modelName.ifBlank { "gpt-4o-mini" }

        val bodyJson = buildJsonObject {
            put("model", model)
            put("messages", buildJsonArray {
                add(buildJsonObject {
                    put("role", "system")
                    put("content", SYSTEM_INSTRUCTION_FR)
                })
                add(buildJsonObject {
                    put("role", "user")
                    put("content", prompt)
                })
            })
            put("response_format", buildJsonObject { put("type", "json_object") })
        }

        val req = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $apiKey")
            .post(bodyJson.toString().toRequestBody(jsonMediaType))
            .build()

        val rawResponse = httpClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("API HTTP ${resp.code}: ${body.take(200)}")
            body
        }

        val root = json.parseToJsonElement(rawResponse).jsonObject
        val text = root["choices"]?.jsonArray?.firstOrNull()
            ?.jsonObject?.get("message")?.jsonObject
            ?.get("content")?.jsonPrimitive?.contentOrNull
            ?: error("Réponse API vide.")

        return parseStructuredModelText(
            rawModelText = text,
            analysisType = analysisType,
            providerLabel = "API ($model)",
            sanitizedPreview = sanitizedPreview
        )
    }

    private fun callLocalOllama(
        config: AiProviderConfig,
        analysisType: AiAnalysisType,
        prompt: String,
        sanitizedPreview: String
    ): AiAnalysisResult {
        val baseUrl = config.endpointUrl.ifBlank { "http://127.0.0.1:11434" }.trimEnd('/')
        val model = config.modelName.ifBlank { "llama3.2" }

        val bodyJson = buildJsonObject {
            put("model", model)
            put("prompt", "$SYSTEM_INSTRUCTION_FR\n\n$prompt")
            put("stream", false)
            put("format", "json")
        }

        val req = Request.Builder()
            .url("$baseUrl/api/generate")
            .post(bodyJson.toString().toRequestBody(jsonMediaType))
            .build()

        val rawResponse = httpClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("Ollama HTTP ${resp.code}: ${body.take(200)}")
            body
        }

        val root = json.parseToJsonElement(rawResponse).jsonObject
        val text = root["response"]?.jsonPrimitive?.contentOrNull
            ?: error("Réponse Ollama vide.")

        return parseStructuredModelText(
            rawModelText = text,
            analysisType = analysisType,
            providerLabel = "Ollama Local ($model)",
            sanitizedPreview = sanitizedPreview
        )
    }

    /**
     * Local IPC contract for a third-party Companion Verification App installed on Android.
     * Authority convention: "<companionPackageName>.focusverifier"
     */
    private fun callCompanionApp(
        config: AiProviderConfig,
        analysisType: AiAnalysisType,
        sanitizedPreview: String
    ): AiAnalysisResult {
        val pkg = config.companionPackageName.trim()
        require(pkg.isNotEmpty()) { "Nom de package de l'app compagnon requis." }

        val authority = "$pkg.focusverifier"
        val uri = Uri.parse("content://$authority")
        val extras = Bundle().apply {
            putString("analysis_type", analysisType.name)
            putString("payload_json", sanitizedPreview)
        }
        val responseBundle = context.contentResolver.call(uri, "ANALYZE_FOCUS_DATA", null, extras)
            ?: error("App de vérification compagnon introuvable ou non compatible ($authority).")

        val rawJson = responseBundle.getString("result_json")
            ?: error("L'app compagnon n'a pas renvoyé de champ result_json.")

        return parseStructuredModelText(
            rawModelText = rawJson,
            analysisType = analysisType,
            providerLabel = "App Compagnon ($pkg)",
            sanitizedPreview = sanitizedPreview
        )
    }

    internal fun parseStructuredModelText(
        rawModelText: String,
        analysisType: AiAnalysisType,
        providerLabel: String,
        sanitizedPreview: String
    ): AiAnalysisResult {
        val cleaned = extractJsonObject(rawModelText)
        val parsed = runCatching {
            json.decodeFromString<StructuredAiJsonResponse>(cleaned)
        }.getOrElse {
            StructuredAiJsonResponse(
                verdict = VerificationVerdict.INCONCLUSIVE.name,
                confidenceScore = 50,
                summary = rawModelText.trim().take(500)
            )
        }

        val verdict = runCatching { VerificationVerdict.valueOf(parsed.verdict.uppercase()) }
            .getOrDefault(VerificationVerdict.INCONCLUSIVE)

        return AiAnalysisResult(
            id = UUID.randomUUID().toString(),
            createdAtEpochMs = System.currentTimeMillis(),
            analysisType = analysisType,
            providerLabel = providerLabel,
            verdict = verdict,
            confidenceScore = parsed.confidenceScore.coerceIn(0, 100),
            summary = parsed.summary.ifBlank { "Analyse terminée." },
            strengths = parsed.strengths,
            risks = parsed.risks,
            nextActions = parsed.nextActions,
            sanitizedPayloadPreview = sanitizedPreview
        )
    }

    internal fun runLocalHeuristicProgressAnalysis(
        snapshot: ProgressSnapshot,
        previewJson: String
    ): AiAnalysisResult {
        val strengths = mutableListOf<String>()
        val risks = mutableListOf<String>()
        val actions = mutableListOf<String>()

        if (snapshot.hiddenDistractionAppsCount > 0) {
            strengths += "${snapshot.hiddenDistractionAppsCount} applications de distraction masquées hors de vue sur le lanceur."
        } else {
            risks += "Aucune application de distraction n'est encore masquée."
            actions += "Ouvrez « Mes apps » pour masquer les réseaux sociaux et jeux."
        }

        if (snapshot.completedTasks > 0) {
            strengths += "${snapshot.completedTasks} tâches accomplies (Focus Score : ${snapshot.focusScorePercent} %)."
        } else {
            risks += "Aucune tâche terminée enregistrée sur les ${snapshot.periodDays} derniers jours."
            actions += "Planifiez 1 Tâche Ancre de 30–45 min dès demain matin."
        }

        if (snapshot.verifiedProofs > 0) {
            strengths += "${snapshot.verifiedProofs} preuves vérifiées archivées dans le coffre local."
        } else {
            actions += "Ajoutez une preuve L1 (note) ou L2 (photo/capture) à votre prochaine tâche."
        }

        if (snapshot.missedTasks > snapshot.completedTasks && snapshot.missedTasks > 0) {
            risks += "Taux de tâches manquées élevé (${snapshot.missedTasks}). Réduisez le nombre de créneaux quotidiens."
        }

        val verdict = when {
            snapshot.focusScorePercent >= 70 && snapshot.verifiedProofs > 0 -> VerificationVerdict.VERIFIED
            snapshot.activeGoals.isNotEmpty() -> VerificationVerdict.NEEDS_MORE_EVIDENCE
            else -> VerificationVerdict.INCONCLUSIVE
        }

        return AiAnalysisResult(
            id = UUID.randomUUID().toString(),
            createdAtEpochMs = System.currentTimeMillis(),
            analysisType = AiAnalysisType.PROGRESS_REVIEW,
            providerLabel = "Analyseur Local Hors-Ligne",
            verdict = verdict,
            confidenceScore = if (snapshot.completedTasks + snapshot.missedTasks > 0) 80 else 55,
            summary = "Bilan local sur ${snapshot.periodDays} jours : Focus Score ${snapshot.focusScorePercent} %, " +
                "${snapshot.completedTasks} tâches complétées, ${snapshot.hiddenDistractionAppsCount} distractions masquées. " +
                "Configurez une API IA (Gemini, OpenAI, Ollama) ou une app compagnon pour une analyse sémantique approfondie.",
            strengths = strengths,
            risks = risks,
            nextActions = actions,
            sanitizedPayloadPreview = previewJson
        )
    }

    internal fun runLocalHeuristicProofCheck(
        input: ProofVerificationInput,
        previewJson: String
    ): AiAnalysisResult {
        val hasText = input.redactedOcrOrNoteText.trim().length >= 20
        val activeEnough = input.activeDurationSec >= 300 || input.screenOffSec >= 600
        val verdict = when {
            hasText && activeEnough -> VerificationVerdict.VERIFIED
            hasText || activeEnough -> VerificationVerdict.NEEDS_MORE_EVIDENCE
            else -> VerificationVerdict.INCONCLUSIVE
        }
        val score = listOf(
            if (hasText) 45 else 10,
            if (activeEnough) 40 else 15,
            if (input.userInteractionCount > 0) 15 else 0
        ).sum().coerceIn(0, 100)

        return AiAnalysisResult(
            id = UUID.randomUUID().toString(),
            createdAtEpochMs = System.currentTimeMillis(),
            analysisType = AiAnalysisType.PROOF_VERIFICATION,
            providerLabel = "Vérificateur Local Hors-Ligne",
            verdict = verdict,
            confidenceScore = score,
            summary = "Vérification locale de la preuve pour « ${input.taskTitle} » (niveau ${input.proofLevel.name}).",
            strengths = listOfNotNull(
                if (hasText) "Contenu textuel/OCR substantiel présent." else null,
                if (activeEnough) "Durée d'effort cohérente (${input.activeDurationSec / 60} min actif)." else null
            ),
            risks = listOfNotNull(
                if (!hasText) "Texte de preuve trop court (< 20 caractères)." else null,
                if (!activeEnough) "Temps d'exécution enregistré faible." else null
            ),
            nextActions = listOf("Activez une API IA BYOK ou une app compagnon pour évaluer la pertinence métier de la preuve."),
            sanitizedPayloadPreview = previewJson
        )
    }

    private fun extractJsonObject(raw: String): String {
        val trimmed = raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        return if (start >= 0 && end > start) trimmed.substring(start, end + 1) else trimmed
    }

    private fun buildProgressPrompt(payloadJson: String): String = """
        Analyse cet instantané anonymisé d'avancement dans Focus Launcher et réponds UNIQUEMENT en JSON valide respectant exactement ce schéma :
        {
          "verdict": "VERIFIED | NEEDS_MORE_EVIDENCE | INCONCLUSIVE",
          "confidenceScore": 0-100,
          "summary": "Synthèse concise en français (2-3 phrases)",
          "strengths": ["point fort 1", "..."],
          "risks": ["risque ou dérive 1", "..."],
          "nextActions": ["action concrète pour demain 1", "..."]
        }
        Données JSON :
        $payloadJson
    """.trimIndent()

    private fun buildProofPrompt(payloadJson: String): String = """
        Vérifie si cette preuve anonymisée démontre l'accomplissement de la tâche et réponds UNIQUEMENT en JSON valide respectant exactement ce schéma :
        {
          "verdict": "VERIFIED | NEEDS_MORE_EVIDENCE | INCONCLUSIVE",
          "confidenceScore": 0-100,
          "summary": "Évaluation objective en français",
          "strengths": ["élément probant 1"],
          "risks": ["limite ou manque éventuel 1"],
          "nextActions": ["recommandation 1"]
        }
        Preuve JSON :
        $payloadJson
    """.trimIndent()

    private companion object {
        const val SYSTEM_INSTRUCTION_FR =
            "Tu es un coach de concentration rigoureux et bienveillant intégré à Focus Launcher. Réponds exclusivement en JSON valide en français."
    }
}
