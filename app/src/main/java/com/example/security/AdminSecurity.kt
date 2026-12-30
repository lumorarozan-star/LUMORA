package com.example.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Cryptographic Admin Passphrase manager.
 * - Zero hardcoded passwords, PINs, or secrets in source code.
 * - Developer (ROZAN) sets their own passphrase securely on first launch of Admin Book Manager.
 * - Passphrase is derived with PBKDF2WithHmacSHA256 + random 16-byte salt + 120,000 iterations.
 * - Constant-time comparison prevents timing leaks.
 */
object AdminSecurity {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    const val MIN_PASSPHRASE_LENGTH = 6

    data class HashedCredential(
        val saltBase64: String,
        val hashBase64: String,
    )

    fun createCredential(passphrase: String): HashedCredential {
        require(passphrase.length >= MIN_PASSPHRASE_LENGTH) {
            "Passphrase must be at least $MIN_PASSPHRASE_LENGTH characters."
        }
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val hash = deriveKey(passphrase.toCharArray(), salt)
        return HashedCredential(
            saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP),
            hashBase64 = Base64.encodeToString(hash, Base64.NO_WRAP),
        )
    }

    fun verify(passphrase: String, saltBase64: String, expectedHashBase64: String): Boolean {
        if (passphrase.isEmpty() || saltBase64.isBlank() || expectedHashBase64.isBlank()) return false
        return runCatching {
            val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
            val expected = Base64.decode(expectedHashBase64, Base64.NO_WRAP)
            val actual = deriveKey(passphrase.toCharArray(), salt)
            MessageDigest.isEqual(expected, actual)
        }.getOrDefault(false)
    }

    private fun deriveKey(password: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password, salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(ALGORITHM)
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
