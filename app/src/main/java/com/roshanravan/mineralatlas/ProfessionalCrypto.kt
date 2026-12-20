package com.roshanravan.mineralatlas

import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Authenticated AES-256-GCM encryption for confidential professional records
 * (purchase cost basis, internal notes, counterparty notes, and passphrase-protected full backups).
 *
 * - On Android runtime: uses hardware/TEE-backed AndroidKeyStore (`mineralatlas_prof_vault_v1`)
 *   with a fresh 96-bit random IV per encryption call.
 * - For protected full backups and JVM tests: derives a 256-bit AES key via PBKDF2WithHmacSHA256
 *   with a random 128-bit salt and 120,000 iterations.
 */
internal data class EncryptedEnvelope(
    val ciphertextB64: String,
    val ivB64: String,
    val keyAlias: String,
    val saltB64: String = "",
)

internal interface ProfessionalCipher {
    val keyAlias: String
    fun encrypt(plaintext: String): EncryptedEnvelope
    fun decrypt(envelope: EncryptedEnvelope): String
}

internal object ProfessionalCrypto {
    const val KEYSTORE_ALIAS = "mineralatlas_prof_vault_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val IV_BYTES = 12
    private const val SALT_BYTES = 16
    private const val PBKDF2_ITERATIONS = 120_000
    private val rng = SecureRandom()

    fun sha256Hex(raw: String): String = sha256Hex(raw.toByteArray(Charsets.UTF_8))

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun encryptWithKey(key: SecretKey, plaintext: String, alias: String, saltB64: String = ""): EncryptedEnvelope {
        val iv = ByteArray(IV_BYTES).also { rng.nextBytes(it) }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ct = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val enc = Base64.getEncoder()
        return EncryptedEnvelope(
            ciphertextB64 = enc.encodeToString(ct),
            ivB64 = enc.encodeToString(iv),
            keyAlias = alias,
            saltB64 = saltB64,
        )
    }

    fun decryptWithKey(key: SecretKey, envelope: EncryptedEnvelope): String {
        val dec = Base64.getDecoder()
        val iv = dec.decode(envelope.ivB64)
        val ct = dec.decode(envelope.ciphertextB64)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        return String(cipher.doFinal(ct), Charsets.UTF_8)
    }

    /** Passphrase-based AES-256-GCM envelope for explicit Protected Full Backup export/restore. */
    fun encryptForBackup(plaintext: String, passphrase: CharArray): EncryptedEnvelope {
        require(passphrase.size >= 8) { "Backup passphrase must be at least 8 characters" }
        val salt = ByteArray(SALT_BYTES).also { rng.nextBytes(it) }
        val key = deriveKey(passphrase, salt)
        return encryptWithKey(
            key = key,
            plaintext = plaintext,
            alias = "pbkdf2-sha256-$PBKDF2_ITERATIONS",
            saltB64 = Base64.getEncoder().encodeToString(salt),
        )
    }

    fun decryptFromBackup(envelope: EncryptedEnvelope, passphrase: CharArray): String {
        require(envelope.saltB64.isNotBlank()) { "Missing backup salt" }
        val salt = Base64.getDecoder().decode(envelope.saltB64)
        val key = deriveKey(passphrase, salt)
        return decryptWithKey(key, envelope)
    }

    private fun deriveKey(passphrase: CharArray, salt: ByteArray): SecretKey {
        val spec = PBEKeySpec(passphrase, salt, PBKDF2_ITERATIONS, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val encoded = factory.generateSecret(spec).encoded
        return SecretKeySpec(encoded, "AES")
    }

    fun createJvmTestCipher(): ProfessionalCipher {
        val gen = KeyGenerator.getInstance("AES").apply { init(256, rng) }
        val key = gen.generateKey()
        return object : ProfessionalCipher {
            override val keyAlias: String = "jvm-ephemeral-test"
            override fun encrypt(plaintext: String): EncryptedEnvelope =
                encryptWithKey(key, plaintext, keyAlias)

            override fun decrypt(envelope: EncryptedEnvelope): String =
                decryptWithKey(key, envelope)
        }
    }

    /**
     * AndroidKeyStore AES-256-GCM cipher. Uses reflection-free KeyGenParameterSpec on Android API 26+.
     */
    fun createAndroidKeystoreCipher(): ProfessionalCipher = object : ProfessionalCipher {
        override val keyAlias: String = KEYSTORE_ALIAS

        private fun getOrCreateKey(): SecretKey {
            val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            (ks.getKey(keyAlias, null) as? SecretKey)?.let { return it }
            val keyGen = KeyGenerator.getInstance(
                android.security.keystore.KeyProperties.KEY_ALGORITHM_AES,
                "AndroidKeyStore",
            )
            val spec = android.security.keystore.KeyGenParameterSpec.Builder(
                keyAlias,
                android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or
                    android.security.keystore.KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
            keyGen.init(spec)
            return keyGen.generateKey()
        }

        override fun encrypt(plaintext: String): EncryptedEnvelope {
            val key = getOrCreateKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val ct = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            val enc = Base64.getEncoder()
            return EncryptedEnvelope(
                ciphertextB64 = enc.encodeToString(ct),
                ivB64 = enc.encodeToString(iv),
                keyAlias = keyAlias,
            )
        }

        override fun decrypt(envelope: EncryptedEnvelope): String {
            val key = getOrCreateKey()
            return decryptWithKey(key, envelope)
        }
    }
}
