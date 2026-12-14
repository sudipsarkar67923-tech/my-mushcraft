package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BatchCheckDao {
    @Query("SELECT * FROM batch_checks ORDER BY timestampMillis DESC")
    fun observeAllChecks(): Flow<List<BatchCheckEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCheck(entity: BatchCheckEntity): Long

    @Query("UPDATE batch_checks SET checkedIndicesCsv = :checkedIndicesCsv WHERE id = :id")
    suspend fun updateChecklist(id: Long, checkedIndicesCsv: String)

    @Query("DELETE FROM batch_checks WHERE id = :id")
    suspend fun deleteById(id: Long)
}
