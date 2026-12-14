package com.example.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CsvExporter {
    private val dateFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

    fun buildCsvContent(records: List<BatchCheckEntity>): String {
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.appendLine("ID,Date,Check Type,Batch Name,Variety,Substrate,Temp (C),Humidity (%),Stage,Health Score,Status,Issue Detected,Quarantine,Est Yield (kg),Est Revenue (INR),Diagnosis")

        for (item in records) {
            val dateStr = dateFormatter.format(Date(item.timestampMillis))
            val row = listOf(
                item.id.toString(),
                dateStr,
                item.checkType,
                item.batchName,
                item.varietyKey,
                item.substrateKey,
                item.tempCelsius?.let { String.format(Locale.US, "%.1f", it) } ?: "",
                item.humidityPercent?.let { String.format(Locale.US, "%.0f", it) } ?: "",
                item.stageDetected,
                item.healthScore.toString(),
                item.statusBadge,
                item.issueDetected,
                if (item.quarantineRequired) "YES" else "NO",
                String.format(Locale.US, "%.2f", item.estimatedYieldKg),
                String.format(Locale.US, "%.0f", item.estimatedRevenueInr),
                item.assessmentSummary
            ).joinToString(",") { escapeCsv(it) }
            sb.appendLine(row)
        }
        return sb.toString()
    }

    suspend fun writeCsvToUri(context: Context, uri: Uri, records: List<BatchCheckEntity>): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val csv = buildCsvContent(records)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(csv.toByteArray(Charsets.UTF_8))
                } ?: error("Unable to open output stream")
            }
        }

    suspend fun createShareableCsvUri(context: Context, records: List<BatchCheckEntity>): Result<Uri> =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                val file = File(dir, "mushroom_farm_history_${System.currentTimeMillis()}.csv")
                file.writeText(buildCsvContent(records), Charsets.UTF_8)
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }
        }

    private fun escapeCsv(value: String): String {
        val clean = value.replace("\r", " ").replace("\n", " ")
        return if (clean.contains(",") || clean.contains("\"")) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else {
            clean
        }
    }
}
