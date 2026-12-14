package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.BatchCheckEntity
import com.example.data.BatchLedgerEntity
import com.example.data.CsvExporter
import com.example.data.PdfExporter
import com.example.i18n.AppStrings
import com.example.model.CheckType
import com.example.model.MushroomVariety
import com.example.ui.components.ScoreTrendChart
import com.example.ui.theme.AlertUrgent
import com.example.ui.theme.AlertUrgentContainer
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.HarvestGoldContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LeafOptimal
import com.example.ui.theme.LeafOptimalContainer
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BatchHistoryScreen(
    records: List<BatchCheckEntity>,
    ledgerBatches: List<BatchLedgerEntity>,
    strings: AppStrings,
    onOpenRecord: (BatchCheckEntity) -> Unit,
    onDeleteRecord: (Long) -> Unit,
    onSaveLedgerBatch: (BatchLedgerEntity) -> Unit,
    onDeleteLedgerBatch: (Long) -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dateFormatter = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    var showAddLedgerDialog by remember { mutableStateOf(false) }

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = CsvExporter.writeCsvToUri(context, uri, records)
                if (res.isSuccess) {
                    onMessage(strings.csvSavedMsg)
                } else {
                    onMessage(res.exceptionOrNull()?.localizedMessage ?: "CSV export failed.")
                }
            }
        }
    }

    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = PdfExporter.writePdfReportToUri(context, uri, ledgerBatches, records)
                if (res.isSuccess) {
                    onMessage(strings.pdfSavedMsg)
                } else {
                    onMessage(res.exceptionOrNull()?.localizedMessage ?: "PDF export failed.")
                }
            }
        }
    }

    if (showAddLedgerDialog) {
        AddLedgerBatchDialog(
            strings = strings,
            onDismiss = { showAddLedgerDialog = false },
            onSave = { batch ->
                onSaveLedgerBatch(batch)
                showAddLedgerDialog = false
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header + Export CSV / PDF / Share Actions
        item {
            Column(
                modifier = Modifier.widthIn(max = 620.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = strings.ledgerTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = strings.ledgerSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { showAddLedgerDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("add_ledger_batch_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.addLedgerBatchBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    OutlinedButton(
                        onClick = {
                            if (records.isEmpty() && ledgerBatches.isEmpty()) {
                                onMessage(strings.csvEmptyMsg)
                            } else {
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                createCsvLauncher.launch("mushroom_ledger_$stamp.csv")
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("export_csv_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.exportCsvBtn)
                    }

                    OutlinedButton(
                        onClick = {
                            if (records.isEmpty() && ledgerBatches.isEmpty()) {
                                onMessage(strings.csvEmptyMsg)
                            } else {
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                createPdfLauncher.launch("mushroom_report_$stamp.pdf")
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("export_pdf_button")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.exportPdfBtn)
                    }

                    IconButton(
                        onClick = {
                            if (records.isEmpty()) {
                                onMessage(strings.csvEmptyMsg)
                            } else {
                                scope.launch {
                                    CsvExporter.createShareableCsvUri(context, records).onSuccess { uri ->
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/csv"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(
                                            Intent.createChooser(shareIntent, strings.shareCsvBtn)
                                        )
                                    }.onFailure { err ->
                                        onMessage(err.localizedMessage ?: "Share failed.")
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("share_csv_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = strings.shareCsvBtn)
                    }
                }

                // Financial Ledger Totals Row
                val totalNetProfit = ledgerBatches.sumOf { it.netProfitInr }
                val totalHarvestedKg = ledgerBatches.sumOf { it.harvestedWeightKg }
                val totalDryKg = ledgerBatches.sumOf { it.dryWeightKg }
                val avgBe = if (totalDryKg > 0.0) (totalHarvestedKg / totalDryKg) * 100.0 else 0.0

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatPill(
                        label = strings.totalNetProfitLabel,
                        value = "₹${String.format(Locale.US, "%,.0f", totalNetProfit)}",
                        valueColor = if (totalNetProfit >= 0.0) LeafOptimal else AlertUrgent,
                        modifier = Modifier.weight(1f)
                    )
                    StatPill(
                        label = strings.totalHarvestedLabel,
                        value = "${String.format(Locale.US, "%.1f", totalHarvestedKg)} kg",
                        valueColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    StatPill(
                        label = strings.avgBeLabel,
                        value = "${String.format(Locale.US, "%.0f", avgBe)}%",
                        valueColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Batch Financial Entries
        if (ledgerBatches.isNotEmpty()) {
            item {
                Text(
                    text = strings.batchFinancialsTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .widthIn(max = 620.dp)
                        .fillMaxWidth()
                )
            }
            items(ledgerBatches, key = { "ledger_${it.id}" }) { batch ->
                val variety = MushroomVariety.fromName(batch.varietyKey)
                val profitColor = if (batch.netProfitInr >= 0.0) LeafOptimal else AlertUrgent
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .widthIn(max = 620.dp)
                        .fillMaxWidth()
                        .testTag("ledger_batch_${batch.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = batch.batchName,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${variety.label(strings)} • ${batch.bagCount} bags • ${String.format(Locale.US, "%.1f", batch.dryWeightKg)} kg dry",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Costs: ₹${(batch.spawnCostInr + batch.substrateCostInr).toInt()} • Harvest: ${String.format(Locale.US, "%.1f", batch.harvestedWeightKg)} kg @ ₹${batch.salePricePerKgInr.toInt()}/kg",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "₹${String.format(Locale.US, "%,.0f", batch.netProfitInr)}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = profitColor
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "BE ${String.format(Locale.US, "%.0f", batch.biologicalEfficiencyPct)}%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            IconButton(
                                onClick = { onDeleteLedgerBatch(batch.id) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = strings.delete,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Daily Climate & Health Trend Chart
        if (records.isNotEmpty()) {
            item {
                val temps = records.mapNotNull { it.tempCelsius }
                val hums = records.mapNotNull { it.humidityPercent }
                val avgTemp = if (temps.isNotEmpty()) String.format(Locale.US, "%.1f°C", temps.average()) else "—"
                val avgHum = if (hums.isNotEmpty()) String.format(Locale.US, "%.0f%%", hums.average()) else "—"

                Column(
                    modifier = Modifier.widthIn(max = 620.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.climateCheckLogsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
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
                                    imageVector = Icons.Default.TrendingUp,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = strings.scoreTrendTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            ScoreTrendChart(
                                scoresAscending = records.take(12).reversed().map { it.healthScore }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatPill(
                                    label = strings.totalChecksLabel,
                                    value = records.size.toString(),
                                    valueColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                StatPill(
                                    label = strings.avgTempLabel,
                                    value = avgTemp,
                                    valueColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                StatPill(
                                    label = strings.avgHumidityLabel,
                                    value = avgHum,
                                    valueColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (records.isEmpty() && ledgerBatches.isEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .widthIn(max = 620.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(52.dp)
                        )
                        Text(
                            text = strings.historyEmptyTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.historyEmptyBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(records, key = { "check_${it.id}" }) { item ->
                val variety = MushroomVariety.fromName(item.varietyKey)
                val scoreBg = when {
                    item.healthScore >= 75 -> LeafOptimalContainer
                    item.healthScore >= 50 -> HarvestGoldContainer
                    else -> AlertUrgentContainer
                }
                val scoreFg = when {
                    item.healthScore >= 75 -> LeafOptimal
                    item.healthScore >= 50 -> HarvestGold
                    else -> AlertUrgent
                }
                val typeLabel = if (item.checkType == CheckType.SUBSTRATE_PREP.name) {
                    strings.checkTypeSubstrate
                } else {
                    strings.checkTypeCrop
                }

                Card(
                    onClick = { onOpenRecord(item) },
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .widthIn(max = 620.dp)
                        .fillMaxWidth()
                        .testTag("history_item_${item.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!item.thumbnailPath.isNullOrBlank() && File(item.thumbnailPath).exists()) {
                                AsyncImage(
                                    model = File(item.thumbnailPath),
                                    contentDescription = item.batchName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Image,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = item.batchName,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${variety.label(strings)} • $typeLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = dateFormatter.format(Date(item.timestampMillis)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (item.tempCelsius != null && item.humidityPercent != null) {
                                    Text(
                                        text = "${String.format(Locale.US, "%.1f", item.tempCelsius)}°C / ${item.humidityPercent.toInt()}%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            if (item.estimatedRevenueInr > 0.0 || item.quarantineRequired) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (item.estimatedRevenueInr > 0.0) {
                                        Text(
                                            text = "${String.format(Locale.US, "%.1f", item.estimatedYieldKg)} kg • ₹${String.format(Locale.US, "%,.0f", item.estimatedRevenueInr)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                            color = LeafOptimal
                                        )
                                    }
                                    if (item.quarantineRequired) {
                                        Text(
                                            text = "• QUARANTINE",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = AlertUrgent
                                        )
                                    }
                                }
                            }
                            Text(
                                text = strings.tapToViewCard,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = scoreBg,
                                border = BorderStroke(1.dp, scoreFg)
                            ) {
                                Text(
                                    text = "${item.healthScore}",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = scoreFg,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            IconButton(
                                onClick = { onDeleteRecord(item.id) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("delete_history_${item.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = strings.delete,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPill(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AddLedgerBatchDialog(
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (BatchLedgerEntity) -> Unit
) {
    var batchName by remember { mutableStateOf("") }
    var selectedVariety by remember { mutableStateOf(MushroomVariety.OYSTER) }
    var bagsText by remember { mutableStateOf("50") }
    var dryWeightText by remember { mutableStateOf("75") }
    var spawnCostText by remember { mutableStateOf("1200") }
    var substrateCostText by remember { mutableStateOf("900") }
    var harvestedText by remember { mutableStateOf("65") }
    var salePriceText by remember { mutableStateOf("180") }

    val dryW = dryWeightText.toDoubleOrNull() ?: 0.0
    val spawnC = spawnCostText.toDoubleOrNull() ?: 0.0
    val subC = substrateCostText.toDoubleOrNull() ?: 0.0
    val harvW = harvestedText.toDoubleOrNull() ?: 0.0
    val price = salePriceText.toDoubleOrNull() ?: 0.0
    val netProfit = (harvW * price) - spawnC - subC
    val bePct = if (dryW > 0.0) (harvW / dryW) * 100.0 else 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addLedgerBatchBtn) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = batchName,
                    onValueChange = { batchName = it },
                    label = { Text(strings.batchNameLabel) },
                    placeholder = { Text(strings.batchNamePlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MushroomVariety.entries.take(2).forEach { v ->
                        FilterChip(
                            selected = selectedVariety == v,
                            onClick = { selectedVariety = v },
                            label = { Text(v.label(strings), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MushroomVariety.entries.drop(2).forEach { v ->
                        FilterChip(
                            selected = selectedVariety == v,
                            onClick = { selectedVariety = v },
                            label = { Text(v.label(strings), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bagsText,
                        onValueChange = { bagsText = it },
                        label = { Text(strings.bagCountLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dryWeightText,
                        onValueChange = { dryWeightText = it },
                        label = { Text(strings.dryWeightKgLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = spawnCostText,
                        onValueChange = { spawnCostText = it },
                        label = { Text(strings.spawnCostLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = substrateCostText,
                        onValueChange = { substrateCostText = it },
                        label = { Text(strings.substrateCostLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = harvestedText,
                        onValueChange = { harvestedText = it },
                        label = { Text(strings.harvestedWeightLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = salePriceText,
                        onValueChange = { salePriceText = it },
                        label = { Text(strings.salePriceLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${strings.netProfitLabel}: ₹${String.format(Locale.US, "%,.0f", netProfit)}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                            color = if (netProfit >= 0.0) LeafOptimal else AlertUrgent
                        )
                        Text(
                            text = "${strings.bePercentLabel}: ${String.format(Locale.US, "%.0f", bePct)}%",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val resolvedName = batchName.trim().ifBlank {
                        "${selectedVariety.label(strings)} • ${bagsText.ifBlank { "50" }}B"
                    }
                    onSave(
                        BatchLedgerEntity(
                            batchName = resolvedName,
                            varietyKey = selectedVariety.name,
                            bagCount = bagsText.toIntOrNull() ?: 50,
                            dryWeightKg = dryW,
                            spawnCostInr = spawnC,
                            substrateCostInr = subC,
                            harvestedWeightKg = harvW,
                            salePricePerKgInr = price
                        )
                    )
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}
