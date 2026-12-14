package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.AppStrings
import com.example.model.UserRole
import com.example.ui.theme.AlertUrgent
import com.example.ui.theme.AlertUrgentContainer
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.HarvestGoldContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LeafOptimal
import com.example.util.QrBadgeGenerator

@Composable
fun RoleSwitcherBar(
    activeRole: UserRole,
    strings: AppStrings,
    onSelectRole: (UserRole) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .testTag("role_switcher_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RolePill(
                label = strings.roleFarmer,
                selected = activeRole == UserRole.FARMER,
                onClick = { onSelectRole(UserRole.FARMER) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("role_farmer_btn")
            )
            RolePill(
                label = strings.roleSeller,
                selected = activeRole == UserRole.SELLER,
                onClick = { onSelectRole(UserRole.SELLER) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("role_seller_btn")
            )
            RolePill(
                label = strings.roleBuyer,
                selected = activeRole == UserRole.BUYER,
                onClick = { onSelectRole(UserRole.BUYER) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("role_buyer_btn")
            )
        }
    }
}

@Composable
private fun RolePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier.heightIn(min = 38.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun BiosecurityAlertBanner(
    distanceMeters: Float?,
    isSimulated: Boolean,
    strings: AppStrings,
    onReadAloud: () -> Unit,
    onDismissSimulation: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = AlertUrgentContainer),
        border = BorderStroke(2.dp, AlertUrgent),
        modifier = modifier
            .fillMaxWidth()
            .testTag("biosecurity_alert_banner")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = strings.biosecurityAlertHeader,
                        tint = AlertUrgent
                    )
                    Column {
                        Text(
                            text = strings.biosecurityAlertHeader,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = AlertUrgent
                        )
                        val locNote = when {
                            isSimulated -> "Simulation Mode Active (<100m)"
                            distanceMeters != null -> "${distanceMeters.toInt()}m from Shed GPS"
                            else -> "<100m Farm Zone"
                        }
                        Text(
                            text = locNote,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = AlertUrgent
                        )
                    }
                }
                IconButton(
                    onClick = onReadAloud,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("biosecurity_speak_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.VolumeUp,
                        contentDescription = strings.listenAloudBtn,
                        tint = AlertUrgent
                    )
                }
            }

            strings.biosecurityRules.forEach { rule ->
                Text(
                    text = rule,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (isSimulated) {
                TextButton(
                    onClick = onDismissSimulation,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(strings.stopSimulationBtn, color = AlertUrgent)
                }
            }
        }
    }
}

@Composable
fun KnifeDisinfectionChecklistCard(
    checkedSteps: Set<Int>,
    strings: AppStrings,
    onToggleStep: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = HarvestGoldContainer),
        border = BorderStroke(1.5.dp, HarvestGold),
        modifier = modifier
            .fillMaxWidth()
            .testTag("knife_disinfection_card")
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
                    imageVector = Icons.Default.CleaningServices,
                    contentDescription = null,
                    tint = HarvestGold
                )
                Text(
                    text = strings.knifeGuideTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }

            strings.knifeGuideSteps.forEachIndexed { idx, stepText ->
                val done = idx in checkedSteps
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
                        .clickable { onToggleStep(idx) }
                        .heightIn(min = 48.dp)
                        .testTag("knife_step_$idx")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = done, onCheckedChange = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stepText,
                            style = MaterialTheme.typography.bodySmall,
                            textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PunnetQrTraceabilityDialog(
    batchId: String,
    varietyLabel: String,
    harvestDateLabel: String,
    healthScore: Int,
    district: String,
    strings: AppStrings,
    onMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val payload = remember(batchId, varietyLabel, harvestDateLabel, healthScore, district) {
        "MUSHCRAFT|$batchId|$varietyLabel|$harvestDateLabel|AI:$healthScore/100|$district"
    }
    val matrix = remember(payload) { QrBadgeGenerator.buildMatrix(payload) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.QrCode2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(strings.qrTraceabilityTitle, style = MaterialTheme.typography.titleMedium)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = Color.White,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.padding(4.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .size(180.dp)
                            .padding(12.dp)
                    ) {
                        val cellW = size.width / matrix.size
                        val cellH = size.height / matrix.size
                        for (r in matrix.indices) {
                            for (c in matrix[r].indices) {
                                if (matrix[r][c]) {
                                    drawRect(
                                        color = Color(0xFF102A1E),
                                        topLeft = Offset(c * cellW, r * cellH),
                                        size = Size(cellW + 0.5f, cellH + 0.5f)
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.medium)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "$batchId • $varietyLabel",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "$harvestDateLabel • $district, WB",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "AI Health Score: $healthScore / 100",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                        color = LeafOptimal
                    )
                }

                FilledTonalButton(
                    onClick = {
                        QrBadgeGenerator.createShareableTraceabilityBadgeUri(
                            context = context,
                            batchId = batchId,
                            variety = varietyLabel,
                            harvestDate = harvestDateLabel,
                            healthScore = healthScore,
                            district = district
                        ).onSuccess { uri ->
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "image/png"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(share, strings.shareQrBadgeBtn))
                        }.onFailure { err ->
                            onMessage(err.localizedMessage ?: "Unable to export QR badge.")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.shareQrBadgeBtn)
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text(strings.close)
            }
        }
    )
}
