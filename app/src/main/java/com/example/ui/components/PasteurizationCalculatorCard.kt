package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.i18n.AppStrings
import com.example.model.PasteurizationMethod
import com.example.ui.theme.AlertUrgent
import com.example.ui.theme.AlertUrgentContainer
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.HarvestGoldContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LeafOptimal
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun PasteurizationCalculatorCard(
    selectedMethod: PasteurizationMethod,
    dryWeightKg: Double,
    soakEndEpochMs: Long,
    strings: AppStrings,
    onSelectMethod: (PasteurizationMethod) -> Unit,
    onDryWeightStep: (Double) -> Unit,
    onStartSoakTimer: () -> Unit,
    onPauseSoakTimer: () -> Unit,
    onResetSoakTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    var checkedSopSteps by remember { mutableStateOf(emptySet<Int>()) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(soakEndEpochMs) {
        while (soakEndEpochMs > 0L) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val safeDryKg = dryWeightKg.coerceIn(1.0, 500.0)
    val waterLitres = safeDryKg * 10.0
    val formalinMl = safeDryKg * 12.5
    val carbendazimG = safeDryKg * 0.75
    val spawnKg = safeDryKg * 0.6
    val wetStrawKg = safeDryKg * 3.0

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Method Selector Toggle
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
                        imageVector = Icons.Default.Science,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = strings.pasteurizationMethodLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                PasteurizationMethod.entries.forEach { method ->
                    val selected = method == selectedMethod
                    Surface(
                        onClick = { onSelectMethod(method) },
                        shape = MaterialTheme.shapes.medium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("past_method_${method.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selected, onClick = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = method.label(strings),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Chemical Dosage Calculator & 5-Step SOP + 18h Timer
        if (selectedMethod == PasteurizationMethod.CHEMICAL_COLD_DIP) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("chemical_dosage_calculator_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.calcTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    // Dry Straw Weight Stepper
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.calcDryStrawLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${String.format(Locale.US, "%.0f", safeDryKg)} kg dry (~${String.format(Locale.US, "%.0f", wetStrawKg)} kg wet)",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilledTonalIconButton(
                                    onClick = { onDryWeightStep((safeDryKg - 2.0).coerceAtLeast(1.0)) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("calc_dry_minus")
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Decrease straw kg")
                                }
                                Text(
                                    text = "${safeDryKg.toInt()} kg",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                FilledTonalIconButton(
                                    onClick = { onDryWeightStep((safeDryKg + 2.0).coerceAtMost(500.0)) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("calc_dry_plus")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Increase straw kg")
                                }
                            }
                        }
                    }

                    // 2x2 Calculated Quantities Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DosageMetricCard(
                            label = strings.calcWaterLabel,
                            value = "${String.format(Locale.US, "%.0f", waterLitres)} L",
                            modifier = Modifier.weight(1f)
                        )
                        DosageMetricCard(
                            label = strings.calcFormalinLabel,
                            value = "${String.format(Locale.US, "%.1f", formalinMl)} ml",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DosageMetricCard(
                            label = strings.calcCarbendazimLabel,
                            value = "${String.format(Locale.US, "%.2f", carbendazimG)} g",
                            modifier = Modifier.weight(1f)
                        )
                        DosageMetricCard(
                            label = strings.calcSpawnRateLabel,
                            value = "${String.format(Locale.US, "%.1f", spawnKg)} kg",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // 18-Hour Soak Countdown Timer
                    val remainingSeconds = if (soakEndEpochMs > 0L) {
                        ((soakEndEpochMs - nowMillis) / 1000L).coerceAtLeast(0L)
                    } else {
                        18L * 3600L
                    }
                    val hrs = remainingSeconds / 3600L
                    val mins = (remainingSeconds % 3600L) / 60L
                    val secs = remainingSeconds % 60L
                    val formattedTimer = String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
                    val isRunning = soakEndEpochMs > nowMillis

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("soak_countdown_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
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
                                        imageVector = Icons.Default.Timer,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = strings.soakTimerTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = formattedTimer,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (isRunning) LeafOptimal else MaterialTheme.colorScheme.primary
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { if (isRunning) onPauseSoakTimer() else onStartSoakTimer() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("soak_timer_start_pause_btn")
                                ) {
                                    Icon(
                                        imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (isRunning) strings.pauseTimerBtn else strings.startTimerBtn)
                                }
                                OutlinedButton(
                                    onClick = onResetSoakTimer,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("soak_timer_reset_btn")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.resetTimerBtn)
                                }
                            }
                        }
                    }

                    // 5-Step SOP Checklist
                    Text(
                        text = strings.sopTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    strings.chemSopSteps.forEachIndexed { idx, step ->
                        val done = idx in checkedSopSteps
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = if (done) {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable {
                                    checkedSopSteps = if (done) checkedSopSteps - idx else checkedSopSteps + idx
                                }
                                .heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = done, onCheckedChange = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = step,
                                    style = MaterialTheme.typography.bodySmall,
                                    textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Safety & Organic Warning Box
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = AlertUrgentContainer,
                        border = BorderStroke(1.5.dp, AlertUrgent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = AlertUrgent,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = strings.chemSafetyWarning,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = AlertUrgent
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DosageMetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
