package com.example.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "flush_batches")
data class FlushBatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val batchCode: String,
    val batchName: String,
    val varietyKey: String,
    val spawnDateMillis: Long,
    val currentFlushNumber: Int = 1,
    val flush1WeightKg: Double = 0.0,
    val flush2WeightKg: Double = 0.0,
    val flush3WeightKg: Double = 0.0,
    val lastHarvestMillis: Long? = null,
    val statusNote: String = ""
) {
    val totalHarvestKg: Double
        get() = flush1WeightKg + flush2WeightKg + flush3WeightKg
}

@Dao
interface FlushBatchDao {
    @Query("SELECT * FROM flush_batches ORDER BY id DESC")
    fun observeAllFlushBatches(): Flow<List<FlushBatchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(batch: FlushBatchEntity): Long

    @Query("DELETE FROM flush_batches WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Entity(tableName = "milestone_alerts")
data class MilestoneAlertEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val instruction: String,
    val dueAtMillis: Long,
    val isRecurringDaily: Boolean = false,
    val dailyTimeLabel: String = "",
    val isCompleted: Boolean = false,
    val notifiedAtMillis: Long? = null,
    val sourceBatchName: String = ""
)

@Dao
interface MilestoneAlertDao {
    @Query("SELECT * FROM milestone_alerts ORDER BY isCompleted ASC, dueAtMillis ASC")
    fun observeAllMilestones(): Flow<List<MilestoneAlertEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: MilestoneAlertEntity): Long

    @Query("UPDATE milestone_alerts SET isCompleted = :completed WHERE id = :id")
    suspend fun setCompleted(id: Long, completed: Boolean)

    @Query("UPDATE milestone_alerts SET notifiedAtMillis = :notifiedAt WHERE id = :id")
    suspend fun markNotified(id: Long, notifiedAt: Long)

    @Query("DELETE FROM milestone_alerts WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Entity(tableName = "market_listings")
data class MarketListingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val batchCode: String,
    val batchName: String,
    val varietyKey: String,
    val weightKg: Double,
    val pricePerKgInr: Double,
    val healthScore: Int,
    val qualityGrade: String,
    val districtKey: String,
    val pinCode: String,
    val packTypeKey: String,
    val farmerPlanKey: String,
    val isAcceptedBySeller: Boolean = false,
    val sellerNotes: String = "",
    val stateKey: String = "WEST_BENGAL",
    val isReportedSuspicious: Boolean = false,
    val isPhotoVerified: Boolean = false,
    val verifiedPhotoPath: String = "",
    val isVideoVerified: Boolean = false,
    val verifiedVideoPath: String = "",
    val videoExpiresAtMillis: Long = 0L
)

@Dao
interface MarketListingDao {
    @Query("SELECT * FROM market_listings ORDER BY createdAtMillis DESC")
    fun observeAllListings(): Flow<List<MarketListingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(listing: MarketListingEntity): Long

    @Query("UPDATE market_listings SET isAcceptedBySeller = :accepted, sellerNotes = :notes WHERE id = :id")
    suspend fun updateAccepted(id: Long, accepted: Boolean, notes: String)

    @Query("UPDATE market_listings SET isReportedSuspicious = :reported WHERE id = :id")
    suspend fun setReportedSuspicious(id: Long, reported: Boolean)

    @Query("DELETE FROM market_listings WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Entity(tableName = "retail_skus")
data class RetailSkuEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val titleEn: String,
    val titleBn: String,
    val titleHi: String = "",
    val categoryKey: String,
    val varietyKey: String,
    val packWeightLabel: String,
    val priceInr: Double,
    val inStock: Boolean = true,
    val stockUnits: Int = 25,
    val originDistrict: String = "Howrah",
    val originPinCode: String = "711101",
    val stateKey: String = "WEST_BENGAL",
    val farmerBatchCode: String = "MC-BATCH-01",
    val harvestDateLabel: String = "Harvested Today",
    val aiHealthScore: Int = 94,
    val isFreshPerishable: Boolean = true,
    val isPhotoVerified: Boolean = false,
    val isVideoVerified: Boolean = false,
    val verifiedVideoPath: String = "",
    val videoExpiresAtMillis: Long = 0L
)

@Dao
interface RetailSkuDao {
    @Query("SELECT * FROM retail_skus ORDER BY id DESC")
    fun observeAllSkus(): Flow<List<RetailSkuEntity>>

    @Query("SELECT COUNT(*) FROM retail_skus")
    suspend fun countSkus(): Int

    @Query("SELECT COUNT(*) FROM retail_skus WHERE categoryKey = 'SUPPLY_KITS'")
    suspend fun countSupplyKits(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(sku: RetailSkuEntity): Long

    @Query("UPDATE retail_skus SET priceInr = :priceInr, inStock = :inStock, stockUnits = :stockUnits WHERE id = :id")
    suspend fun updateInventory(id: Long, priceInr: Double, inStock: Boolean, stockUnits: Int)

    @Query("DELETE FROM retail_skus WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Entity(tableName = "market_orders")
data class MarketOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val orderCode: String,
    val buyerName: String,
    val buyerPhone: String,
    val deliveryPinCode: String,
    val deliveryDistrict: String,
    val itemsSummary: String,
    val totalAmountInr: Double,
    val paymentMethodKey: String,
    val statusKey: String,
    val batchCode: String,
    val harvestDateLabel: String,
    val aiHealthScore: Int,
    val includesFreshPerishable: Boolean,
    val deliveryOtp: String = "4821",
    val isOtpVerified: Boolean = false,
    val isVideoVerified: Boolean = false,
    val verifiedVideoPath: String = "",
    val videoExpiresAtMillis: Long = 0L
)

@Dao
interface MarketOrderDao {
    @Query("SELECT * FROM market_orders ORDER BY createdAtMillis DESC")
    fun observeAllOrders(): Flow<List<MarketOrderEntity>>

    @Query("SELECT * FROM market_orders WHERE videoExpiresAtMillis > 0 AND videoExpiresAtMillis <= :nowMillis")
    suspend fun getExpiredVideoOrders(nowMillis: Long): List<MarketOrderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(order: MarketOrderEntity): Long

    @Query("UPDATE market_orders SET statusKey = :statusKey WHERE id = :id")
    suspend fun updateStatus(id: Long, statusKey: String)

    @Query("UPDATE market_orders SET statusKey = 'DELIVERED', isOtpVerified = 1, verifiedVideoPath = '' WHERE id = :id")
    suspend fun markOtpVerifiedAndDelivered(id: Long)

    @Query("UPDATE market_orders SET verifiedVideoPath = '', videoExpiresAtMillis = 0 WHERE id = :id")
    suspend fun clearVideoPath(id: Long)
}

@Entity(tableName = "krishi_news")
data class KrishiNewsEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val categoryKey: String,
    val summary: String,
    val dateLabel: String,
    val sourceName: String,
    val sourceUrl: String,
    val stateKey: String = "ALL_INDIA",
    val isBookmarked: Boolean = false,
    val isLiveSearchResult: Boolean = false,
    val fetchedAtMillis: Long = System.currentTimeMillis()
)

@Dao
interface KrishiNewsDao {
    @Query("SELECT * FROM krishi_news ORDER BY isBookmarked DESC, fetchedAtMillis DESC, id DESC")
    fun observeAllNews(): Flow<List<KrishiNewsEntity>>

    @Query("SELECT COUNT(*) FROM krishi_news")
    suspend fun countNews(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<KrishiNewsEntity>)

    @Query("UPDATE krishi_news SET isBookmarked = :bookmarked WHERE id = :id")
    suspend fun setBookmarked(id: Long, bookmarked: Boolean)

    @Query("DELETE FROM krishi_news WHERE isLiveSearchResult = 1 AND isBookmarked = 0")
    suspend fun clearOldUnbookmarkedLiveNews()
}

@Entity(tableName = "network_members")
data class NetworkMemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val displayName: String,
    val shopOrFarmName: String,
    val roleKey: String,
    val cityDistrict: String,
    val stateKey: String,
    val pinCode: String,
    val phoneNumber: String,
    val verifiedByMushCraft: Boolean = true,
    val aiHealthRating: Int = 92,
    val trustScorePct: Int = 96,
    val completedDeliveries: Int = 18,
    val stockOrDemandSummary: String = "",
    val isConnected: Boolean = false,
    val isReportedSuspicious: Boolean = false,
    val isPhotoVerified: Boolean = true,
    val isVideoVerified: Boolean = false,
    val buyerTypeKey: String = "WHOLESALE_HOTEL"
)

@Dao
interface NetworkMemberDao {
    @Query("SELECT * FROM network_members ORDER BY trustScorePct DESC, id ASC")
    fun observeAllMembers(): Flow<List<NetworkMemberEntity>>

    @Query("SELECT COUNT(*) FROM network_members")
    suspend fun countMembers(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(members: List<NetworkMemberEntity>)

    @Query("UPDATE network_members SET isConnected = :connected WHERE id = :id")
    suspend fun setConnected(id: Long, connected: Boolean)

    @Query("UPDATE network_members SET isReportedSuspicious = :reported WHERE id = :id")
    suspend fun setReportedSuspicious(id: Long, reported: Boolean)
}

@Entity(tableName = "video_notes")
data class VideoNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val caption: String,
    val authorName: String,
    val targetMemberName: String = "",
    val videoFilePath: String,
    val durationSec: Int = 15,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val attachedListingCode: String = ""
)

@Dao
interface VideoNoteDao {
    @Query("SELECT * FROM video_notes ORDER BY createdAtMillis DESC")
    fun observeAllVideoNotes(): Flow<List<VideoNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: VideoNoteEntity): Long

    @Query("DELETE FROM video_notes WHERE id = :id")
    suspend fun deleteById(id: Long)
}
