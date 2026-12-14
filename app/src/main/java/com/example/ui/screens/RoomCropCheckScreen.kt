package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.i18n.AppStrings
import com.example.model.CropStage
import com.example.model.CropSymptom
import com.example.model.MushroomVariety
import com.example.ui.CropCheckFormState
import com.example.ui.components.FarmEconomicsCard
import com.example.ui.components.PhotoCaptureCard
import com.example.ui.components.VarietySelectorGrid
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.HarvestGoldContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LeafOptimal
import com.example.ui.theme.LeafOptimalContainer
import com.example.util.ImageUtils
import com.example.util.SubscriptionPlan

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomCropCheckScreen(
    state: CropCheckFormState,
    currentPlan: SubscriptionPlan,
    remainingFreeScans: Int,
    strings: AppStrings,
    onOpenProModal: () -> Unit,
    onBatchNameChange: (String) -> Unit,
    onVarietyChange: (MushroomVariety) -> Unit,
    onStageChange: (CropStage) -> Unit,
    onTempChange: (String) -> Unit,
    onHumidityChange: (String) -> Unit,
    onScanMeterUri: (Uri) -> Unit,
    onAirflowChange: (Boolean) -> Unit,
    onToggleSymptom: (CropSymptom) -> Unit,
    onEconomicsChange: (String?, String?, String?) -> Unit,
    onCropPhotoUriReady: (Uri) -> Unit,
    onPermissionDenied: (String) -> Unit,
    onAnalyzeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showMeterSourceDialog by remember { mutableStateOf(false) }
    var pendingMeterUri by remember { mutableStateOf<Uri?>(null) }

    val meterCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingMeterUri
        if (success && uri != null) {
            onScanMeterUri(uri)
        }
    }

    val meterPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = ImageUtils.createTempCameraUri(context)
            pendingMeterUri = uri
            meterCameraLauncher.launch(uri)
        } else {
            onPermissionDenied(strings.cameraPermissionNeeded)
        }
    }

    val meterPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onScanMeterUri(uri)
        }
    }

    if (showMeterSourceDialog) {
        AlertDialog(
            onDismissRequest = { showMeterSourceDialog = false },
            title = { Text(strings.choosePhotoSource) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            showMeterSourceDialog = false
                            val hasCam = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasCam) {
                                val uri = ImageUtils.createTempCameraUri(context)
                                pendingMeterUri = uri
                                meterCameraLauncher.launch(uri)
                            } else {
                                meterPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("meter_camera_choice")
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.takePhoto)
                    }
                    OutlinedButton(
                        onClick = {
                            showMeterSourceDialog = false
                            meterPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("meter_gallery_choice")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.uploadPhoto)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showMeterSourceDialog = false }) {
                    Text(strings.cancel)
                }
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
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.roomHeroTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = strings.roomHeroDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f)
                    )
                    // Weekly AI Scan Quota Pill
                    Surface(
                        onClick = onOpenProModal,
                        shape = RoundedCornerShape(50),
                        color = if (currentPlan.isPro) LeafOptimalContainer else HarvestGoldContainer,
                        border = BorderStroke(1.dp, if (currentPlan.isPro) LeafOptimal else HarvestGold),
                        modifier = Modifier.testTag("crop_scan_quota_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = null,
                                tint = if (currentPlan.isPro) LeafOptimal else HarvestGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (currentPlan.isPro) {
                                    "${strings.proActiveBadgeLabel} • Unlimited AI Scans"
                                } else {
                                    "$remainingFreeScans/3 ${strings.freeScansRemainingSuffix}"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (currentPlan.isPro) LeafOptimal else HarvestGold
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = state.batchName,
                onValueChange = onBatchNameChange,
                label = { Text(strings.batchNameLabel) },
                placeholder = { Text(strings.batchNamePlaceholder) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("crop_batch_name_input")
            )

            VarietySelectorGrid(
                selectedVariety = state.variety,
                onSelectVariety = onVarietyChange,
                strings = strings
            )

            // Exact 5-Stage Crop Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.stageSelectLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CropStage.entries.forEach { stage ->
                        val selected = stage == state.stage
                        FilterChip(
                            selected = selected,
                            onClick = { onStageChange(stage) },
                            label = { Text(stage.label(strings)) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("crop_stage_${stage.name.lowercase()}")
                        )
                    }
                }
            }

            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            text = strings.thermoHygrometerSection,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = state.temperatureInput,
                            onValueChange = onTempChange,
                            label = { Text(strings.tempLabel) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("temp_celsius_input")
                        )
                        OutlinedTextField(
                            value = state.humidityInput,
                            onValueChange = onHumidityChange,
                            label = { Text(strings.humidityLabel) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("humidity_percent_input")
                        )
                    }

                    FilledTonalButton(
                        onClick = { showMeterSourceDialog = true },
                        enabled = !state.isScanningMeter,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("scan_meter_button")
                    ) {
                        if (state.isScanningMeter) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(strings.scanningMeterMsg)
                        } else {
                            Icon(
                                imageVector = Icons.Default.DocumentScanner,
                                contentDescription = strings.scanMeterPhotoBtn,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.scanMeterPhotoBtn)
                        }
                    }

                    state.meterFeedback?.let { feedback ->
                        Text(
                            text = feedback,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Air,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = strings.ventilationLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ventilation_toggle"),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val goodSelected = state.goodAirflow
                        Surface(
                            onClick = { onAirflowChange(true) },
                            shape = MaterialTheme.shapes.medium,
                            color = if (goodSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("airflow_good_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = strings.airflowGood,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (goodSelected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }

                        Surface(
                            onClick = { onAirflowChange(false) },
                            shape = MaterialTheme.shapes.medium,
                            color = if (!goodSelected) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("airflow_low_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = strings.airflowLow,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (!goodSelected) {
                                        MaterialTheme.colorScheme.onTertiary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BugReport,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = strings.symptomsLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    CropSymptom.entries.forEach { symptom ->
                        val checked = symptom in state.selectedSymptoms
                        Surface(
                            onClick = { onToggleSymptom(symptom) },
                            shape = MaterialTheme.shapes.medium,
                            color = if (checked) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("symptom_${symptom.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = checked, onCheckedChange = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = symptom.label(strings),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            FarmEconomicsCard(
                bagCountInput = state.bagCountInput,
                dryWeightKgInput = state.dryWeightKgInput,
                marketPriceInrInput = state.marketPriceInrInput,
                strings = strings,
                onBagCountChange = { onEconomicsChange(it, null, null) },
                onDryWeightChange = { onEconomicsChange(null, it, null) },
                onMarketPriceChange = { onEconomicsChange(null, null, it) },
                tagPrefix = "crop"
            )

            PhotoCaptureCard(
                title = strings.cropPhotoSection,
                hint = strings.cropPhotoHint,
                bitmap = state.photoBitmap,
                isResizing = state.isResizingPhoto,
                strings = strings,
                onImageUriReady = onCropPhotoUriReady,
                onPermissionDeniedMessage = onPermissionDenied,
                takePhotoTag = "crop_take_photo_btn",
                uploadPhotoTag = "crop_upload_photo_btn"
            )

            Button(
                onClick = onAnalyzeClick,
                shape = MaterialTheme.shapes.large,
                contentPadding = PaddingValues(vertical = 16.dp, horizontal = 20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("analyze_crop_button")
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(text = strings.analyzeCropBtn, style = MaterialTheme.typography.labelLarge)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
