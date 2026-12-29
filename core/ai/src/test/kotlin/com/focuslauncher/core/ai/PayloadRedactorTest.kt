package com.focuslauncher.core.ai

import com.focuslauncher.core.domain.model.GoalSummary
import com.focuslauncher.core.domain.model.ProgressSnapshot
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PayloadRedactorTest {

    @Test
    fun redactsEmailsPhonesTokensAndQueryParams() {
        val raw = "Contact jean.dupont@example.com ou +225 07 01 02 03 04 avec Bearer sk-1234567890abcdef et https://app.test/auth?token=secret99"
        val redacted = PayloadRedactor.redactText(raw)

        assertFalse(redacted.contains("jean.dupont@example.com"))
        assertFalse(redacted.contains("07 01 02 03 04"))
        assertFalse(redacted.contains("sk-1234567890abcdef"))
        assertFalse(redacted.contains("token=secret99"))
        assertTrue(redacted.contains("[EMAIL_MASQUE]"))
        assertTrue(redacted.contains("[TEL_MASQUE]"))
        assertTrue(redacted.contains("[SECRET_MASQUE]"))
        assertTrue(redacted.contains("[PARAMS_MASQUES]"))
    }

    @Test
    fun sanitizeSnapshotDropsNotesWhenDisabled() {
        val snap = ProgressSnapshot(
            generatedAtEpochMs = 1L,
            periodDays = 7,
            focusScorePercent = 85,
            totalFocusMinutes = 180,
            completedTasks = 6,
            missedTasks = 1,
            verifiedProofs = 4,
            distractionBlocksTriggered = 9,
            hiddenDistractionAppsCount = 5,
            activeGoals = listOf(GoalSummary("g1", "Email pro test@corp.org", "", null, 4, 50)),
            recentNoteExcerpts = listOf("Note privée")
        )

        val sanitized = PayloadRedactor.sanitizeSnapshot(
            snapshot = snap,
            redactSensitive = true,
            includeNotes = false
        )

        assertTrue(sanitized.recentNoteExcerpts.isEmpty())
        assertTrue(sanitized.activeGoals.first().title.contains("[EMAIL_MASQUE]"))
    }
}
