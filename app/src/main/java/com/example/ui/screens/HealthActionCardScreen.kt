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
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.model.CheckType
import com.example.model.DiagnosisResult
import com.example.model.IndianState
import com.example.model.ListingPackType
import com.example.model.UserRole
import com.example.model.WbDistrict
import com.example.ui.ActiveHealthCardContext
import com.example.ui.DiagnosisUiState
import com.example.ui.components.ClimateComparisonBar
import com.example.ui.components.CommissionSummaryCard
import com.example.ui.components.KnifeDisinfectionChecklistCard
import com.example.ui.components.PartnerDirectoryEntry
import com.example.ui.components.RoleOrderMatchSearch
import com.example.ui.components.ScoreArcGauge
import com.example.ui.theme.AlertUrgent
import com.example.ui.theme.AlertUrgentContainer
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.HarvestGoldContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LeafOptimal
import com.example.ui.theme.LeafOptimalContainer
import com.example.util.ImageUtils
import com.example.util.PhotoTrustVerifier
import com.example.util.SubscriptionPlan
import com.example.util.VideoVerificationEngine
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HealthActionCardScreen(
    diagnosisState: DiagnosisUiState,
    checkedIndices: Set<Int>,
    isSpeaking: Boolean,
    currentPlan: SubscriptionPlan,
    language: AppLanguage,
    strings: AppStrings,
    onToggleSpeak: (DiagnosisResult) -> Unit,
    onToggleChecklistItem: (Int) -> Unit,
    onRetryCheck: (CheckType) -> Unit,
    onNavigateToSubstrate: () -> Unit,
    onNavigateToRoomCrop: () -> Unit,
    onListHarvestToMarket: (
        card: ActiveHealthCardContext,
        weightKg: Double,
        pricePerKg: Double,
        qualityGrade: String,
        district: WbDistrict,
        pinCode: String,
        packType: ListingPackType,
        state: IndianState,
        isPhotoVerified: Boolean,
        verifiedPhotoPath: String,
        isVideoVerified: Boolean,
        verifiedVideoPath: String
    ) -> Unit,
    onOpenProModal: () -> Unit,
    networkPartners: List<PartnerDirectoryEntry> = emptyList(),
    onSelectPartnerMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var knifeCheckedSteps by remember { mutableStateOf(emptySet<Int>()) }
    var listingCardContext by remember { mutableStateOf<ActiveHealthCardContext?>(null) }

    listingCardContext?.let { ctx ->
        ListHarvestToMarketDialog(
            card = ctx,
            currentPlan = currentPlan,
            language = language,
            strings = strings,
            networkPartners = networkPartners,
            onSelectPartnerMessage = onSelectPartnerMessage,
            onOpenProModal = onOpenProModal,
            onDismiss = { listingCardContext = null },
            onConfirm = { weightKg, pricePerKg, grade, district, pin, packType, state, pOk, pPath, vOk, vPath ->
                onListHarvestToMarket(ctx, weightKg, pricePerKg, grade, district, pin, packType, state, pOk, pPath, vOk, vPath)
                listingCardContext = null
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 620.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Mandatory Wild Mushroom Safety Banner
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = AlertUrgentContainer,
                border = BorderStroke(1.5.dp, AlertUrgent),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wild_mushroom_safety_banner")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = strings.wildMushroomSafetyTitle,
                        tint = AlertUrgent,
                        modifier = Modifier.size(26.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.wildMushroomSafetyTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = AlertUrgent
                        )
                        Text(
                            text = strings.wildMushroomSafetyBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = AlertUrgent
                        )
                    }
                }
            }

            when (diagnosisState) {
                is DiagnosisUiState.Idle -> {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.HealthAndSafety,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(56.dp)
                            )
                            Text(
                                text = strings.healthEmptyTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.healthEmptyBody,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onNavigateToSubstrate,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("empty_go_substrate_btn")
                                ) {
                                    Text(strings.goToSubstrateBtn)
                                }
                                Button(
                                    onClick = onNavigateToRoomCrop,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("empty_go_crop_btn")
                                ) {
                                    Text(strings.goToRoomCropBtn)
                                }
                            }
                        }
                    }
                }

                is DiagnosisUiState.Loading -> {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = strings.analyzingTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.analyzingSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is DiagnosisUiState.Error -> {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = AlertUrgentContainer),
                        border = BorderStroke(1.5.dp, AlertUrgent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("diagnosis_error_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = AlertUrgent)
                                Text(
                                    text = diagnosisState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AlertUrgent
                                )
                            }
                            Button(
                                onClick = { onRetryCheck(diagnosisState.lastAttemptType) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("retry_analysis_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.retry)
                            }
                        }
                    }
                }

                is DiagnosisUiState.Success -> {
                    val card = diagnosisState.card
                    val res = card.result

                    val (badgeBg, badgeFg, badgeLabel) = when {
                        res.statusBadge.contains("Optimal", ignoreCase = true) ||
                            res.statusBadge.contains("Peak", ignoreCase = true) ->
                            Triple(LeafOptimalContainer, LeafOptimal, strings.statusOptimal)
                        res.statusBadge.contains("Urgent", ignoreCase = true) ||
                            res.statusBadge.contains("Quarantine", ignoreCase = true) ->
                            Triple(AlertUrgentContainer, AlertUrgent, strings.statusUrgent)
                        else ->
                            Triple(HarvestGoldContainer, HarvestGold, strings.statusMinor)
                    }

                    val localizedStage = when {
                        res.stageDetected.contains("Substrate", ignoreCase = true) -> strings.stageSubstratePrep
                        res.stageDetected.contains("Spawn", ignoreCase = true) -> strings.stageSpawnRun
                        res.stageDetected.contains("Pin", ignoreCase = true) -> strings.stagePinning
                        res.stageDetected.contains("Over-Mature", ignoreCase = true) ||
                            res.stageDetected.contains("Spore", ignoreCase = true) -> strings.stageOverMature
                        res.stageDetected.contains("Ready", ignoreCase = true) -> strings.stageReadyHarvest
                        res.stageDetected.contains("Fruiting", ignoreCase = true) -> strings.stageFruiting
                        res.stageDetected.contains("Contamination", ignoreCase = true) ||
                            res.stageDetected.contains("Pest", ignoreCase = true) -> strings.stageContamination
                        else -> res.stageDetected
                    }

                    // Header Score & Status Gauge Card
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("health_score_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            ScoreArcGauge(
                                score = res.readinessOrHealthScore,
                                label = strings.readinessScoreLabel
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = card.batchName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${card.variety.label(strings)} • $localizedStage",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = badgeBg,
                                    border = BorderStroke(1.dp, badgeFg)
                                ) {
                                    Text(
                                        text = badgeLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = badgeFg,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (res.isSpecialistEscalated) {
                                            HarvestGoldContainer
                                        } else {
                                            MaterialTheme.colorScheme.primaryContainer
                                        },
                                        modifier = Modifier.testTag("ai_engine_chip")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (res.isSpecialistEscalated) Icons.Default.VerifiedUser else Icons.Default.AutoAwesome,
                                                contentDescription = null,
                                                tint = if (res.isSpecialistEscalated) HarvestGold else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = res.aiEngineUsed,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (res.isSpecialistEscalated) HarvestGold else MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (res.confidenceLevel.equals("Low", ignoreCase = true)) {
                                            AlertUrgentContainer
                                        } else {
                                            LeafOptimalContainer
                                        },
                                        modifier = Modifier.testTag("ai_confidence_badge")
                                    ) {
                                        Text(
                                            text = "${strings.confidenceLabel}: ${res.confidenceLevel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (res.confidenceLevel.equals("Low", ignoreCase = true)) {
                                                AlertUrgent
                                            } else {
                                                LeafOptimal
                                            },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                if (!card.thumbnailPath.isNullOrBlank() && File(card.thumbnailPath).exists()) {
                                    AsyncImage(
                                        model = File(card.thumbnailPath),
                                        contentDescription = card.batchName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(64.dp)
                                            .clip(MaterialTheme.shapes.small)
                                    )
                                }
                            }
                        }
                    }

                    // Prominent "List Harvest on MushCraft Market" Bridge Button
                    if (res.isReadyOrFruitingForMarket) {
                        Button(
                            onClick = { listingCardContext = card },
                            shape = MaterialTheme.shapes.large,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LeafOptimal,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(vertical = 16.dp, horizontal = 18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .testTag("list_harvest_market_btn")
                        ) {
                            Icon(Icons.Default.Storefront, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = strings.listOnMarketBtn,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    // Exact Growth Stage Care Rules (Water Spray Rule + CO2 Rule + Target + Countdown)
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stage_care_rules_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "${strings.stageRulesTitle}: $localizedStage",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(Icons.Default.WaterDrop, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text(
                                            text = strings.waterSprayRuleLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = res.waterSprayRule,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(Icons.Default.Air, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text(
                                            text = strings.co2AirflowRuleLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = res.co2VentilationInstruction,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "${strings.harvestCountdownPrefix} ${res.estimatedHoursToHarvest}h",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Text(
                                    text = "Misting: ${res.recommendedDailyMistingCount}x/day",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // Mandatory Harvest & Knife Disinfection Guide when Ready to Harvest / Over-Mature
                    if (res.requiresHarvestDisinfectionChecklist) {
                        KnifeDisinfectionChecklistCard(
                            checkedSteps = knifeCheckedSteps,
                            strings = strings,
                            onToggleStep = { idx ->
                                knifeCheckedSteps = if (idx in knifeCheckedSteps) {
                                    knifeCheckedSteps - idx
                                } else {
                                    knifeCheckedSteps + idx
                                }
                            }
                        )
                    }

                    // Diagnosis & Yield Impact Card + TTS Speaker Button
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Assessment,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = strings.assessmentTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { onToggleSpeak(res) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("tts_speak_button")
                                ) {
                                    Icon(
                                        imageVector = if (isSpeaking) Icons.Default.Stop else Icons.Default.VolumeUp,
                                        contentDescription = if (isSpeaking) strings.stopSpeakingBtn else strings.listenAloudBtn,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isSpeaking) strings.stopSpeakingBtn else strings.listenAloudBtn)
                                }
                            }

                            Text(
                                text = res.diagnosisAndYieldImpact,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            if (res.meterOcrReading.detectedTempC != null || res.meterOcrReading.detectedHumidityPct != null) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    val tStr = res.meterOcrReading.detectedTempC?.let { String.format(Locale.US, "%.1f°C", it) } ?: "—"
                                    val hStr = res.meterOcrReading.detectedHumidityPct?.let { "${it.toInt()}% RH" } ?: "—"
                                    Text(
                                        text = "${strings.meterOcrDetectedLabel}: $tStr • $hStr",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Profit & Harvest Advisor Card
                    val advisor = res.profitAndHarvestAdvisor
                    val harvestLabel = when {
                        advisor.harvestTiming.contains("Immediately", ignoreCase = true) -> strings.harvestNow
                        advisor.harvestTiming.contains("12", ignoreCase = true) -> strings.harvestWithin12h
                        advisor.harvestTiming.contains("Wait", ignoreCase = true) -> strings.harvestWait
                        else -> strings.harvestNA
                    }
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profit_advisor_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CurrencyRupee,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = strings.profitAdvisorTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Text(
                                        text = harvestLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = strings.estYieldLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${String.format(Locale.US, "%.1f", advisor.estimatedYieldKg)} kg",
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = strings.estRevenueLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "₹${String.format(Locale.US, "%,.0f", advisor.estimatedRevenueInr)}",
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = LeafOptimal
                                        )
                                    }
                                }
                            }

                            if (advisor.profitTip.isNotBlank()) {
                                Text(
                                    text = "${strings.profitTipLabel}: ${advisor.profitTip}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    // Climate Optimizer Comparison Card
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Thermostat,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = strings.climateComparisonTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            val tempStatusLabel = when {
                                res.climateOptimizer.tempStatus.contains("Cold", ignoreCase = true) -> strings.tempTooCold
                                res.climateOptimizer.tempStatus.contains("Hot", ignoreCase = true) -> strings.tempTooHot
                                else -> strings.tempOptimal
                            }
                            val humStatusLabel = when {
                                res.climateOptimizer.humidityStatus.contains("Dry", ignoreCase = true) -> strings.humTooDry
                                res.climateOptimizer.humidityStatus.contains("Wet", ignoreCase = true) -> strings.humTooWet
                                else -> strings.humOptimal
                            }

                            ClimateComparisonBar(
                                title = strings.tempLabel,
                                unit = "°C",
                                currentValue = card.measuredTempC,
                                idealMin = card.variety.idealTempMinC,
                                idealMax = card.variety.idealTempMaxC,
                                scaleMin = 10f,
                                scaleMax = 42f,
                                statusText = tempStatusLabel,
                                isOptimal = res.climateOptimizer.tempStatus.equals("Optimal", ignoreCase = true),
                                isWarning = false
                            )

                            ClimateComparisonBar(
                                title = strings.humidityLabel,
                                unit = "%",
                                currentValue = card.measuredHumidityPct,
                                idealMin = card.variety.idealHumidityMin,
                                idealMax = card.variety.idealHumidityMax,
                                scaleMin = 40f,
                                scaleMax = 100f,
                                statusText = humStatusLabel,
                                isOptimal = res.climateOptimizer.humidityStatus.equals("Optimal", ignoreCase = true),
                                isWarning = false
                            )

                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${strings.targetRangeLabel}: ${res.climateOptimizer.idealTarget}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${strings.climateActionLabel}: ${res.climateOptimizer.immediateAction}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    // Pest & Disease Shield Card
                    val shield = res.pestAndDiseaseShield
                    val hasPest = !shield.issueDetected.equals("None", ignoreCase = true)
                    val isCritical = shield.quarantineRequired ||
                        shield.severity.equals("Critical", ignoreCase = true)
                    val alertBg = when {
                        isCritical -> AlertUrgentContainer
                        hasPest -> HarvestGoldContainer
                        else -> LeafOptimalContainer
                    }
                    val alertFg = when {
                        isCritical -> AlertUrgent
                        hasPest -> HarvestGold
                        else -> LeafOptimal
                    }

                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = alertBg),
                        border = BorderStroke(1.5.dp, alertFg),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pest_disease_alert_card")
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (hasPest) Icons.Default.BugReport else Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = alertFg
                                    )
                                    Text(
                                        text = strings.pestDiseaseTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = alertFg
                                    )
                                }
                                if (hasPest) {
                                    val sevText = when {
                                        shield.severity.equals("Critical", ignoreCase = true) -> strings.severityCritical
                                        shield.severity.equals("Early", ignoreCase = true) -> strings.severityEarly
                                        else -> strings.severityNone
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = alertFg
                                    ) {
                                        Text(
                                            text = "${strings.severityLabel}: $sevText",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            if (!hasPest) {
                                Text(
                                    text = strings.noPestDetectedMsg,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = alertFg
                                )
                            } else {
                                Text(
                                    text = shield.issueDetected,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = alertFg
                                )

                                if (shield.quarantineRequired) {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = AlertUrgent,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = strings.quarantineBannerWarning,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onError,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }

                                if (shield.organicTreatmentSteps.isNotEmpty()) {
                                    Text(
                                        text = strings.organicControlTitle,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = alertFg
                                    )
                                    shield.organicTreatmentSteps.forEachIndexed { idx, step ->
                                        Text(
                                            text = "${idx + 1}. $step",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            if (hasPest || isCritical || res.confidenceLevel.equals("Low", ignoreCase = true)) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, alertFg),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("isolate_suspected_bag_reminder")
                                ) {
                                    Text(
                                        text = strings.isolateSuspectedBagReminder,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = alertFg,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Interactive Next 24-Hour Checklist
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checklist_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val totalItems = res.next24hChecklist.size.coerceAtLeast(1)
                            val doneCount = checkedIndices.count { it in res.next24hChecklist.indices }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Checklist,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = strings.checklistTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = "$doneCount/$totalItems ${strings.checklistProgressSuffix}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            LinearProgressIndicator(
                                progress = { doneCount.toFloat() / totalItems.toFloat() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50))
                            )

                            res.next24hChecklist.forEachIndexed { idx, item ->
                                val isDone = idx in checkedIndices
                                Surface(
                                    onClick = { onToggleChecklistItem(idx) },
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (isDone) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("checklist_item_$idx")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(checked = isDone, onCheckedChange = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = item,
                                            style = MaterialTheme.typography.bodyMedium,
                                            textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                                            color = if (isDone) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ListHarvestToMarketDialog(
    card: ActiveHealthCardContext,
    currentPlan: SubscriptionPlan,
    language: AppLanguage,
    strings: AppStrings,
    networkPartners: List<PartnerDirectoryEntry>,
    onSelectPartnerMessage: (String) -> Unit,
    onOpenProModal: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (
        weightKg: Double,
        pricePerKg: Double,
        qualityGrade: String,
        district: WbDistrict,
        pinCode: String,
        packType: ListingPackType,
        state: IndianState,
        isPhotoVerified: Boolean,
        verifiedPhotoPath: String,
        isVideoVerified: Boolean,
        verifiedVideoPath: String
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val defaultWeight = card.result.profitAndHarvestAdvisor.estimatedYieldKg.takeIf { it > 0.0 } ?: 12.0
    var weightText by remember { mutableStateOf(String.format(Locale.US, "%.1f", defaultWeight)) }
    var priceText by remember { mutableStateOf(card.variety.defaultPriceInr.toInt().toString()) }
    var selectedState by remember { mutableStateOf(IndianState.WEST_BENGAL) }
    var selectedDistrict by remember { mutableStateOf(WbDistrict.HOWRAH) }
    var pinCodeText by remember { mutableStateOf(WbDistrict.HOWRAH.defaultPin) }
    var packType by remember { mutableStateOf(ListingPackType.FRESH_PUNNET) }

    // Mandatory Photo Verification state (Farmer)
    var pendingPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var isPhotoVerifying by remember { mutableStateOf(false) }
    var isPhotoVerified by remember { mutableStateOf(false) }
    var verifiedPhotoPath by remember { mutableStateOf("") }
    var photoStatusMsg by remember { mutableStateOf<String?>(null) }

    // Mandatory 10-15s Live Video Verification state (Farmer)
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
                    role = UserRole.FARMER,
                    isWholesaleBuyer = false,
                    language = language
                )
                if (res.isAuthenticRealPhoto) {
                    val saved = ImageUtils.saveThumbnail(context, bmp, "harvest_v")
                    verifiedPhotoPath = saved.orEmpty()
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
                    role = UserRole.FARMER,
                    language = language
                )
                if (res.isValidVideo) {
                    val savedPath = VideoVerificationEngine.saveCompressedVerificationVideo(context, uri)
                    verifiedVideoPath = savedPath.orEmpty()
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

    val derivedGrade = when {
        card.result.readinessOrHealthScore >= 90 -> "Grade A+ (${card.result.readinessOrHealthScore}/100)"
        card.result.readinessOrHealthScore >= 75 -> "Grade A (${card.result.readinessOrHealthScore}/100)"
        else -> "Grade B (${card.result.readinessOrHealthScore}/100)"
    }

    val weightVal = weightText.toDoubleOrNull() ?: 0.0
    val priceVal = priceText.toDoubleOrNull() ?: 0.0
    val grossVal = weightVal * priceVal

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.listModalTitle, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "${card.variety.label(strings)} • ${card.batchName}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "${strings.qualityGradeLabel}: $derivedGrade",
                            style = MaterialTheme.typography.labelMedium,
                            color = LeafOptimal
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it },
                        label = { Text(strings.harvestedWeightLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text(strings.marketPriceInrLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = strings.stateLabel,
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        IndianState.WEST_BENGAL,
                        IndianState.DELHI_NCR,
                        IndianState.MAHARASHTRA,
                        IndianState.HIMACHAL_PRADESH,
                        IndianState.ODISHA,
                        IndianState.KARNATAKA,
                        IndianState.UTTAR_PRADESH
                    ).forEach { st ->
                        FilterChip(
                            selected = selectedState == st,
                            onClick = {
                                selectedState = st
                                pinCodeText = st.defaultPin
                            },
                            label = { Text(st.label(language)) }
                        )
                    }
                }

                if (selectedState == IndianState.WEST_BENGAL) {
                    Text(
                        text = strings.districtLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            WbDistrict.HOWRAH,
                            WbDistrict.HOOGHLY,
                            WbDistrict.NORTH_24_PARGANAS,
                            WbDistrict.NADIA,
                            WbDistrict.KOLKATA
                        ).forEach { dist ->
                            FilterChip(
                                selected = selectedDistrict == dist,
                                onClick = {
                                    selectedDistrict = dist
                                    pinCodeText = dist.defaultPin
                                },
                                label = {
                                    Text(if (language == AppLanguage.BENGALI) dist.displayBn else dist.displayEn)
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = pinCodeText,
                    onValueChange = { input ->
                        val filtered = input.filter { it.isDigit() }.take(6)
                        pinCodeText = filtered
                        if (filtered.length == 6) {
                            selectedState = IndianState.stateForPin(filtered)
                        }
                    },
                    label = { Text(strings.pinCodeLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = packType == ListingPackType.FRESH_PUNNET,
                        onClick = { packType = ListingPackType.FRESH_PUNNET },
                        label = { Text(strings.packTypeFreshLabel) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = packType == ListingPackType.BULK_WHOLESALE_DRIED,
                        onClick = { packType = ListingPackType.BULK_WHOLESALE_DRIED },
                        label = { Text(strings.packTypeBulkLabel) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Mandatory AI-Verified Live Photo & 10-15s Live Video Verification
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
                                .testTag("harvest_verify_photo_btn")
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
                                .testTag("harvest_verify_video_btn")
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

                // Role-Smart Matching Bulk Sellers & Buyers for Harvested Variety
                if (networkPartners.isNotEmpty()) {
                    RoleOrderMatchSearch(
                        currentUserRole = UserRole.FARMER,
                        userPinCode = pinCodeText,
                        allPartners = networkPartners,
                        language = language,
                        strings = strings,
                        initialCategoryFilter = card.variety.name.substringBefore("_"),
                        onSelectPartner = { partner ->
                            onSelectPartnerMessage("${strings.selectPartnerOrderBtn}: ${partner.name} (${partner.pinCode})")
                        }
                    )
                }

                // Exact Commission & Net Payout Card
                CommissionSummaryCard(
                    grossAmountInr = grossVal,
                    plan = currentPlan,
                    isCod = false,
                    strings = strings,
                    onUpgradeClick = onOpenProModal
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (weightVal > 0.0 && priceVal > 0.0) {
                        onConfirm(
                            weightVal,
                            priceVal,
                            derivedGrade,
                            selectedDistrict,
                            pinCodeText.ifBlank { selectedState.defaultPin },
                            packType,
                            selectedState,
                            isPhotoVerified,
                            verifiedPhotoPath,
                            isVideoVerified,
                            verifiedVideoPath
                        )
                    }
                },
                enabled = weightVal > 0.0 && priceVal > 0.0 && isPhotoVerified && isVideoVerified,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_list_harvest_btn")
            ) {
                Text(strings.confirm)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}
