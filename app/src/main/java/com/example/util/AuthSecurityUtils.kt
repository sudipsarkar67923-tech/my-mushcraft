package com.example.util

import java.security.MessageDigest
import java.security.SecureRandom

object AuthSecurityUtils {
    private val random = SecureRandom()

    fun normalizeIndianMobile(raw: String): String? {
        val digitsOnly = raw.filter { it.isDigit() }
        val tenDigits = when {
            digitsOnly.length == 10 -> digitsOnly
            digitsOnly.length == 11 && digitsOnly.startsWith("0") -> digitsOnly.drop(1)
            digitsOnly.length == 12 && digitsOnly.startsWith("91") -> digitsOnly.drop(2)
            else -> return null
        }
        val first = tenDigits.firstOrNull() ?: return null
        if (first !in '6'..'9') return null
        return "+91$tenDigits"
    }

    fun isValidIndianMobile(raw: String): Boolean = normalizeIndianMobile(raw) != null

    fun formatDisplayMobile(normalized: String): String {
        val digits = normalized.removePrefix("+91")
        return if (digits.length == 10) {
            "+91 ${digits.substring(0, 5)} ${digits.substring(5)}"
        } else {
            normalized
        }
    }

    fun generateSaltHex(numBytes: Int = 16): String {
        val bytes = ByteArray(numBytes)
        random.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPassword(password: String, saltHex: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val payload = "$saltHex:$password".toByteArray(Charsets.UTF_8)
        return digest.digest(payload).joinToString("") { "%02x".format(it) }
    }

    fun verifyPassword(password: String, saltHex: String, expectedHash: String): Boolean {
        if (password.isEmpty() || saltHex.isBlank() || expectedHash.isBlank()) return false
        val actual = hashPassword(password, saltHex)
        return MessageDigest.isEqual(
            actual.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }
}
