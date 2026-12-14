package com.example.util

import com.example.data.BatchCheckEntity
import com.example.data.BatchLedgerEntity
import com.example.data.FarmPrefSnapshot
import com.example.data.FlushBatchEntity
import com.example.data.LocalUserAccount
import com.example.data.MarketListingEntity
import com.example.data.MarketOrderEntity
import com.example.data.MilestoneAlertEntity
import com.example.i18n.AppLanguage
import com.example.model.UserRole
import org.json.JSONArray
import org.json.JSONObject

data class FullBackupSnapshot(
    val exportedAtMillis: Long,
    val profile: LocalUserAccount?,
    val prefs: FarmPrefSnapshot,
    val batchChecks: List<BatchCheckEntity>,
    val ledgerBatches: List<BatchLedgerEntity>,
    val flushBatches: List<FlushBatchEntity>,
    val milestones: List<MilestoneAlertEntity>,
    val marketListings: List<MarketListingEntity>,
    val marketOrders: List<MarketOrderEntity>
)

object BackupJsonSerializer {
    private const val FORMAT_VERSION = 1

    fun serializeToJson(snapshot: FullBackupSnapshot): String {
        val root = JSONObject()
        root.put("app", "MushCraft")
        root.put("formatVersion", FORMAT_VERSION)
        root.put("exportedAtMillis", snapshot.exportedAtMillis)

        snapshot.profile?.let { root.put("profile", it.toJson()) }

        val prefsObj = JSONObject().apply {
            put("language", snapshot.prefs.language.name)
            put("activeRole", snapshot.prefs.activeRole.name)
            put("subscriptionPlan", snapshot.prefs.subscriptionPlan.name)
            put("demoProEnabled", snapshot.prefs.demoProEnabled)
            put("proExpiryDateMillis", snapshot.prefs.proExpiryDateMillis)
            put("farmLocationLabel", snapshot.prefs.farmLocationLabel)
            put("selectedStateKey", snapshot.prefs.selectedStateKey)
            if (snapshot.prefs.farmLat != null) put("farmLat", snapshot.prefs.farmLat)
            if (snapshot.prefs.farmLng != null) put("farmLng", snapshot.prefs.farmLng)
        }
        root.put("prefs", prefsObj)

        root.put("batchChecks", JSONArray().apply {
            snapshot.batchChecks.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("timestampMillis", c.timestampMillis)
                    put("checkType", c.checkType)
                    put("batchName", c.batchName)
                    put("varietyKey", c.varietyKey)
                    put("substrateKey", c.substrateKey)
                    if (c.tempCelsius != null) put("tempCelsius", c.tempCelsius)
                    if (c.humidityPercent != null) put("humidityPercent", c.humidityPercent)
                    put("healthScore", c.healthScore)
                    put("statusBadge", c.statusBadge)
                    put("stageDetected", c.stageDetected)
                    put("issueDetected", c.issueDetected)
                    put("assessmentSummary", c.assessmentSummary)
                    put("estimatedYieldKg", c.estimatedYieldKg)
                    put("estimatedRevenueInr", c.estimatedRevenueInr)
                    put("quarantineRequired", c.quarantineRequired)
                    put("fullResultJson", c.fullResultJson)
                    put("checkedIndicesCsv", c.checkedIndicesCsv)
                })
            }
        })

        root.put("ledgerBatches", JSONArray().apply {
            snapshot.ledgerBatches.forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id)
                    put("createdAtMillis", l.createdAtMillis)
                    put("batchName", l.batchName)
                    put("varietyKey", l.varietyKey)
                    put("bagCount", l.bagCount)
                    put("dryWeightKg", l.dryWeightKg)
                    put("spawnCostInr", l.spawnCostInr)
                    put("substrateCostInr", l.substrateCostInr)
                    put("harvestedWeightKg", l.harvestedWeightKg)
                    put("salePricePerKgInr", l.salePricePerKgInr)
                })
            }
        })

        root.put("flushBatches", JSONArray().apply {
            snapshot.flushBatches.forEach { f ->
                put(JSONObject().apply {
                    put("id", f.id)
                    put("batchCode", f.batchCode)
                    put("batchName", f.batchName)
                    put("varietyKey", f.varietyKey)
                    put("spawnDateMillis", f.spawnDateMillis)
                    put("currentFlushNumber", f.currentFlushNumber)
                    put("flush1WeightKg", f.flush1WeightKg)
                    put("flush2WeightKg", f.flush2WeightKg)
                    put("flush3WeightKg", f.flush3WeightKg)
                    if (f.lastHarvestMillis != null) put("lastHarvestMillis", f.lastHarvestMillis)
                    put("statusNote", f.statusNote)
                })
            }
        })

        root.put("milestones", JSONArray().apply {
            snapshot.milestones.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("title", m.title)
                    put("instruction", m.instruction)
                    put("dueAtMillis", m.dueAtMillis)
                    put("isRecurringDaily", m.isRecurringDaily)
                    put("dailyTimeLabel", m.dailyTimeLabel)
                    put("isCompleted", m.isCompleted)
                    put("sourceBatchName", m.sourceBatchName)
                })
            }
        })

        root.put("marketListings", JSONArray().apply {
            snapshot.marketListings.forEach { ml ->
                put(JSONObject().apply {
                    put("id", ml.id)
                    put("createdAtMillis", ml.createdAtMillis)
                    put("batchCode", ml.batchCode)
                    put("batchName", ml.batchName)
                    put("varietyKey", ml.varietyKey)
                    put("weightKg", ml.weightKg)
                    put("pricePerKgInr", ml.pricePerKgInr)
                    put("healthScore", ml.healthScore)
                    put("qualityGrade", ml.qualityGrade)
                    put("districtKey", ml.districtKey)
                    put("pinCode", ml.pinCode)
                    put("packTypeKey", ml.packTypeKey)
                    put("farmerPlanKey", ml.farmerPlanKey)
                    put("isAcceptedBySeller", ml.isAcceptedBySeller)
                    put("sellerNotes", ml.sellerNotes)
                    put("stateKey", ml.stateKey)
                    put("isReportedSuspicious", ml.isReportedSuspicious)
                    put("isPhotoVerified", ml.isPhotoVerified)
                    put("isVideoVerified", ml.isVideoVerified)
                })
            }
        })

        root.put("marketOrders", JSONArray().apply {
            snapshot.marketOrders.forEach { mo ->
                put(JSONObject().apply {
                    put("id", mo.id)
                    put("createdAtMillis", mo.createdAtMillis)
                    put("orderCode", mo.orderCode)
                    put("buyerName", mo.buyerName)
                    put("buyerPhone", mo.buyerPhone)
                    put("deliveryPinCode", mo.deliveryPinCode)
                    put("deliveryDistrict", mo.deliveryDistrict)
                    put("itemsSummary", mo.itemsSummary)
                    put("totalAmountInr", mo.totalAmountInr)
                    put("paymentMethodKey", mo.paymentMethodKey)
                    put("statusKey", mo.statusKey)
                    put("batchCode", mo.batchCode)
                    put("harvestDateLabel", mo.harvestDateLabel)
                    put("aiHealthScore", mo.aiHealthScore)
                    put("includesFreshPerishable", mo.includesFreshPerishable)
                    put("deliveryOtp", mo.deliveryOtp)
                    put("isOtpVerified", mo.isOtpVerified)
                    put("isVideoVerified", mo.isVideoVerified)
                })
            }
        })

        return root.toString(2)
    }

    fun deserializeFromJson(rawJson: String): FullBackupSnapshot {
        val root = JSONObject(rawJson)
        val profile = root.optJSONObject("profile")?.let { LocalUserAccount.fromJson(it) }

        val prefsObj = root.optJSONObject("prefs") ?: JSONObject()
        val lang = AppLanguage.entries.firstOrNull { it.name == prefsObj.optString("language") }
            ?: AppLanguage.ENGLISH
        val role = UserRole.entries.firstOrNull { it.name == prefsObj.optString("activeRole") }
            ?: profile?.role
            ?: UserRole.FARMER
        val plan = SubscriptionPlan.fromName(prefsObj.optString("subscriptionPlan"))
        val prefs = FarmPrefSnapshot(
            language = lang,
            activeRole = role,
            subscriptionPlan = plan,
            demoProEnabled = prefsObj.optBoolean("demoProEnabled", false),
            proExpiryDateMillis = prefsObj.optLong("proExpiryDateMillis", 0L),
            farmLat = if (prefsObj.has("farmLat")) prefsObj.optDouble("farmLat") else null,
            farmLng = if (prefsObj.has("farmLng")) prefsObj.optDouble("farmLng") else null,
            farmLocationLabel = prefsObj.optString("farmLocationLabel", ""),
            selectedStateKey = prefsObj.optString("selectedStateKey", profile?.stateKey ?: "WEST_BENGAL")
        )

        val checksArr = root.optJSONArray("batchChecks") ?: JSONArray()
        val checks = (0 until checksArr.length()).mapNotNull { i ->
            val o = checksArr.optJSONObject(i) ?: return@mapNotNull null
            BatchCheckEntity(
                id = o.optLong("id", 0L),
                timestampMillis = o.optLong("timestampMillis", System.currentTimeMillis()),
                checkType = o.optString("checkType", "ROOM_CROP_CHECK"),
                batchName = o.optString("batchName", "Restored Batch"),
                varietyKey = o.optString("varietyKey", "OYSTER"),
                substrateKey = o.optString("substrateKey", ""),
                tempCelsius = if (o.has("tempCelsius")) o.optDouble("tempCelsius") else null,
                humidityPercent = if (o.has("humidityPercent")) o.optDouble("humidityPercent") else null,
                healthScore = o.optInt("healthScore", 75),
                statusBadge = o.optString("statusBadge", "Optimal"),
                stageDetected = o.optString("stageDetected", "Active Fruiting"),
                issueDetected = o.optString("issueDetected", "None"),
                assessmentSummary = o.optString("assessmentSummary", ""),
                estimatedYieldKg = o.optDouble("estimatedYieldKg", 0.0),
                estimatedRevenueInr = o.optDouble("estimatedRevenueInr", 0.0),
                quarantineRequired = o.optBoolean("quarantineRequired", false),
                thumbnailPath = null,
                fullResultJson = o.optString("fullResultJson", "{}"),
                checkedIndicesCsv = o.optString("checkedIndicesCsv", "")
            )
        }

        val ledgerArr = root.optJSONArray("ledgerBatches") ?: JSONArray()
        val ledgers = (0 until ledgerArr.length()).mapNotNull { i ->
            val o = ledgerArr.optJSONObject(i) ?: return@mapNotNull null
            BatchLedgerEntity(
                id = o.optLong("id", 0L),
                createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                batchName = o.optString("batchName", "Batch"),
                varietyKey = o.optString("varietyKey", "OYSTER"),
                bagCount = o.optInt("bagCount", 50),
                dryWeightKg = o.optDouble("dryWeightKg", 10.0),
                spawnCostInr = o.optDouble("spawnCostInr", 0.0),
                substrateCostInr = o.optDouble("substrateCostInr", 0.0),
                harvestedWeightKg = o.optDouble("harvestedWeightKg", 0.0),
                salePricePerKgInr = o.optDouble("salePricePerKgInr", 180.0)
            )
        }

        val flushArr = root.optJSONArray("flushBatches") ?: JSONArray()
        val flushes = (0 until flushArr.length()).mapNotNull { i ->
            val o = flushArr.optJSONObject(i) ?: return@mapNotNull null
            FlushBatchEntity(
                id = o.optLong("id", 0L),
                batchCode = o.optString("batchCode", "MC-F1"),
                batchName = o.optString("batchName", "Batch"),
                varietyKey = o.optString("varietyKey", "OYSTER"),
                spawnDateMillis = o.optLong("spawnDateMillis", System.currentTimeMillis()),
                currentFlushNumber = o.optInt("currentFlushNumber", 1),
                flush1WeightKg = o.optDouble("flush1WeightKg", 0.0),
                flush2WeightKg = o.optDouble("flush2WeightKg", 0.0),
                flush3WeightKg = o.optDouble("flush3WeightKg", 0.0),
                lastHarvestMillis = if (o.has("lastHarvestMillis")) o.optLong("lastHarvestMillis") else null,
                statusNote = o.optString("statusNote", "")
            )
        }

        val milArr = root.optJSONArray("milestones") ?: JSONArray()
        val milestones = (0 until milArr.length()).mapNotNull { i ->
            val o = milArr.optJSONObject(i) ?: return@mapNotNull null
            MilestoneAlertEntity(
                id = o.optLong("id", 0L),
                title = o.optString("title", "Shed Alert"),
                instruction = o.optString("instruction", ""),
                dueAtMillis = o.optLong("dueAtMillis", System.currentTimeMillis()),
                isRecurringDaily = o.optBoolean("isRecurringDaily", false),
                dailyTimeLabel = o.optString("dailyTimeLabel", ""),
                isCompleted = o.optBoolean("isCompleted", false),
                sourceBatchName = o.optString("sourceBatchName", "")
            )
        }

        val listArr = root.optJSONArray("marketListings") ?: JSONArray()
        val listings = (0 until listArr.length()).mapNotNull { i ->
            val o = listArr.optJSONObject(i) ?: return@mapNotNull null
            MarketListingEntity(
                id = o.optLong("id", 0L),
                createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                batchCode = o.optString("batchCode", "MC-BATCH-01"),
                batchName = o.optString("batchName", "Harvest"),
                varietyKey = o.optString("varietyKey", "OYSTER"),
                weightKg = o.optDouble("weightKg", 10.0),
                pricePerKgInr = o.optDouble("pricePerKgInr", 180.0),
                healthScore = o.optInt("healthScore", 90),
                qualityGrade = o.optString("qualityGrade", "Grade A"),
                districtKey = o.optString("districtKey", "HOWRAH"),
                pinCode = o.optString("pinCode", "711101"),
                packTypeKey = o.optString("packTypeKey", "FRESH_PUNNET"),
                farmerPlanKey = o.optString("farmerPlanKey", "FREE"),
                isAcceptedBySeller = o.optBoolean("isAcceptedBySeller", false),
                sellerNotes = o.optString("sellerNotes", ""),
                stateKey = o.optString("stateKey", "WEST_BENGAL"),
                isReportedSuspicious = o.optBoolean("isReportedSuspicious", false),
                isPhotoVerified = o.optBoolean("isPhotoVerified", false),
                isVideoVerified = o.optBoolean("isVideoVerified", false)
            )
        }

        val ordArr = root.optJSONArray("marketOrders") ?: JSONArray()
        val orders = (0 until ordArr.length()).mapNotNull { i ->
            val o = ordArr.optJSONObject(i) ?: return@mapNotNull null
            MarketOrderEntity(
                id = o.optLong("id", 0L),
                createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                orderCode = o.optString("orderCode", "MC-ORD-100"),
                buyerName = o.optString("buyerName", "Buyer"),
                buyerPhone = o.optString("buyerPhone", ""),
                deliveryPinCode = o.optString("deliveryPinCode", "711101"),
                deliveryDistrict = o.optString("deliveryDistrict", "Howrah"),
                itemsSummary = o.optString("itemsSummary", ""),
                totalAmountInr = o.optDouble("totalAmountInr", 0.0),
                paymentMethodKey = o.optString("paymentMethodKey", "COD"),
                statusKey = o.optString("statusKey", "PENDING"),
                batchCode = o.optString("batchCode", "MC-BATCH-01"),
                harvestDateLabel = o.optString("harvestDateLabel", "Harvested Today"),
                aiHealthScore = o.optInt("aiHealthScore", 90),
                includesFreshPerishable = o.optBoolean("includesFreshPerishable", true),
                deliveryOtp = o.optString("deliveryOtp", "4821"),
                isOtpVerified = o.optBoolean("isOtpVerified", false),
                isVideoVerified = o.optBoolean("isVideoVerified", false)
            )
        }

        return FullBackupSnapshot(
            exportedAtMillis = root.optLong("exportedAtMillis", System.currentTimeMillis()),
            profile = profile,
            prefs = prefs,
            batchChecks = checks,
            ledgerBatches = ledgers,
            flushBatches = flushes,
            milestones = milestones,
            marketListings = listings,
            marketOrders = orders
        )
    }
}
