package com.example.data

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.example.model.UserRole
import com.example.model.WbDistrict
import com.example.util.SubscriptionPlan
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = Firebase.auth
    val currentUser = auth.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

enum class CloudRecordKind {
    BATCH_CHECK,
    LEDGER,
    FLUSH_BATCH,
    MILESTONE,
    MARKET_LISTING,
    MARKET_ORDER
}

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
    @com.google.firebase.firestore.DocumentId val id: String = "",
    val userId: String = "",
    val mobileNumber: String = "",
    val fullName: String = "",
    val workspaceMode: String = UserRole.FARMER.name,
    val districtKey: String = WbDistrict.HOWRAH.name,
    val pinCode: String = WbDistrict.HOWRAH.defaultPin,
    val passwordHash: String = "",
    val passwordSalt: String = "",
    val biometricOptIn: Boolean = false,
    val subscriptionPlan: String = SubscriptionPlan.FREE.name,
    val proExpiryDateMillis: Long = 0L,
    val farmLat: Double? = null,
    val farmLng: Double? = null,
    val farmLocationLabel: String = "",
    val lastBackupEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudSyncRecord(
    @com.google.firebase.firestore.DocumentId val id: String = "",
    val userId: String = "",
    val mobileNumber: String = "",
    val recordKind: String = CloudRecordKind.BATCH_CHECK.name,
    val localId: Long = 0L,
    val title: String = "",
    val varietyKey: String = "",
    val statusLabel: String = "",
    val numericPrimary: Double = 0.0,
    val numericSecondary: Double = 0.0,
    val timestampEpochMs: Long = 0L,
    val details: Map<String, Any> = emptyMap(),
    val checklistDone: List<Long> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CloudRestoreResult(
    val profile: CloudUserProfile?,
    val batchChecks: List<BatchCheckEntity>,
    val ledgerBatches: List<BatchLedgerEntity>,
    val flushBatches: List<FlushBatchEntity>,
    val milestones: List<MilestoneAlertEntity>,
    val marketListings: List<MarketListingEntity>,
    val marketOrders: List<MarketOrderEntity>,
    val syncedAtMillis: Long
)

class CloudBackupRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Google Sign-In required before accessing Cloud Backup.")
        }
        return uid
    }

    fun observeUserProfile(): Flow<CloudUserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        CloudUserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun syncAllToCloud(
        profile: LocalUserAccount?,
        prefs: FarmPrefSnapshot,
        batchChecks: List<BatchCheckEntity>,
        ledgerBatches: List<BatchLedgerEntity>,
        flushBatches: List<FlushBatchEntity>,
        milestones: List<MilestoneAlertEntity>,
        marketListings: List<MarketListingEntity>,
        marketOrders: List<MarketOrderEntity>
    ): Result<Long> {
        var activePath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val backupMillis = System.currentTimeMillis()
            val userDocRef = db.collection("users").document(uid)
            activePath = userDocRef.path

            val safeName = (profile?.fullName ?: auth.currentUser?.displayName ?: "MushCraft Grower")
                .trim()
                .ifBlank { "MushCraft Grower" }
                .take(80)
            val mobile = (profile?.mobileNumber ?: "").take(16)
            val workspace = prefs.activeRole.name
            val districtKey = (profile?.stateKey?.takeIf { it.isNotBlank() }
                ?: prefs.selectedStateKey.takeIf { it.isNotBlank() }
                ?: WbDistrict.HOWRAH.name).take(40)
            val pinCode = (profile?.pinCode ?: WbDistrict.HOWRAH.defaultPin).take(10)
            val passwordHash = (profile?.passwordHash ?: "").take(128)
            val passwordSalt = (profile?.passwordSalt ?: "").take(64)
            val biometricOptIn = profile?.biometricEnabled ?: false
            val plan = prefs.subscriptionPlan.name
            val proExpiry = prefs.proExpiryDateMillis.coerceAtLeast(0L)
            val farmLat = prefs.farmLat?.takeIf { it in -90.0..90.0 }
            val farmLng = prefs.farmLng?.takeIf { it in -180.0..180.0 }
            val farmLabel = prefs.farmLocationLabel.take(160)

            val existingUserSnap = userDocRef.get().await()
            val mutableProfileFields = mutableMapOf<String, Any?>(
                "mobileNumber" to mobile,
                "fullName" to safeName,
                "workspaceMode" to workspace,
                "districtKey" to districtKey,
                "pinCode" to pinCode,
                "passwordHash" to passwordHash,
                "passwordSalt" to passwordSalt,
                "biometricOptIn" to biometricOptIn,
                "subscriptionPlan" to plan,
                "proExpiryDateMillis" to proExpiry,
                "farmLat" to farmLat,
                "farmLng" to farmLng,
                "farmLocationLabel" to farmLabel,
                "lastBackupEpochMs" to backupMillis,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val cleanUpdateMap = mutableProfileFields.filterValues { it != null }.mapValues { it.value!! }

            if (!existingUserSnap.exists()) {
                val createMap = cleanUpdateMap.toMutableMap().apply {
                    put("userId", uid)
                    put("createdAt", FieldValue.serverTimestamp())
                }
                userDocRef.set(createMap).await()
            } else {
                userDocRef.update(cleanUpdateMap).await()
            }

            // Build all CloudSyncRecord payloads
            val recordsCollection = userDocRef.collection("farm_records")
            activePath = recordsCollection.path
            val existingRecordIds = recordsCollection.get().await().documents.map { it.id }.toSet()

            val payloads = buildRecordPayloads(
                uid = uid,
                mobile = mobile,
                batchChecks = batchChecks,
                ledgerBatches = ledgerBatches,
                flushBatches = flushBatches,
                milestones = milestones,
                marketListings = marketListings,
                marketOrders = marketOrders
            )

            payloads.chunked(350).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (docId, mutableFields) ->
                    val docRef = recordsCollection.document(docId)
                    if (docId !in existingRecordIds) {
                        val createPayload = mutableFields.toMutableMap().apply {
                            put("userId", uid)
                            put("createdAt", FieldValue.serverTimestamp())
                            put("updatedAt", FieldValue.serverTimestamp())
                        }
                        batch.set(docRef, createPayload)
                    } else {
                        val updatePayload = mutableFields.toMutableMap().apply {
                            put("updatedAt", FieldValue.serverTimestamp())
                        }
                        batch.update(docRef, updatePayload)
                    }
                }
                batch.commit().await()
            }

            Result.success(backupMillis)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, activePath)
            Result.failure(e)
        }
    }

    suspend fun restoreFromCloud(): Result<CloudRestoreResult> {
        var activePath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userDocRef = db.collection("users").document(uid)
            activePath = userDocRef.path
            val userSnap = userDocRef.get().await()
            val profile = userSnap.toObject(
                CloudUserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )

            val recordsRef = userDocRef.collection("farm_records")
            activePath = recordsRef.path
            val recordSnaps = recordsRef.get().await()
            val records = recordSnaps.toObjects(
                CloudSyncRecord::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )

            val checks = mutableListOf<BatchCheckEntity>()
            val ledgers = mutableListOf<BatchLedgerEntity>()
            val flushes = mutableListOf<FlushBatchEntity>()
            val milestones = mutableListOf<MilestoneAlertEntity>()
            val listings = mutableListOf<MarketListingEntity>()
            val orders = mutableListOf<MarketOrderEntity>()

            records.forEach { rec ->
                val kind = CloudRecordKind.entries.firstOrNull { it.name == rec.recordKind }
                when (kind) {
                    CloudRecordKind.BATCH_CHECK -> checks.add(rec.toBatchCheckEntity())
                    CloudRecordKind.LEDGER -> ledgers.add(rec.toBatchLedgerEntity())
                    CloudRecordKind.FLUSH_BATCH -> flushes.add(rec.toFlushBatchEntity())
                    CloudRecordKind.MILESTONE -> milestones.add(rec.toMilestoneEntity())
                    CloudRecordKind.MARKET_LISTING -> listings.add(rec.toMarketListingEntity())
                    CloudRecordKind.MARKET_ORDER -> orders.add(rec.toMarketOrderEntity())
                    null -> Unit
                }
            }

            Result.success(
                CloudRestoreResult(
                    profile = profile,
                    batchChecks = checks,
                    ledgerBatches = ledgers,
                    flushBatches = flushes,
                    milestones = milestones,
                    marketListings = listings,
                    marketOrders = orders,
                    syncedAtMillis = profile?.lastBackupEpochMs?.takeIf { it > 0L }
                        ?: System.currentTimeMillis()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, activePath)
            Result.failure(e)
        }
    }

    private fun buildRecordPayloads(
        uid: String,
        mobile: String,
        batchChecks: List<BatchCheckEntity>,
        ledgerBatches: List<BatchLedgerEntity>,
        flushBatches: List<FlushBatchEntity>,
        milestones: List<MilestoneAlertEntity>,
        marketListings: List<MarketListingEntity>,
        marketOrders: List<MarketOrderEntity>
    ): List<Pair<String, Map<String, Any>>> {
        val list = mutableListOf<Pair<String, Map<String, Any>>>()

        batchChecks.forEach { c ->
            val details = buildMap<String, Any> {
                put("checkType", c.checkType.take(40))
                put("substrateKey", c.substrateKey.take(40))
                c.tempCelsius?.let { put("tempCelsius", it) }
                c.humidityPercent?.let { put("humidityPercent", it) }
                put("stageDetected", c.stageDetected.take(80))
                put("issueDetected", c.issueDetected.take(80))
                put("assessmentSummary", c.assessmentSummary.take(400))
                put("quarantineRequired", c.quarantineRequired)
            }
            val checkedLongs = c.checkedIndicesCsv
                .split(",")
                .mapNotNull { it.trim().toLongOrNull() }
                .take(20)
            list.add(
                "BATCH_CHECK_${c.id}" to mapOf(
                    "mobileNumber" to mobile,
                    "recordKind" to CloudRecordKind.BATCH_CHECK.name,
                    "localId" to c.id,
                    "title" to c.batchName.ifBlank { "Scan #${c.id}" }.take(160),
                    "varietyKey" to c.varietyKey.take(40),
                    "statusLabel" to c.statusBadge.take(80),
                    "numericPrimary" to c.healthScore.toDouble(),
                    "numericSecondary" to c.estimatedRevenueInr,
                    "timestampEpochMs" to c.timestampMillis.coerceAtLeast(0L),
                    "details" to details,
                    "checklistDone" to checkedLongs
                )
            )
        }

        ledgerBatches.forEach { l ->
            val details = mapOf<String, Any>(
                "bagCount" to l.bagCount.toLong(),
                "dryWeightKg" to l.dryWeightKg,
                "spawnCostInr" to l.spawnCostInr,
                "substrateCostInr" to l.substrateCostInr,
                "salePricePerKgInr" to l.salePricePerKgInr
            )
            list.add(
                "LEDGER_${l.id}" to mapOf(
                    "mobileNumber" to mobile,
                    "recordKind" to CloudRecordKind.LEDGER.name,
                    "localId" to l.id,
                    "title" to l.batchName.ifBlank { "Ledger #${l.id}" }.take(160),
                    "varietyKey" to l.varietyKey.take(40),
                    "statusLabel" to "BE ${"%.0f".format(l.biologicalEfficiencyPct)}%",
                    "numericPrimary" to l.harvestedWeightKg,
                    "numericSecondary" to l.netProfitInr,
                    "timestampEpochMs" to l.createdAtMillis.coerceAtLeast(0L),
                    "details" to details,
                    "checklistDone" to emptyList<Long>()
                )
            )
        }

        flushBatches.forEach { f ->
            val details = buildMap<String, Any> {
                put("batchCode", f.batchCode.take(40))
                put("currentFlushNumber", f.currentFlushNumber.toLong())
                put("flush1WeightKg", f.flush1WeightKg)
                put("flush2WeightKg", f.flush2WeightKg)
                put("flush3WeightKg", f.flush3WeightKg)
                f.lastHarvestMillis?.let { put("lastHarvestMillis", it) }
            }
            list.add(
                "FLUSH_BATCH_${f.id}" to mapOf(
                    "mobileNumber" to mobile,
                    "recordKind" to CloudRecordKind.FLUSH_BATCH.name,
                    "localId" to f.id,
                    "title" to f.batchName.ifBlank { f.batchCode }.take(160),
                    "varietyKey" to f.varietyKey.take(40),
                    "statusLabel" to f.statusNote.ifBlank { "Flush ${f.currentFlushNumber}" }.take(80),
                    "numericPrimary" to f.totalHarvestKg,
                    "numericSecondary" to f.currentFlushNumber.toDouble(),
                    "timestampEpochMs" to f.spawnDateMillis.coerceAtLeast(0L),
                    "details" to details,
                    "checklistDone" to emptyList<Long>()
                )
            )
        }

        milestones.forEach { m ->
            val details = mapOf<String, Any>(
                "instruction" to m.instruction.take(300),
                "recurringDaily" to m.isRecurringDaily,
                "dailyTimeLabel" to m.dailyTimeLabel.take(40),
                "completedFlag" to m.isCompleted,
                "sourceBatchName" to m.sourceBatchName.take(80)
            )
            list.add(
                "MILESTONE_${m.id}" to mapOf(
                    "mobileNumber" to mobile,
                    "recordKind" to CloudRecordKind.MILESTONE.name,
                    "localId" to m.id,
                    "title" to m.title.ifBlank { "Milestone #${m.id}" }.take(160),
                    "varietyKey" to "",
                    "statusLabel" to if (m.isCompleted) "Completed" else "Pending",
                    "numericPrimary" to if (m.isCompleted) 1.0 else 0.0,
                    "numericSecondary" to 0.0,
                    "timestampEpochMs" to m.dueAtMillis.coerceAtLeast(0L),
                    "details" to details,
                    "checklistDone" to emptyList<Long>()
                )
            )
        }

        marketListings.forEach { ml ->
            val details = mapOf<String, Any>(
                "batchCode" to ml.batchCode.take(40),
                "healthScore" to ml.healthScore.toLong(),
                "qualityGrade" to ml.qualityGrade.take(40),
                "districtKey" to ml.districtKey.take(40),
                "pinCode" to ml.pinCode.take(10),
                "packTypeKey" to ml.packTypeKey.take(40),
                "farmerPlanKey" to ml.farmerPlanKey.take(30),
                "acceptedBySeller" to ml.isAcceptedBySeller,
                "sellerNotes" to ml.sellerNotes.take(160),
                "stateKey" to ml.stateKey.take(40),
                "isReportedSuspicious" to ml.isReportedSuspicious
            )
            list.add(
                "MARKET_LISTING_${ml.id}" to mapOf(
                    "mobileNumber" to mobile,
                    "recordKind" to CloudRecordKind.MARKET_LISTING.name,
                    "localId" to ml.id,
                    "title" to ml.batchName.ifBlank { ml.batchCode }.take(160),
                    "varietyKey" to ml.varietyKey.take(40),
                    "statusLabel" to if (ml.isAcceptedBySeller) "Accepted" else "Active",
                    "numericPrimary" to ml.weightKg,
                    "numericSecondary" to ml.pricePerKgInr,
                    "timestampEpochMs" to ml.createdAtMillis.coerceAtLeast(0L),
                    "details" to details,
                    "checklistDone" to emptyList<Long>()
                )
            )
        }

        marketOrders.forEach { mo ->
            val details = mapOf<String, Any>(
                "orderCode" to mo.orderCode.take(40),
                "buyerName" to mo.buyerName.take(80),
                "buyerPhone" to mo.buyerPhone.take(20),
                "deliveryPinCode" to mo.deliveryPinCode.take(10),
                "deliveryDistrict" to mo.deliveryDistrict.take(40),
                "itemsSummary" to mo.itemsSummary.take(240),
                "paymentMethodKey" to mo.paymentMethodKey.take(30),
                "batchCode" to mo.batchCode.take(40),
                "harvestDateLabel" to mo.harvestDateLabel.take(40),
                "aiHealthScore" to mo.aiHealthScore.toLong(),
                "freshPerishable" to mo.includesFreshPerishable,
                "deliveryOtp" to mo.deliveryOtp.take(6),
                "isOtpVerified" to mo.isOtpVerified
            )
            list.add(
                "MARKET_ORDER_${mo.id}" to mapOf(
                    "mobileNumber" to mobile,
                    "recordKind" to CloudRecordKind.MARKET_ORDER.name,
                    "localId" to mo.id,
                    "title" to mo.orderCode.ifBlank { "Order #${mo.id}" }.take(160),
                    "varietyKey" to "",
                    "statusLabel" to mo.statusKey.take(80),
                    "numericPrimary" to mo.totalAmountInr,
                    "numericSecondary" to mo.aiHealthScore.toDouble(),
                    "timestampEpochMs" to mo.createdAtMillis.coerceAtLeast(0L),
                    "details" to details,
                    "checklistDone" to emptyList<Long>()
                )
            )
        }

        return list
    }

    private fun CloudSyncRecord.toBatchCheckEntity(): BatchCheckEntity {
        val d = details
        val temp = (d["tempCelsius"] as? Number)?.toDouble()
        val hum = (d["humidityPercent"] as? Number)?.toDouble()
        return BatchCheckEntity(
            id = localId,
            timestampMillis = timestampEpochMs,
            checkType = d["checkType"] as? String ?: "ROOM_CROP_CHECK",
            batchName = title,
            varietyKey = varietyKey.ifBlank { "OYSTER" },
            substrateKey = d["substrateKey"] as? String ?: "",
            tempCelsius = temp,
            humidityPercent = hum,
            healthScore = numericPrimary.toInt().coerceIn(0, 100),
            statusBadge = statusLabel.ifBlank { "Optimal" },
            stageDetected = d["stageDetected"] as? String ?: "Active Fruiting",
            issueDetected = d["issueDetected"] as? String ?: "None",
            assessmentSummary = d["assessmentSummary"] as? String ?: "",
            estimatedYieldKg = 0.0,
            estimatedRevenueInr = numericSecondary,
            quarantineRequired = d["quarantineRequired"] as? Boolean ?: false,
            thumbnailPath = null,
            fullResultJson = "{}",
            checkedIndicesCsv = checklistDone.joinToString(",")
        )
    }

    private fun CloudSyncRecord.toBatchLedgerEntity(): BatchLedgerEntity {
        val d = details
        return BatchLedgerEntity(
            id = localId,
            createdAtMillis = timestampEpochMs,
            batchName = title,
            varietyKey = varietyKey.ifBlank { "OYSTER" },
            bagCount = (d["bagCount"] as? Number)?.toInt() ?: 50,
            dryWeightKg = (d["dryWeightKg"] as? Number)?.toDouble() ?: 10.0,
            spawnCostInr = (d["spawnCostInr"] as? Number)?.toDouble() ?: 0.0,
            substrateCostInr = (d["substrateCostInr"] as? Number)?.toDouble() ?: 0.0,
            harvestedWeightKg = numericPrimary,
            salePricePerKgInr = (d["salePricePerKgInr"] as? Number)?.toDouble() ?: 180.0
        )
    }

    private fun CloudSyncRecord.toFlushBatchEntity(): FlushBatchEntity {
        val d = details
        return FlushBatchEntity(
            id = localId,
            batchCode = d["batchCode"] as? String ?: "MC-F1",
            batchName = title,
            varietyKey = varietyKey.ifBlank { "OYSTER" },
            spawnDateMillis = timestampEpochMs,
            currentFlushNumber = (d["currentFlushNumber"] as? Number)?.toInt() ?: 1,
            flush1WeightKg = (d["flush1WeightKg"] as? Number)?.toDouble() ?: 0.0,
            flush2WeightKg = (d["flush2WeightKg"] as? Number)?.toDouble() ?: 0.0,
            flush3WeightKg = (d["flush3WeightKg"] as? Number)?.toDouble() ?: 0.0,
            lastHarvestMillis = (d["lastHarvestMillis"] as? Number)?.toLong(),
            statusNote = statusLabel
        )
    }

    private fun CloudSyncRecord.toMilestoneEntity(): MilestoneAlertEntity {
        val d = details
        return MilestoneAlertEntity(
            id = localId,
            title = title,
            instruction = d["instruction"] as? String ?: "",
            dueAtMillis = timestampEpochMs,
            isRecurringDaily = d["recurringDaily"] as? Boolean ?: false,
            dailyTimeLabel = d["dailyTimeLabel"] as? String ?: "",
            isCompleted = d["completedFlag"] as? Boolean ?: false,
            sourceBatchName = d["sourceBatchName"] as? String ?: ""
        )
    }

    private fun CloudSyncRecord.toMarketListingEntity(): MarketListingEntity {
        val d = details
        return MarketListingEntity(
            id = localId,
            createdAtMillis = timestampEpochMs,
            batchCode = d["batchCode"] as? String ?: "MC-BATCH-01",
            batchName = title,
            varietyKey = varietyKey.ifBlank { "OYSTER" },
            weightKg = numericPrimary,
            pricePerKgInr = numericSecondary,
            healthScore = (d["healthScore"] as? Number)?.toInt() ?: 90,
            qualityGrade = d["qualityGrade"] as? String ?: "Grade A",
            districtKey = d["districtKey"] as? String ?: WbDistrict.HOWRAH.name,
            pinCode = d["pinCode"] as? String ?: "711101",
            packTypeKey = d["packTypeKey"] as? String ?: "FRESH_PUNNET",
            farmerPlanKey = d["farmerPlanKey"] as? String ?: "FREE",
            isAcceptedBySeller = d["acceptedBySeller"] as? Boolean ?: false,
            sellerNotes = d["sellerNotes"] as? String ?: "",
            stateKey = d["stateKey"] as? String ?: "WEST_BENGAL",
            isReportedSuspicious = d["isReportedSuspicious"] as? Boolean ?: false
        )
    }

    private fun CloudSyncRecord.toMarketOrderEntity(): MarketOrderEntity {
        val d = details
        return MarketOrderEntity(
            id = localId,
            createdAtMillis = timestampEpochMs,
            orderCode = d["orderCode"] as? String ?: title,
            buyerName = d["buyerName"] as? String ?: "Buyer",
            buyerPhone = d["buyerPhone"] as? String ?: "",
            deliveryPinCode = d["deliveryPinCode"] as? String ?: "711101",
            deliveryDistrict = d["deliveryDistrict"] as? String ?: "Howrah",
            itemsSummary = d["itemsSummary"] as? String ?: "",
            totalAmountInr = numericPrimary,
            paymentMethodKey = d["paymentMethodKey"] as? String ?: "COD",
            statusKey = statusLabel.ifBlank { "PENDING" },
            batchCode = d["batchCode"] as? String ?: "MC-BATCH-01",
            harvestDateLabel = d["harvestDateLabel"] as? String ?: "Harvested Today",
            aiHealthScore = (d["aiHealthScore"] as? Number)?.toInt() ?: 90,
            includesFreshPerishable = d["freshPerishable"] as? Boolean ?: true,
            deliveryOtp = d["deliveryOtp"] as? String ?: "4821",
            isOtpVerified = d["isOtpVerified"] as? Boolean ?: false
        )
    }
}
