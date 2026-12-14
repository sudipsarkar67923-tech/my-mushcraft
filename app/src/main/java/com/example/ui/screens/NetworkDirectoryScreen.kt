package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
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
import com.example.util.SecurityGuard

private enum class RoleFilter {
    ALL,
    FARMERS,
    SELLERS,
    BUYERS
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NetworkDirectoryScreen(
    members: List<NetworkMemberEntity>,
    userPinCode: String,
    language: AppLanguage,
    strings: AppStrings,
    onToggleConnect: (NetworkMemberEntity) -> Unit,
    onOpenVideoConnect: (partnerName: String?) -> Unit,
    onFlagSuspicious: (NetworkMemberEntity) -> Unit,
    onMessage: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(RoleFilter.ALL) }
    var customUserPin by remember(userPinCode) {
        mutableStateOf(if (PinProximityEngine.isValidIndianPin(userPinCode)) userPinCode else "711101")
    }

    val filtered = remember(members, searchQuery, activeFilter) {
        val q = searchQuery.trim().lowercase()
        members.filter { m ->
            val matchRole = when (activeFilter) {
                RoleFilter.ALL -> true
                RoleFilter.FARMERS -> m.roleKey == UserRole.FARMER.name
                RoleFilter.SELLERS -> m.roleKey == UserRole.SELLER.name
                RoleFilter.BUYERS -> m.roleKey == UserRole.BUYER.name
            }
            val matchQuery = if (q.isBlank()) true else {
                m.displayName.lowercase().contains(q) ||
                    m.shopOrFarmName.lowercase().contains(q) ||
                    m.cityDistrict.lowercase().contains(q) ||
                    m.stateKey.lowercase().contains(q) ||
                    m.pinCode.contains(q)
            }
            matchRole && matchQuery
        }
    }

    val sortedMembers = remember(filtered, customUserPin) {
        PinProximityEngine.sortByPinProximity(
            userPin = customUserPin,
            items = filtered,
            pinExtractor = { it.pinCode },
            tieBreakerTrustScore = { it.trustScorePct }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("network_directory_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Banner
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = LeafOptimalContainer),
                border = BorderStroke(1.dp, LeafOptimal),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.People,
                            contentDescription = null,
                            tint = LeafOptimal,
                            modifier = Modifier.size(28.dp)
                        )
                        Column {
                            Text(
                                text = strings.networkTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.networkSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider()

                    // PIN Proximity Anchor Indicator
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = LeafOptimal,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${strings.tierSamePinBadge.substringBefore(" •")}: $customUserPin (${IndianState.stateForPin(customUserPin).label(language)})",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = LeafOptimal
                            )
                        }

                        Button(
                            onClick = { onOpenVideoConnect(null) },
                            colors = ButtonDefaults.buttonColors(containerColor = LeafOptimal),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .testTag("network_open_video_modal_btn")
                        ) {
                            Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.videoConnectBtn, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Search & PIN Input Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchPinOrStateHint) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("network_search_input")
                )

                OutlinedTextField(
                    value = customUserPin,
                    onValueChange = { next ->
                        val sanitized = SecurityGuard.sanitizePinCodeInput(next)
                        customUserPin = sanitized
                    },
                    label = { Text("My PIN") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .width(110.dp)
                        .testTag("network_my_pin_input")
                )
            }
        }

        // Role Filter Pills
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = activeFilter == RoleFilter.ALL,
                    onClick = { activeFilter = RoleFilter.ALL },
                    label = { Text(strings.filterAllRoles) },
                    modifier = Modifier.testTag("network_filter_all")
                )
                FilterChip(
                    selected = activeFilter == RoleFilter.FARMERS,
                    onClick = { activeFilter = RoleFilter.FARMERS },
                    leadingIcon = { Icon(Icons.Default.Agriculture, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(strings.filterFarmers) },
                    modifier = Modifier.testTag("network_filter_farmers")
                )
                FilterChip(
                    selected = activeFilter == RoleFilter.SELLERS,
                    onClick = { activeFilter = RoleFilter.SELLERS },
                    leadingIcon = { Icon(Icons.Default.Storefront, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(strings.filterSellers) },
                    modifier = Modifier.testTag("network_filter_sellers")
                )
                FilterChip(
                    selected = activeFilter == RoleFilter.BUYERS,
                    onClick = { activeFilter = RoleFilter.BUYERS },
                    leadingIcon = { Icon(Icons.Default.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(strings.filterBuyers) },
                    modifier = Modifier.testTag("network_filter_buyers")
                )
            }
        }

        // Member Count and Corridor Notice
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${sortedMembers.size} Verified Members",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Ranked by PIN proximity",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Member Cards
        items(sortedMembers, key = { it.id }) { member ->
            val tier = PinProximityEngine.classifyProximity(customUserPin, member.pinCode)
            val st = IndianState.fromKey(member.stateKey)

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (member.isReportedSuspicious) {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                ),
                border = BorderStroke(
                    width = if (tier == PinProximityTier.SAME_PIN) 2.dp else 1.dp,
                    color = when (tier) {
                        PinProximityTier.SAME_PIN -> LeafOptimal
                        PinProximityTier.NEARBY_DISTRICT -> MaterialTheme.colorScheme.primary
                        PinProximityTier.SAME_STATE -> HarvestGold
                        PinProximityTier.PAN_INDIA_COURIER -> MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("network_member_card_${member.id}")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Top row: Role + 4-Tier Badge + Reported flag
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = when (member.roleKey) {
                                        UserRole.FARMER.name -> strings.roleFarmer
                                        UserRole.SELLER.name -> strings.roleSeller
                                        else -> strings.roleBuyer
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            // 4-Tier Proximity Badge
                            val (badgeBg, badgeFg, badgeText) = when (tier) {
                                PinProximityTier.SAME_PIN -> Triple(LeafOptimalContainer, LeafOptimal, strings.tierSamePinBadge)
                                PinProximityTier.NEARBY_DISTRICT -> Triple(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, strings.tierNearbyDistrictBadge)
                                PinProximityTier.SAME_STATE -> Triple(HarvestGoldContainer, HarvestGold, strings.tierSameStateBadge)
                                PinProximityTier.PAN_INDIA_COURIER -> Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, strings.tierPanIndiaBadge)
                            }

                            Surface(
                                color = badgeBg,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = badgeFg,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (member.isReportedSuspicious) {
                            Surface(
                                color = MaterialTheme.colorScheme.error,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = strings.reportedSuspiciousBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onError,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    // Shop / Farm Name & Person
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = member.shopOrFarmName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${member.displayName} • ${member.cityDistrict}, ${st.label(language)} (${member.pinCode})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Trust, OTP & AI Rating strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = LeafOptimal, modifier = Modifier.size(16.dp))
                            Text(
                                text = strings.mushCraftVerifiedBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = LeafOptimal
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = HarvestGold, modifier = Modifier.size(14.dp))
                            Text(
                                text = "${strings.trustScoreLabel}: ${member.trustScorePct}% (${member.completedDeliveries} del)",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (member.isPhotoVerified || member.isVideoVerified) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (member.isPhotoVerified) {
                                Surface(
                                    color = LeafOptimalContainer,
                                    shape = RoundedCornerShape(50)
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
                            if (member.isVideoVerified) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(50)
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
                    }

                    // Stock or Demand Summary
                    if (member.stockOrDemandSummary.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = member.stockOrDemandSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Phone row: Masked vs Full
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = if (member.isConnected) {
                                    PinProximityEngine.formatFullIndianPhone(member.phoneNumber)
                                } else {
                                    PinProximityEngine.maskIndianPhone(member.phoneNumber)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = if (member.isConnected) LeafOptimal else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (!member.isConnected) {
                            Text(
                                text = strings.maskedPhoneNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider()

                    // Action buttons: Connect + Video Call + Report
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (member.isConnected) {
                            OutlinedButton(
                                onClick = { onToggleConnect(member) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("network_connect_btn_${member.id}")
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = LeafOptimal, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.connectedBadge, color = LeafOptimal, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = { onToggleConnect(member) },
                                colors = ButtonDefaults.buttonColors(containerColor = LeafOptimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("network_connect_btn_${member.id}")
                            ) {
                                Text(strings.connectBtn, fontWeight = FontWeight.Bold)
                            }
                        }

                        OutlinedButton(
                            onClick = { onOpenVideoConnect(member.shopOrFarmName) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("network_video_btn_${member.id}")
                        ) {
                            Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.videoCallShortBtn)
                        }

                        IconButton(
                            onClick = { onFlagSuspicious(member) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("network_flag_btn_${member.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Flag,
                                contentDescription = strings.reportSuspiciousBtn,
                                tint = if (member.isReportedSuspicious) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
