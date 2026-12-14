package com.example.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AppCheckProviderKind {
    INITIALIZING,
    DEBUG_ATTESTATION,
    PLAY_INTEGRITY,
    RECAPTCHA_ENTERPRISE,
    UNAVAILABLE
}

data class SecurityStatusSnapshot(
    val appCheckActive: Boolean = false,
    val providerKind: AppCheckProviderKind = AppCheckProviderKind.INITIALIZING,
    val failedLoginAttempts: Int = 0,
    val loginLockoutUntilMs: Long = 0L,
    val lastAiScanEpochMs: Long = 0L
)

data class RateLimitCheck(
    val allowed: Boolean,
    val remainingSeconds: Int = 0
)

data class LoginFailureResult(
    val failedCount: Int,
    val lockedOut: Boolean,
    val remainingSeconds: Int,
    val attemptsRemaining: Int
)

/**
 * Google Security Hardening Layer for MushCraft:
 * - Tracks Firebase App Check integrity provider status
 * - Sanitizes user text inputs against XSS / script / tag injection
 * - Validates Indian +91 numbers, West Bengal pin codes (700001-743999), and sensor bounds (0-60C, 0-100% RH)
 * - Enforces client-side rate limiting (5s AI scan cooldown, 5 failed login attempts -> 2 min lockout)
 */
object SecurityGuard {
    const val AI_SCAN_COOLDOWN_MS: Long = 5_000L
    const val MAX_FAILED_LOGIN_ATTEMPTS: Int = 5
    const val LOGIN_LOCKOUT_DURATION_MS: Long = 120_000L

    private val SCRIPT_BLOCK_REGEX = Regex("(?is)<\\s*(script|style|iframe|object|embed)[^>]*>.*?<\\s*/\\s*\\1\\s*>")
    private val HTML_TAG_REGEX = Regex("<[^>]+>")
    private val DANGEROUS_URI_REGEX = Regex("(?i)\\b(javascript|vbscript|data\\s*:\\s*text/html)\\s*:")
    private val EVENT_HANDLER_REGEX = Regex("(?i)\\bon[a-z]{2,20}\\s*=")
    private val CONTROL_CHARS_REGEX = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\u007F]")
    private val MULTI_SPACE_REGEX = Regex("[ \\t]{2,}")

    private val _status = MutableStateFlow(SecurityStatusSnapshot())
    val status: StateFlow<SecurityStatusSnapshot> = _status.asStateFlow()

    @Synchronized
    fun markAppCheckInitialized(providerKind: AppCheckProviderKind) {
        _status.update {
            it.copy(
                appCheckActive = providerKind != AppCheckProviderKind.UNAVAILABLE,
                providerKind = providerKind
            )
        }
    }

    fun sanitizeTextInput(input: String, maxLength: Int = 200): String {
        if (input.isEmpty()) return ""
        var cleaned = input
            .replace(CONTROL_CHARS_REGEX, " ")
            .replace(SCRIPT_BLOCK_REGEX, " ")
            .replace(HTML_TAG_REGEX, " ")
            .replace(DANGEROUS_URI_REGEX, "")
            .replace(EVENT_HANDLER_REGEX, "")
            .replace("<", "")
            .replace(">", "")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
        if (cleaned.length > maxLength) {
            cleaned = cleaned.take(maxLength).trim()
        }
        return cleaned
    }

    fun sanitizePinCodeInput(input: String): String =
        input.filter { it.isDigit() }.take(6)

    fun isValidIndianMobile(raw: String): Boolean =
        AuthSecurityUtils.isValidIndianMobile(raw)

    fun isValidIndianPinCode(pin: String): Boolean =
        PinProximityEngine.isValidIndianPin(pin)

    fun isValidWestBengalPinCode(pin: String): Boolean {
        val clean = pin.trim()
        if (clean.length != 6 || clean.any { !it.isDigit() }) return false
        val num = clean.toIntOrNull() ?: return false
        return num in 700001..743999
    }

    fun isValidTemperatureCelsius(tempCelsius: Double): Boolean =
        !tempCelsius.isNaN() && !tempCelsius.isInfinite() && tempCelsius in 0.0..60.0

    fun isValidHumidityPercent(humidityPercent: Double): Boolean =
        !humidityPercent.isNaN() && !humidityPercent.isInfinite() && humidityPercent in 0.0..100.0

    @Synchronized
    fun checkAndConsumeAiScanCooldown(nowMs: Long = System.currentTimeMillis()): RateLimitCheck {
        val last = _status.value.lastAiScanEpochMs
        if (last > 0L) {
            val elapsed = nowMs - last
            if (elapsed in 0 until AI_SCAN_COOLDOWN_MS) {
                val remMs = AI_SCAN_COOLDOWN_MS - elapsed
                val remSec = ((remMs + 999L) / 1000L).toInt().coerceAtLeast(1)
                return RateLimitCheck(allowed = false, remainingSeconds = remSec)
            }
        }
        _status.update { it.copy(lastAiScanEpochMs = nowMs) }
        return RateLimitCheck(allowed = true, remainingSeconds = 0)
    }

    @Synchronized
    fun getLoginLockoutRemainingSeconds(nowMs: Long = System.currentTimeMillis()): Int {
        val until = _status.value.loginLockoutUntilMs
        if (until <= 0L) return 0
        if (nowMs >= until) {
            _status.update { it.copy(failedLoginAttempts = 0, loginLockoutUntilMs = 0L) }
            return 0
        }
        val remMs = until - nowMs
        return ((remMs + 999L) / 1000L).toInt().coerceAtLeast(1)
    }

    @Synchronized
    fun recordFailedLoginAttempt(nowMs: Long = System.currentTimeMillis()): LoginFailureResult {
        val existingLockSec = getLoginLockoutRemainingSeconds(nowMs)
        if (existingLockSec > 0) {
            return LoginFailureResult(
                failedCount = MAX_FAILED_LOGIN_ATTEMPTS,
                lockedOut = true,
                remainingSeconds = existingLockSec,
                attemptsRemaining = 0
            )
        }
        val nextCount = _status.value.failedLoginAttempts + 1
        return if (nextCount >= MAX_FAILED_LOGIN_ATTEMPTS) {
            val lockoutUntil = nowMs + LOGIN_LOCKOUT_DURATION_MS
            _status.update {
                it.copy(
                    failedLoginAttempts = MAX_FAILED_LOGIN_ATTEMPTS,
                    loginLockoutUntilMs = lockoutUntil
                )
            }
            LoginFailureResult(
                failedCount = MAX_FAILED_LOGIN_ATTEMPTS,
                lockedOut = true,
                remainingSeconds = (LOGIN_LOCKOUT_DURATION_MS / 1000L).toInt(),
                attemptsRemaining = 0
            )
        } else {
            _status.update { it.copy(failedLoginAttempts = nextCount) }
            LoginFailureResult(
                failedCount = nextCount,
                lockedOut = false,
                remainingSeconds = 0,
                attemptsRemaining = MAX_FAILED_LOGIN_ATTEMPTS - nextCount
            )
        }
    }

    @Synchronized
    fun resetLoginAttempts() {
        _status.update { it.copy(failedLoginAttempts = 0, loginLockoutUntilMs = 0L) }
    }

    @Synchronized
    fun resetRateLimitersForTest() {
        _status.update {
            it.copy(
                failedLoginAttempts = 0,
                loginLockoutUntilMs = 0L,
                lastAiScanEpochMs = 0L
            )
        }
    }
}
