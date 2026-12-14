package com.example

import com.example.model.CartItem
import com.example.model.RetailSkuCategory
import com.example.model.WbDistrict
import com.example.model.WeatherShieldReport
import com.example.util.MonetizationEngine
import com.example.util.QrBadgeGenerator
import com.example.util.SubscriptionPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MushCraftLogicTest {

    @Test
    fun `commission math matches 8pct free vs 5pct pro and 0pct cod gateway`() {
        val freeOnline = MonetizationEngine.calculateMarketplaceCommission(
            grossAmountInr = 1000.0,
            plan = SubscriptionPlan.FREE,
            isCod = false
        )
        assertEquals(80.0, freeOnline.platformCommissionInr, 0.01)
        assertEquals(20.0, freeOnline.gatewayFeeInr, 0.01)
        assertEquals(18.0, freeOnline.gstOnFeesInr, 0.01)
        assertEquals(882.0, freeOnline.netPayoutInr, 0.01)

        val proCod = MonetizationEngine.calculateMarketplaceCommission(
            grossAmountInr = 1000.0,
            plan = SubscriptionPlan.PRO_MONTHLY,
            isCod = true
        )
        assertEquals(50.0, proCod.platformCommissionInr, 0.01)
        assertEquals(0.0, proCod.gatewayFeeInr, 0.01)
        assertEquals(9.0, proCod.gstOnFeesInr, 0.01)
        assertEquals(941.0, proCod.netPayoutInr, 0.01)

        val annualOnline = MonetizationEngine.calculateMarketplaceCommission(
            grossAmountInr = 1000.0,
            plan = SubscriptionPlan.PRO_ANNUAL,
            isCod = false
        )
        assertEquals(40.0, annualOnline.platformCommissionInr, 0.01)
        assertEquals(20.0, annualOnline.gatewayFeeInr, 0.01)
        assertEquals(10.8, annualOnline.gstOnFeesInr, 0.01)
        assertEquals(929.2, annualOnline.netPayoutInr, 0.01)
    }

    @Test
    fun `free weekly scan limit enforces 3 scans and unlocks for pro`() {
        val now = 1_700_000_000_000L
        assertEquals(3, MonetizationEngine.remainingFreeScans(SubscriptionPlan.FREE, 0, now, now))
        assertTrue(MonetizationEngine.canRunAiScan(SubscriptionPlan.FREE, 2, now, now))
        assertFalse(MonetizationEngine.canRunAiScan(SubscriptionPlan.FREE, 3, now, now))
        assertTrue(MonetizationEngine.canRunAiScan(SubscriptionPlan.PRO_MONTHLY, 10, now, now))
    }

    @Test
    fun `wb pin validation distinguishes fast fresh zone vs statewide`() {
        assertTrue(WbDistrict.isFastFreshPinCode("711101"))
        assertTrue(WbDistrict.isFastFreshPinCode("700001"))
        assertTrue(WbDistrict.isFastFreshPinCode("712101"))
        assertFalse(WbDistrict.isFastFreshPinCode("734001"))
        assertTrue(WbDistrict.isValidBengalPin("734001"))
        assertFalse(WbDistrict.isValidBengalPin("560001"))
    }

    @Test
    fun `weather shield report computes heat cold and mold humidity thresholds`() {
        val hotHumid = WeatherShieldReport(
            currentTempC = 30.5,
            currentHumidityPct = 82.0,
            forecastMaxTempC = 34.2,
            forecastMinTempC = 27.5,
            forecastMaxHumidityPct = 91.0,
            locationLabel = "Howrah",
            fetchedAtMillis = 0L
        )
        assertTrue(hotHumid.hasHeatRisk)
        assertFalse(hotHumid.hasColdRisk)
        assertTrue(hotHumid.hasMoldHumidityRisk)
        assertTrue(hotHumid.hasAnyRisk)

        val cold = hotHumid.copy(forecastMaxTempC = 24.0, forecastMinTempC = 14.0, forecastMaxHumidityPct = 70.0)
        assertFalse(cold.hasHeatRisk)
        assertTrue(cold.hasColdRisk)
        assertFalse(cold.hasMoldHumidityRisk)
    }

    @Test
    fun `qr traceability matrix builds deterministic 21x21 grid with finder patterns`() {
        val m1 = QrBadgeGenerator.buildMatrix("MUSHCRAFT|MC-BATCH-01|Oyster|Today|94|Howrah")
        val m2 = QrBadgeGenerator.buildMatrix("MUSHCRAFT|MC-BATCH-01|Oyster|Today|94|Howrah")
        assertEquals(21, m1.size)
        assertEquals(21, m1[0].size)
        assertTrue(m1[0][0]) // top-left finder corner
        assertTrue(m1[0][20]) // top-right finder corner
        assertTrue(m1[20][0]) // bottom-left finder corner
        assertEquals(m1.map { it.toList() }, m2.map { it.toList() })
    }

    @Test
    fun `physical kit or 499 inr supply order unlocks 30 days free MushCraft Pro`() {
        val kitItem = CartItem(
            skuId = 10L,
            title = "Spawn & ICAR Chemical Pasteurisation Kit (10kg)",
            category = RetailSkuCategory.SUPPLY_KITS,
            priceInr = 399.0,
            quantity = 1,
            farmerBatchId = "MC-KIT-01",
            healthScore = 98,
            isFreshPerishable = false
        )
        val punnetItem = CartItem(
            skuId = 1L,
            title = "Fresh Oyster Punnet",
            category = RetailSkuCategory.FRESH_PUNNETS,
            priceInr = 80.0,
            quantity = 2,
            farmerBatchId = "MC-BATCH-01",
            healthScore = 92,
            isFreshPerishable = true
        )

        assertTrue(MonetizationEngine.qualifiesForFreeProBundle(listOf(kitItem), 399.0))
        assertFalse(MonetizationEngine.qualifiesForFreeProBundle(listOf(punnetItem), 160.0))
        assertTrue(MonetizationEngine.qualifiesForFreeProBundle(listOf(punnetItem), 499.0))
        assertFalse(MonetizationEngine.qualifiesForFreeProBundle(emptyList(), 599.0))

        val now = 1_700_000_000_000L
        val expiry1 = MonetizationEngine.computeProExpiryAfterKitPurchase(0L, now)
        assertEquals(now + MonetizationEngine.THIRTY_DAYS_MILLIS, expiry1)
        assertTrue(MonetizationEngine.isProActiveFromBundle(expiry1, now))
        assertEquals(30, MonetizationEngine.remainingProDays(expiry1, now))

        // Buying another kit while Pro is active stacks 30 more days
        val expiry2 = MonetizationEngine.computeProExpiryAfterKitPurchase(expiry1, now)
        assertEquals(expiry1 + MonetizationEngine.THIRTY_DAYS_MILLIS, expiry2)
        assertEquals(60, MonetizationEngine.remainingProDays(expiry2, now))

        // Play Billing SKU mapping
        assertEquals(null, SubscriptionPlan.FREE.playBillingProductId)
        assertEquals("mushcraft_pro_149", SubscriptionPlan.PRO_MONTHLY.playBillingProductId)
        assertEquals("mushcraft_pro_1299", SubscriptionPlan.PRO_ANNUAL.playBillingProductId)
    }

    @Test
    fun `indian +91 mobile normalization and salted password hashing verify cleanly`() {
        assertEquals("+919876543210", com.example.util.AuthSecurityUtils.normalizeIndianMobile("9876543210"))
        assertEquals("+919876543210", com.example.util.AuthSecurityUtils.normalizeIndianMobile("+91 98765-43210"))
        assertEquals("+918123456789", com.example.util.AuthSecurityUtils.normalizeIndianMobile("08123456789"))
        assertEquals(null, com.example.util.AuthSecurityUtils.normalizeIndianMobile("1234567890"))
        assertEquals(null, com.example.util.AuthSecurityUtils.normalizeIndianMobile("98765"))
        assertTrue(com.example.util.AuthSecurityUtils.isValidIndianMobile("7003123456"))
        assertFalse(com.example.util.AuthSecurityUtils.isValidIndianMobile("4003123456"))

        val salt = com.example.util.AuthSecurityUtils.generateSaltHex()
        assertEquals(32, salt.length)
        val hash = com.example.util.AuthSecurityUtils.hashPassword("Shed@2026", salt)
        assertEquals(64, hash.length)
        assertTrue(com.example.util.AuthSecurityUtils.verifyPassword("Shed@2026", salt, hash))
        assertFalse(com.example.util.AuthSecurityUtils.verifyPassword("WrongPass", salt, hash))
    }

    @Test
    fun `security guard sanitizes XSS, validates bounds, and enforces cooldown and login lockout`() {
        val guard = com.example.util.SecurityGuard
        guard.resetRateLimitersForTest()

        // XSS & HTML tag stripping while preserving Bengali text
        val dirty = "<script>alert('xss')</script>হাওড়া ব্যাচ <img src=x onerror=hack()> #1"
        val clean = guard.sanitizeTextInput(dirty)
        assertFalse(clean.contains("<script", ignoreCase = true))
        assertFalse(clean.contains("onerror", ignoreCase = true))
        assertFalse(clean.contains("<"))
        assertTrue(clean.contains("হাওড়া ব্যাচ"))

        val jsUri = "javascript:alert(1) Batch A"
        assertFalse(guard.sanitizeTextInput(jsUri).contains("javascript:", ignoreCase = true))

        // Pin code & climate bounds
        assertTrue(guard.isValidWestBengalPinCode("700001"))
        assertTrue(guard.isValidWestBengalPinCode("743999"))
        assertFalse(guard.isValidWestBengalPinCode("700000"))
        assertFalse(guard.isValidWestBengalPinCode("744000"))
        assertFalse(guard.isValidWestBengalPinCode("560001"))

        assertTrue(guard.isValidTemperatureCelsius(26.5))
        assertTrue(guard.isValidTemperatureCelsius(0.0))
        assertTrue(guard.isValidTemperatureCelsius(60.0))
        assertFalse(guard.isValidTemperatureCelsius(-1.0))
        assertFalse(guard.isValidTemperatureCelsius(61.0))

        assertTrue(guard.isValidHumidityPercent(85.0))
        assertFalse(guard.isValidHumidityPercent(-0.1))
        assertFalse(guard.isValidHumidityPercent(100.1))

        // 5-second AI scan cooldown
        val t0 = 1_700_000_000_000L
        assertTrue(guard.checkAndConsumeAiScanCooldown(t0).allowed)
        val blocked = guard.checkAndConsumeAiScanCooldown(t0 + 2_000L)
        assertFalse(blocked.allowed)
        assertEquals(3, blocked.remainingSeconds)
        assertTrue(guard.checkAndConsumeAiScanCooldown(t0 + 5_000L).allowed)

        // 5 failed login attempts -> 2 min (120s) lockout
        for (i in 1..4) {
            val res = guard.recordFailedLoginAttempt(t0 + i * 100L)
            assertFalse(res.lockedOut)
            assertEquals(5 - i, res.attemptsRemaining)
        }
        val fifth = guard.recordFailedLoginAttempt(t0 + 500L)
        assertTrue(fifth.lockedOut)
        assertEquals(120, fifth.remainingSeconds)
        assertTrue(guard.getLoginLockoutRemainingSeconds(t0 + 60_500L) in 59..60)
        assertEquals(0, guard.getLoginLockoutRemainingSeconds(t0 + 120_600L))
    }

    @Test
    fun `4-tier PIN proximity sorting prioritizes same PIN, same district, same state, then pan-India`() {
        val anchorPin = "711101"
        val partners = listOf(
            "PanIndia_Delhi" to "110001",
            "SameState_Siliguri" to "734001",
            "SameDistrict_HowrahNearby" to "711204",
            "SameCorridor_Kolkata" to "700001",
            "ExactPin_Howrah" to "711101"
        )
        val sorted = com.example.util.PinProximityEngine.sortByPinProximity(
            userPin = anchorPin,
            items = partners,
            pinExtractor = { it.second }
        )
        assertEquals("ExactPin_Howrah", sorted[0].first)
        assertEquals("SameDistrict_HowrahNearby", sorted[1].first)
        assertEquals("SameCorridor_Kolkata", sorted[2].first)
        assertEquals("SameState_Siliguri", sorted[3].first)
        assertEquals("PanIndia_Delhi", sorted[4].first)

        assertEquals(
            com.example.util.PinProximityTier.SAME_PIN,
            com.example.util.PinProximityEngine.classifyProximity(anchorPin, "711101")
        )
        assertEquals(
            com.example.util.PinProximityTier.NEARBY_DISTRICT,
            com.example.util.PinProximityEngine.classifyProximity(anchorPin, "712101")
        )
        assertEquals(
            com.example.util.PinProximityTier.SAME_STATE,
            com.example.util.PinProximityEngine.classifyProximity(anchorPin, "734001")
        )
        assertEquals(
            com.example.util.PinProximityTier.PAN_INDIA_COURIER,
            com.example.util.PinProximityEngine.classifyProximity(anchorPin, "560001")
        )
    }

    @Test
    fun `cart weight estimator enforces 5kg home retail cap and 10kg bulk video threshold`() {
        assertEquals(0.2, CartItem.estimateUnitWeightKg("200g Punnet", RetailSkuCategory.FRESH_PUNNETS), 0.001)
        assertEquals(2.0, CartItem.estimateUnitWeightKg("2 kg Crate", RetailSkuCategory.BULK_RESTAURANT), 0.001)
        assertEquals(0.25, CartItem.estimateUnitWeightKg("Small Jar", RetailSkuCategory.PICKLES), 0.001)

        val crateItem = CartItem(
            skuId = 3L,
            title = "Button Crate",
            category = RetailSkuCategory.BULK_RESTAURANT,
            priceInr = 440.0,
            quantity = 3,
            farmerBatchId = "MC-NCR-03",
            healthScore = 95,
            isFreshPerishable = true,
            unitWeightKg = 2.0
        )
        // 3 * 2.0 kg = 6.0 kg -> exceeds 5 kg Home Retail cap, below 10 kg Bulk video threshold
        val weight6 = CartItem.totalCartWeightKg(listOf(crateItem))
        assertEquals(6.0, weight6, 0.001)
        assertTrue(weight6 > 5.0)
        assertFalse(weight6 >= 10.0)

        // 5 * 2.0 kg = 10.0 kg -> triggers mandatory bulk live video verification
        val weight10 = CartItem.totalCartWeightKg(listOf(crateItem.copy(quantity = 5)))
        assertEquals(10.0, weight10, 0.001)
        assertTrue(weight10 >= 10.0)
    }

    @Test
    fun `dHash duplicate detection matches exact and near-identical hashes within threshold`() {
        val known = setOf("0000000000000000", "ff00ff00ff00ff00")
        assertTrue(com.example.util.PhotoTrustVerifier.isDuplicateDHash("0000000000000000", known))
        // Hamming distance = 4 bits (0x0 -> 0xf) <= 4
        assertTrue(com.example.util.PhotoTrustVerifier.isDuplicateDHash("000000000000000f", known))
        // Hamming distance = 5 bits (0x00 -> 0x1f) > 4
        assertFalse(com.example.util.PhotoTrustVerifier.isDuplicateDHash("000000000000001f", known))
        assertFalse(com.example.util.PhotoTrustVerifier.isDuplicateDHash("", known))
    }

    @Test
    fun `video verification 7-day auto expiry advances cleanly by 7 days`() {
        val base = 1_700_000_000_000L
        assertEquals(
            base + com.example.util.VideoVerificationEngine.SEVEN_DAYS_MILLIS,
            com.example.util.VideoVerificationEngine.computeExpiryAfterDeliveryMillis(base)
        )
    }
}
