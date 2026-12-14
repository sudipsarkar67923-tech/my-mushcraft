package com.example.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "offline_queue")
data class QueuedAnalysisEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val checkType: String,
    val batchName: String,
    val varietyKey: String,
    val substrateKey: String,
    val pasteurizationMethodKey: String,
    val moistureTestKey: String,
    val pasteurizationDay: Int,
    val stageKey: String,
    val tempCelsius: Double?,
    val humidityPercent: Double?,
    val goodAirflow: Boolean,
    val symptomsCsv: String,
    val bagCount: Int,
    val dryWeightKg: Double,
    val marketPriceInr: Double,
    val languageKey: String,
    val photoFilePath: String
)

@Dao
interface QueuedAnalysisDao {
    @Query("SELECT * FROM offline_queue ORDER BY createdAtMillis ASC")
    fun observeQueue(): Flow<List<QueuedAnalysisEntity>>

    @Query("SELECT * FROM offline_queue ORDER BY createdAtMillis ASC")
    suspend fun getAllQueuedSnapshot(): List<QueuedAnalysisEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(item: QueuedAnalysisEntity): Long

    @Query("DELETE FROM offline_queue WHERE id = :id")
    suspend fun remove(id: Long)
}
