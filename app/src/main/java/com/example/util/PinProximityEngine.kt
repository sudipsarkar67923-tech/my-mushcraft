package com.example.util

import java.security.SecureRandom

enum class PinProximityTier(val sortRank: Int) {
    SAME_PIN(0),          // Exact 6-digit PIN match (<5 km)
    NEARBY_DISTRICT(1),   // Same 3-digit local prefix or shared metro fresh corridor (Same-Day Fresh)
    SAME_STATE(2),        // Same 2-digit postal region / state
    PAN_INDIA_COURIER(3)  // All other Indian states (Dried, Powder, Pickles, Spawn & Kits)
}

object PinProximityEngine {
    const val MIN_INDIA_PIN = 110001
    const val MAX_INDIA_PIN = 855117

    private val freshMetroCorridors: List<Set<String>> = listOf(
        setOf("700", "711", "712", "743"), // Kolkata / Howrah / Hooghly / 24 Parganas
        setOf("110", "121", "122", "201"), // Delhi NCR / Gurugram / Faridabad / Noida
        setOf("400", "401", "410"),        // Mumbai / Thane / Navi Mumbai
        setOf("411", "412"),               // Pune Corridor
        setOf("560", "562"),               // Bengaluru Corridor
        setOf("500", "501"),               // Hyderabad Corridor
        setOf("600", "602", "603"),        // Chennai Corridor
        setOf("751", "753")                // Bhubaneswar / Cuttack Corridor
    )

    private val otpRandom = SecureRandom()

    fun isValidIndianPin(pin: String): Boolean {
        val clean = pin.trim()
        if (clean.length != 6 || clean.any { !it.isDigit() }) return false
        val num = clean.toIntOrNull() ?: return false
        return num in MIN_INDIA_PIN..MAX_INDIA_PIN
    }

    fun isSameFreshCorridor(pinA: String, pinB: String): Boolean {
        val a = pinA.trim()
        val b = pinB.trim()
        if (!isValidIndianPin(a) || !isValidIndianPin(b)) return false
        val pA = a.take(3)
        val pB = b.take(3)
        if (pA == pB) return true
        return freshMetroCorridors.any { pA in it && pB in it }
    }

    /**
     * Fresh mushrooms require local same-day/next-day delivery (~40 km / matching 3-digit PIN zone or shared metro corridor).
     * Dried mushrooms, powder, pickles, spawn, and supply kits ship Pan-India to any valid PIN (110001-855117).
     */
    fun canDeliverSkuToPin(originPin: String, buyerPin: String, isFreshPerishable: Boolean): Boolean {
        if (!isValidIndianPin(buyerPin)) return false
        if (!isFreshPerishable) return true
        return isSameFreshCorridor(originPin, buyerPin)
    }

    private fun postalStateGroup(pin: String): String {
        val p2 = pin.trim().take(2).toIntOrNull() ?: return ""
        return when (p2) {
            11, 20 -> "DL_NCR"
            in 12..16 -> "PB_HR"
            17 -> "HP"
            in 18..19 -> "JK"
            in 21..28 -> "UP"
            in 30..34 -> "RJ"
            in 36..39 -> "GJ"
            in 40..44 -> "MH"
            in 45..48 -> "MP"
            49 -> "CG"
            in 50..53 -> "TS_AP"
            in 56..59 -> "KA"
            in 60..64 -> "TN"
            in 67..69 -> "KL"
            in 70..74 -> "WB"
            in 75..77 -> "OD"
            in 78..79 -> "AS_NE"
            in 80..85 -> "BR_JH"
            else -> pin.trim().take(2)
        }
    }

    /**
     * 4-Tier PIN Proximity Sorting:
     * 0 = Exact 6-digit PIN match (<5 km)
     * 1 = Same 3-digit PIN prefix / local fresh corridor (Same-Day Fresh)
     * 2 = Same state postal region
     * 3 = Pan-India courier across all other states
     */
    fun classifyProximity(userPin: String, targetPin: String): PinProximityTier {
        val u = userPin.trim()
        val t = targetPin.trim()
        if (!isValidIndianPin(u) || !isValidIndianPin(t)) {
            return PinProximityTier.PAN_INDIA_COURIER
        }
        return when {
            u == t -> PinProximityTier.SAME_PIN
            isSameFreshCorridor(u, t) -> PinProximityTier.NEARBY_DISTRICT
            postalStateGroup(u) == postalStateGroup(t) -> PinProximityTier.SAME_STATE
            else -> PinProximityTier.PAN_INDIA_COURIER
        }
    }

    fun <T> sortByPinProximity(
        userPin: String,
        items: List<T>,
        pinExtractor: (T) -> String,
        tieBreakerTrustScore: (T) -> Int = { 0 }
    ): List<T> {
        return items.sortedWith(
            compareBy<T> { classifyProximity(userPin, pinExtractor(it)).sortRank }
                .thenBy { item ->
                    val targetNum = pinExtractor(item).trim().toIntOrNull() ?: 0
                    val userNum = userPin.trim().toIntOrNull() ?: 0
                    kotlin.math.abs(targetNum - userNum)
                }
                .thenByDescending { tieBreakerTrustScore(it) }
        )
    }

    /**
     * Masks +91 numbers until two members connect (e.g. "+91 98XXX-XX210").
     */
    fun maskIndianPhone(rawPhone: String): String {
        val digits = rawPhone.filter { it.isDigit() }
        val ten = when {
            digits.length >= 10 -> digits.takeLast(10)
            else -> return "+91 XXXXX-XXXXX"
        }
        return "+91 ${ten.take(2)}XXX-XX${ten.takeLast(3)}"
    }

    fun formatFullIndianPhone(rawPhone: String): String {
        val digits = rawPhone.filter { it.isDigit() }
        val ten = digits.takeLast(10)
        return if (ten.length == 10) "+91 ${ten.take(5)}-${ten.drop(5)}" else rawPhone
    }

    fun generateOrderOtp(): String {
        val code = 1000 + otpRandom.nextInt(9000)
        return code.toString()
    }

    fun verifyOrderOtp(expectedOtp: String, enteredOtp: String): Boolean {
        val e1 = expectedOtp.trim()
        val e2 = enteredOtp.trim()
        return e1.length == 4 && e1.all { it.isDigit() } && e1 == e2
    }
}
