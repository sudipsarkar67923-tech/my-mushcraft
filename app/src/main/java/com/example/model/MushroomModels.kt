package com.example.model

import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import org.json.JSONArray
import org.json.JSONObject

enum class UserRole {
    FARMER,
    SELLER,
    BUYER
}

enum class BuyerType(val apiName: String) {
    WHOLESALE_HOTEL("Wholesale / Hotel / Restaurant / Shop"),
    HOME_RETAIL("Home Consumer (Retail)");

    companion object {
        fun fromKey(key: String?): BuyerType =
            entries.firstOrNull { it.name.equals(key?.trim(), ignoreCase = true) } ?: HOME_RETAIL
    }
}

enum class MushroomVariety(
    val apiName: String,
    val idealTempMinC: Float,
    val idealTempMaxC: Float,
    val idealHumidityMin: Float,
    val idealHumidityMax: Float,
    val defaultPriceInr: Double
) {
    OYSTER("Oyster (Pleurotus)", 20f, 28f, 80f, 90f, 180.0),
    MILKY("Milky (Calocybe indica)", 28f, 35f, 80f, 90f, 220.0),
    BUTTON("Button (Agaricus bisporus)", 14f, 18f, 85f, 92f, 260.0),
    PADDY_STRAW("Paddy Straw (Volvariella volvacea)", 28f, 36f, 80f, 90f, 240.0),
    SHIITAKE("Shiitake (Lentinula edodes)", 15f, 22f, 80f, 90f, 450.0);

    fun label(s: AppStrings): String = when (this) {
        OYSTER -> s.varietyOyster
        MILKY -> s.varietyMilky
        BUTTON -> s.varietyButton
        PADDY_STRAW -> s.varietyPaddyStraw
        SHIITAKE -> s.varietyShiitake
    }

    companion object {
        fun fromName(name: String): MushroomVariety =
            entries.firstOrNull { it.name == name } ?: OYSTER
    }
}

enum class CropStage(val apiName: String) {
    SPAWN_RUN("Stage 1: Spawn Run"),
    PINHEAD_INITIATION("Stage 2: Pinhead Initiation"),
    ACTIVE_FRUITING("Stage 3: Active Fruiting"),
    READY_TO_HARVEST("Stage 4: Ready to Harvest"),
    OVER_MATURE("Stage 5: Over-Mature / Spores Dropping"),
    CONTAMINATION_PEST("Contamination/Pest");

    fun label(s: AppStrings): String = when (this) {
        SPAWN_RUN -> s.stageSpawnRun
        PINHEAD_INITIATION -> s.stagePinning
        ACTIVE_FRUITING -> s.stageFruiting
        READY_TO_HARVEST -> s.stageReadyHarvest
        OVER_MATURE -> s.stageOverMature
        CONTAMINATION_PEST -> s.stageContamination
    }
}

enum class SubstrateType(val apiName: String) {
    PADDY_STRAW("Paddy Straw"),
    SAWDUST("Sawdust"),
    COMPOST_CASING("Compost / Casing Soil");

    fun label(s: AppStrings): String = when (this) {
        PADDY_STRAW -> s.substratePaddyStraw
        SAWDUST -> s.substrateSawdust
        COMPOST_CASING -> s.substrateCompostCasing
    }

    companion object {
        fun fromName(name: String): SubstrateType =
            entries.firstOrNull { it.name == name } ?: PADDY_STRAW
    }
}

enum class PasteurizationMethod(val apiName: String, val isChemical: Boolean) {
    CHEMICAL_COLD_DIP("Chemical Pasteurisation (Cold Dip — ICAR Standard: Formalin + Carbendazim)", true),
    HOT_WATER_STEAM("Hot Water / Steam Pasteurisation (100% Organic)", false),
    LIME_SOAK("Hydrated Lime Soak (Low-Cost Organic)", false);

    fun label(s: AppStrings): String = when (this) {
        CHEMICAL_COLD_DIP -> s.pastChemicalColdDip
        HOT_WATER_STEAM -> s.pastHotWaterSteam
        LIME_SOAK -> s.pastLimeSoak
    }

    companion object {
        fun fromName(name: String): PasteurizationMethod =
            entries.firstOrNull { it.name == name } ?: HOT_WATER_STEAM
    }
}

enum class MoistureTest(val apiName: String) {
    DRY("Dry"),
    DAMP_NO_DRIPS("Damp - No Drips"),
    DRIPPING_WET("Dripping Wet");

    fun label(s: AppStrings): String = when (this) {
        DRY -> s.moistureDry
        DAMP_NO_DRIPS -> s.moistureDampNoDrips
        DRIPPING_WET -> s.moistureDrippingWet
    }
}

enum class CropSymptom(val apiName: String) {
    YELLOWING_CAPS("Yellow Caps"),
    LONG_STEMS_FUZZY_FEET("Long Stems / Fuzzy Feet"),
    TINY_FLIES_GNATS("Tiny Flies / Gnats"),
    GREEN_WHITE_MOLD("Green Mold Spots"),
    COBWEB_FUZZ("Cobweb Fuzz"),
    SOUR_SMELL("Sour / Ammonia Smell"),
    COMPLEX_UNKNOWN_OUTBREAK("Complex / Unknown Disease / Rare Bacteria or Pest");

    fun label(s: AppStrings): String = when (this) {
        YELLOWING_CAPS -> s.symptomYellowing
        LONG_STEMS_FUZZY_FEET -> s.symptomLongStems
        TINY_FLIES_GNATS -> s.symptomTinyFlies
        GREEN_WHITE_MOLD -> s.symptomMoldSpots
        COBWEB_FUZZ -> s.symptomCobwebFuzz
        SOUR_SMELL -> s.symptomSourSmell
        COMPLEX_UNKNOWN_OUTBREAK -> s.symptomComplexUnknown
    }
}

enum class WestBengalSeason {
    WINTER,
    SUMMER,
    MONSOON
}

enum class CheckType {
    SUBSTRATE_PREP,
    ROOM_CROP_CHECK
}

enum class WbDistrict(
    val displayEn: String,
    val displayBn: String,
    val defaultPin: String,
    val isFastFreshZone: Boolean
) {
    HOWRAH("Howrah", "হাওড়া", "711101", true),
    KOLKATA("Kolkata", "কলকাতা", "700001", true),
    HOOGHLY("Hooghly", "হুগলি", "712101", true),
    NORTH_24_PARGANAS("North 24 Parganas", "উত্তর ২৪ পরগনা", "700124", true),
    SOUTH_24_PARGANAS("South 24 Parganas", "দক্ষিণ ২৪ পরগনা", "700144", true),
    NADIA("Nadia", "নদিয়া", "741101", false),
    PURBA_BARDHAMAN("Purba Bardhaman", "পূর্ব বর্ধমান", "713101", false),
    PASCHIM_MEDINIPUR("Paschim Medinipur", "পশ্চিম মেদিনীপুর", "721101", false),
    SILIGURI("Siliguri / Darjeeling", "শিলিগুড়ি / দার্জিলিং", "734001", false);

    companion object {
        fun isFastFreshPinCode(pin: String): Boolean {
            val clean = pin.trim()
            if (clean.length != 6 || clean.any { !it.isDigit() }) return false
            val prefix3 = clean.take(3)
            return prefix3 in listOf("700", "711", "712", "743")
        }

        fun isValidBengalPin(pin: String): Boolean {
            val clean = pin.trim()
            if (clean.length != 6) return false
            val num = clean.toIntOrNull() ?: return false
            return num in 700001..743999
        }

        fun districtForPin(pin: String): WbDistrict {
            val clean = pin.trim()
            return when {
                clean.startsWith("700") -> KOLKATA
                clean.startsWith("711") -> HOWRAH
                clean.startsWith("712") -> HOOGHLY
                clean.startsWith("743") -> NORTH_24_PARGANAS
                clean.startsWith("741") -> NADIA
                clean.startsWith("713") -> PURBA_BARDHAMAN
                clean.startsWith("721") -> PASCHIM_MEDINIPUR
                clean.startsWith("734") -> SILIGURI
                else -> HOWRAH
            }
        }
    }
}

enum class IndianState(
    val displayEn: String,
    val displayBn: String,
    val displayHi: String,
    val hubCity: String,
    val defaultPin: String,
    val lat: Double,
    val lng: Double
) {
    WEST_BENGAL("West Bengal", "পশ্চিমবঙ্গ", "पश्चिम बंगाल", "Howrah / Kolkata", "711101", 22.5958, 88.2636),
    DELHI_NCR("Delhi NCR", "দিল্লি NCR", "दिल्ली NCR", "New Delhi", "110001", 28.6139, 77.2090),
    MAHARASHTRA("Maharashtra", "মহারাষ্ট্র", "महाराष्ट्र", "Pune / Mumbai", "411001", 18.5204, 73.8567),
    HIMACHAL_PRADESH("Himachal Pradesh", "হিমাচল প্রদেশ", "हिमाचल प्रदेश", "Solan (ICAR-DMR)", "173212", 30.9045, 77.0967),
    ODISHA("Odisha", "ওড়িশা", "ओडिशा", "Bhubaneswar", "751001", 20.2961, 85.8245),
    BIHAR("Bihar", "বিহার", "बिहार", "Patna", "800001", 25.5941, 85.1376),
    UTTAR_PRADESH("Uttar Pradesh", "উত্তরপ্রদেশ", "उत्तर प्रदेश", "Lucknow / Noida", "226001", 26.8467, 80.9462),
    KARNATAKA("Karnataka", "কর্ণাটক", "कर्नाटक", "Bengaluru", "560001", 12.9716, 77.5946),
    TAMIL_NADU("Tamil Nadu", "তামিলনাড়ু", "तमिलनाडु", "Chennai / Coimbatore", "600001", 13.0827, 80.2707),
    TELANGANA_AP("Telangana & AP", "তেলেঙ্গানা ও অন্ধ্র", "तेलंगाना व आंध्र", "Hyderabad", "500001", 17.3850, 78.4867),
    PUNJAB_HARYANA("Punjab & Haryana", "পাঞ্জাব ও হরিয়ানা", "पंजाब व हरियाणा", "Chandigarh / Sonipat", "131001", 28.9931, 77.0151),
    RAJASTHAN("Rajasthan", "রাজস্থান", "राजस्थान", "Jaipur", "302001", 26.9124, 75.7873),
    MADHYA_PRADESH("Madhya Pradesh", "মধ্যপ্রদেশ", "मध्य प्रदेश", "Bhopal / Indore", "462001", 23.2599, 77.4126),
    GUJARAT("Gujarat", "গুজরাট", "गुजरात", "Ahmedabad", "380001", 23.0225, 72.5714),
    ASSAM_NE("Assam & North-East", "আসাম ও উত্তর-পূর্ব", "असम व पूर्वोत्तर", "Guwahati", "781001", 26.1445, 91.7362),
    KERALA("Kerala", "কেরালা", "केरल", "Kochi / Thrissur", "682001", 9.9312, 76.2673),
    JHARKHAND("Jharkhand", "ঝাড়খণ্ড", "झारखंड", "Ranchi", "834001", 23.3441, 85.3096),
    UTTARAKHAND("Uttarakhand", "উত্তরাখণ্ড", "उत्तराखंड", "Dehradun", "248001", 30.3165, 78.0322);

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> displayEn
        AppLanguage.BENGALI -> displayBn
        AppLanguage.HINDI -> displayHi
    }

    companion object {
        fun fromKey(key: String?): IndianState =
            entries.firstOrNull { it.name.equals(key?.trim(), ignoreCase = true) } ?: WEST_BENGAL

        fun stateForPin(pin: String): IndianState {
            val clean = pin.trim()
            if (clean.length < 2) return WEST_BENGAL
            val p2 = clean.take(2).toIntOrNull() ?: return WEST_BENGAL
            return when (p2) {
                11, 20 -> DELHI_NCR
                in 12..16 -> PUNJAB_HARYANA
                17 -> HIMACHAL_PRADESH
                in 21..28 -> UTTAR_PRADESH
                in 30..34 -> RAJASTHAN
                in 36..39 -> GUJARAT
                in 40..44 -> MAHARASHTRA
                in 45..48 -> MADHYA_PRADESH
                in 50..53 -> TELANGANA_AP
                in 56..59 -> KARNATAKA
                in 60..64 -> TAMIL_NADU
                in 67..69 -> KERALA
                in 70..74 -> WEST_BENGAL
                in 75..77 -> ODISHA
                in 78..79 -> ASSAM_NE
                in 80..85 -> BIHAR
                else -> WEST_BENGAL
            }
        }
    }
}

enum class ListingPackType {
    FRESH_PUNNET,
    BULK_WHOLESALE_DRIED
}

enum class RetailSkuCategory {
    ALL,
    SUPPLY_KITS,
    FRESH_PUNNETS,
    BULK_RESTAURANT,
    DRIED_POWDER,
    PICKLES
}

enum class OrderPaymentMethod {
    RAZORPAY_UPI,
    COD,
    WHATSAPP_DIRECT
}

enum class OrderStatus {
    PENDING,
    PACKED,
    DISPATCHED,
    DELIVERED
}

enum class NewsCategory {
    ALL,
    GOVT_SUBSIDIES,
    TRAINING_SEMINARS,
    PRIVATE_MARKET
}

data class MeterOcrReading(
    val detectedTempC: Double? = null,
    val detectedHumidityPct: Double? = null
)

data class ClimateOptimizer(
    val tempStatus: String,
    val humidityStatus: String,
    val idealTarget: String,
    val immediateAction: String
)

data class PestAndDiseaseShield(
    val issueDetected: String,
    val severity: String,
    val quarantineRequired: Boolean,
    val organicTreatmentSteps: List<String>
)

data class ProfitAndHarvestAdvisor(
    val harvestTiming: String,
    val estimatedYieldKg: Double,
    val estimatedRevenueInr: Double,
    val profitTip: String
)

data class AutoMilestoneSpec(
    val title: String,
    val dueInHours: Int,
    val instruction: String
)

data class DiagnosisResult(
    val stageDetected: String,
    val readinessOrHealthScore: Int,
    val statusBadge: String,
    val meterOcrReading: MeterOcrReading,
    val diagnosisAndYieldImpact: String,
    val waterSprayRule: String,
    val co2VentilationInstruction: String,
    val estimatedHoursToHarvest: Int,
    val recommendedDailyMistingCount: Int,
    val autoScheduledMilestones: List<AutoMilestoneSpec>,
    val climateOptimizer: ClimateOptimizer,
    val pestAndDiseaseShield: PestAndDiseaseShield,
    val profitAndHarvestAdvisor: ProfitAndHarvestAdvisor,
    val next24hChecklist: List<String>,
    val aiEngineUsed: String = "Fast Agronomist AI",
    val confidenceLevel: String = "High",
    val isSpecialistEscalated: Boolean = false
) {
    val isReadyOrFruitingForMarket: Boolean
        get() = stageDetected.contains("Ready to Harvest", ignoreCase = true) ||
            stageDetected.contains("Active Fruiting", ignoreCase = true) ||
            stageDetected.contains("Fruiting", ignoreCase = true) ||
            stageDetected.contains("Over-Mature", ignoreCase = true)

    val requiresHarvestDisinfectionChecklist: Boolean
        get() = stageDetected.contains("Ready to Harvest", ignoreCase = true) ||
            stageDetected.contains("Over-Mature", ignoreCase = true)

    fun toJsonString(): String {
        val root = JSONObject()
        root.put("stage_detected", stageDetected)
        root.put("readiness_or_health_score", readinessOrHealthScore)
        root.put("status_badge", statusBadge)
        root.put("water_spray_rule", waterSprayRule)
        root.put("co2_ventilation_instruction", co2VentilationInstruction)
        root.put("estimated_hours_to_harvest", estimatedHoursToHarvest)
        root.put("recommended_daily_misting_count", recommendedDailyMistingCount)

        val milestonesArr = JSONArray()
        autoScheduledMilestones.forEach { m ->
            milestonesArr.put(
                JSONObject().apply {
                    put("title", m.title)
                    put("due_in_hours", m.dueInHours)
                    put("instruction", m.instruction)
                }
            )
        }
        root.put("auto_scheduled_milestones", milestonesArr)

        val ocrObj = JSONObject().apply {
            if (meterOcrReading.detectedTempC != null) {
                put("detected_temp_c", meterOcrReading.detectedTempC)
            } else {
                put("detected_temp_c", JSONObject.NULL)
            }
            if (meterOcrReading.detectedHumidityPct != null) {
                put("detected_humidity_pct", meterOcrReading.detectedHumidityPct)
            } else {
                put("detected_humidity_pct", JSONObject.NULL)
            }
        }
        root.put("meter_ocr_reading", ocrObj)
        root.put("diagnosis_and_yield_impact", diagnosisAndYieldImpact)

        val climateObj = JSONObject().apply {
            put("temp_status", climateOptimizer.tempStatus)
            put("humidity_status", climateOptimizer.humidityStatus)
            put("ideal_target", climateOptimizer.idealTarget)
            put("immediate_action", climateOptimizer.immediateAction)
        }
        root.put("climate_optimizer", climateObj)

        val pestObj = JSONObject().apply {
            put("issue_detected", pestAndDiseaseShield.issueDetected)
            put("severity", pestAndDiseaseShield.severity)
            put("quarantine_required", pestAndDiseaseShield.quarantineRequired)
            put("organic_treatment_steps", JSONArray(pestAndDiseaseShield.organicTreatmentSteps))
        }
        root.put("pest_and_disease_shield", pestObj)

        val profitObj = JSONObject().apply {
            put("harvest_timing", profitAndHarvestAdvisor.harvestTiming)
            put("estimated_yield_kg", profitAndHarvestAdvisor.estimatedYieldKg)
            put("estimated_revenue_inr", profitAndHarvestAdvisor.estimatedRevenueInr)
            put("profit_tip", profitAndHarvestAdvisor.profitTip)
        }
        root.put("profit_and_harvest_advisor", profitObj)
        root.put("next_24h_checklist", JSONArray(next24hChecklist))
        root.put("ai_engine_used", aiEngineUsed)
        root.put("confidence_level", confidenceLevel)
        root.put("is_specialist_escalated", isSpecialistEscalated)
        return root.toString()
    }

    companion object {
        fun fromJsonString(jsonString: String): DiagnosisResult {
            val root = JSONObject(jsonString)

            val ocrObj = root.optJSONObject("meter_ocr_reading") ?: JSONObject()
            val detectedTemp = if (ocrObj.isNull("detected_temp_c")) null else ocrObj.optDouble("detected_temp_c").takeIf { !it.isNaN() }
            val detectedHum = if (ocrObj.isNull("detected_humidity_pct")) null else ocrObj.optDouble("detected_humidity_pct").takeIf { !it.isNaN() }

            val diagnosisText = root.optString(
                "diagnosis_and_yield_impact",
                root.optString("substrate_and_crop_assessment", "")
            )

            val climateObj = root.optJSONObject("climate_optimizer")
                ?: root.optJSONObject("climate_check")
                ?: JSONObject()

            val pestObj = root.optJSONObject("pest_and_disease_shield")
                ?: root.optJSONObject("pest_and_disease_alert")
                ?: JSONObject()

            val stepsArray = pestObj.optJSONArray("organic_treatment_steps")
                ?: pestObj.optJSONArray("organic_control_steps")
                ?: JSONArray()
            val organicSteps = (0 until stepsArray.length()).mapNotNull { idx ->
                stepsArray.optString(idx).takeIf { it.isNotBlank() }
            }

            val profitObj = root.optJSONObject("profit_and_harvest_advisor") ?: JSONObject()

            val checklistArray = root.optJSONArray("next_24h_checklist") ?: JSONArray()
            val checklist = (0 until checklistArray.length()).mapNotNull { idx ->
                checklistArray.optString(idx).takeIf { it.isNotBlank() }
            }

            val milestonesArr = root.optJSONArray("auto_scheduled_milestones") ?: JSONArray()
            val milestones = (0 until milestonesArr.length()).mapNotNull { idx ->
                val obj = milestonesArr.optJSONObject(idx) ?: return@mapNotNull null
                val title = obj.optString("title", "")
                if (title.isBlank()) return@mapNotNull null
                AutoMilestoneSpec(
                    title = title,
                    dueInHours = obj.optInt("due_in_hours", 12).coerceAtLeast(0),
                    instruction = obj.optString("instruction", "")
                )
            }

            val stage = root.optString("stage_detected", "Stage 3: Active Fruiting")
            val issue = pestObj.optString("issue_detected", "None")
            val isMoldQuarantineDefault = issue.contains("Trichoderma", ignoreCase = true) ||
                issue.contains("Cobweb", ignoreCase = true)

            val defaultSprayRule = when {
                stage.contains("Spawn", ignoreCase = true) ->
                    "NO MISTING during Spawn Run — keep bags dark and warm."
                stage.contains("Pin", ignoreCase = true) || stage.contains("Fruiting", ignoreCase = true) ->
                    "DO NOT spray directly on bags/pins — mist room walls & gunny sacks only."
                else ->
                    "Maintain clean indirect wall/floor humidity; avoid pooling water."
            }

            val defaultCo2Rule = climateObj.optString("immediate_action", "Open fresh air vents 15 mins 3x daily.")

            return DiagnosisResult(
                stageDetected = stage,
                readinessOrHealthScore = root.optInt("readiness_or_health_score", 70).coerceIn(0, 100),
                statusBadge = root.optString("status_badge", "Minor Adjustment Needed"),
                meterOcrReading = MeterOcrReading(
                    detectedTempC = detectedTemp,
                    detectedHumidityPct = detectedHum
                ),
                diagnosisAndYieldImpact = diagnosisText,
                waterSprayRule = root.optString("water_spray_rule", "").ifBlank { defaultSprayRule },
                co2VentilationInstruction = root.optString("co2_ventilation_instruction", "").ifBlank { defaultCo2Rule },
                estimatedHoursToHarvest = root.optInt("estimated_hours_to_harvest", 24).coerceAtLeast(0),
                recommendedDailyMistingCount = root.optInt("recommended_daily_misting_count", 2).coerceIn(0, 6),
                autoScheduledMilestones = milestones,
                climateOptimizer = ClimateOptimizer(
                    tempStatus = climateObj.optString("temp_status", "Optimal"),
                    humidityStatus = climateObj.optString("humidity_status", "Optimal"),
                    idealTarget = climateObj.optString("ideal_target", climateObj.optString("target_range", "")),
                    immediateAction = climateObj.optString("immediate_action", climateObj.optString("climate_action", ""))
                ),
                pestAndDiseaseShield = PestAndDiseaseShield(
                    issueDetected = issue,
                    severity = pestObj.optString("severity", if (issue.equals("None", ignoreCase = true)) "None" else "Early"),
                    quarantineRequired = pestObj.optBoolean("quarantine_required", isMoldQuarantineDefault),
                    organicTreatmentSteps = organicSteps
                ),
                profitAndHarvestAdvisor = ProfitAndHarvestAdvisor(
                    harvestTiming = profitObj.optString("harvest_timing", "Not Applicable"),
                    estimatedYieldKg = profitObj.optDouble("estimated_yield_kg", 0.0).takeIf { !it.isNaN() } ?: 0.0,
                    estimatedRevenueInr = profitObj.optDouble("estimated_revenue_inr", 0.0).takeIf { !it.isNaN() } ?: 0.0,
                    profitTip = profitObj.optString("profit_tip", "")
                ),
                next24hChecklist = checklist,
                aiEngineUsed = root.optString("ai_engine_used", "Fast Agronomist AI"),
                confidenceLevel = root.optString("confidence_level", "High"),
                isSpecialistEscalated = root.optBoolean("is_specialist_escalated", false)
            )
        }
    }
}

data class MeterScanResult(
    val temperatureCelsius: Double?,
    val humidityPercent: Double?,
    val meterNote: String
)

data class WeatherShieldReport(
    val currentTempC: Double,
    val currentHumidityPct: Double,
    val forecastMaxTempC: Double,
    val forecastMinTempC: Double,
    val forecastMaxHumidityPct: Double,
    val locationLabel: String,
    val fetchedAtMillis: Long
) {
    val hasHeatRisk: Boolean get() = forecastMaxTempC > 32.0
    val hasColdRisk: Boolean get() = forecastMinTempC < 16.0
    val hasMoldHumidityRisk: Boolean get() = forecastMaxHumidityPct > 88.0
    val hasAnyRisk: Boolean get() = hasHeatRisk || hasColdRisk || hasMoldHumidityRisk
}

data class CartItem(
    val skuId: Long,
    val title: String,
    val category: RetailSkuCategory,
    val priceInr: Double,
    val quantity: Int,
    val farmerBatchId: String,
    val healthScore: Int,
    val isFreshPerishable: Boolean,
    val unitWeightKg: Double = 0.25
) {
    companion object {
        fun estimateUnitWeightKg(packWeightLabel: String, category: RetailSkuCategory): Double {
            val lower = packWeightLabel.lowercase()
            val numMatch = Regex("(\\d+(?:\\.\\d+)?)").find(lower)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
            if (numMatch != null) {
                return when {
                    lower.contains("kg") -> numMatch
                    lower.contains("g") -> (numMatch / 1000.0).coerceAtLeast(0.05)
                    else -> numMatch
                }
            }
            return when (category) {
                RetailSkuCategory.BULK_RESTAURANT -> 2.0
                RetailSkuCategory.SUPPLY_KITS -> 2.0
                else -> 0.25
            }
        }

        fun totalCartWeightKg(items: List<CartItem>): Double =
            items.sumOf { it.unitWeightKg * it.quantity }
    }
}
