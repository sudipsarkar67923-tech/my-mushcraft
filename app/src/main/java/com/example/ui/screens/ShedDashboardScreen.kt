package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAlarm
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WbSunny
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BatchCheckEntity
import com.example.data.BatchLedgerEntity
import com.example.data.FlushBatchEntity
import com.example.data.MilestoneAlertEntity
import com.example.i18n.AppStrings
import com.example.model.MushroomVariety
import com.example.model.WeatherShieldReport
import com.example.model.WestBengalSeason
import android.net.Uri
import com.example.data.AuthSessionState
import com.example.ui.components.BiosecurityAlertBanner
import com.example.ui.components.CloudBackupPanel
import com.example.ui.components.KnifeDisinfectionChecklistCard
import com.example.ui.components.ScoreArcGauge
import com.example.ui.theme.AlertUrgent
import com.example.ui.theme.AlertUrgentContainer
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.HarvestGoldContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LeafOptimal
import com.example.ui.theme.LeafOptimalContainer
import com.example.util.LocationHelper
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShedDashboardScreen(
    historyRecords: List<BatchCheckEntity>,
    ledgerBatches: List<BatchLedgerEntity>,
    flushBatches: List<FlushBatchEntity>,
    milestones: List<MilestoneAlertEntity>,
    selectedSeason: WestBengalSeason,
    farmLat: Double?,
    farmLng: Double?,
    farmLocationLabel: String,
    distanceFromFarmMeters: Float?,
    simulateFarmEntry: Boolean,
    weatherReport: WeatherShieldReport?,
    isWeatherLoading: Boolean,
    strings: AppStrings,
    onSelectSeason: (WestBengalSeason) -> Unit,
    onOpenCheckRecord: (BatchCheckEntity) -> Unit,
    onGoToSubstrate: () -> Unit,
    onGoToCropScan: () -> Unit,
    onGoToLedger: () -> Unit,
    onSaveFarmGps: () -> Unit,
    onCheckBiosecurityEntry: () -> Unit,
    onToggleSimulateEntry: (Boolean) -> Unit,
    onReadBiosecurityAloud: () -> Unit,
    onRefreshWeather: () -> Unit,
    onToggleMilestoneCompleted: (Long, Boolean) -> Unit,
    onDeleteMilestone: (Long) -> Unit,
    onAddCustomMilestone: (title: String, instruction: String, dueInHours: Int, isRecurringDaily: Boolean) -> Unit,
    onCreateFlushBatch: (batchCode: String, batchName: String, variety: MushroomVariety) -> Unit,
    onLogFlushHarvest: (batch: FlushBatchEntity, flushNumber: Int, weightKg: Double) -> Unit,
    onDeleteFlushBatch: (Long) -> Unit,
    onPermissionMessage: (String) -> Unit,
    authSession: AuthSessionState = AuthSessionState(),
    isOnline: Boolean = true,
    onBackupNow: () -> Unit = {},
    onRestoreCloud: () -> Unit = {},
    onExportBackupJson: (Uri) -> Unit = {},
    onImportBackupJson: (Uri) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    var pendingLocationAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            pendingLocationAction?.invoke()
        } else {
            onPermissionMessage(strings.gpsPermissionNeeded)
        }
        pendingLocationAction = null
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* non-blocking: in-app schedule still persists */ }

    var showCustomReminderDialog by remember { mutableStateOf(false) }
    var showAddFlushDialog by remember { mutableStateOf(false) }
    var activeHarvestBatch by remember { mutableStateOf<FlushBatchEntity?>(null) }

    if (showCustomReminderDialog) {
        AddCustomReminderDialog(
            strings = strings,
            onDismiss = { showCustomReminderDialog = false },
            onSave = { title, note, hours, recurring ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                onAddCustomMilestone(title, note, hours, recurring)
                showCustomReminderDialog = false
            }
        )
    }

    if (showAddFlushDialog) {
        AddFlushBatchDialog(
            strings = strings,
            onDismiss = { showAddFlushDialog = false },
            onCreate = { code, name, variety ->
                onCreateFlushBatch(code, name, variety)
                showAddFlushDialog = false
            }
        )
    }

    activeHarvestBatch?.let { batch ->
        LogFlushHarvestDialog(
            batch = batch,
            strings = strings,
            onDismiss = { activeHarvestBatch = null },
            onConfirm = { flushNum, kg ->
                onLogFlushHarvest(batch, flushNum, kg)
                activeHarvestBatch = null
            }
        )
    }

    val todayScore = if (historyRecords.isNotEmpty()) {
        historyRecords.take(5).map { it.healthScore }.average().toInt()
    } else {
        86
    }

    val activeBatchCount = maxOf(
        ledgerBatches.size,
        flushBatches.size,
        historyRecords.map { it.batchName }.distinct().size
    )

    val totalDryKg = ledgerBatches.sumOf { it.dryWeightKg }
    val totalHarvestedKg = ledgerBatches.sumOf { it.harvestedWeightKg } +
        flushBatches.sumOf { it.totalHarvestKg }
    val currentBePct = if (totalDryKg > 0.0) {
        (totalHarvestedKg / totalDryKg) * 100.0
    } else {
        0.0
    }

    val weeklyEstYieldKg = historyRecords
        .distinctBy { it.batchName }
        .sumOf { it.estimatedYieldKg }
    val weeklyEstRevenueInr = historyRecords
        .distinctBy { it.batchName }
        .sumOf { it.estimatedRevenueInr }

    val inBiosecurityZone = simulateFarmEntry ||
        (distanceFromFarmMeters != null && distanceFromFarmMeters <= LocationHelper.BIOSECURITY_GEOFENCE_METERS)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 760.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = if (isWide) 1120.dp else 620.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            // Editorial Grow-Room Hero Banner
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(142.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_growroom_hero),
                        contentDescription = strings.dashboardHeroTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.22f),
                                        Color.Black.copy(alpha = 0.82f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = strings.dashboardHeroTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = strings.dashboardHeroDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }
            }

            // Biosecurity Geofence Banner when inside 100m zone or simulated
            if (inBiosecurityZone) {
                BiosecurityAlertBanner(
                    distanceMeters = distanceFromFarmMeters,
                    isSimulated = simulateFarmEntry,
                    strings = strings,
                    onReadAloud = onReadBiosecurityAloud,
                    onDismissSimulation = { onToggleSimulateEntry(false) }
                )
            }

            // Quick Large 48dp+ Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onGoToSubstrate,
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .testTag("dash_quick_substrate_btn")
                ) {
                    Icon(Icons.Default.Agriculture, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.quickNewSubstrateBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = onGoToCropScan,
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .testTag("dash_quick_crop_btn")
                ) {
                    Icon(Icons.Default.Thermostat, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.quickNewCropScanBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            // Profit & BE % Ledger Shortcut Button
            FilledTonalButton(
                onClick = onGoToLedger,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("dash_open_ledger_btn")
            ) {
                Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.openProfitLedgerBtn)
            }

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        BiosecurityGeofenceCard(
                            farmLat = farmLat,
                            farmLng = farmLng,
                            farmLocationLabel = farmLocationLabel,
                            distanceFromFarmMeters = distanceFromFarmMeters,
                            simulateFarmEntry = simulateFarmEntry,
                            strings = strings,
                            onSaveFarmGps = onSaveFarmGps,
                            onCheckBiosecurityEntry = onCheckBiosecurityEntry,
                            onToggleSimulateEntry = onToggleSimulateEntry,
                            onLaunchLocationPermission = { action ->
                                pendingLocationAction = action
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        WeatherRiskShieldCard(
                            report = weatherReport,
                            isLoading = isWeatherLoading,
                            strings = strings,
                            onRefresh = onRefreshWeather
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        ActiveRemindersSection(
                            milestones = milestones,
                            nowMillis = nowMillis,
                            strings = strings,
                            onToggleComplete = onToggleMilestoneCompleted,
                            onDelete = onDeleteMilestone,
                            onOpenCustomDialog = { showCustomReminderDialog = true },
                            onQuickAddPreset = { title, note, hrs, recurring ->
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                onAddCustomMilestone(title, note, hrs, recurring)
                            }
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        FlushCycleTrackerSection(
                            flushBatches = flushBatches,
                            strings = strings,
                            onAddBatchClick = { showAddFlushDialog = true },
                            onLogHarvestClick = { batch -> activeHarvestBatch = batch },
                            onDeleteBatch = onDeleteFlushBatch
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        DashboardHealthSummaryCard(
                            todayScore = todayScore,
                            activeBatchCount = activeBatchCount,
                            weeklyEstYieldKg = weeklyEstYieldKg,
                            weeklyEstRevenueInr = weeklyEstRevenueInr,
                            strings = strings
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        BeTrackerCard(
                            currentBePct = currentBePct,
                            strings = strings
                        )
                    }
                }
            } else {
                BiosecurityGeofenceCard(
                    farmLat = farmLat,
                    farmLng = farmLng,
                    farmLocationLabel = farmLocationLabel,
                    distanceFromFarmMeters = distanceFromFarmMeters,
                    simulateFarmEntry = simulateFarmEntry,
                    strings = strings,
                    onSaveFarmGps = onSaveFarmGps,
                    onCheckBiosecurityEntry = onCheckBiosecurityEntry,
                    onToggleSimulateEntry = onToggleSimulateEntry,
                    onLaunchLocationPermission = { action ->
                        pendingLocationAction = action
                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                )

                WeatherRiskShieldCard(
                    report = weatherReport,
                    isLoading = isWeatherLoading,
                    strings = strings,
                    onRefresh = onRefreshWeather
                )

                ActiveRemindersSection(
                    milestones = milestones,
                    nowMillis = nowMillis,
                    strings = strings,
                    onToggleComplete = onToggleMilestoneCompleted,
                    onDelete = onDeleteMilestone,
                    onOpenCustomDialog = { showCustomReminderDialog = true },
                    onQuickAddPreset = { title, note, hrs, recurring ->
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        onAddCustomMilestone(title, note, hrs, recurring)
                    }
                )

                FlushCycleTrackerSection(
                    flushBatches = flushBatches,
                    strings = strings,
                    onAddBatchClick = { showAddFlushDialog = true },
                    onLogHarvestClick = { batch -> activeHarvestBatch = batch },
                    onDeleteBatch = onDeleteFlushBatch
                )

                DashboardHealthSummaryCard(
                    todayScore = todayScore,
                    activeBatchCount = activeBatchCount,
                    weeklyEstYieldKg = weeklyEstYieldKg,
                    weeklyEstRevenueInr = weeklyEstRevenueInr,
                    strings = strings
                )

                BeTrackerCard(
                    currentBePct = currentBePct,
                    strings = strings
                )
            }

            // West Bengal Seasonal Weather Tip Card
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                border = BorderStroke(1.dp, HarvestGold),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_seasonal_tip_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.WbSunny, contentDescription = null, tint = HarvestGold)
                        Text(
                            text = strings.wbSeasonalTipTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SeasonChip(
                            label = strings.seasonWinterLabel,
                            selected = selectedSeason == WestBengalSeason.WINTER,
                            onClick = { onSelectSeason(WestBengalSeason.WINTER) },
                            tag = "season_winter_chip"
                        )
                        SeasonChip(
                            label = strings.seasonSummerLabel,
                            selected = selectedSeason == WestBengalSeason.SUMMER,
                            onClick = { onSelectSeason(WestBengalSeason.SUMMER) },
                            tag = "season_summer_chip"
                        )
                        SeasonChip(
                            label = strings.seasonMonsoonLabel,
                            selected = selectedSeason == WestBengalSeason.MONSOON,
                            onClick = { onSelectSeason(WestBengalSeason.MONSOON) },
                            tag = "season_monsoon_chip"
                        )
                    }

                    val tipText = when (selectedSeason) {
                        WestBengalSeason.WINTER -> strings.seasonWinterTip
                        WestBengalSeason.SUMMER -> strings.seasonSummerTip
                        WestBengalSeason.MONSOON -> strings.seasonMonsoonTip
                    }
                    Text(
                        text = tipText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }

            // Active Batches Quick Preview
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.activeBatchesLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (historyRecords.isEmpty()) {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.noActiveBatchesYet,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    historyRecords.distinctBy { it.batchName }.take(4).forEach { item ->
                        val variety = MushroomVariety.fromName(item.varietyKey)
                        val scoreColor = when {
                            item.healthScore >= 75 -> LeafOptimal
                            item.healthScore >= 50 -> HarvestGold
                            else -> AlertUrgent
                        }
                        Card(
                            onClick = { onOpenCheckRecord(item) },
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.batchName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${variety.label(strings)} • ${item.stageDetected}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${item.healthScore}/100",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = scoreColor
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            CloudBackupPanel(
                sessionState = authSession,
                isOnline = isOnline,
                strings = strings,
                onBackupNow = onBackupNow,
                onRestoreCloud = onRestoreCloud,
                onExportBackupJson = onExportBackupJson,
                onImportBackupJson = onImportBackupJson
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
    }
}

@Composable
private fun BiosecurityGeofenceCard(
    farmLat: Double?,
    farmLng: Double?,
    farmLocationLabel: String,
    distanceFromFarmMeters: Float?,
    simulateFarmEntry: Boolean,
    strings: AppStrings,
    onSaveFarmGps: () -> Unit,
    onCheckBiosecurityEntry: () -> Unit,
    onToggleSimulateEntry: (Boolean) -> Unit,
    onLaunchLocationPermission: (() -> Unit) -> Unit
) {
    val context = LocalContext.current
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("biosecurity_geofence_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = strings.biosecurityTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            val coordText = if (farmLat != null && farmLng != null) {
                val label = farmLocationLabel.ifBlank { "Saved Shed" }
                val distInfo = distanceFromFarmMeters?.let { " • ${it.toInt()}m away" } ?: ""
                "$label (${String.format(Locale.US, "%.4f, %.4f", farmLat, farmLng)})$distInfo"
            } else {
                strings.gpsNotSetYet
            }
            Text(
                text = coordText,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = if (farmLat != null) JetBrainsMonoFamily else MaterialTheme.typography.bodySmall.fontFamily
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (LocationHelper.hasLocationPermission(context)) {
                            onSaveFarmGps()
                        } else {
                            onLaunchLocationPermission(onSaveFarmGps)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("save_farm_gps_btn")
                ) {
                    Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.saveFarmGpsBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                if (farmLat != null) {
                    FilledTonalButton(
                        onClick = {
                            if (LocationHelper.hasLocationPermission(context)) {
                                onCheckBiosecurityEntry()
                            } else {
                                onLaunchLocationPermission(onCheckBiosecurityEntry)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("check_farm_distance_btn")
                    ) {
                        Icon(Icons.Default.GpsFixed, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.checkDistanceBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            OutlinedButton(
                onClick = { onToggleSimulateEntry(!simulateFarmEntry) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("simulate_farm_entry_btn")
            ) {
                Text(if (simulateFarmEntry) strings.stopSimulationBtn else strings.simulateEntryBtn)
            }
        }
    }
}

@Composable
private fun DashboardHealthSummaryCard(
    todayScore: Int,
    activeBatchCount: Int,
    weeklyEstYieldKg: Double,
    weeklyEstRevenueInr: Double,
    strings: AppStrings
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_health_summary_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ScoreArcGauge(
                score = todayScore,
                label = strings.todayShedHealthLabel
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.activeBatchesLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = activeBatchCount.toString(),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CurrencyRupee,
                                contentDescription = null,
                                tint = LeafOptimal,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = strings.harvestThisWeekTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "${String.format(Locale.US, "%.1f", weeklyEstYieldKg)} kg • ₹${String.format(Locale.US, "%,.0f", weeklyEstRevenueInr)}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = LeafOptimal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BeTrackerCard(
    currentBePct: Double,
    strings: AppStrings
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_be_tracker_card")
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
                    Icon(Icons.Default.Eco, contentDescription = null, tint = LeafOptimal)
                    Text(
                        text = strings.beTrackerTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "${String.format(Locale.US, "%.1f", currentBePct)}%",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (currentBePct >= 80.0) LeafOptimal else MaterialTheme.colorScheme.primary
                )
            }
            LinearProgressIndicator(
                progress = { (currentBePct / 120.0).toFloat().coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50))
            )
            Text(
                text = strings.beTrackerDesc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun WeatherRiskShieldCard(
    report: WeatherShieldReport?,
    isLoading: Boolean,
    strings: AppStrings,
    onRefresh: () -> Unit
) {
    val bgColor = when {
        report == null -> MaterialTheme.colorScheme.surface
        report.hasHeatRisk || report.hasColdRisk -> AlertUrgentContainer
        report.hasMoldHumidityRisk -> HarvestGoldContainer
        else -> LeafOptimalContainer
    }
    val borderColor = when {
        report == null -> MaterialTheme.colorScheme.outline
        report.hasHeatRisk || report.hasColdRisk -> AlertUrgent
        report.hasMoldHumidityRisk -> HarvestGold
        else -> LeafOptimal
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = bgColor),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("weather_risk_shield_card")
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
                    Icon(Icons.Default.Cloud, contentDescription = null, tint = borderColor)
                    Column {
                        Text(
                            text = strings.weatherShieldTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (report != null) {
                            Text(
                                text = report.locationLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                TextButton(
                    onClick = onRefresh,
                    enabled = !isLoading,
                    modifier = Modifier.testTag("refresh_weather_btn")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.weatherRefreshBtn)
                    }
                }
            }

            if (report == null) {
                Text(
                    text = if (isLoading) strings.weatherLoadingMsg else strings.weatherSafeMsg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Now", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "${String.format(Locale.US, "%.1f", report.currentTempC)}°C • ${report.currentHumidityPct.toInt()}%",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.weight(1.3f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(strings.weather48hRangeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "${report.forecastMinTempC.toInt()}–${report.forecastMaxTempC.toInt()}°C • Max ${report.forecastMaxHumidityPct.toInt()}% RH",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }

                if (report.hasHeatRisk) {
                    WeatherWarningLine(strings.weatherHeatWarning, AlertUrgent)
                }
                if (report.hasColdRisk) {
                    WeatherWarningLine(strings.weatherColdWarning, AlertUrgent)
                }
                if (report.hasMoldHumidityRisk) {
                    WeatherWarningLine(strings.weatherHumidityWarning, HarvestGold)
                }
                if (!report.hasAnyRisk) {
                    Text(
                        text = strings.weatherSafeMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = LeafOptimal,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun WeatherWarningLine(text: String, color: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(Icons.Default.WarningAmber, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Text(text = text, style = MaterialTheme.typography.bodySmall, color = color, fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveRemindersSection(
    milestones: List<MilestoneAlertEntity>,
    nowMillis: Long,
    strings: AppStrings,
    onToggleComplete: (Long, Boolean) -> Unit,
    onDelete: (Long) -> Unit,
    onOpenCustomDialog: () -> Unit,
    onQuickAddPreset: (title: String, note: String, hours: Int, recurring: Boolean) -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_reminders_card")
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
                    Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = strings.remindersTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                FilledTonalButton(
                    onClick = onOpenCustomDialog,
                    modifier = Modifier
                        .heightIn(min = 42.dp)
                        .testTag("add_custom_reminder_btn")
                ) {
                    Icon(Icons.Default.AddAlarm, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.addCustomReminderBtn)
                }
            }

            // Quick 1-Tap Recurring Shed Alert Presets
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = false,
                    onClick = {
                        onQuickAddPreset(
                            strings.presetMistWalls,
                            "Spray walls & gunny sacks only — never spray fruiting caps directly.",
                            6,
                            true
                        )
                    },
                    label = { Text("+ ${strings.presetMistWalls}") }
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        onQuickAddPreset(
                            strings.presetExhaustAir,
                            "Run exhaust fan 15 mins or open cross vents to lower CO2.",
                            4,
                            true
                        )
                    },
                    label = { Text("+ ${strings.presetExhaustAir}") }
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        onQuickAddPreset(
                            strings.presetCheckTrap,
                            "Inspect yellow sticky traps & footbath lime tray.",
                            24,
                            true
                        )
                    },
                    label = { Text("+ ${strings.presetCheckTrap}") }
                )
            }

            if (milestones.isEmpty()) {
                Text(
                    text = "AI crop scans automatically schedule harvest & misting reminders here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                milestones.take(8).forEach { item ->
                    val diffMs = item.dueAtMillis - nowMillis
                    val isDue = !item.isCompleted && diffMs <= 0L
                    val countdownText = when {
                        item.isCompleted -> "Done"
                        diffMs <= 0L -> strings.dueNowLabel
                        else -> {
                            val totalMins = diffMs / 60_000L
                            val hrs = totalMins / 60L
                            val mins = totalMins % 60L
                            if (hrs > 0) "${hrs}h ${mins}m" else "${mins}m"
                        }
                    }

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = when {
                            item.isCompleted -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            isDue -> AlertUrgentContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = if (isDue) BorderStroke(1.dp, AlertUrgent) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { onToggleComplete(item.id, !item.isCompleted) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = item.isCompleted,
                                onCheckedChange = { checked -> onToggleComplete(item.id, checked) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (item.isRecurringDaily) {
                                        Icon(
                                            imageVector = Icons.Default.Repeat,
                                            contentDescription = "Daily",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                if (item.instruction.isNotBlank()) {
                                    Text(
                                        text = item.instruction,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isDue) AlertUrgent else MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = countdownText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (isDue) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            IconButton(onClick = { onDelete(item.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlushCycleTrackerSection(
    flushBatches: List<FlushBatchEntity>,
    strings: AppStrings,
    onAddBatchClick: () -> Unit,
    onLogHarvestClick: (FlushBatchEntity) -> Unit,
    onDeleteBatch: (Long) -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM", Locale.getDefault()) }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("flush_cycle_tracker_card")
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
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = strings.flushTrackerTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                FilledTonalButton(
                    onClick = onAddBatchClick,
                    modifier = Modifier
                        .heightIn(min = 42.dp)
                        .testTag("add_flush_batch_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.addFlushBatchBtn)
                }
            }

            if (flushBatches.isEmpty()) {
                Text(
                    text = "Track Batch ID (e.g. MC-BATCH-01), Spawn Date, and Flushes 1, 2 & 3 with Rest & Scrape alerts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                flushBatches.forEach { batch ->
                    val variety = MushroomVariety.fromName(batch.varietyKey)
                    val statusAlert = when {
                        batch.flush3WeightKg > 0.0 -> strings.flush3CompleteAlert
                        batch.flush2WeightKg > 0.0 -> strings.flush2PrepAlert
                        batch.flush1WeightKg > 0.0 -> strings.flush1RestAlert
                        else -> ""
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${batch.batchCode} • ${batch.batchName}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${variety.label(strings)} • Spawned ${dateFmt.format(Date(batch.spawnDateMillis))}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteBatch(batch.id) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = strings.delete)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FlushPill("F1", batch.flush1WeightKg, Modifier.weight(1f))
                                FlushPill("F2", batch.flush2WeightKg, Modifier.weight(1f))
                                FlushPill("F3", batch.flush3WeightKg, Modifier.weight(1f))
                            }

                            if (statusAlert.isNotBlank()) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = if (batch.flush3WeightKg > 0.0) HarvestGoldContainer else MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = statusAlert,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (batch.flush3WeightKg > 0.0) HarvestGold else MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }

                            if (batch.flush3WeightKg <= 0.0) {
                                Button(
                                    onClick = { onLogHarvestClick(batch) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("log_flush_${batch.id}")
                                ) {
                                    Text("${strings.logFlushHarvestBtn} (${strings.flushNumberLabel} ${batch.currentFlushNumber.coerceIn(1, 3)})")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlushPill(label: String, kg: Double, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (kg > 0.0) LeafOptimalContainer else MaterialTheme.colorScheme.surface,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = if (kg > 0.0) "${String.format(Locale.US, "%.1f", kg)} kg" else "—",
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                color = if (kg > 0.0) LeafOptimal else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AddCustomReminderDialog(
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (title: String, note: String, hours: Int, recurring: Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var hoursText by remember { mutableStateOf("4") }
    var recurring by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addCustomReminderBtn) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.customReminderTitleLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(strings.customReminderNoteLabel) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = hoursText,
                    onValueChange = { hoursText = it },
                    label = { Text(strings.customReminderHoursLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Repeat Daily", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = recurring, onCheckedChange = { recurring = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val hrs = hoursText.trim().toIntOrNull()?.coerceIn(0, 720) ?: 4
                    onSave(
                        title.ifBlank { strings.presetMistWalls },
                        note,
                        hrs,
                        recurring
                    )
                }
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
private fun AddFlushBatchDialog(
    strings: AppStrings,
    onDismiss: () -> Unit,
    onCreate: (code: String, name: String, variety: MushroomVariety) -> Unit
) {
    var code by remember { mutableStateOf("MC-BATCH-01") }
    var name by remember { mutableStateOf("") }
    var variety by remember { mutableStateOf(MushroomVariety.OYSTER) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addFlushBatchBtn) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Batch Code") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.batchNameLabel) },
                    placeholder = { Text(strings.batchNamePlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MushroomVariety.entries.forEach { v ->
                        FilterChip(
                            selected = variety == v,
                            onClick = { variety = v },
                            label = { Text(v.label(strings)) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(
                        code.ifBlank { "MC-BATCH-01" },
                        name.ifBlank { "${variety.label(strings)} Shed" },
                        variety
                    )
                }
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
private fun LogFlushHarvestDialog(
    batch: FlushBatchEntity,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onConfirm: (flushNumber: Int, weightKg: Double) -> Unit
) {
    val targetFlush = batch.currentFlushNumber.coerceIn(1, 3)
    var weightText by remember { mutableStateOf("18.5") }
    var checkedKnifeSteps by remember { mutableStateOf(emptySet<Int>()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.logFlushHarvestBtn} • ${strings.flushNumberLabel} $targetFlush") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = { Text("${strings.harvestedWeightLabel} (${batch.batchCode})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                KnifeDisinfectionChecklistCard(
                    checkedSteps = checkedKnifeSteps,
                    strings = strings,
                    onToggleStep = { idx ->
                        checkedKnifeSteps = if (idx in checkedKnifeSteps) {
                            checkedKnifeSteps - idx
                        } else {
                            checkedKnifeSteps + idx
                        }
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val kg = weightText.trim().toDoubleOrNull()?.coerceAtLeast(0.1) ?: 10.0
                    onConfirm(targetFlush, kg)
                }
            ) {
                Text(strings.confirm)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
private fun SeasonChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(tag)
    )
}
