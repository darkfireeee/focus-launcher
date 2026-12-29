package com.focuslauncher.core.ai

import com.focuslauncher.core.domain.model.ProgressSnapshot
import com.focuslauncher.core.domain.model.ProofVerificationInput

/**
 * Local privacy sanitizer applied BEFORE any payload is sent to an external AI API
 * or a companion verification app.
 */
object PayloadRedactor {
    private val emailRegex = Regex("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}")
    private val phoneRegex = Regex("(?<!\\d)(?:\\+?\\d[\\s.-]?){8,15}(?!\\d)")
    private val bearerRegex = Regex("(?i)(bearer\\s+|sk-[a-z0-9_-]{8,}|AIza[0-9A-Za-z_-]{20,})")
    private val urlQueryRegex = Regex("(https?://[^\\s?]+)\\?[^\\s]+")

    fun redactText(raw: String): String {
        return raw
            .replace(bearerRegex, "[SECRET_MASQUE]")
            .replace(emailRegex, "[EMAIL_MASQUE]")
            .replace(urlQueryRegex, "$1?[PARAMS_MASQUES]")
            .replace(phoneRegex, "[TEL_MASQUE]")
    }

    fun sanitizeSnapshot(
        snapshot: ProgressSnapshot,
        redactSensitive: Boolean,
        includeNotes: Boolean
    ): ProgressSnapshot {
        val goals = snapshot.activeGoals.map { goal ->
            if (redactSensitive) {
                goal.copy(
                    title = redactText(goal.title),
                    description = redactText(goal.description)
                )
            } else {
                goal
            }
        }
        val notes = if (!includeNotes) {
            emptyList()
        } else if (redactSensitive) {
            snapshot.recentNoteExcerpts.map(::redactText)
        } else {
            snapshot.recentNoteExcerpts
        }
        return snapshot.copy(activeGoals = goals, recentNoteExcerpts = notes)
    }

    fun sanitizeProofInput(
        input: ProofVerificationInput,
        redactSensitive: Boolean,
        includeOcrText: Boolean
    ): ProofVerificationInput {
        val text = when {
            !includeOcrText -> "[TEXTE_OCR_NON_TRANSMIS]"
            redactSensitive -> redactText(input.redactedOcrOrNoteText)
            else -> input.redactedOcrOrNoteText
        }
        return input.copy(
            goalTitle = if (redactSensitive) redactText(input.goalTitle) else input.goalTitle,
            taskTitle = if (redactSensitive) redactText(input.taskTitle) else input.taskTitle,
            redactedOcrOrNoteText = text
        )
    }
}
