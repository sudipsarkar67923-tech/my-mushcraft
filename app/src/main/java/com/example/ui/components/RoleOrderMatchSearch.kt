package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.NetworkMemberEntity
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.model.IndianState
import com.example.model.UserRole
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.HarvestGoldContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LeafOptimal
import com.example.ui.theme.LeafOptimalContainer
import com.example.util.PinProximityEngine
import com.example.util.PinProximityTier

data class PartnerDirectoryEntry(
    val id: String,
    val name: String,
    val role: UserRole,
    val pinCode: String,
    val districtOrCity: String,
    val stateKey: String,
    val primaryOfferingOrNeed: String,
    val phoneMasked: String,
    val isVerified: Boolean,
    val trustScore: Int,
    val isPhotoVerified: Boolean = true,
    val isVideoVerified: Boolean = false,
    val buyerTypeKey: String = "WHOLESALE_HOTEL"
)

fun NetworkMemberEntity.toPartnerDirectoryEntry(): PartnerDirectoryEntry = PartnerDirectoryEntry(
    id = id.toString(),
    name = "$shopOrFarmName ($displayName)",
    role = UserRole.entries.firstOrNull { it.name == roleKey } ?: UserRole.FARMER,
    pinCode = pinCode,
    districtOrCity = cityDistrict,
    stateKey = stateKey,
    primaryOfferingOrNeed = stockOrDemandSummary,
    phoneMasked = PinProximityEngine.maskIndianPhone(phoneNumber),
    isVerified = verifiedByMushCraft,
    trustScore = trustScorePct,
    isPhotoVerified = isPhotoVerified,
    isVideoVerified = isVideoVerified,
    buyerTypeKey = buyerTypeKey
)

private enum class SellerMatchDirection {
    BUY_FROM_FARMERS,
    SELL_TO_BUYERS
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoleOrderMatchSearch(
    currentUserRole: UserRole,
    userPinCode: String,
    allPartners: List<PartnerDirectoryEntry>,
    language: AppLanguage,
    strings: AppStrings,
    onSelectPartner: (PartnerDirectoryEntry) -> Unit,
    modifier: Modifier = Modifier,
    initialCategoryFilter: String = ""
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryFilter by remember(initialCategoryFilter) { mutableStateOf(initialCategoryFilter) }
    var selectedTierFilter by remember { mutableStateOf<PinProximityTier?>(null) }
    var sellerDirection by remember { mutableStateOf(SellerMatchDirection.BUY_FROM_FARMERS) }

    val targetRoles = when (currentUserRole) {
        UserRole.BUYER -> listOf(UserRole.SELLER, UserRole.FARMER)
        UserRole.SELLER -> when (sellerDirection) {
            SellerMatchDirection.BUY_FROM_FARMERS -> listOf(UserRole.FARMER)
            SellerMatchDirection.SELL_TO_BUYERS -> listOf(UserRole.BUYER)
        }
        UserRole.FARMER -> listOf(UserRole.SELLER, UserRole.BUYER)
    }

    val categoryTags = remember {
        listOf(
            "" to "All",
            "Oyster" to "Oyster",
            "Milky" to "Milky",
            "Button" to "Button",
            "Paddy" to "Paddy Straw",
            "Shiitake" to "Shiitake",
            "Dried" to "Dried / Kits"
        )
    }

    val filteredPartners = remember(
        allPartners,
        currentUserRole,
        sellerDirection,
        searchQuery,
        selectedCategoryFilter,
        selectedTierFilter,
        userPinCode
    ) {
        val q = searchQuery.trim()
        val matched = allPartners.filter { partner ->
            val matchRole = partner.role in targetRoles
            val stLabel = IndianState.fromKey(partner.stateKey).label(language)
            val matchQuery = q.isBlank() ||
                partner.name.contains(q, ignoreCase = true) ||
                partner.pinCode.contains(q) ||
                partner.districtOrCity.contains(q, ignoreCase = true) ||
                stLabel.contains(q, ignoreCase = true) ||
                partner.primaryOfferingOrNeed.contains(q, ignoreCase = true)
            val matchCat = selectedCategoryFilter.isBlank() ||
                partner.primaryOfferingOrNeed.contains(selectedCategoryFilter, ignoreCase = true) ||
                (selectedCategoryFilter == "Dried" &&
                    (partner.primaryOfferingOrNeed.contains("Kit", ignoreCase = true) ||
                        partner.primaryOfferingOrNeed.contains("Spawn", ignoreCase = true)))
            val tier = PinProximityEngine.classifyProximity(userPinCode, partner.pinCode)
            val matchTier = selectedTierFilter == null || tier == selectedTierFilter

            matchRole && matchQuery && matchCat && matchTier
        }
        PinProximityEngine.sortByPinProximity(
            userPin = userPinCode,
            items = matched,
            pinExtractor = { it.pinCode },
            tieBreakerTrustScore = { it.trustScore }
        )
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("role_order_match_search_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.networkTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "PIN Anchor: ${userPinCode.ifBlank { "711101" }} • 4-Tier Distance Priority",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (currentUserRole == UserRole.SELLER) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = sellerDirection == SellerMatchDirection.BUY_FROM_FARMERS,
                        onClick = { sellerDirection = SellerMatchDirection.BUY_FROM_FARMERS },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("seller_match_buy_farmers_btn")
                    ) {
                        Text(
                            text = strings.sellerMatchBuyFarmers,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    SegmentedButton(
                        selected = sellerDirection == SellerMatchDirection.SELL_TO_BUYERS,
                        onClick = { sellerDirection = SellerMatchDirection.SELL_TO_BUYERS },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("seller_match_sell_buyers_btn")
                    ) {
                        Text(
                            text = strings.sellerMatchSellBuyers,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text(strings.searchPartnerPlaceholder) },
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("partner_search_input")
            )

            // Mushroom Category Quick Filter Chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                categoryTags.forEach { (key, label) ->
                    FilterChip(
                        selected = selectedCategoryFilter == key,
                        onClick = { selectedCategoryFilter = key },
                        label = { Text(label) },
                        modifier = Modifier.testTag("partner_cat_chip_${key.ifBlank { "all" }.lowercase()}")
                    )
                }
            }

            // Proximity Tier Filter Chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = selectedTierFilter == null,
                    onClick = { selectedTierFilter = null },
                    label = { Text(strings.filterAllRoles) }
                )
                FilterChip(
                    selected = selectedTierFilter == PinProximityTier.SAME_PIN,
                    onClick = { selectedTierFilter = PinProximityTier.SAME_PIN },
                    label = { Text("Same PIN") }
                )
                FilterChip(
                    selected = selectedTierFilter == PinProximityTier.NEARBY_DISTRICT,
                    onClick = { selectedTierFilter = PinProximityTier.NEARBY_DISTRICT },
                    label = { Text("Same District") }
                )
                FilterChip(
                    selected = selectedTierFilter == PinProximityTier.SAME_STATE,
                    onClick = { selectedTierFilter = PinProximityTier.SAME_STATE },
                    label = { Text("Same State") }
                )
            }

            if (filteredPartners.isEmpty()) {
                Text(
                    text = strings.noPartnersFoundMsg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    filteredPartners.take(6).forEach { partner ->
                        val tier = PinProximityEngine.classifyProximity(userPinCode, partner.pinCode)
                        val (badgeText, badgeBg, badgeFg) = when (tier) {
                            PinProximityTier.SAME_PIN ->
                                Triple("Same PIN • Instant Pickup/Delivery", LeafOptimalContainer, LeafOptimal)
                            PinProximityTier.NEARBY_DISTRICT ->
                                Triple("Same District • Same-Day Fresh", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)
                            PinProximityTier.SAME_STATE ->
                                Triple("Same State • Next-Day", HarvestGoldContainer, HarvestGold)
                            PinProximityTier.PAN_INDIA_COURIER ->
                                Triple("Pan-India • Dried/Bulk Only", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("matched_partner_card_${partner.id}")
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
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = partner.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (partner.isVerified) {
                                            Icon(
                                                Icons.Default.Verified,
                                                contentDescription = strings.mushCraftVerifiedBadge,
                                                tint = LeafOptimal,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = badgeBg
                                    ) {
                                        Text(
                                            text = badgeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = badgeFg,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = "${partner.role.name} • ${partner.districtOrCity}, ${IndianState.fromKey(partner.stateKey).label(language)} (${partner.pinCode}) • ${partner.phoneMasked}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (partner.primaryOfferingOrNeed.isNotBlank()) {
                                    Text(
                                        text = partner.primaryOfferingOrNeed,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (partner.isPhotoVerified) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = LeafOptimalContainer
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = LeafOptimal, modifier = Modifier.size(12.dp))
                                                Text(
                                                    text = strings.photoVerifiedRealBadge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = LeafOptimal,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                    if (partner.isVideoVerified) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Default.Videocam, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
                                                Text(
                                                    text = strings.liveVideoVerifiedBadge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }

                                Button(
                                    onClick = { onSelectPartner(partner) },
                                    modifier = Modifier
                                        .align(Alignment.End)
                                        .heightIn(min = 48.dp)
                                        .testTag("select_partner_${partner.id}")
                                ) {
                                    Text(strings.selectPartnerOrderBtn)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
