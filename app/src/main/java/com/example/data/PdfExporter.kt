package com.example.data

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfExporter {
    private val dateFormatter = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)

    suspend fun writePdfReportToUri(
        context: Context,
        uri: Uri,
        ledgerBatches: List<BatchLedgerEntity>,
        climateLogs: List<BatchCheckEntity>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val doc = PdfDocument()
            val pageWidth = 595 // A4 width in pt
            val pageHeight = 842 // A4 height in pt
            var pageNum = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            var canvas = page.canvas
            var y = 48f

            val titlePaint = Paint().apply {
                color = Color.rgb(20, 61, 43)
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val sectionPaint = Paint().apply {
                color = Color.rgb(20, 61, 43)
                textSize = 14f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint().apply {
                color = Color.rgb(32, 36, 33)
                textSize = 11f
            }
            val mutedPaint = Paint().apply {
                color = Color.rgb(95, 105, 98)
                textSize = 10f
            }
            val dividerPaint = Paint().apply {
                color = Color.rgb(200, 208, 202)
                strokeWidth = 1f
            }

            fun ensureSpace(needed: Float) {
                if (y + needed > pageHeight - 48f) {
                    doc.finishPage(page)
                    pageNum += 1
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                    canvas = page.canvas
                    y = 48f
                }
            }

            canvas.drawText("MushroomFarm AI — Smart Grow & Profit Report", 40f, y, titlePaint)
            y += 18f
            canvas.drawText("Generated: ${dateFormatter.format(Date())} • West Bengal Commercial Edition", 40f, y, mutedPaint)
            y += 16f
            canvas.drawLine(40f, y, pageWidth - 40f, y, dividerPaint)
            y += 22f

            // Ledger Summary
            val totalNetProfit = ledgerBatches.sumOf { it.netProfitInr }
            val totalHarvestKg = ledgerBatches.sumOf { it.harvestedWeightKg }
            val totalDryKg = ledgerBatches.sumOf { it.dryWeightKg }
            val avgBe = if (totalDryKg > 0.0) (totalHarvestKg / totalDryKg) * 100.0 else 0.0

            canvas.drawText("1. Profit & Biological Efficiency (BE %) Summary", 40f, y, sectionPaint)
            y += 18f
            canvas.drawText(
                "Batches: ${ledgerBatches.size}   |   Harvested: ${String.format(Locale.US, "%.1f", totalHarvestKg)} kg   |   Avg BE: ${String.format(Locale.US, "%.1f", avgBe)}%   |   Net Profit: Rs. ${String.format(Locale.US, "%,.0f", totalNetProfit)}",
                40f,
                y,
                bodyPaint
            )
            y += 22f

            if (ledgerBatches.isNotEmpty()) {
                for (batch in ledgerBatches.take(20)) {
                    ensureSpace(40f)
                    val line1 = "${batch.batchName} (${batch.varietyKey}) — ${batch.bagCount} bags, ${String.format(Locale.US, "%.1f", batch.dryWeightKg)} kg dry"
                    val line2 = "Spawn: Rs.${batch.spawnCostInr.toInt()} | Substrate: Rs.${batch.substrateCostInr.toInt()} | Harvest: ${String.format(Locale.US, "%.1f", batch.harvestedWeightKg)} kg @ Rs.${batch.salePricePerKgInr.toInt()}/kg | BE: ${String.format(Locale.US, "%.0f", batch.biologicalEfficiencyPct)}% | Net: Rs.${String.format(Locale.US, "%,.0f", batch.netProfitInr)}"
                    canvas.drawText(line1, 44f, y, bodyPaint)
                    y += 14f
                    canvas.drawText(line2, 44f, y, mutedPaint)
                    y += 18f
                }
            } else {
                canvas.drawText("No financial batch entries recorded yet.", 44f, y, mutedPaint)
                y += 18f
            }

            y += 10f
            ensureSpace(40f)
            canvas.drawLine(40f, y, pageWidth - 40f, y, dividerPaint)
            y += 22f

            // Climate & AI Health Logs
            canvas.drawText("2. Daily Shed Climate & AI Inspection Logs", 40f, y, sectionPaint)
            y += 18f
            if (climateLogs.isNotEmpty()) {
                for (log in climateLogs.take(25)) {
                    ensureSpace(42f)
                    val climateStr = if (log.tempCelsius != null && log.humidityPercent != null) {
                        "${String.format(Locale.US, "%.1f", log.tempCelsius)}C / ${log.humidityPercent.toInt()}% RH"
                    } else {
                        "Substrate Check"
                    }
                    val header = "${dateFormatter.format(Date(log.timestampMillis))} — ${log.batchName} [${log.stageDetected}]"
                    val metrics = "Score: ${log.healthScore}/100 | $climateStr | Issue: ${log.issueDetected} | Est. Yield: ${String.format(Locale.US, "%.1f", log.estimatedYieldKg)} kg (Rs.${String.format(Locale.US, "%,.0f", log.estimatedRevenueInr)})"
                    canvas.drawText(header, 44f, y, bodyPaint)
                    y += 14f
                    canvas.drawText(metrics, 44f, y, mutedPaint)
                    y += 18f
                }
            } else {
                canvas.drawText("No AI inspection logs recorded yet.", 44f, y, mutedPaint)
            }

            doc.finishPage(page)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                doc.writeTo(out)
            } ?: error("Unable to open output stream for PDF")
            doc.close()
        }
    }
}
