package com.example.data

import kotlinx.coroutines.flow.Flow

class BatchHistoryRepository(
    private val checkDao: BatchCheckDao,
    private val ledgerDao: BatchLedgerDao,
    private val queueDao: QueuedAnalysisDao,
    private val flushDao: FlushBatchDao,
    private val milestoneDao: MilestoneAlertDao,
    private val listingDao: MarketListingDao,
    private val skuDao: RetailSkuDao,
    private val orderDao: MarketOrderDao,
    private val newsDao: KrishiNewsDao,
    private val networkMemberDao: NetworkMemberDao,
    private val videoNoteDao: VideoNoteDao
) {
    val allChecks: Flow<List<BatchCheckEntity>> = checkDao.observeAllChecks()
    val allLedgerBatches: Flow<List<BatchLedgerEntity>> = ledgerDao.observeAllBatches()
    val queuedItems: Flow<List<QueuedAnalysisEntity>> = queueDao.observeQueue()
    val allFlushBatches: Flow<List<FlushBatchEntity>> = flushDao.observeAllFlushBatches()
    val allMilestones: Flow<List<MilestoneAlertEntity>> = milestoneDao.observeAllMilestones()
    val allListings: Flow<List<MarketListingEntity>> = listingDao.observeAllListings()
    val allRetailSkus: Flow<List<RetailSkuEntity>> = skuDao.observeAllSkus()
    val allOrders: Flow<List<MarketOrderEntity>> = orderDao.observeAllOrders()
    val allNews: Flow<List<KrishiNewsEntity>> = newsDao.observeAllNews()
    val allNetworkMembers: Flow<List<NetworkMemberEntity>> = networkMemberDao.observeAllMembers()
    val allVideoNotes: Flow<List<VideoNoteEntity>> = videoNoteDao.observeAllVideoNotes()

    suspend fun saveCheck(entity: BatchCheckEntity): Long = checkDao.insertCheck(entity)

    suspend fun updateChecklistState(id: Long, checkedIndices: Set<Int>) {
        val csv = checkedIndices.sorted().joinToString(",")
        checkDao.updateChecklist(id, csv)
    }

    suspend fun deleteCheck(id: Long) = checkDao.deleteById(id)

    suspend fun upsertLedgerBatch(batch: BatchLedgerEntity): Long = ledgerDao.upsertBatch(batch)

    suspend fun deleteLedgerBatch(id: Long) = ledgerDao.deleteBatch(id)

    suspend fun enqueueOffline(item: QueuedAnalysisEntity): Long = queueDao.enqueue(item)

    suspend fun getAllQueuedSnapshot(): List<QueuedAnalysisEntity> = queueDao.getAllQueuedSnapshot()

    suspend fun removeQueued(id: Long) = queueDao.remove(id)

    // Flush Cycle Tracker
    suspend fun upsertFlushBatch(batch: FlushBatchEntity): Long = flushDao.upsert(batch)

    suspend fun deleteFlushBatch(id: Long) = flushDao.deleteById(id)

    // Milestones & Alerts
    suspend fun upsertMilestone(item: MilestoneAlertEntity): Long = milestoneDao.upsert(item)

    suspend fun setMilestoneCompleted(id: Long, completed: Boolean) =
        milestoneDao.setCompleted(id, completed)

    suspend fun markMilestoneNotified(id: Long, timestamp: Long) =
        milestoneDao.markNotified(id, timestamp)

    suspend fun deleteMilestone(id: Long) = milestoneDao.deleteById(id)

    // Market Listings & Seller Inventory & Orders
    suspend fun upsertMarketListing(listing: MarketListingEntity): Long = listingDao.upsert(listing)

    suspend fun updateListingAccepted(id: Long, accepted: Boolean, notes: String) =
        listingDao.updateAccepted(id, accepted, notes)

    suspend fun flagListingSuspicious(id: Long, reported: Boolean) =
        listingDao.setReportedSuspicious(id, reported)

    suspend fun deleteMarketListing(id: Long) = listingDao.deleteById(id)

    suspend fun upsertRetailSku(sku: RetailSkuEntity): Long = skuDao.upsert(sku)

    suspend fun updateSkuInventory(id: Long, priceInr: Double, inStock: Boolean, stockUnits: Int) =
        skuDao.updateInventory(id, priceInr, inStock, stockUnits)

    suspend fun deleteRetailSku(id: Long) = skuDao.deleteById(id)

    suspend fun upsertOrder(order: MarketOrderEntity): Long = orderDao.upsert(order)

    suspend fun updateOrderStatus(id: Long, statusKey: String) =
        orderDao.updateStatus(id, statusKey)

    suspend fun markOrderOtpVerifiedAndDelivered(id: Long) =
        orderDao.markOtpVerifiedAndDelivered(id)

    suspend fun getExpiredVideoOrders(nowMillis: Long): List<MarketOrderEntity> =
        orderDao.getExpiredVideoOrders(nowMillis)

    suspend fun clearOrderVideoPath(id: Long) =
        orderDao.clearVideoPath(id)

    // Krishi News
    suspend fun replaceLiveNews(newItems: List<KrishiNewsEntity>) {
        newsDao.clearOldUnbookmarkedLiveNews()
        newsDao.insertAll(newItems)
    }

    suspend fun setNewsBookmarked(id: Long, bookmarked: Boolean) =
        newsDao.setBookmarked(id, bookmarked)

    // Network Directory & Video Notes
    suspend fun setNetworkMemberConnected(id: Long, connected: Boolean) =
        networkMemberDao.setConnected(id, connected)

    suspend fun setNetworkMemberSuspicious(id: Long, reported: Boolean) =
        networkMemberDao.setReportedSuspicious(id, reported)

    suspend fun upsertVideoNote(note: VideoNoteEntity): Long =
        videoNoteDao.upsert(note)

    suspend fun deleteVideoNote(id: Long) =
        videoNoteDao.deleteById(id)
}
