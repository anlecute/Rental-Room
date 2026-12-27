package com.example.rentalapp.data.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

object TenantPasswordHasher {
    private const val ITERATIONS = 120_000
    private const val SALT_BYTES = 16

    fun create(password: String): Pair<String, String> {
        val salt = ByteArray(SALT_BYTES).also(SecureRandom()::nextBytes)
        return encode(salt) to encode(derive(password, salt))
    }

    fun verify(password: String, encodedSalt: String, encodedHash: String): Boolean {
        val salt = decode(encodedSalt) ?: return false
        val expected = decode(encodedHash) ?: return false
        val actual = derive(password, salt)
        return MessageDigest.isEqual(expected, actual)
    }

    private fun derive(password: String, salt: ByteArray): ByteArray {
        val passwordBytes = password.toByteArray(Charsets.UTF_8)
        return try {
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(SecretKeySpec(passwordBytes, "HmacSHA256"))
            val firstBlock = ByteArray(salt.size + 4)
            salt.copyInto(firstBlock)
            firstBlock[firstBlock.lastIndex] = 1
            var u = mac.doFinal(firstBlock)
            val derived = u.copyOf()
            repeat(ITERATIONS - 1) {
                u = mac.doFinal(u)
                for (index in derived.indices) {
                    derived[index] = (derived[index].toInt() xor u[index].toInt()).toByte()
                }
            }
            derived
        } finally {
            passwordBytes.fill(0)
        }
    }

    private fun encode(value: ByteArray): String = Base64.encodeToString(value, Base64.NO_WRAP)

    private fun decode(value: String): ByteArray? = try {
        Base64.decode(value, Base64.NO_WRAP)
    } catch (_: IllegalArgumentException) {
        null
    }
}
