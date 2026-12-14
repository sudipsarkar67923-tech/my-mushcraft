package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "batch_checks")
data class BatchCheckEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMillis: Long = System.currentTimeMillis(),
    val checkType: String,
    val batchName: String,
    val varietyKey: String,
    val substrateKey: String,
    val tempCelsius: Double?,
    val humidityPercent: Double?,
    val healthScore: Int,
    val statusBadge: String,
    val stageDetected: String,
    val issueDetected: String,
    val assessmentSummary: String,
    val estimatedYieldKg: Double = 0.0,
    val estimatedRevenueInr: Double = 0.0,
    val quarantineRequired: Boolean = false,
    val thumbnailPath: String?,
    val fullResultJson: String,
    val checkedIndicesCsv: String = ""
)
