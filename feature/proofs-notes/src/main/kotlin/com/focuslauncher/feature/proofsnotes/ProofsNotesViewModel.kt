package com.focuslauncher.feature.proofsnotes

import android.content.Context
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.focuslauncher.core.ai.AiVerificationEngine
import com.focuslauncher.core.ai.PayloadRedactor
import com.focuslauncher.core.data.db.dao.GoalTaskDao
import com.focuslauncher.core.data.db.dao.ProofNoteDao
import com.focuslauncher.core.data.db.entity.EntityLinkEntity
import com.focuslauncher.core.data.db.entity.GoalEntity
import com.focuslauncher.core.data.db.entity.NoteEntity
import com.focuslauncher.core.data.db.entity.ProofArtifactEntity
import com.focuslauncher.core.data.repository.FocusDashboardRepository
import com.focuslauncher.core.data.store.LauncherPreferencesStore
import com.focuslauncher.core.domain.model.ProofLevel
import com.focuslauncher.core.domain.model.ProofVerificationInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class ProofsNotesUiState(
    val proofs: List<ProofArtifactEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val searchQuery: String = "",
    val searchResults: List<NoteEntity> = emptyList(),
    val chainVerifiedValid: Boolean? = null,
    val statusMessage: String? = null,
    val obsidianPreview: String? = null
)

class ProofsNotesViewModel(
    private val context: Context,
    private val proofNoteDao: ProofNoteDao,
    private val goalTaskDao: GoalTaskDao,
    private val dashboardRepository: FocusDashboardRepository,
    private val preferencesStore: LauncherPreferencesStore,
    private val aiEngine: AiVerificationEngine
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val searchResults = MutableStateFlow<List<NoteEntity>>(emptyList())
    private val chainVerified = MutableStateFlow<Boolean?>(null)
    private val statusMessage = MutableStateFlow<String?>(null)
    private val obsidianPreview = MutableStateFlow<String?>(null)

    private var pendingPhotoFile: File? = null

    val uiState: StateFlow<ProofsNotesUiState> = combine(
        proofNoteDao.observeProofs(),
        proofNoteDao.observeNotes(),
        goalTaskDao.observeActiveGoals(),
        searchQuery,
        searchResults,
        chainVerified,
        statusMessage,
        obsidianPreview
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val proofs = values[0] as List<ProofArtifactEntity>
        @Suppress("UNCHECKED_CAST")
        val notes = values[1] as List<NoteEntity>
        @Suppress("UNCHECKED_CAST")
        val goals = values[2] as List<GoalEntity>
        val query = values[3] as String
        @Suppress("UNCHECKED_CAST")
        val hits = values[4] as List<NoteEntity>
        val chainOk = values[5] as Boolean?
        val status = values[6] as String?
        val obsidian = values[7] as String?

        ProofsNotesUiState(
            proofs = proofs,
            notes = notes,
            goals = goals,
            searchQuery = query,
            searchResults = if (query.isBlank()) notes else hits,
            chainVerifiedValid = chainOk,
            statusMessage = status,
            obsidianPreview = obsidian
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProofsNotesUiState()
    )

    fun onSearchNotes(query: String) {
        searchQuery.value = query
        viewModelScope.launch {
            if (query.isBlank()) {
                searchResults.value = emptyList()
                return@launch
            }
            val cleaned = query.trim().replace(Regex("[^\\p{L}\\p{N}\\s]"), "")
            if (cleaned.isEmpty()) {
                searchResults.value = emptyList()
                return@launch
            }
            val fts = "$cleaned*"
            searchResults.value = runCatching {
                proofNoteDao.searchNotesFts(fts)
            }.getOrElse {
                uiState.value.notes.filter {
                    it.title.contains(query, ignoreCase = true) ||
                        it.markdownBody.contains(query, ignoreCase = true)
                }
            }
        }
    }

    fun prepareLiveCameraPhotoUri(): Uri {
        val vaultDir = File(context.filesDir, "proof_vault").apply {
            mkdirs()
            File(this, ".nomedia").createNewFile()
        }
        val photoFile = File(vaultDir, "proof_${System.currentTimeMillis()}.jpg")
        pendingPhotoFile = photoFile
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile
        )
    }

    fun onLiveCameraPhotoCaptured(success: Boolean, goalId: String?, captionOrOcr: String) {
        val file = pendingPhotoFile
        pendingPhotoFile = null
        if (!success || file == null || !file.exists()) {
            statusMessage.value = "Capture photo annulée."
            return
        }
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) { file.readBytes() }
            val redactedText = PayloadRedactor.redactText(captionOrOcr)
            recordProofInternal(
                goalId = goalId,
                level = ProofLevel.L2_PHOTO_OR_SCREENSHOT,
                mediaRelativePath = "proof_vault/${file.name}",
                redactedOcrText = redactedText,
                notePayload = redactedText,
                contentBytes = bytes
            )
            statusMessage.value = "Photo live archivée dans le coffre (.nomedia) + chaîne cryptographique signée !"
        }
    }

    fun recordNoteProof(goalId: String?, title: String, markdownBody: String) {
        if (title.isBlank() || markdownBody.isBlank()) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val noteId = UUID.randomUUID().toString()
            val redacted = PayloadRedactor.redactText(markdownBody.trim())
            val note = NoteEntity(
                id = noteId,
                title = title.trim(),
                markdownBody = markdownBody.trim(),
                isProofNote = true,
                createdAtMs = now,
                updatedAtMs = now
            )
            proofNoteDao.upsertNote(note)

            val proofId = recordProofInternal(
                goalId = goalId,
                level = ProofLevel.L1_NOTE_CHECKLIST,
                mediaRelativePath = null,
                redactedOcrText = redacted,
                notePayload = "${title.trim()}\n$redacted",
                contentBytes = "${title.trim()}\n$redacted".toByteArray(Charsets.UTF_8)
            )

            proofNoteDao.upsertEntityLink(
                EntityLinkEntity(
                    id = UUID.randomUUID().toString(),
                    sourceType = "NOTE",
                    sourceId = noteId,
                    targetType = "PROOF",
                    targetId = proofId,
                    relation = "PROVES",
                    createdAtMs = now
                )
            )
            if (goalId != null) {
                proofNoteDao.upsertEntityLink(
                    EntityLinkEntity(
                        id = UUID.randomUUID().toString(),
                        sourceType = "NOTE",
                        sourceId = noteId,
                        targetType = "GOAL",
                        targetId = goalId,
                        relation = "SUPPORTS",
                        createdAtMs = now
                    )
                )
            }
            statusMessage.value = "Note-preuve enregistrée, indexée (@Fts4) et scellée dans la chaîne cryptographique."
        }
    }

    fun saveStandardNote(goalId: String?, title: String, body: String) {
        if (title.isBlank() || body.isBlank()) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val noteId = UUID.randomUUID().toString()
            proofNoteDao.upsertNote(
                NoteEntity(
                    id = noteId,
                    title = title.trim(),
                    markdownBody = body.trim(),
                    isProofNote = false,
                    createdAtMs = now,
                    updatedAtMs = now
                )
            )
            if (goalId != null) {
                proofNoteDao.upsertEntityLink(
                    EntityLinkEntity(
                        id = UUID.randomUUID().toString(),
                        sourceType = "NOTE",
                        sourceId = noteId,
                        targetType = "GOAL",
                        targetId = goalId,
                        relation = "ATTACHED_TO",
                        createdAtMs = now
                    )
                )
            }
            statusMessage.value = "Note reliée enregistrée et indexée dans NoteFts."
        }
    }

    fun verifyCryptographicChain() {
        viewModelScope.launch {
            val chronological = uiState.value.proofs.sortedBy { it.capturedAtMs }
            val valid = ProofChainCrypto.verifyChain(chronological)
            chainVerified.value = valid
            statusMessage.value = if (valid) {
                "Chaîne de preuves INTÈGRE (${chronological.size} preuves vérifiées)."
            } else {
                "ALERTE : rupture détectée dans la chaîne cryptographique !"
            }
        }
    }

    fun evaluateProofWithAi(proof: ProofArtifactEntity) {
        viewModelScope.launch {
            val prefs = preferencesStore.preferences.first()
            val goalTitle = uiState.value.goals.firstOrNull { it.id == proof.goalId }?.title ?: "Objectif actif"
            val input = ProofVerificationInput(
                proofId = proof.id,
                goalTitle = goalTitle,
                taskTitle = proof.notePayload.lineSequence().firstOrNull().orEmpty().ifBlank { "Preuve ${proof.level}" },
                proofLevel = runCatching { ProofLevel.valueOf(proof.level) }.getOrDefault(ProofLevel.L1_NOTE_CHECKLIST),
                redactedOcrOrNoteText = proof.redactedOcrText.ifBlank { proof.notePayload },
                activeDurationSec = 1800,
                screenOffSec = 0,
                userInteractionCount = 10
            )
            val res = aiEngine.verifyProof(input, prefs.aiProviderConfig)
            res.fold(
                onSuccess = { report ->
                    dashboardRepository.saveAiReport(report)
                    statusMessage.value = "IA (${report.providerLabel}) : ${report.verdict.name} (${report.confidenceScore} %) — ${report.summary}"
                },
                onFailure = { err ->
                    statusMessage.value = "Échec évaluation IA : ${err.message}"
                }
            )
        }
    }

    fun previewObsidianExport(note: NoteEntity) {
        val goals = uiState.value.goals.map { it.title }.take(1)
        obsidianPreview.value = ObsidianMarkdownExporter.toObsidianMarkdown(note, linkedGoalTitles = goals)
    }

    fun dismissObsidianPreview() {
        obsidianPreview.value = null
    }

    private suspend fun recordProofInternal(
        goalId: String?,
        level: ProofLevel,
        mediaRelativePath: String?,
        redactedOcrText: String,
        notePayload: String,
        contentBytes: ByteArray
    ): String = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val prev = proofNoteDao.getLatestProofOnce()?.chainHash ?: ProofChainCrypto.GENESIS_HASH
        val contentSha = ProofChainCrypto.sha256Hex(contentBytes)
        val bootCount = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)
        }.getOrDefault(0)
        val monotonic = SystemClock.elapsedRealtime()
        val chainHash = ProofChainCrypto.computeChainHash(
            prevChainHash = prev,
            capturedAtMs = now,
            goalId = goalId,
            taskId = null,
            contentSha256 = contentSha,
            bootCount = bootCount,
            monotonicElapsedMs = monotonic
        )
        val signature = ProofChainCrypto.signChainHashWithKeystore(chainHash)
        val id = UUID.randomUUID().toString()
        proofNoteDao.upsertProof(
            ProofArtifactEntity(
                id = id,
                goalId = goalId,
                taskId = null,
                level = level.name,
                mediaRelativePath = mediaRelativePath,
                redactedOcrText = redactedOcrText,
                notePayload = notePayload,
                contentSha256 = contentSha,
                bootCount = bootCount,
                monotonicElapsedMs = monotonic,
                prevChainHash = prev,
                chainHash = chainHash,
                signatureB64 = signature,
                corroborationScore = if (level == ProofLevel.L2_PHOTO_OR_SCREENSHOT) 85 else 75,
                capturedAtMs = now
            )
        )
        id
    }

    class Factory(
        private val context: Context,
        private val proofNoteDao: ProofNoteDao,
        private val goalTaskDao: GoalTaskDao,
        private val dashboardRepository: FocusDashboardRepository,
        private val preferencesStore: LauncherPreferencesStore,
        private val aiEngine: AiVerificationEngine
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ProofsNotesViewModel(
                context, proofNoteDao, goalTaskDao, dashboardRepository, preferencesStore, aiEngine
            ) as T
        }
    }
}
