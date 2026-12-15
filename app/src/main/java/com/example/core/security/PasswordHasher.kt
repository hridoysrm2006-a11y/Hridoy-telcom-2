package com.example.core.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordHasher {
    private const val ITERATIONS = 65_536
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private val secureRandom = SecureRandom()

    fun generateSalt(): String {
        val bytes = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun hashPassword(password: String, saltBase64: String): String {
        val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val hash = factory.generateSecret(spec).encoded
            Base64.encodeToString(hash, Base64.NO_WRAP)
        } finally {
            spec.clearPassword()
        }
    }

    fun verifyPassword(password: String, saltBase64: String, expectedHashBase64: String): Boolean {
        val computedHash = hashPassword(password, saltBase64)
        val a = Base64.decode(computedHash, Base64.NO_WRAP)
        val b = Base64.decode(expectedHashBase64, Base64.NO_WRAP)
        return MessageDigest.isEqual(a, b)
    }

    /**
     * Generates a random, opaque token for Digital Customer Card QR codes.
     * Never encodes raw mobile numbers, addresses, or sensitive personal data.
     */
    fun generateOpaqueQrToken(): String {
        val randomBytes = ByteArray(16)
        secureRandom.nextBytes(randomBytes)
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(randomBytes + UUID.randomUUID().toString().toByteArray())
        return "HTC-" + digest.take(12).joinToString("") { "%02X".format(it) }
    }
}
