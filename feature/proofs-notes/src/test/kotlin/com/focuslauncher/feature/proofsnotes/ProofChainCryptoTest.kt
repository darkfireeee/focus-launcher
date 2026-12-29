package com.focuslauncher.feature.proofsnotes

import com.focuslauncher.core.data.db.entity.NoteEntity
import com.focuslauncher.core.data.db.entity.ProofArtifactEntity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProofChainCryptoTest {

    @Test
    fun twoStageChainSurvivesMediaPurgeAndDetectsTampering() {
        val sha1 = ProofChainCrypto.sha256Hex("photo_bytes_1".toByteArray())
        val ch1 = ProofChainCrypto.computeChainHash(
            prevChainHash = ProofChainCrypto.GENESIS_HASH,
            capturedAtMs = 1_700_000_000_000L,
            goalId = "g1",
            taskId = "t1",
            contentSha256 = sha1,
            bootCount = 3,
            monotonicElapsedMs = 50_000L
        )
        val p1 = ProofArtifactEntity(
            id = "p1",
            goalId = "g1",
            taskId = "t1",
            level = "L2_PHOTO_OR_SCREENSHOT",
            mediaRelativePath = null, // Purged after 30 days
            contentSha256 = sha1,
            bootCount = 3,
            monotonicElapsedMs = 50_000L,
            prevChainHash = ProofChainCrypto.GENESIS_HASH,
            chainHash = ch1,
            isMediaPurged = true,
            capturedAtMs = 1_700_000_000_000L
        )

        val sha2 = ProofChainCrypto.sha256Hex("note_proof_2".toByteArray())
        val ch2 = ProofChainCrypto.computeChainHash(
            prevChainHash = ch1,
            capturedAtMs = 1_700_000_060_000L,
            goalId = "g1",
            taskId = "t2",
            contentSha256 = sha2,
            bootCount = 3,
            monotonicElapsedMs = 110_000L
        )
        val p2 = ProofArtifactEntity(
            id = "p2",
            goalId = "g1",
            taskId = "t2",
            level = "L1_NOTE_CHECKLIST",
            contentSha256 = sha2,
            bootCount = 3,
            monotonicElapsedMs = 110_000L,
            prevChainHash = ch1,
            chainHash = ch2,
            capturedAtMs = 1_700_000_060_000L
        )

        assertTrue(ProofChainCrypto.verifyChain(listOf(p1, p2)))

        // Tampering with capturedAtMs invalidates chain immediately
        val tampered = p1.copy(capturedAtMs = p1.capturedAtMs + 1000L)
        assertFalse(ProofChainCrypto.verifyChain(listOf(tampered, p2)))
    }

    @Test
    fun obsidianMarkdownIncludesYamlFrontmatterAndWikilinks() {
        val md = ObsidianMarkdownExporter.toObsidianMarkdown(
            note = NoteEntity("n1", "Session Kotlin", "Terminé le module VPN.", true, null, 1_700_000_000_000L, 1_700_000_000_000L),
            linkedGoalTitles = listOf("Livrer Focus Launcher"),
            linkedProofIds = listOf("p1")
        )
        assertTrue(md.contains("---"))
        assertTrue(md.contains("[[Livrer Focus Launcher]]"))
        assertTrue(md.contains("[[proof-p1]]"))
    }
}
