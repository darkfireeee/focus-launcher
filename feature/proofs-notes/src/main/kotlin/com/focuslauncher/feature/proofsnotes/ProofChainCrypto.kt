package com.focuslauncher.feature.proofsnotes

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.focuslauncher.core.data.db.entity.ProofArtifactEntity
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.Signature
import java.security.spec.ECGenParameterSpec

/**
 * Two-stage purge-safe cryptographic proof hash chain:
 * Stage 1: contentSha256 = SHA-256(raw media bytes OR canonical UTF-8 note payload)
 * Stage 2: chainHash = SHA-256(prevChainHash | capturedAtMs | goalId | taskId | contentSha256 | bootCount | monotonicElapsedMs)
 * Because chainHash commits to contentSha256 (not raw bytes on disk), chain integrity remains
 * verifiable indefinitely even after 30-day WebP media purge.
 */
object ProofChainCrypto {

    const val GENESIS_HASH = "GENESIS_FOCUS_LAUNCHER_V1"

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun computeChainHash(
        prevChainHash: String,
        capturedAtMs: Long,
        goalId: String?,
        taskId: String?,
        contentSha256: String,
        bootCount: Int,
        monotonicElapsedMs: Long
    ): String {
        val canonical = listOf(
            prevChainHash,
            capturedAtMs.toString(),
            goalId.orEmpty(),
            taskId.orEmpty(),
            contentSha256,
            bootCount.toString(),
            monotonicElapsedMs.toString()
        ).joinToString("|")
        return sha256Hex(canonical.toByteArray(Charsets.UTF_8))
    }

    fun verifyChain(chronologicalOldestFirst: List<ProofArtifactEntity>): Boolean {
        var expectedPrev = GENESIS_HASH
        for (proof in chronologicalOldestFirst) {
            if (proof.prevChainHash != expectedPrev) return false
            val recomputed = computeChainHash(
                prevChainHash = proof.prevChainHash,
                capturedAtMs = proof.capturedAtMs,
                goalId = proof.goalId,
                taskId = proof.taskId,
                contentSha256 = proof.contentSha256,
                bootCount = proof.bootCount,
                monotonicElapsedMs = proof.monotonicElapsedMs
            )
            if (recomputed != proof.chainHash) return false
            expectedPrev = proof.chainHash
        }
        return true
    }

    fun signChainHashWithKeystore(chainHash: String): String? = runCatching {
        val ks = KeyStore.getInstance(KEYSTORE_NAME).apply { load(null) }
        if (!ks.containsAlias(SIGNING_ALIAS)) {
            val kpg = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, KEYSTORE_NAME)
            val spec = KeyGenParameterSpec.Builder(
                SIGNING_ALIAS,
                KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
            )
                .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
                .setDigests(KeyProperties.DIGEST_SHA256)
                .build()
            kpg.initialize(spec)
            kpg.generateKeyPair()
        }
        val entry = ks.getEntry(SIGNING_ALIAS, null) as KeyStore.PrivateKeyEntry
        val sig = Signature.getInstance("SHA256withECDSA").apply {
            initSign(entry.privateKey)
            update(chainHash.toByteArray(Charsets.UTF_8))
        }.sign()
        Base64.encodeToString(sig, Base64.NO_WRAP)
    }.getOrNull()

    private const val KEYSTORE_NAME = "AndroidKeyStore"
    private const val SIGNING_ALIAS = "focus_proof_chain_ecdsa_v1"
}
