package com.example.util

import com.example.model.CartItem
import com.example.model.RetailSkuCategory
import kotlin.math.ceil

enum class SubscriptionPlan(
    val commissionRate: Double,
    val weeklyScanLimit: Int,
    val priceInr: Int,
    val playBillingProductId: String?
) {
    FREE(commissionRate = 0.08, weeklyScanLimit = 3, priceInr = 0, playBillingProductId = null),
    PRO_MONTHLY(commissionRate = 0.05, weeklyScanLimit = Int.MAX_VALUE, priceInr = 149, playBillingProductId = "mushcraft_pro_149"),
    PRO_ANNUAL(commissionRate = 0.04, weeklyScanLimit = Int.MAX_VALUE, priceInr = 1299, playBillingProductId = "mushcraft_pro_1299");

    val commissionPctInt: Int get() = (commissionRate * 100).toInt()
    val isPro: Boolean get() = this != FREE

    companion object {
        fun fromName(name: String?): SubscriptionPlan =
            entries.firstOrNull { it.name == name } ?: FREE
    }
}

data class CommissionBreakdown(
    val grossAmountInr: Double,
    val commissionRate: Double,
    val platformCommissionInr: Double,
    val gatewayFeeRate: Double,
    val gatewayFeeInr: Double,
    val gstOnFeesInr: Double,
    val totalDeductionsInr: Double,
    val netPayoutInr: Double
)

object MonetizationEngine {
    const val FREE_WEEKLY_SCAN_LIMIT = 3
    const val GATEWAY_ONLINE_RATE = 0.02
    const val GST_ON_FEES_RATE = 0.18
    const val ONE_WEEK_MILLIS = 7L * 24L * 60L * 60L * 1000L
    const val THIRTY_DAYS_MILLIS = 30L * 24L * 60L * 60L * 1000L
    const val PHYSICAL_KIT_PRO_THRESHOLD_INR = 499.0
    const val PLAY_BILLING_SKU_MONTHLY = "mushcraft_pro_149"
    const val PLAY_BILLING_SKU_ANNUAL = "mushcraft_pro_1299"

    fun calculateMarketplaceCommission(
        grossAmountInr: Double,
        plan: SubscriptionPlan,
        isCod: Boolean
    ): CommissionBreakdown {
        val safeGross = grossAmountInr.coerceAtLeast(0.0)
        val commissionRate = plan.commissionRate
        val platformCommission = safeGross * commissionRate
        val gatewayRate = if (isCod) 0.0 else GATEWAY_ONLINE_RATE
        val gatewayFee = safeGross * gatewayRate
        val gstOnFees = (platformCommission + gatewayFee) * GST_ON_FEES_RATE
        val totalDeductions = platformCommission + gatewayFee + gstOnFees
        val netPayout = (safeGross - totalDeductions).coerceAtLeast(0.0)

        return CommissionBreakdown(
            grossAmountInr = safeGross,
            commissionRate = commissionRate,
            platformCommissionInr = platformCommission,
            gatewayFeeRate = gatewayRate,
            gatewayFeeInr = gatewayFee,
            gstOnFeesInr = gstOnFees,
            totalDeductionsInr = totalDeductions,
            netPayoutInr = netPayout
        )
    }

    fun qualifiesForFreeProBundle(items: List<CartItem>, totalInr: Double): Boolean {
        if (items.isEmpty()) return false
        return items.any { it.category == RetailSkuCategory.SUPPLY_KITS } ||
            totalInr >= PHYSICAL_KIT_PRO_THRESHOLD_INR
    }

    fun computeProExpiryAfterKitPurchase(
        currentExpiryMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val base = maxOf(currentExpiryMillis, nowMillis)
        return base + THIRTY_DAYS_MILLIS
    }

    fun isProActiveFromBundle(
        proExpiryDateMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean = proExpiryDateMillis > nowMillis

    fun remainingProDays(
        proExpiryDateMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        if (proExpiryDateMillis <= nowMillis) return 0
        val diff = proExpiryDateMillis - nowMillis
        return ceil(diff.toDouble() / (24.0 * 60.0 * 60.0 * 1000.0)).toInt().coerceAtLeast(1)
    }

    fun remainingFreeScans(
        plan: SubscriptionPlan,
        weeklyScanCount: Int,
        weekStartEpochMs: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        if (plan.isPro) return Int.MAX_VALUE
        val effectiveCount = if (nowMillis - weekStartEpochMs >= ONE_WEEK_MILLIS) 0 else weeklyScanCount
        return (FREE_WEEKLY_SCAN_LIMIT - effectiveCount).coerceAtLeast(0)
    }

    fun canRunAiScan(
        plan: SubscriptionPlan,
        weeklyScanCount: Int,
        weekStartEpochMs: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (plan.isPro) return true
        return remainingFreeScans(plan, weeklyScanCount, weekStartEpochMs, nowMillis) > 0
    }
}
