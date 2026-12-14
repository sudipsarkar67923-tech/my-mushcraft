package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.i18n.AppStrings
import com.example.model.MoistureTest
import com.example.model.MushroomVariety
import com.example.model.PasteurizationMethod
import com.example.model.SubstrateType
import com.example.ui.SubstrateFormState
import com.example.ui.components.FarmEconomicsCard
import com.example.ui.components.PasteurizationCalculatorCard
import com.example.ui.components.PhotoCaptureCard
import com.example.ui.components.VarietySelectorGrid
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.Locale

@Composable
fun SubstratePrepScreen(
    state: SubstrateFormState,
    soakEndEpochMs: Long,
    strings: AppStrings,
    onBatchNameChange: (String) -> Unit,
    onVarietyChange: (MushroomVariety) -> Unit,
    onSubstrateTypeChange: (SubstrateType) -> Unit,
    onPasteurizationMethodChange: (PasteurizationMethod) -> Unit,
    onMoistureTestChange: (MoistureTest) -> Unit,
    onPasteurizationDayChange: (Int) -> Unit,
    onEconomicsChange: (String?, String?, String?) -> Unit,
    onStartSoakTimer: () -> Unit,
    onPauseSoakTimer: () -> Unit,
    onResetSoakTimer: () -> Unit,
    onPhotoUriReady: (android.net.Uri) -> Unit,
    onPermissionDenied: (String) -> Unit,
    onAnalyzeClick: () -> Unit,
    onOrderSupplyKit: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val dryWeightVal = state.dryWeightKgInput.toDoubleOrNull() ?: 10.0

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
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = strings.substrateHeroTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = strings.substrateHeroDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f)
                    )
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
                    .testTag("substrate_batch_name_input")
            )

            VarietySelectorGrid(
                selectedVariety = state.variety,
                onSelectVariety = onVarietyChange,
                strings = strings
            )

            // Substrate Type Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.substrateTypeLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SubstrateType.entries.forEach { type ->
                        val selected = type == state.substrateType
                        Card(
                            onClick = { onSubstrateTypeChange(type) },
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            ),
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outline
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("substrate_type_${type.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Grass,
                                    contentDescription = null,
                                    tint = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                Text(
                                    text = type.label(strings),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                RadioButton(selected = selected, onClick = null)
                            }
                        }
                    }
                }
            }

            // Moisture Squeeze Test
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
                            imageVector = Icons.Default.WaterDrop,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = strings.moistureTestLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = strings.moistureTestHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    MoistureTest.entries.forEach { test ->
                        val selected = test == state.moistureTest
                        Surface(
                            onClick = { onMoistureTestChange(test) },
                            shape = MaterialTheme.shapes.medium,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.Transparent
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("moisture_${test.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = selected, onClick = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = test.label(strings),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Pasteurization / Compost Day Stepper
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.pasteurizationDayLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${strings.dayUnit} ${state.pasteurizationDay}",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalIconButton(
                            onClick = { onPasteurizationDayChange(state.pasteurizationDay - 1) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("pasteurization_day_minus")
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Decrease day")
                        }
                        OutlinedTextField(
                            value = state.pasteurizationDay.toString(),
                            onValueChange = { raw -> raw.toIntOrNull()?.let(onPasteurizationDayChange) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            textStyle = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                            modifier = Modifier
                                .width(72.dp)
                                .testTag("pasteurization_day_input")
                        )
                        FilledTonalIconButton(
                            onClick = { onPasteurizationDayChange(state.pasteurizationDay + 1) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("pasteurization_day_plus")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Increase day")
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
                tagPrefix = "substrate"
            )

            // Interactive Pasteurisation Method, Chemical Dosage Calculator, 5-Step SOP & 18h Timer
            PasteurizationCalculatorCard(
                selectedMethod = state.pasteurizationMethod,
                dryWeightKg = dryWeightVal,
                soakEndEpochMs = soakEndEpochMs,
                strings = strings,
                onSelectMethod = onPasteurizationMethodChange,
                onDryWeightStep = { newWeight ->
                    onEconomicsChange(null, String.format(Locale.US, "%.0f", newWeight), null)
                },
                onStartSoakTimer = onStartSoakTimer,
                onPauseSoakTimer = onPauseSoakTimer,
                onResetSoakTimer = onResetSoakTimer
            )

            FilledTonalButton(
                onClick = onOrderSupplyKit,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("substrate_order_kit_btn")
            ) {
                Icon(Icons.Default.ShoppingBag, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("${strings.buyKitQuickBtn} • ${strings.bundlePromoBadge}")
            }

            PhotoCaptureCard(
                title = strings.substratePhotoSection,
                hint = strings.substratePhotoHint,
                bitmap = state.photoBitmap,
                isResizing = state.isResizingPhoto,
                strings = strings,
                onImageUriReady = onPhotoUriReady,
                onPermissionDeniedMessage = onPermissionDenied,
                takePhotoTag = "substrate_take_photo_btn",
                uploadPhotoTag = "substrate_upload_photo_btn"
            )

            Button(
                onClick = onAnalyzeClick,
                shape = MaterialTheme.shapes.large,
                contentPadding = PaddingValues(vertical = 16.dp, horizontal = 20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("analyze_substrate_button")
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(text = strings.analyzeSubstrateBtn, style = MaterialTheme.typography.labelLarge)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
