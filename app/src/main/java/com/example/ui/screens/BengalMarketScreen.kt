package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.MarketListingEntity
import com.example.data.MarketOrderEntity
import com.example.data.RetailSkuEntity
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.model.CartItem
import com.example.model.IndianState
import com.example.model.ListingPackType
import com.example.model.MushroomVariety
import com.example.model.OrderPaymentMethod
import com.example.model.OrderStatus
import com.example.model.RetailSkuCategory
import com.example.model.UserRole
import com.example.model.WbDistrict
import com.example.ui.components.CommissionSummaryCard
import com.example.ui.components.PartnerDirectoryEntry
import com.example.ui.components.PunnetQrTraceabilityDialog
import com.example.ui.components.RoleOrderMatchSearch
import com.example.ui.theme.AlertUrgent
import com.example.ui.theme.AlertUrgentContainer
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.HarvestGoldContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LeafOptimal
import com.example.ui.theme.LeafOptimalContainer
import com.example.util.ImageUtils
import com.example.util.MonetizationEngine
import com.example.util.PhotoTrustVerifier
import com.example.util.PinProximityEngine
import com.example.util.SubscriptionPlan
import com.example.util.VideoVerificationEngine
import kotlinx.coroutines.launch
import java.net.URLEncoder
import java.util.Locale

private data class QrPreviewSpec(
    val batchId: String,
    val varietyLabel: String,
    val harvestDateLabel: String,
    val healthScore: Int,
    val district: String
)

@Composable
fun FarmerMarketScreen(
    listings: List<MarketListingEntity>,
    skus: List<RetailSkuEntity>,
    cartItems: List<CartItem>,
    currentPlan: SubscriptionPlan,
    language: AppLanguage,
    strings: AppStrings,
    onDeleteListing: (Long) -> Unit,
    onOpenProModal: () -> Unit,
    onAddToCart: (RetailSkuEntity) -> Unit,
    onUpdateCartQty: (Long, Int) -> Unit,
    onPlaceOrder: (
        buyerName: String,
        buyerPhone: String,
        pinCode: String,
        paymentMethod: OrderPaymentMethod,
        isVideoVerified: Boolean,
        verifiedVideoPath: String
    ) -> Unit,
    onMessage: (String) -> Unit,
    onStartFarmingWithAi: () -> Unit = {},
    networkPartners: List<PartnerDirectoryEntry> = emptyList(),
    userPinCode: String = "711101",
    isHomeRetailBuyer: Boolean = false,
    modifier: Modifier = Modifier
) {
    var previewStorefront by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = if (isWide) 1120.dp else 620.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.marketTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { previewStorefront = false },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (!previewStorefront) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                contentColor = if (!previewStorefront) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("market_grower_mode_btn")
                        ) {
                            Text(strings.growerListingsMode, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = { previewStorefront = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (previewStorefront) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                contentColor = if (previewStorefront) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("market_buyer_preview_btn")
                        ) {
                            Text(strings.buyerStorefrontMode, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            if (!previewStorefront) {
                if (networkPartners.isNotEmpty()) {
                    RoleOrderMatchSearch(
                        currentUserRole = UserRole.FARMER,
                        userPinCode = userPinCode,
                        allPartners = networkPartners,
                        language = language,
                        strings = strings,
                        onSelectPartner = { partner ->
                            onMessage("${strings.selectPartnerOrderBtn}: ${partner.name} (${partner.pinCode})")
                        }
                    )
                }
                if (listings.isEmpty()) {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp))
                            Text(
                                text = "No grower harvest batches listed yet. Tap 'List Harvest on MushCraft Market' from your Action Card when mushrooms are Fruiting or Ready!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    listings.forEach { item ->
                        GrowerListingCard(
                            listing = item,
                            currentPlan = currentPlan,
                            language = language,
                            strings = strings,
                            onDelete = { onDeleteListing(item.id) },
                            onOpenProModal = onOpenProModal
                        )
                    }
                }
            } else {
                BuyerStorefrontContent(
                    skus = skus,
                    cartItems = cartItems,
                    currentPlan = currentPlan,
                    language = language,
                    strings = strings,
                    isWide = isWide,
                    networkPartners = networkPartners,
                    userPinCode = userPinCode,
                    isHomeRetailBuyer = isHomeRetailBuyer,
                    onAddToCart = onAddToCart,
                    onUpdateCartQty = onUpdateCartQty,
                    onPlaceOrder = onPlaceOrder,
                    onOpenProModal = onOpenProModal,
                    onStartFarmingWithAi = onStartFarmingWithAi,
                    onMessage = onMessage
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
    }
}

@Composable
private fun GrowerListingCard(
    listing: MarketListingEntity,
    currentPlan: SubscriptionPlan,
    language: AppLanguage,
    strings: AppStrings,
    onDelete: () -> Unit,
    onOpenProModal: () -> Unit
) {
    val variety = MushroomVariety.fromName(listing.varietyKey)
    val district = WbDistrict.entries.firstOrNull { it.name == listing.districtKey } ?: WbDistrict.HOWRAH
    val districtText = if (language == AppLanguage.BENGALI) district.displayBn else district.displayEn
    val gross = listing.weightKg * listing.pricePerKgInr

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (listing.isAcceptedBySeller) LeafOptimal else MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("grower_listing_${listing.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${listing.batchCode} • ${variety.label(strings)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$districtText (${listing.pinCode}) • ${listing.qualityGrade}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (listing.isAcceptedBySeller) {
                    Surface(shape = RoundedCornerShape(50), color = LeafOptimalContainer) {
                        Text(
                            text = strings.acceptedBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = LeafOptimal,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = strings.delete)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${String.format(Locale.US, "%.1f", listing.weightKg)} kg @ ₹${listing.pricePerKgInr.toInt()}/kg",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily)
                )
                Text(
                    text = if (listing.packTypeKey == ListingPackType.FRESH_PUNNET.name) strings.packTypeFreshLabel else strings.packTypeBulkLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            VerifiedMediaBadgeRow(
                isPhotoVerified = listing.isPhotoVerified,
                isVideoVerified = listing.isVideoVerified,
                strings = strings
            )

            CommissionSummaryCard(
                grossAmountInr = gross,
                plan = currentPlan,
                isCod = false,
                strings = strings,
                onUpgradeClick = onOpenProModal
            )
        }
    }
}

// --- SELLER MODE SCREENS ---

@Composable
fun SellerProcurementScreen(
    listings: List<MarketListingEntity>,
    currentPlan: SubscriptionPlan,
    language: AppLanguage,
    strings: AppStrings,
    onAcceptBatch: (MarketListingEntity) -> Unit,
    onOpenProModal: () -> Unit,
    networkPartners: List<PartnerDirectoryEntry> = emptyList(),
    userPinCode: String = "711101",
    onMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = if (isWide) 1120.dp else 620.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(strings.sellerProcurementTitle, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Inspect AI-verified farm batches from growers across India and accept wholesale lots directly into retail stock.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f)
                    )
                }
            }

            if (networkPartners.isNotEmpty()) {
                RoleOrderMatchSearch(
                    currentUserRole = UserRole.SELLER,
                    userPinCode = userPinCode,
                    allPartners = networkPartners,
                    language = language,
                    strings = strings,
                    onSelectPartner = { partner ->
                        onMessage("${strings.selectPartnerOrderBtn}: ${partner.name} (${partner.pinCode})")
                    }
                )
            }

            if (listings.isEmpty()) {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No farm harvest batches awaiting procurement yet. Farmers can list Ready batches from the Action Card.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            } else {
                listings.forEach { item ->
                    val variety = MushroomVariety.fromName(item.varietyKey)
                    val district = WbDistrict.entries.firstOrNull { it.name == item.districtKey } ?: WbDistrict.HOWRAH
                    val districtText = if (language == AppLanguage.BENGALI) district.displayBn else district.displayEn
                    val gross = item.weightKg * item.pricePerKgInr

                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${item.batchCode} • ${variety.label(strings)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "$districtText (${item.pinCode}) • AI Score ${item.healthScore}/100 (${item.qualityGrade})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${String.format(Locale.US, "%.1f", item.weightKg)} kg",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            VerifiedMediaBadgeRow(
                                isPhotoVerified = item.isPhotoVerified,
                                isVideoVerified = item.isVideoVerified,
                                strings = strings
                            )

                            CommissionSummaryCard(
                                grossAmountInr = gross,
                                plan = currentPlan,
                                isCod = false,
                                strings = strings,
                                onUpgradeClick = onOpenProModal
                            )

                            if (item.isAcceptedBySeller) {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = LeafOptimalContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = LeafOptimal)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.acceptedBadge, color = LeafOptimal, fontWeight = FontWeight.Bold)
                                    }
                                }
                            } else {
                                Button(
                                    onClick = { onAcceptBatch(item) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .testTag("accept_batch_${item.id}")
                                ) {
                                    Text(strings.acceptBatchBtn)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
    }
}

@Composable
fun SellerInventoryScreen(
    skus: List<RetailSkuEntity>,
    language: AppLanguage,
    strings: AppStrings,
    onUpdateSkuInventory: (Long, Double, Boolean, Int) -> Unit,
    onAddRetailSku: (RetailSkuEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }

    if (showAddDialog) {
        AddRetailSkuDialog(
            language = language,
            strings = strings,
            onDismiss = { showAddDialog = false },
            onSave = { sku ->
                onAddRetailSku(sku)
                showAddDialog = false
            }
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = if (isWide) 1120.dp else 620.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.sellerInventoryTitle, style = MaterialTheme.typography.titleLarge)
                FilledTonalButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("add_retail_sku_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.addRetailSkuBtn)
                }
            }

            skus.forEach { sku ->
                var priceText by remember(sku.id, sku.priceInr) { mutableStateOf(sku.priceInr.toInt().toString()) }
                val title = when (language) {
                    AppLanguage.BENGALI -> sku.titleBn
                    AppLanguage.HINDI -> sku.titleHi.ifBlank { sku.titleEn }
                    AppLanguage.ENGLISH -> sku.titleEn
                }
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${sku.packWeightLabel} • ${sku.originDistrict} (${sku.farmerBatchCode})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = sku.inStock,
                                onCheckedChange = { checked ->
                                    onUpdateSkuInventory(sku.id, sku.priceInr, checked, sku.stockUnits)
                                }
                            )
                        }

                        VerifiedMediaBadgeRow(
                            isPhotoVerified = sku.isPhotoVerified,
                            isVideoVerified = sku.isVideoVerified,
                            strings = strings
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = priceText,
                                onValueChange = { priceText = it },
                                label = { Text("Price (₹)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val p = priceText.trim().toDoubleOrNull() ?: sku.priceInr
                                    onUpdateSkuInventory(sku.id, p, sku.inStock, sku.stockUnits)
                                },
                                modifier = Modifier.heightIn(min = 50.dp)
                            ) {
                                Text(strings.save)
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
    }
}

@Composable
fun SellerDispatchScreen(
    orders: List<MarketOrderEntity>,
    strings: AppStrings,
    onUpdateOrderStatus: (Long, OrderStatus) -> Unit,
    onVerifyDeliveryOtp: (Long, String) -> Boolean = { _, _ -> false },
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var qrPreview by remember { mutableStateOf<QrPreviewSpec?>(null) }
    var verifyingOrder by remember { mutableStateOf<MarketOrderEntity?>(null) }
    var enteredOtpInput by remember { mutableStateOf("") }
    var otpErrorMsg by remember { mutableStateOf<String?>(null) }

    qrPreview?.let { spec ->
        PunnetQrTraceabilityDialog(
            batchId = spec.batchId,
            varietyLabel = spec.varietyLabel,
            harvestDateLabel = spec.harvestDateLabel,
            healthScore = spec.healthScore,
            district = spec.district,
            strings = strings,
            onMessage = onMessage,
            onDismiss = { qrPreview = null }
        )
    }

    verifyingOrder?.let { order ->
        AlertDialog(
            onDismissRequest = { verifyingOrder = null; enteredOtpInput = ""; otpErrorMsg = null },
            title = { Text(strings.enterOtpTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Order: ${order.orderCode} (${order.buyerName})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = enteredOtpInput,
                        onValueChange = { next ->
                            enteredOtpInput = next.filter { it.isDigit() }.take(4)
                            otpErrorMsg = null
                        },
                        label = { Text(strings.otpPlaceholder) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("seller_otp_input")
                    )
                    if (!otpErrorMsg.isNullOrBlank()) {
                        Text(
                            text = otpErrorMsg.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val verified = onVerifyDeliveryOtp(order.id, enteredOtpInput)
                        if (verified) {
                            verifyingOrder = null
                            enteredOtpInput = ""
                            otpErrorMsg = null
                        } else {
                            otpErrorMsg = strings.otpWrongMsg
                        }
                    },
                    modifier = Modifier.testTag("seller_confirm_otp_btn")
                ) {
                    Text(strings.verifyDeliveryOtpBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { verifyingOrder = null; enteredOtpInput = ""; otpErrorMsg = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = if (isWide) 1120.dp else 620.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(strings.sellerDispatchTitle, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Pan-India Courier & Local Corridor Dispatch. Verify 4-digit buyer OTP at handoff to release escrow payout.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f)
                    )
                }
            }

            if (orders.isEmpty()) {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No customer orders yet. Place a test order from Buyer mode to test dispatch & QR badge printing.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            } else {
                orders.forEach { order ->
                    val currentStatus = OrderStatus.entries.firstOrNull { it.name == order.statusKey } ?: OrderStatus.PENDING
                    val isFreshCorridor = PinProximityEngine.isSameFreshCorridor("711101", order.deliveryPinCode)

                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${order.orderCode} • ${order.buyerName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (currentStatus == OrderStatus.DELIVERED) LeafOptimalContainer else HarvestGoldContainer
                                ) {
                                    Text(
                                        text = if (order.isOtpVerified) strings.orderOtpVerifiedBadge else currentStatus.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (currentStatus == OrderStatus.DELIVERED) LeafOptimal else HarvestGold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${order.itemsSummary} • ₹${order.totalAmountInr.toInt()} (${order.paymentMethodKey})",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "Pin ${order.deliveryPinCode} (${order.deliveryDistrict}) • " +
                                    if (isFreshCorridor) "Same-Day Local Corridor" else "Pan-India Courier",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isFreshCorridor) LeafOptimal else HarvestGold
                            )

                            VerifiedMediaBadgeRow(
                                isPhotoVerified = false,
                                isVideoVerified = order.isVideoVerified,
                                strings = strings
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        qrPreview = QrPreviewSpec(
                                            batchId = order.batchCode,
                                            varietyLabel = order.itemsSummary.take(22),
                                            harvestDateLabel = order.harvestDateLabel,
                                            healthScore = order.aiHealthScore,
                                            district = order.deliveryDistrict
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("order_qr_badge_${order.id}")
                                ) {
                                    Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.printQrBadgeBtn)
                                }

                                if (currentStatus == OrderStatus.DISPATCHED && !order.isOtpVerified) {
                                    Button(
                                        onClick = { verifyingOrder = order },
                                        colors = ButtonDefaults.buttonColors(containerColor = LeafOptimal),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("verify_otp_btn_${order.id}")
                                    ) {
                                        Text(strings.verifyDeliveryOtpBtn)
                                    }
                                } else {
                                    val nextStatus = when (currentStatus) {
                                        OrderStatus.PENDING -> OrderStatus.PACKED
                                        OrderStatus.PACKED -> OrderStatus.DISPATCHED
                                        OrderStatus.DISPATCHED -> OrderStatus.DELIVERED
                                        OrderStatus.DELIVERED -> null
                                    }
                                    if (nextStatus != null) {
                                        Button(
                                            onClick = {
                                                if (nextStatus == OrderStatus.DELIVERED) {
                                                    verifyingOrder = order
                                                } else {
                                                    onUpdateOrderStatus(order.id, nextStatus)
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                        ) {
                                            Text("Mark ${nextStatus.name}")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
    }
}

// --- BUYER MODE SCREENS ---

@Composable
fun BuyerShopScreen(
    skus: List<RetailSkuEntity>,
    cartItems: List<CartItem>,
    currentPlan: SubscriptionPlan,
    language: AppLanguage,
    strings: AppStrings,
    onAddToCart: (RetailSkuEntity) -> Unit,
    onUpdateCartQty: (Long, Int) -> Unit,
    onPlaceOrder: (
        buyerName: String,
        buyerPhone: String,
        pinCode: String,
        paymentMethod: OrderPaymentMethod,
        isVideoVerified: Boolean,
        verifiedVideoPath: String
    ) -> Unit,
    onOpenProModal: () -> Unit,
    onStartFarmingWithAi: () -> Unit,
    onMessage: (String) -> Unit,
    networkPartners: List<PartnerDirectoryEntry> = emptyList(),
    userPinCode: String = "711101",
    isHomeRetailBuyer: Boolean = false,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = if (isWide) 1120.dp else 620.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                BuyerStorefrontContent(
                    skus = skus,
                    cartItems = cartItems,
                    currentPlan = currentPlan,
                    language = language,
                    strings = strings,
                    isWide = isWide,
                    networkPartners = networkPartners,
                    userPinCode = userPinCode,
                    isHomeRetailBuyer = isHomeRetailBuyer,
                    onAddToCart = onAddToCart,
                    onUpdateCartQty = onUpdateCartQty,
                    onPlaceOrder = onPlaceOrder,
                    onOpenProModal = onOpenProModal,
                    onStartFarmingWithAi = onStartFarmingWithAi,
                    onMessage = onMessage
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BuyerStorefrontContent(
    skus: List<RetailSkuEntity>,
    cartItems: List<CartItem>,
    currentPlan: SubscriptionPlan,
    language: AppLanguage,
    strings: AppStrings,
    isWide: Boolean,
    networkPartners: List<PartnerDirectoryEntry>,
    userPinCode: String,
    isHomeRetailBuyer: Boolean,
    onAddToCart: (RetailSkuEntity) -> Unit,
    onUpdateCartQty: (Long, Int) -> Unit,
    onPlaceOrder: (
        buyerName: String,
        buyerPhone: String,
        pinCode: String,
        paymentMethod: OrderPaymentMethod,
        isVideoVerified: Boolean,
        verifiedVideoPath: String
    ) -> Unit,
    onOpenProModal: () -> Unit,
    onStartFarmingWithAi: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf(RetailSkuCategory.ALL) }
    var pinInput by remember(userPinCode) { mutableStateOf(userPinCode.ifBlank { "711101" }) }
    var pinStatusMsg by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var showCartDialog by remember { mutableStateOf(false) }
    var qrPreview by remember { mutableStateOf<QrPreviewSpec?>(null) }

    qrPreview?.let { spec ->
        PunnetQrTraceabilityDialog(
            batchId = spec.batchId,
            varietyLabel = spec.varietyLabel,
            harvestDateLabel = spec.harvestDateLabel,
            healthScore = spec.healthScore,
            district = spec.district,
            strings = strings,
            onMessage = onMessage,
            onDismiss = { qrPreview = null }
        )
    }

    if (showCartDialog) {
        BuyerCartCheckoutDialog(
            cartItems = cartItems,
            defaultPin = pinInput,
            currentPlan = currentPlan,
            language = language,
            strings = strings,
            isHomeRetailBuyer = isHomeRetailBuyer,
            onUpdateQty = onUpdateCartQty,
            onOpenProModal = onOpenProModal,
            onPlaceOrder = { name, phone, pin, method, isVideoOk, videoPath ->
                onPlaceOrder(name, phone, pin, method, isVideoOk, videoPath)
                showCartDialog = false
            },
            onWhatsAppOrder = { name, pin, isVideoOk, videoPath ->
                val summary = cartItems.joinToString(", ") { "${it.quantity}x ${it.title}" }
                val total = cartItems.sumOf { it.priceInr * it.quantity }.toInt()
                val text = "MushCraft Order | Name: $name | Pin: $pin | Items: $summary | Total: ₹$total"
                val encoded = URLEncoder.encode(text, "UTF-8")
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/?text=$encoded")))
                }
                onPlaceOrder(name, "WhatsApp", pin, OrderPaymentMethod.WHATSAPP_DIRECT, isVideoOk, videoPath)
                showCartDialog = false
            },
            onDismiss = { showCartDialog = false }
        )
    }

    // Public Landing Hero Banner
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("buyer_landing_hero_banner")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF064E3B),
                            Color(0xFF0D7A52)
                        )
                    )
                )
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "MushCraft (মাশক্রাফট) Android App — Tracked by AI from Spawn to Punnet across West Bengal!"
                            )
                        }
                        runCatching { context.startActivity(Intent.createChooser(shareIntent, strings.downloadAndroidAppBadge)) }
                        onMessage(strings.downloadAndroidAppBadge)
                    },
                    shape = RoundedCornerShape(50),
                    color = HarvestGoldContainer,
                    border = BorderStroke(1.dp, HarvestGold),
                    modifier = Modifier.testTag("download_android_app_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = strings.downloadAndroidAppBadge,
                            tint = HarvestGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = strings.downloadAndroidAppBadge,
                            style = MaterialTheme.typography.labelMedium,
                            color = HarvestGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Text(
                    text = strings.landingHeroTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.landingHeroSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.90f)
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onStartFarmingWithAi,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HarvestGold,
                            contentColor = Color(0xFF1A1405)
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("landing_start_farming_cta")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.startFarmingAiCta, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { selectedCategory = RetailSkuCategory.SUPPLY_KITS },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("landing_view_supply_kits_btn")
                    ) {
                        Icon(Icons.Default.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.catSupplyKits)
                    }
                }
            }
        }
    }

    // Header + Cart Button
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(strings.buyerStoreTitle, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        val cartCount = cartItems.sumOf { it.quantity }
        Button(
            onClick = { showCartDialog = true },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("buyer_view_cart_btn")
        ) {
            Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("${strings.viewCartBtn} ($cartCount)")
        }
    }

    // WB Pin-Code Delivery Checker
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { pinInput = it.take(6) },
                    label = { Text(strings.pinCheckPlaceholder) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wb_pin_input")
                )
                FilledTonalButton(
                    onClick = {
                        pinStatusMsg = when {
                            !WbDistrict.isValidBengalPin(pinInput) -> false to strings.pinInvalidMsg
                            WbDistrict.isFastFreshPinCode(pinInput) -> true to strings.pinFastDeliveryMsg
                            else -> true to strings.pinStatewideDriedOnlyMsg
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .testTag("check_wb_pin_btn")
                ) {
                    Icon(Icons.Default.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.checkDeliveryBtn)
                }
            }

            pinStatusMsg?.let { (valid, msg) ->
                val isFast = WbDistrict.isFastFreshPinCode(pinInput)
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (!valid) AlertUrgentContainer else if (isFast) LeafOptimalContainer else HarvestGoldContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (!valid) AlertUrgent else if (isFast) LeafOptimal else HarvestGold,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }

    // Role-Smart Nearby Seller & Farmer Partner Search
    if (networkPartners.isNotEmpty()) {
        RoleOrderMatchSearch(
            currentUserRole = UserRole.BUYER,
            userPinCode = if (PinProximityEngine.isValidIndianPin(pinInput)) pinInput else userPinCode,
            allPartners = networkPartners,
            language = language,
            strings = strings,
            onSelectPartner = { partner ->
                onMessage("${strings.selectPartnerOrderBtn}: ${partner.name} (${partner.pinCode})")
            }
        )
    }

    // Category Filter Chips
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        RetailSkuCategory.entries.forEach { cat ->
            val label = when (cat) {
                RetailSkuCategory.ALL -> strings.catAll
                RetailSkuCategory.FRESH_PUNNETS -> strings.catFreshPunnets
                RetailSkuCategory.BULK_RESTAURANT -> strings.catBulkRestaurant
                RetailSkuCategory.DRIED_POWDER -> strings.catDriedPowder
                RetailSkuCategory.PICKLES -> strings.catPickles
                RetailSkuCategory.SUPPLY_KITS -> strings.catSupplyKits
            }
            FilterChip(
                selected = selectedCategory == cat,
                onClick = { selectedCategory = cat },
                label = { Text(label) }
            )
        }
    }

    val filteredSkus = remember(skus, selectedCategory) {
        if (selectedCategory == RetailSkuCategory.ALL) skus
        else skus.filter { it.categoryKey == selectedCategory.name }
    }

    if (isWide) {
        filteredSkus.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { sku ->
                    BuyerSkuCard(
                        sku = sku,
                        language = language,
                        strings = strings,
                        pinInput = pinInput,
                        onShowQr = { qrPreview = it },
                        onAddToCart = { onAddToCart(sku) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    } else {
        filteredSkus.forEach { sku ->
            BuyerSkuCard(
                sku = sku,
                language = language,
                strings = strings,
                pinInput = pinInput,
                onShowQr = { qrPreview = it },
                onAddToCart = { onAddToCart(sku) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun BuyerSkuCard(
    sku: RetailSkuEntity,
    language: AppLanguage,
    strings: AppStrings,
    pinInput: String,
    onShowQr: (QrPreviewSpec) -> Unit,
    onAddToCart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val title = when (language) {
        AppLanguage.BENGALI -> sku.titleBn
        AppLanguage.HINDI -> sku.titleHi.ifBlank { sku.titleEn }
        AppLanguage.ENGLISH -> sku.titleEn
    }
    val isFastZone = PinProximityEngine.isSameFreshCorridor(sku.originPinCode, pinInput)
    val blockedByPin = sku.isFreshPerishable && PinProximityEngine.isValidIndianPin(pinInput) && !isFastZone
    val unlocksFreePro = sku.categoryKey == RetailSkuCategory.SUPPLY_KITS.name ||
        sku.priceInr >= MonetizationEngine.PHYSICAL_KIT_PRO_THRESHOLD_INR

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (unlocksFreePro) 1.5.dp else 1.dp,
            color = if (unlocksFreePro) HarvestGold else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier.testTag("buyer_sku_card_${sku.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (unlocksFreePro) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = HarvestGoldContainer,
                    border = BorderStroke(1.dp, HarvestGold),
                    modifier = Modifier.testTag("sku_pro_bundle_badge_${sku.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WorkspacePremium,
                            contentDescription = null,
                            tint = HarvestGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = strings.bundlePromoBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = HarvestGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${sku.packWeightLabel} • ${sku.originDistrict}, ${IndianState.fromKey(sku.stateKey).label(language)} (${sku.originPinCode})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "₹${sku.priceInr.toInt()}",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = LeafOptimal
                )
            }

            // Farm Traceability Badge
            Surface(
                onClick = {
                    onShowQr(
                        QrPreviewSpec(
                            batchId = sku.farmerBatchCode,
                            varietyLabel = title,
                            harvestDateLabel = sku.harvestDateLabel,
                            healthScore = sku.aiHealthScore,
                            district = sku.originDistrict
                        )
                    )
                },
                shape = MaterialTheme.shapes.small,
                color = LeafOptimalContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Verified, contentDescription = null, tint = LeafOptimal, modifier = Modifier.size(16.dp))
                        Text(
                            text = "${sku.harvestDateLabel} • ${sku.farmerBatchCode} • AI Score: ${sku.aiHealthScore}/100",
                            style = MaterialTheme.typography.labelSmall,
                            color = LeafOptimal
                        )
                    }
                    Icon(Icons.Default.QrCode2, contentDescription = strings.qrTraceabilityTitle, tint = LeafOptimal, modifier = Modifier.size(18.dp))
                }
            }

            if (blockedByPin) {
                Text(
                    text = "Fresh perishable SKU limited to local 40km PIN corridor (${sku.originPinCode.take(3)}xxx)",
                    style = MaterialTheme.typography.labelSmall,
                    color = HarvestGold
                )
            }

            VerifiedMediaBadgeRow(
                isPhotoVerified = sku.isPhotoVerified,
                isVideoVerified = sku.isVideoVerified,
                strings = strings
            )

            Button(
                onClick = onAddToCart,
                enabled = sku.inStock && !blockedByPin,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("add_to_cart_${sku.id}")
            ) {
                Icon(Icons.Default.ShoppingBag, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (sku.inStock) strings.addToCartBtn else strings.outOfStockLabel)
            }
        }
    }
}

@Composable
fun BuyerOrdersScreen(
    orders: List<MarketOrderEntity>,
    strings: AppStrings,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var qrPreview by remember { mutableStateOf<QrPreviewSpec?>(null) }

    qrPreview?.let { spec ->
        PunnetQrTraceabilityDialog(
            batchId = spec.batchId,
            varietyLabel = spec.varietyLabel,
            harvestDateLabel = spec.harvestDateLabel,
            healthScore = spec.healthScore,
            district = spec.district,
            strings = strings,
            onMessage = onMessage,
            onDismiss = { qrPreview = null }
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = if (isWide) 1120.dp else 620.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            Text(strings.buyerOrdersTitle, style = MaterialTheme.typography.titleLarge)

            if (orders.isEmpty()) {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No orders placed yet. Browse Fresh Punnets or Dried Mushrooms in Shop!",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            } else {
                orders.forEach { order ->
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(order.orderCode, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = order.statusKey,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = LeafOptimal
                                )
                            }
                            Text(order.itemsSummary, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "₹${order.totalAmountInr.toInt()} • ${order.paymentMethodKey} • Pin ${order.deliveryPinCode} (${order.deliveryDistrict})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            VerifiedMediaBadgeRow(
                                isPhotoVerified = false,
                                isVideoVerified = order.isVideoVerified,
                                strings = strings
                            )

                            // 4-Digit Delivery OTP Card
                            Surface(
                                color = LeafOptimalContainer,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, LeafOptimal),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("order_otp_card_${order.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = strings.orderOtpBuyerLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LeafOptimal,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (order.isOtpVerified) strings.orderOtpVerifiedBadge else "OTP: ${order.deliveryOtp}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = if (order.isOtpVerified) LeafOptimal else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (order.isOtpVerified) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = LeafOptimal)
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    qrPreview = QrPreviewSpec(
                                        batchId = order.batchCode,
                                        varietyLabel = order.itemsSummary.take(24),
                                        harvestDateLabel = order.harvestDateLabel,
                                        healthScore = order.aiHealthScore,
                                        district = order.deliveryDistrict
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.qrTraceabilityTitle)
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
    }
}

@Composable
private fun BuyerCartCheckoutDialog(
    cartItems: List<CartItem>,
    defaultPin: String,
    currentPlan: SubscriptionPlan,
    language: AppLanguage,
    strings: AppStrings,
    isHomeRetailBuyer: Boolean,
    onUpdateQty: (Long, Int) -> Unit,
    onOpenProModal: () -> Unit,
    onPlaceOrder: (
        name: String,
        phone: String,
        pin: String,
        method: OrderPaymentMethod,
        isVideoVerified: Boolean,
        verifiedVideoPath: String
    ) -> Unit,
    onWhatsAppOrder: (
        name: String,
        pin: String,
        isVideoVerified: Boolean,
        verifiedVideoPath: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var buyerName by remember { mutableStateOf("Kolkata Fresh Buyer") }
    var buyerPhone by remember { mutableStateOf("9830000000") }
    var pinCode by remember { mutableStateOf(defaultPin) }
    var useCod by remember { mutableStateOf(false) }

    // Live Video Verification state for Bulk (>=10 kg) or High-Value COD (>=1500 INR)
    var pendingVideoUri by remember { mutableStateOf<Uri?>(null) }
    var isVideoVerifying by remember { mutableStateOf(false) }
    var isVideoVerified by remember { mutableStateOf(false) }
    var verifiedVideoPath by remember { mutableStateOf("") }
    var videoStatusMsg by remember { mutableStateOf<String?>(null) }

    val videoCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = pendingVideoUri
        if (result.resultCode == Activity.RESULT_OK && uri != null) {
            scope.launch {
                isVideoVerifying = true
                videoStatusMsg = null
                val res = VideoVerificationEngine.verifyRecordedVideo(
                    context = context,
                    videoUri = uri,
                    role = UserRole.BUYER,
                    language = language
                )
                if (res.isValidVideo) {
                    verifiedVideoPath = VideoVerificationEngine.saveCompressedVerificationVideo(context, uri).orEmpty()
                    isVideoVerified = true
                    videoStatusMsg = "${strings.liveVideoVerifiedBadge} (${res.detectedItems})"
                } else {
                    isVideoVerified = false
                    videoStatusMsg = res.rejectionReason.ifBlank { strings.videoRequiredBulkBuyerErrorMsg }
                }
                isVideoVerifying = false
            }
        }
    }

    fun launchBuyerVideoCapture() {
        val uri = ImageUtils.createTempVideoNoteUri(context)
        pendingVideoUri = uri
        val intent = Intent(MediaStore.ACTION_VIDEO_CAPTURE).apply {
            putExtra(MediaStore.EXTRA_DURATION_LIMIT, 15)
            putExtra(MediaStore.EXTRA_VIDEO_QUALITY, 0)
            putExtra(MediaStore.EXTRA_OUTPUT, uri)
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        videoCaptureLauncher.launch(intent)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchBuyerVideoCapture() else videoStatusMsg = strings.cameraPermissionNeeded
    }

    val totalInr = cartItems.sumOf { it.priceInr * it.quantity }
    val totalWeightKg = CartItem.totalCartWeightKg(cartItems)
    val hasFresh = cartItems.any { it.isFreshPerishable }
    val freshPinBlocked = hasFresh && !PinProximityEngine.isSameFreshCorridor("711101", pinCode)
    val homeLimitExceeded = isHomeRetailBuyer && totalWeightKg > 5.0
    val requiresBulkVideo = totalWeightKg >= 10.0 || (useCod && totalInr >= 1500.0)
    val canCheckout = !freshPinBlocked &&
        !homeLimitExceeded &&
        (!requiresBulkVideo || isVideoVerified) &&
        PinProximityEngine.isValidIndianPin(pinCode)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.cartTitle) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (cartItems.isEmpty()) {
                    Text("Your cart is empty.", style = MaterialTheme.typography.bodyMedium)
                } else {
                    cartItems.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "₹${item.priceInr.toInt()} × ${item.quantity} (${String.format(Locale.US, "%.2f", item.unitWeightKg * item.quantity)} kg)",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { onUpdateQty(item.skuId, item.quantity - 1) }) { Text("-") }
                                Text("${item.quantity}", style = MaterialTheme.typography.labelLarge)
                                TextButton(onClick = { onUpdateQty(item.skuId, item.quantity + 1) }) { Text("+") }
                            }
                        }
                    }

                    Text(
                        text = "Total Weight: ${String.format(Locale.US, "%.2f", totalWeightKg)} kg",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.primary
                    )

                    if (isHomeRetailBuyer) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (homeLimitExceeded) AlertUrgentContainer else HarvestGoldContainer,
                            border = BorderStroke(1.dp, if (homeLimitExceeded) AlertUrgent else HarvestGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_home_limit_banner")
                        ) {
                            Text(
                                text = if (homeLimitExceeded) strings.homeBuyerLimitExceededMsg else strings.homeBuyerLimitBanner,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (homeLimitExceeded) AlertUrgent else HarvestGold,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }

                    HorizontalDivider()
                    OutlinedTextField(
                        value = buyerName,
                        onValueChange = { buyerName = it },
                        label = { Text("Name / Restaurant") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = buyerPhone,
                        onValueChange = { buyerPhone = it },
                        label = { Text("Phone") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pinCode,
                        onValueChange = { pinCode = it.take(6) },
                        label = { Text(strings.pinCodeLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (freshPinBlocked) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = AlertUrgentContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = AlertUrgent, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Fresh punnets deliver only within local 40km PIN corridors. Remove fresh items for Pan-India dried courier shipping.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AlertUrgent
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.payCodBtn, style = MaterialTheme.typography.bodySmall)
                        Switch(checked = useCod, onCheckedChange = { useCod = it })
                    }

                    if (requiresBulkVideo) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, if (isVideoVerified) LeafOptimal else HarvestGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_bulk_video_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = strings.videoRequiredBulkBuyerErrorMsg,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isVideoVerified) LeafOptimal else HarvestGold
                                )
                                OutlinedButton(
                                    onClick = {
                                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                                            PackageManager.PERMISSION_GRANTED
                                        if (granted) launchBuyerVideoCapture() else {
                                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                        }
                                    },
                                    enabled = !isVideoVerifying,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("checkout_record_video_btn")
                                ) {
                                    if (isVideoVerifying) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.videoVerifyingMsg)
                                    } else {
                                        Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (isVideoVerified) strings.liveVideoVerifiedBadge else strings.recordMandatoryVideoBtn)
                                    }
                                }
                                videoStatusMsg?.let { msg ->
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isVideoVerified) LeafOptimal else AlertUrgent,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = strings.videoAutoPurgeNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    CommissionSummaryCard(
                        grossAmountInr = totalInr,
                        plan = currentPlan,
                        isCod = useCod,
                        strings = strings,
                        onUpgradeClick = onOpenProModal
                    )

                    if (MonetizationEngine.qualifiesForFreeProBundle(cartItems, totalInr)) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = LeafOptimalContainer,
                            border = BorderStroke(1.dp, LeafOptimal),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_free_pro_eligible_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = LeafOptimal, modifier = Modifier.size(18.dp))
                                Text(
                                    text = strings.bundleEligibleBanner,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LeafOptimal,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (!useCod) {
                        Text(
                            text = strings.webRazorpayBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = {
                            onPlaceOrder(
                                buyerName.ifBlank { "All-India Buyer" },
                                buyerPhone.ifBlank { "N/A" },
                                pinCode,
                                if (useCod) OrderPaymentMethod.COD else OrderPaymentMethod.RAZORPAY_UPI,
                                isVideoVerified,
                                verifiedVideoPath
                            )
                        },
                        enabled = canCheckout,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("checkout_pay_btn")
                    ) {
                        Text(if (useCod) strings.payCodBtn else strings.payRazorpayUpiBtn)
                    }

                    FilledTonalButton(
                        onClick = {
                            onWhatsAppOrder(
                                buyerName.ifBlank { "All-India Buyer" },
                                pinCode,
                                isVideoVerified,
                                verifiedVideoPath
                            )
                        },
                        enabled = canCheckout,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("checkout_whatsapp_btn")
                    ) {
                        Text(strings.whatsappOrderBtn)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.close) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddRetailSkuDialog(
    language: AppLanguage,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (RetailSkuEntity) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var titleEn by remember { mutableStateOf("") }
    var titleBn by remember { mutableStateOf("") }
    var weightLabel by remember { mutableStateOf("200g Punnet") }
    var priceText by remember { mutableStateOf("75") }
    var category by remember { mutableStateOf(RetailSkuCategory.FRESH_PUNNETS) }
    var district by remember { mutableStateOf(WbDistrict.HOWRAH) }

    // Mandatory Camera Photo Verification (Seller)
    var pendingPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var isPhotoVerifying by remember { mutableStateOf(false) }
    var isPhotoVerified by remember { mutableStateOf(false) }
    var photoStatusMsg by remember { mutableStateOf<String?>(null) }

    // Mandatory 10-15s Live Video Verification (Seller)
    var pendingVideoUri by remember { mutableStateOf<Uri?>(null) }
    var isVideoVerifying by remember { mutableStateOf(false) }
    var isVideoVerified by remember { mutableStateOf(false) }
    var verifiedVideoPath by remember { mutableStateOf("") }
    var videoStatusMsg by remember { mutableStateOf<String?>(null) }
    var pendingMediaAction by remember { mutableStateOf<String?>(null) }

    val photoCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingPhotoUri
        if (success && uri != null) {
            scope.launch {
                isPhotoVerifying = true
                photoStatusMsg = null
                val bmp = ImageUtils.decodeAndResizeTo800(context, uri)
                if (bmp == null) {
                    isPhotoVerifying = false
                    isPhotoVerified = false
                    photoStatusMsg = strings.photoRequiredErrorMsg
                    return@launch
                }
                val res = PhotoTrustVerifier.verifyPhotoAuthenticity(
                    bitmap = bmp,
                    role = UserRole.SELLER,
                    isWholesaleBuyer = false,
                    language = language
                )
                if (res.isAuthenticRealPhoto) {
                    isPhotoVerified = true
                    photoStatusMsg = "${strings.photoVerifiedRealBadge} (${res.detectedSubject})"
                } else {
                    isPhotoVerified = false
                    photoStatusMsg = res.rejectionReason.ifBlank { strings.photoRequiredErrorMsg }
                }
                isPhotoVerifying = false
            }
        }
    }

    val videoCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = pendingVideoUri
        if (result.resultCode == Activity.RESULT_OK && uri != null) {
            scope.launch {
                isVideoVerifying = true
                videoStatusMsg = null
                val res = VideoVerificationEngine.verifyRecordedVideo(
                    context = context,
                    videoUri = uri,
                    role = UserRole.SELLER,
                    language = language
                )
                if (res.isValidVideo) {
                    verifiedVideoPath = VideoVerificationEngine.saveCompressedVerificationVideo(context, uri).orEmpty()
                    isVideoVerified = true
                    videoStatusMsg = "${strings.liveVideoVerifiedBadge} (${res.detectedItems})"
                } else {
                    isVideoVerified = false
                    videoStatusMsg = res.rejectionReason.ifBlank { strings.videoRequiredListingErrorMsg }
                }
                isVideoVerifying = false
            }
        }
    }

    fun launchCameraPhoto() {
        val uri = ImageUtils.createTempCameraUri(context)
        pendingPhotoUri = uri
        photoCaptureLauncher.launch(uri)
    }

    fun launchCameraVideo() {
        val uri = ImageUtils.createTempVideoNoteUri(context)
        pendingVideoUri = uri
        val intent = Intent(MediaStore.ACTION_VIDEO_CAPTURE).apply {
            putExtra(MediaStore.EXTRA_DURATION_LIMIT, 15)
            putExtra(MediaStore.EXTRA_VIDEO_QUALITY, 0)
            putExtra(MediaStore.EXTRA_OUTPUT, uri)
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        videoCaptureLauncher.launch(intent)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (pendingMediaAction == "video") launchCameraVideo() else launchCameraPhoto()
        } else {
            photoStatusMsg = strings.cameraPermissionNeeded
        }
        pendingMediaAction = null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addRetailSkuBtn) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = titleEn,
                    onValueChange = { titleEn = it },
                    label = { Text("Product Name (English)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = titleBn,
                    onValueChange = { titleBn = it },
                    label = { Text("পণ্যের নাম (বাংলা)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = weightLabel,
                    onValueChange = { weightLabel = it },
                    label = { Text("Pack Weight (e.g. 200g Punnet)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Price (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        RetailSkuCategory.FRESH_PUNNETS to strings.catFreshPunnets,
                        RetailSkuCategory.BULK_RESTAURANT to strings.catBulkRestaurant,
                        RetailSkuCategory.DRIED_POWDER to strings.catDriedPowder,
                        RetailSkuCategory.PICKLES to strings.catPickles,
                        RetailSkuCategory.SUPPLY_KITS to strings.catSupplyKits
                    ).forEach { (cat, lbl) ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(lbl) }
                        )
                    }
                }

                HorizontalDivider()
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, if (isPhotoVerified && isVideoVerified) LeafOptimal else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                                    PackageManager.PERMISSION_GRANTED
                                if (granted) launchCameraPhoto() else {
                                    pendingMediaAction = "photo"
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            enabled = !isPhotoVerifying,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("sku_verify_photo_btn")
                        ) {
                            if (isPhotoVerifying) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.photoVerifyingMsg)
                            } else {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isPhotoVerified) strings.photoVerifiedRealBadge else strings.captureMandatoryPhotoBtn)
                            }
                        }

                        photoStatusMsg?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isPhotoVerified) LeafOptimal else AlertUrgent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                                    PackageManager.PERMISSION_GRANTED
                                if (granted) launchCameraVideo() else {
                                    pendingMediaAction = "video"
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            enabled = !isVideoVerifying,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("sku_verify_video_btn")
                        ) {
                            if (isVideoVerifying) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.videoVerifyingMsg)
                            } else {
                                Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isVideoVerified) strings.liveVideoVerifiedBadge else strings.recordMandatoryVideoBtn)
                            }
                        }

                        videoStatusMsg?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isVideoVerified) LeafOptimal else AlertUrgent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Text(
                            text = strings.videoAutoPurgeNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceText.trim().toDoubleOrNull()?.coerceAtLeast(10.0) ?: 75.0
                    val isFresh = category == RetailSkuCategory.FRESH_PUNNETS ||
                        category == RetailSkuCategory.BULK_RESTAURANT
                    onSave(
                        RetailSkuEntity(
                            titleEn = titleEn.ifBlank { "Fresh Oyster Mushroom Punnet" },
                            titleBn = titleBn.ifBlank { titleEn.ifBlank { "তাজা ঝিনুক মাশরুম পানেট" } },
                            categoryKey = category.name,
                            varietyKey = MushroomVariety.OYSTER.name,
                            packWeightLabel = weightLabel.ifBlank { "200g Punnet" },
                            priceInr = price,
                            inStock = true,
                            stockUnits = 30,
                            originDistrict = district.displayEn,
                            originPinCode = district.defaultPin,
                            farmerBatchCode = "MC-BATCH-NEW",
                            harvestDateLabel = "Harvested Today",
                            aiHealthScore = 92,
                            isFreshPerishable = isFresh,
                            isPhotoVerified = isPhotoVerified,
                            isVideoVerified = isVideoVerified,
                            verifiedVideoPath = verifiedVideoPath,
                            videoExpiresAtMillis = VideoVerificationEngine.computeExpiryAfterDeliveryMillis()
                        )
                    )
                },
                enabled = isPhotoVerified && isVideoVerified,
                modifier = Modifier.testTag("save_retail_sku_btn")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VerifiedMediaBadgeRow(
    isPhotoVerified: Boolean,
    isVideoVerified: Boolean,
    strings: AppStrings
) {
    if (!isPhotoVerified && !isVideoVerified) return
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (isPhotoVerified) {
            Surface(
                shape = RoundedCornerShape(50),
                color = LeafOptimalContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = LeafOptimal, modifier = Modifier.size(13.dp))
                    Text(
                        text = strings.photoVerifiedRealBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = LeafOptimal,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        if (isVideoVerified) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Default.Videocam, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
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
