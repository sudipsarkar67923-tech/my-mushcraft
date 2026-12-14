package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.AppStrings
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.HarvestGoldContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LeafOptimal
import com.example.ui.theme.LeafOptimalContainer
import com.example.util.MonetizationEngine
import com.example.util.SubscriptionPlan
import java.util.Locale

@Composable
fun ProHeaderBadge(
    currentPlan: SubscriptionPlan,
    strings: AppStrings,
    onClick: () -> Unit,
    proExpiryDateMillis: Long = 0L,
    modifier: Modifier = Modifier
) {
    val isPro = currentPlan.isPro
    val remainingDays = MonetizationEngine.remainingProDays(proExpiryDateMillis)
    val badgeText = when {
        isPro && remainingDays > 0 -> "${strings.proActiveBadgeLabel} • $remainingDays${strings.proExpiryDaysSuffix}"
        isPro -> strings.proActiveBadgeLabel
        else -> strings.proBadgeLabel
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (isPro) LeafOptimalContainer else HarvestGoldContainer,
        border = BorderStroke(1.dp, if (isPro) LeafOptimal else HarvestGold),
        modifier = modifier
            .heightIn(min = 36.dp)
            .testTag("header_pro_badge")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.WorkspacePremium,
                contentDescription = strings.proModalTitle,
                tint = if (isPro) LeafOptimal else HarvestGold,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = if (isPro) LeafOptimal else HarvestGold
            )
        }
    }
}

@Composable
fun SubscriptionModal(
    currentPlan: SubscriptionPlan,
    demoProEnabled: Boolean,
    strings: AppStrings,
    onSelectPlan: (SubscriptionPlan, Boolean) -> Unit,
    onToggleDemoPro: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    proExpiryDateMillis: Long = 0L
) {
    val bundleDays = MonetizationEngine.remainingProDays(proExpiryDateMillis)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.WorkspacePremium,
                    contentDescription = null,
                    tint = HarvestGold
                )
                Column {
                    Text(
                        text = strings.proModalTitle,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = strings.proModalSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (bundleDays > 0) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = LeafOptimalContainer,
                        border = BorderStroke(1.dp, LeafOptimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pro_bundle_active_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = LeafOptimal,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${strings.proActiveBadgeLabel} • $bundleDays${strings.proExpiryDaysSuffix} (${strings.bundlePromoBadge})",
                                style = MaterialTheme.typography.labelMedium,
                                color = LeafOptimal,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Immediate Demo Pro Toggle
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = HarvestGoldContainer,
                    border = BorderStroke(1.dp, HarvestGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.proDemoToggleLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = demoProEnabled || currentPlan.isPro,
                            onCheckedChange = onToggleDemoPro,
                            modifier = Modifier.testTag("demo_activate_pro_switch")
                        )
                    }
                }

                PlanTierCard(
                    title = strings.freePlanTitle,
                    description = strings.freePlanDesc,
                    isActive = currentPlan == SubscriptionPlan.FREE,
                    badgeText = strings.currentPlanBadge,
                    actionText = strings.activatePlanBtn,
                    onClick = { onSelectPlan(SubscriptionPlan.FREE, false) },
                    testTag = "plan_free_card"
                )

                PlanTierCard(
                    title = "${strings.proMonthlyTitle} (${MonetizationEngine.PLAY_BILLING_SKU_MONTHLY})",
                    description = strings.proMonthlyDesc,
                    isActive = currentPlan == SubscriptionPlan.PRO_MONTHLY,
                    badgeText = strings.currentPlanBadge,
                    actionText = strings.activatePlanBtn,
                    onClick = { onSelectPlan(SubscriptionPlan.PRO_MONTHLY, true) },
                    testTag = "plan_pro_monthly_card"
                )

                PlanTierCard(
                    title = "${strings.proAnnualTitle} (${MonetizationEngine.PLAY_BILLING_SKU_ANNUAL})",
                    description = strings.proAnnualDesc,
                    isActive = currentPlan == SubscriptionPlan.PRO_ANNUAL,
                    badgeText = strings.currentPlanBadge,
                    actionText = strings.activatePlanBtn,
                    onClick = { onSelectPlan(SubscriptionPlan.PRO_ANNUAL, true) },
                    testTag = "plan_pro_annual_card"
                )

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = strings.playBillingBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = strings.webRazorpayBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(strings.close)
            }
        }
    )
}

@Composable
fun BundleProUnlockedDialog(
    expiryMillis: Long,
    strings: AppStrings,
    onDismiss: () -> Unit
) {
    val days = MonetizationEngine.remainingProDays(expiryMillis).coerceAtLeast(30)
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.WorkspacePremium,
                contentDescription = strings.bundleUnlockedTitle,
                tint = HarvestGold,
                modifier = Modifier.size(40.dp)
            )
        },
        title = {
            Text(
                text = strings.bundleUnlockedTitle,
                style = MaterialTheme.typography.titleLarge,
                color = LeafOptimal,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.bundleUnlockedBody,
                    style = MaterialTheme.typography.bodyMedium
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = LeafOptimalContainer,
                    border = BorderStroke(1.dp, LeafOptimal)
                ) {
                    Text(
                        text = "${strings.proActiveBadgeLabel} • $days${strings.proExpiryDaysSuffix} • ₹0 Extra",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = LeafOptimal,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("bundle_unlocked_confirm_btn")
            ) {
                Text(strings.close)
            }
        }
    )
}

@Composable
private fun PlanTierCard(
    title: String,
    description: String,
    isActive: Boolean,
    badgeText: String,
    actionText: String,
    onClick: () -> Unit,
    testTag: String
) {
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        ),
        border = BorderStroke(
            width = if (isActive) 2.dp else 1.dp,
            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isActive) LeafOptimal else MaterialTheme.colorScheme.primary
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isActive) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Text(
                            text = if (isActive) badgeText else actionText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun CommissionSummaryCard(
    grossAmountInr: Double,
    plan: SubscriptionPlan,
    isCod: Boolean,
    strings: AppStrings,
    onUpgradeClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val breakdown = MonetizationEngine.calculateMarketplaceCommission(
        grossAmountInr = grossAmountInr,
        plan = plan,
        isCod = isCod
    )

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("commission_summary_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AccountBalanceWallet,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = strings.commissionCardTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            CommissionRow(
                label = strings.grossAmountLabel,
                value = "₹${String.format(Locale.US, "%,.2f", breakdown.grossAmountInr)}"
            )
            CommissionRow(
                label = "${strings.platformCommissionLabel} (${plan.commissionPctInt}%)",
                value = "- ₹${String.format(Locale.US, "%,.2f", breakdown.platformCommissionInr)}"
            )
            CommissionRow(
                label = if (isCod) strings.codZeroGatewayNote else strings.gatewayFeeLabel,
                value = "- ₹${String.format(Locale.US, "%,.2f", breakdown.gatewayFeeInr)}"
            )
            CommissionRow(
                label = strings.gstOnFeesLabel,
                value = "- ₹${String.format(Locale.US, "%,.2f", breakdown.gstOnFeesInr)}"
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.netPayoutLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = LeafOptimal
                )
                Text(
                    text = "₹${String.format(Locale.US, "%,.2f", breakdown.netPayoutInr)}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = LeafOptimal
                )
            }

            if (!plan.isPro && onUpgradeClick != null) {
                TextButton(
                    onClick = onUpgradeClick,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.WorkspacePremium,
                        contentDescription = null,
                        tint = HarvestGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = strings.saveWithProHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = HarvestGold
                    )
                }
            }
        }
    }
}

@Composable
private fun CommissionRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
