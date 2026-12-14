package com.example.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "batch_ledger")
data class BatchLedgerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val batchName: String,
    val varietyKey: String,
    val bagCount: Int,
    val dryWeightKg: Double,
    val spawnCostInr: Double,
    val substrateCostInr: Double,
    val harvestedWeightKg: Double,
    val salePricePerKgInr: Double
) {
    val grossRevenueInr: Double
        get() = harvestedWeightKg * salePricePerKgInr

    val netProfitInr: Double
        get() = grossRevenueInr - spawnCostInr - substrateCostInr

    val biologicalEfficiencyPct: Double
        get() = if (dryWeightKg > 0.0) (harvestedWeightKg / dryWeightKg) * 100.0 else 0.0
}

@Dao
interface BatchLedgerDao {
    @Query("SELECT * FROM batch_ledger ORDER BY createdAtMillis DESC")
    fun observeAllBatches(): Flow<List<BatchLedgerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBatch(batch: BatchLedgerEntity): Long

    @Query("DELETE FROM batch_ledger WHERE id = :id")
    suspend fun deleteBatch(id: Long)
}
