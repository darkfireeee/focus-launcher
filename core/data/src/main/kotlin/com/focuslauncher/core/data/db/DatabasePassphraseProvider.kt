package com.focuslauncher.core.data.db

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface DatabasePassphraseProvider {
    fun getOrCreatePassphrase(): ByteArray
}

/**
 * Generates a random 32-byte SQLCipher key wrapped by an AES-256-GCM key inside AndroidKeyStore.
 * Gracefully recovers if KeyPermanentlyInvalidatedException occurs (never leaves the launcher bricked).
 */
class KeystoreDatabasePassphraseProvider(
    private val context: Context
) : DatabasePassphraseProvider {

    private val prefs by lazy {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    override fun getOrCreatePassphrase(): ByteArray {
        val existingCiphertext = prefs.getString(KEY_WRAPPED_SECRET, null)
        val existingIv = prefs.getString(KEY_IV, null)
        if (existingCiphertext != null && existingIv != null) {
            try {
                return decrypt(
                    ciphertext = Base64.decode(existingCiphertext, Base64.NO_WRAP),
                    iv = Base64.decode(existingIv, Base64.NO_WRAP)
                )
            } catch (_: KeyPermanentlyInvalidatedException) {
                resetKeyMaterial()
            } catch (_: Exception) {
                resetKeyMaterial()
            }
        }

        val fresh = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val (ciphertext, iv) = encrypt(fresh)
        prefs.edit()
            .putString(KEY_WRAPPED_SECRET, Base64.encodeToString(ciphertext, Base64.NO_WRAP))
            .putString(KEY_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
            .apply()
        return fresh
    }

    private fun getOrCreateMasterKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun encrypt(plain: ByteArray): Pair<ByteArray, ByteArray> {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateMasterKey())
        return cipher.doFinal(plain) to cipher.iv
    }

    private fun decrypt(ciphertext: ByteArray, iv: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateMasterKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(ciphertext)
    }

    private fun resetKeyMaterial() {
        runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS)
            }
        }
        prefs.edit().clear().apply()
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "focus_launcher_sqlcipher_master_v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val PREFS_NAME = "focus_vault_keywrap"
        const val KEY_WRAPPED_SECRET = "wrapped_secret"
        const val KEY_IV = "wrapped_iv"
    }
}
