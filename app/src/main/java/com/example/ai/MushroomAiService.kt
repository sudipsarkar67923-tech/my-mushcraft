package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.i18n.AppLanguage
import com.example.model.CropStage
import com.example.model.CropSymptom
import com.example.model.DiagnosisResult
import com.example.model.IndianState
import com.example.model.MeterScanResult
import com.example.model.MoistureTest
import com.example.model.MushroomVariety
import com.example.model.NewsCategory
import com.example.model.PasteurizationMethod
import com.example.model.SubstrateType
import com.example.util.SecurityGuard
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "MushroomAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class LiveNewsCandidate(
    val title: String,
    val category: NewsCategory,
    val summary: String,
    val dateLabel: String,
    val sourceName: String,
    val sourceUrl: String
)

data class GroundingWebSource(
    val title: String,
    val uri: String
)

data class LiveKrishiNewsResult(
    val items: List<LiveNewsCandidate>,
    val webSources: List<GroundingWebSource>,
    val searchEntryPointHtml: String?
)

class MushroomAiService {

    private val agronomySystemInstruction = content {
        text(
            """
            You are an elite commercial mushroom agronomist and farm profit advisor helping growers across India (Oyster/Dhingri, Milky Calocybe indica, Paddy Straw Volvariella, Button Agaricus bisporus, and Shiitake Lentinula edodes), aligned with ICAR-DMR Solan standards.
            Analyze the user's photo (substrate mix, crop bag, fruiting body, or digital thermo-hygrometer display) alongside their real-time shed inputs.
            Exact 5 Growth Stage Classification Rules:
            - "Substrate Prep": Before or during pasteurization/spawning; check mixing uniformity, moisture sheen, and zero formalin/chemical clumping if chemically treated.
            - "Stage 1: Spawn Run": Mycelium colonizing bag — keep dark/warm, NO misting.
            - "Stage 2: Pinhead Initiation": Tiny pins emerging — open fresh air vents, mist walls/floor ONLY, NEVER spray water directly on bags/pins.
            - "Stage 3: Active Fruiting": Caps expanding — maintain target °C and % RH, indirect misting only, wait 12–24 hrs.
            - "Stage 4: Ready to Harvest": Cap margins still slightly curled inward — harvest immediately before spore drop.
            - "Stage 5: Over-Mature / Spores Dropping": Harvest urgently for drying/processing.
            - "Contamination/Pest": Visible green mold, cobweb mold, blotch, or pest damage.
            Rules:
            - Prioritize zero-chemical, food-safe organic solutions for crop care (yellow sticky traps, neem oil fogging on walls, hydrated lime, salt spot-treatment, strict hygiene).
            - If Trichoderma (green mold) or Cobweb mold is detected, set quarantine_required to true and make step 1 turning off fans before carefully bagging and removing the infected unit.
            - Never declare wild or uncultivated mushrooms safe to eat.
            - Estimate realistic harvest yield (kg), revenue (INR), estimated_hours_to_harvest (0 if Ready/Over-Mature), recommended_daily_misting_count (0 during Spawn Run, 2-3 during Pinning/Fruiting), and 2-3 auto_scheduled_milestones.
            - Keep all enum fields strictly in the exact English enum values specified in the JSON schema.
            """.trimIndent()
        )
    }

    private val diagnosisSchema = Schema.obj(
        properties = mapOf(
            "stage_detected" to Schema.enumeration(
                values = listOf(
                    "Substrate Prep",
                    "Stage 1: Spawn Run",
                    "Stage 2: Pinhead Initiation",
                    "Stage 3: Active Fruiting",
                    "Stage 4: Ready to Harvest",
                    "Stage 5: Over-Mature / Spores Dropping",
                    "Contamination/Pest"
                )
            ),
            "readiness_or_health_score" to Schema.integer(
                description = "Overall readiness or health score from 0 to 100"
            ),
            "status_badge" to Schema.enumeration(
                values = listOf(
                    "Optimal / Peak Profit",
                    "Minor Adjustment Needed",
                    "Urgent Quarantine Alert"
                )
            ),
            "meter_ocr_reading" to Schema.obj(
                properties = mapOf(
                    "detected_temp_c" to Schema.double(
                        description = "Temp °C read from digital meter if visible, else null",
                        nullable = true
                    ),
                    "detected_humidity_pct" to Schema.double(
                        description = "Humidity % read from digital meter if visible, else null",
                        nullable = true
                    )
                ),
                optionalProperties = listOf("detected_temp_c", "detected_humidity_pct")
            ),
            "diagnosis_and_yield_impact" to Schema.string(
                description = "2-3 concise sentences on substrate readiness, mycelium vigor, or fruiting quality and how it affects total yield."
            ),
            "water_spray_rule" to Schema.string(
                description = "Bold explicit water spraying rule for this stage (e.g., DO NOT spray directly on bags/pins — mist room walls & gunny sacks only)."
            ),
            "co2_ventilation_instruction" to Schema.string(
                description = "Fresh air exchange / CO2 ventilation instruction for this exact stage."
            ),
            "estimated_hours_to_harvest" to Schema.integer(
                description = "Estimated hours until harvest (0 if ready now or over-mature, e.g., 12, 24, 48, 72, 168)"
            ),
            "recommended_daily_misting_count" to Schema.integer(
                description = "Recommended daily misting frequency (0 during Spawn Run, 2 or 3 during Pinning/Fruiting)"
            ),
            "auto_scheduled_milestones" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Short milestone title"),
                        "due_in_hours" to Schema.integer(description = "Hours from now when reminder should trigger"),
                        "instruction" to Schema.string(description = "Actionable shed instruction")
                    )
                ),
                description = "2 to 3 automated schedule milestones for the farmer"
            ),
            "climate_optimizer" to Schema.obj(
                properties = mapOf(
                    "temp_status" to Schema.enumeration(values = listOf("Too Cold", "Optimal", "Too Hot")),
                    "humidity_status" to Schema.enumeration(values = listOf("Too Dry", "Optimal", "Too Wet")),
                    "ideal_target" to Schema.string(description = "Target °C and % RH for this exact variety and stage"),
                    "immediate_action" to Schema.string(description = "Specific shed action (e.g., mist gunny bags, run exhaust 15 mins, open vents).")
                )
            ),
            "pest_and_disease_shield" to Schema.obj(
                properties = mapOf(
                    "issue_detected" to Schema.enumeration(
                        values = listOf(
                            "None",
                            "Green Mold (Trichoderma)",
                            "Cobweb Mold",
                            "Bacterial Blotch",
                            "Sciarid/Phorid Flies",
                            "Mites",
                            "High CO2 Stress"
                        )
                    ),
                    "severity" to Schema.enumeration(values = listOf("None", "Early", "Critical")),
                    "quarantine_required" to Schema.boolean(),
                    "organic_treatment_steps" to Schema.array(
                        items = Schema.string(),
                        description = "Zero-chemical food-safe organic treatment steps"
                    )
                )
            ),
            "profit_and_harvest_advisor" to Schema.obj(
                properties = mapOf(
                    "harvest_timing" to Schema.enumeration(
                        values = listOf("Wait", "Harvest Within 12 Hours", "Harvest Immediately", "Not Applicable")
                    ),
                    "estimated_yield_kg" to Schema.double(
                        description = "Estimated total fresh mushroom yield in kg"
                    ),
                    "estimated_revenue_inr" to Schema.double(
                        description = "Estimated revenue in Indian Rupees (INR)"
                    ),
                    "profit_tip" to Schema.string(
                        description = "One actionable tip to increase Biological Efficiency or reduce spoilage."
                    )
                )
            ),
            "next_24h_checklist" to Schema.array(
                items = Schema.string(),
                description = "3 concise actionable tasks for the next 24 hours"
            ),
            "confidence_level" to Schema.enumeration(
                values = listOf("Low", "Medium", "High"),
                description = "Diagnostic confidence based on photo clarity and visible symptoms"
            )
        ),
        optionalProperties = listOf("confidence_level")
    )

    private val meterSchema = Schema.obj(
        properties = mapOf(
            "temperature_celsius" to Schema.double(
                description = "Temperature reading in °C read from the digital display, null if unreadable",
                nullable = true
            ),
            "humidity_percent" to Schema.double(
                description = "Relative humidity % reading from the digital display, null if unreadable",
                nullable = true
            ),
            "meter_note" to Schema.string(
                description = "Short confirmation note describing the reading or why it was unclear"
            )
        ),
        optionalProperties = listOf("temperature_celsius", "humidity_percent")
    )

    private fun diagnosisConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = diagnosisSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun meterConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = meterSchema
        maxOutputTokens = 1024
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun groundedNewsConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val tier1LiteModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = diagnosisConfig(ThinkingLevel.MINIMAL),
            systemInstruction = agronomySystemInstruction
        )
    }

    private val tier2StandardModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash",
            generationConfig = diagnosisConfig(ThinkingLevel.LOW),
            systemInstruction = agronomySystemInstruction
        )
    }

    private val tier3SpecialistModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL, // gemini-4-hydrogen
            generationConfig = diagnosisConfig(ThinkingLevel.LOW),
            systemInstruction = agronomySystemInstruction
        )
    }

    private val meterTier1Model: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = meterConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryGroundedNewsModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = groundedNewsConfig(ThinkingLevel.LOW),
            tools = listOf(Tool.googleSearch())
        )
    }

    private val fallbackGroundedNewsModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = groundedNewsConfig(ThinkingLevel.MINIMAL),
            tools = listOf(Tool.googleSearch())
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun runWithTierRouter(
        targetTier: Int, // 1 = lite, 2 = standard, 3 = specialist
        prompt: com.google.firebase.ai.type.Content
    ): DiagnosisResult {
        val initialModel = when (targetTier) {
            3 -> tier3SpecialistModel
            2 -> tier2StandardModel
            else -> tier1LiteModel
        }
        val engineLabelInitial = when (targetTier) {
            3 -> "Deep Specialist AI Verified (Tier 3)"
            2 -> "Standard Crop Health AI (Tier 2)"
            else -> "Fast Agronomist AI (Tier 1)"
        }

        var rawJson = ""
        var usedEngine = engineLabelInitial
        var escalated = targetTier == 3

        try {
            rawJson = withTimeout(PRIMARY_TIMEOUT_MS) { generateText(initialModel, prompt) }
        } catch (e: Exception) {
            if (isTransientAiFailure(e) || targetTier == 3) {
                Log.w(TAG, "Tier $targetTier failed/quota exceeded; falling back to Tier 2 / Tier 1", e)
                try {
                    rawJson = withTimeout(PRIMARY_TIMEOUT_MS) { generateText(tier2StandardModel, prompt) }
                    usedEngine = "Standard Crop Health AI (Tier 2)"
                } catch (e2: Exception) {
                    rawJson = withTimeout(FALLBACK_TIMEOUT_MS) { generateText(tier1LiteModel, prompt) }
                    usedEngine = "Fast Agronomist AI (Tier 1)"
                }
            } else {
                throw e
            }
        }

        if (rawJson.isBlank()) {
            error("Model returned an empty diagnosis response.")
        }

        var result = DiagnosisResult.fromJsonString(rawJson)

        // Automatic Specialist Second Opinion Escalation if Confidence is Low or Severity is Critical
        val isLowConfidence = result.confidenceLevel.equals("Low", ignoreCase = true)
        val isCriticalOrLowConfidence = isLowConfidence ||
            result.pestAndDiseaseShield.severity.equals("Critical", ignoreCase = true) ||
            result.readinessOrHealthScore < 45 ||
            result.pestAndDiseaseShield.quarantineRequired

        if (targetTier < 3 && isCriticalOrLowConfidence) {
            Log.i(TAG, "Critical severity / low confidence detected; triggering automatic Tier 3 specialist escalation.")
            try {
                val specialistJson = withTimeout(PRIMARY_TIMEOUT_MS) { generateText(tier3SpecialistModel, prompt) }
                if (specialistJson.isNotBlank()) {
                    val specialistResult = DiagnosisResult.fromJsonString(specialistJson)
                    result = specialistResult.copy(
                        aiEngineUsed = "Deep Specialist AI Verified (Tier 3 - Second Opinion)",
                        confidenceLevel = specialistResult.confidenceLevel.ifBlank { "High" },
                        isSpecialistEscalated = true
                    )
                    usedEngine = "Deep Specialist AI Verified (Tier 3)"
                    escalated = true
                }
            } catch (e: Exception) {
                Log.w(TAG, "Tier 3 specialist escalation hit quota/error; gracefully keeping Tier 2/1 result", e)
            }
        }

        if (!result.aiEngineUsed.contains("Specialist")) {
            result = result.copy(
                aiEngineUsed = usedEngine,
                confidenceLevel = result.confidenceLevel.ifBlank {
                    if (isCriticalOrLowConfidence) "Medium" else "High"
                },
                isSpecialistEscalated = escalated
            )
        }
        return result
    }

    private suspend fun generateText(model: GenerativeModel, prompt: com.google.firebase.ai.type.Content): String {
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
            }
        }
        return buffer.toString()
    }


    suspend fun analyzeSubstrate(
        bitmap: Bitmap,
        batchName: String,
        variety: MushroomVariety,
        substrateType: SubstrateType,
        pasteurizationMethod: PasteurizationMethod,
        moistureTest: MoistureTest,
        pasteurizationDay: Int,
        bagCount: Int,
        dryWeightKg: Double,
        marketPriceInr: Double,
        language: AppLanguage,
        stateContext: IndianState = IndianState.WEST_BENGAL
    ): DiagnosisResult {
        val outputLangInstruction = when (language) {
            AppLanguage.BENGALI -> "Write all descriptive text values (diagnosis_and_yield_impact, water_spray_rule, co2_ventilation_instruction, auto_scheduled_milestones[].title, auto_scheduled_milestones[].instruction, climate_optimizer.ideal_target, climate_optimizer.immediate_action, pest_and_disease_shield.organic_treatment_steps, profit_and_harvest_advisor.profit_tip, next_24h_checklist) in clear, natural Bengali (বাংলা) suitable for Indian mushroom farmers. Keep all enum keys in exact English."
            AppLanguage.HINDI -> "Write all descriptive text values (diagnosis_and_yield_impact, water_spray_rule, co2_ventilation_instruction, auto_scheduled_milestones[].title, auto_scheduled_milestones[].instruction, climate_optimizer.ideal_target, climate_optimizer.immediate_action, pest_and_disease_shield.organic_treatment_steps, profit_and_harvest_advisor.profit_tip, next_24h_checklist) in clear, natural Hindi (हिन्दी) suitable for Indian mushroom farmers. Keep all enum keys in exact English."
            AppLanguage.ENGLISH -> "Write all descriptive text values in clear, practical English suitable for Indian mushroom farmers."
        }

        val chemicalNote = if (pasteurizationMethod == PasteurizationMethod.CHEMICAL_COLD_DIP) {
            val waterL = dryWeightKg * 10.0
            val formalinMl = dryWeightKg * 12.5
            val carbG = dryWeightKg * 0.75
            "Chemical Cold Dip Dosage Used (ICAR-DMR Standard): ${waterL.toInt()} L water, $formalinMl ml Formalin (37-40%), $carbG g Carbendazim 50% WP. Check whether the drained straw has ideal damp sheen without clumping or chemical pooling before spawning, and remind that chemically treated straw cannot be sold as Certified Organic."
        } else {
            "Organic Pasteurisation Method Used: ${pasteurizationMethod.apiName}."
        }

        val safeBatchName = SecurityGuard.sanitizeTextInput(batchName, maxLength = 120)
            .ifBlank { "Unnamed Batch" }

        val prompt = content {
            image(bitmap)
            text(
                """
                Perform a Substrate Preparation & Yield Profit Forecast.
                - Batch Name: $safeBatchName
                - Variety: ${variety.apiName}
                - Stage: Substrate Prep
                - Substrate: ${substrateType.apiName}
                - Pasteurization Method: ${pasteurizationMethod.apiName}
                - $chemicalNote
                - Moisture Squeeze Test: ${moistureTest.apiName}
                - Pasteurization / Compost Day: Day $pasteurizationDay
                - Bag Count: $bagCount bags
                - Dry Substrate Weight: $dryWeightKg kg
                - Local Market Price: ₹$marketPriceInr / kg
                - Location Context: ${stateContext.displayEn}, India

                Evaluate mixing uniformity, moisture sheen, and contamination risk from the photo. Calculate projected yield (kg) and revenue (INR) based on dry weight and expected Biological Efficiency. If a digital thermo-hygrometer is visible, read its digits into meter_ocr_reading.
                $outputLangInstruction
                """.trimIndent()
            )
        }

        return runWithTierRouter(targetTier = 1, prompt = prompt)
    }

    suspend fun analyzeRoomAndCrop(
        bitmap: Bitmap,
        batchName: String,
        variety: MushroomVariety,
        stage: CropStage,
        tempCelsius: Double,
        humidityPercent: Double,
        goodAirflow: Boolean,
        symptoms: Set<CropSymptom>,
        bagCount: Int,
        dryWeightKg: Double,
        marketPriceInr: Double,
        language: AppLanguage,
        stateContext: IndianState = IndianState.WEST_BENGAL
    ): DiagnosisResult {
        val outputLangInstruction = when (language) {
            AppLanguage.BENGALI -> "Write all descriptive text values (diagnosis_and_yield_impact, water_spray_rule, co2_ventilation_instruction, auto_scheduled_milestones[].title, auto_scheduled_milestones[].instruction, climate_optimizer.ideal_target, climate_optimizer.immediate_action, pest_and_disease_shield.organic_treatment_steps, profit_and_harvest_advisor.profit_tip, next_24h_checklist) in clear, natural Bengali (বাংলা) suitable for Indian mushroom farmers. Keep all enum keys in exact English."
            AppLanguage.HINDI -> "Write all descriptive text values (diagnosis_and_yield_impact, water_spray_rule, co2_ventilation_instruction, auto_scheduled_milestones[].title, auto_scheduled_milestones[].instruction, climate_optimizer.ideal_target, climate_optimizer.immediate_action, pest_and_disease_shield.organic_treatment_steps, profit_and_harvest_advisor.profit_tip, next_24h_checklist) in clear, natural Hindi (हिन्दी) suitable for Indian mushroom farmers. Keep all enum keys in exact English."
            AppLanguage.ENGLISH -> "Write all descriptive text values in clear, practical English suitable for Indian mushroom farmers."
        }

        val symptomText = if (symptoms.isEmpty()) {
            "None reported"
        } else {
            symptoms.joinToString(", ") { it.apiName }
        }

        require(SecurityGuard.isValidTemperatureCelsius(tempCelsius)) {
            "Temperature must be between 0°C and 60°C."
        }
        require(SecurityGuard.isValidHumidityPercent(humidityPercent)) {
            "Relative Humidity must be between 0% and 100%."
        }
        val safeBatchName = SecurityGuard.sanitizeTextInput(batchName, maxLength = 120)
            .ifBlank { "Unnamed Batch" }

        val prompt = content {
            image(bitmap)
            text(
                """
                Perform a Commercial Grow Room, 5-Stage Growth Classifier, Crop Health & Profit Inspection.
                - Batch Name: $safeBatchName
                - Variety: ${variety.apiName}
                - Reported Stage: ${stage.apiName}
                - Temp: $tempCelsius °C
                - Humidity: $humidityPercent %
                - Ventilation: ${if (goodAirflow) "Good Airflow" else "Low Airflow / Stale Air"}
                - Observed Symptoms: $symptomText
                - Bag Count: $bagCount bags
                - Dry Substrate Weight: $dryWeightKg kg
                - Local Market Price: ₹$marketPriceInr / kg
                - Location Context: ${stateContext.displayEn}, India

                Classify into exact stage ("Stage 1: Spawn Run", "Stage 2: Pinhead Initiation", "Stage 3: Active Fruiting", "Stage 4: Ready to Harvest", "Stage 5: Over-Mature / Spores Dropping", or "Contamination/Pest").
                Provide strict water_spray_rule and co2_ventilation_instruction for that exact stage.
                If the photo shows a digital thermo-hygrometer display, read Temp °C and Humidity % into meter_ocr_reading.
                Provide estimated_hours_to_harvest, recommended_daily_misting_count, and 2-3 auto_scheduled_milestones.
                $outputLangInstruction
                """.trimIndent()
            )
        }

        val targetTier = when {
            symptoms.any { it == CropSymptom.SOUR_SMELL || it == CropSymptom.COMPLEX_UNKNOWN_OUTBREAK } -> 3
            symptoms.isNotEmpty() -> 2
            else -> 1
        }
        return runWithTierRouter(targetTier = targetTier, prompt = prompt)
    }

    suspend fun scanThermoHygrometer(bitmap: Bitmap): MeterScanResult {
        val prompt = content {
            image(bitmap)
            text(
                """
                Read the digital thermo-hygrometer LCD screen in this photo.
                Extract the ambient temperature in degrees Celsius (°C) — if shown in °F, convert to °C — and the relative humidity (% RH).
                If either value cannot be read clearly, return null for that field and explain briefly in meter_note.
                """.trimIndent()
            )
        }

        val jsonText = runWithFallback(
            primary = meterTier1Model,
            fallback = tier2StandardModel
        ) { model ->
            generateText(model, prompt)
        }

        if (jsonText.isBlank()) {
            error("Could not read meter photo.")
        }

        val root = JSONObject(jsonText)
        val temp = if (root.isNull("temperature_celsius")) null else root.optDouble("temperature_celsius")
        val hum = if (root.isNull("humidity_percent")) null else root.optDouble("humidity_percent")
        val note = root.optString("meter_note", "")
        return MeterScanResult(
            temperatureCelsius = temp?.takeIf { !it.isNaN() },
            humidityPercent = hum?.takeIf { !it.isNaN() },
            meterNote = note
        )
    }

    suspend fun fetchLiveKrishiNews(
        language: AppLanguage,
        selectedState: IndianState = IndianState.WEST_BENGAL
    ): LiveKrishiNewsResult {
        val langPrompt = when (language) {
            AppLanguage.BENGALI -> "Write title, summary, and date_label in clear Bengali (বাংলা), while keeping category strictly one of: GOVT_SUBSIDIES, TRAINING_SEMINARS, PRIVATE_MARKET."
            AppLanguage.HINDI -> "Write title, summary, and date_label in clear Hindi (हिन्दी), while keeping category strictly one of: GOVT_SUBSIDIES, TRAINING_SEMINARS, PRIVATE_MARKET."
            AppLanguage.ENGLISH -> "Write title, summary, and date_label in clear English, keeping category strictly one of: GOVT_SUBSIDIES, TRAINING_SEMINARS, PRIVATE_MARKET."
        }

        val prompt = """
            Use Google Search to find the latest verified news, government subsidies/loans, KVK or ICAR-DMR Solan mushroom cultivation training workshops/seminars, and market buy-back initiatives relevant to mushroom farmers across India and specifically in ${selectedState.displayEn} (ICAR-DMR Solan, NHB, MIDH, NABARD, and ${selectedState.displayEn} KVK / State Horticulture).
            Return ONLY valid JSON matching this structure:
            {
              "items": [
                {
                  "title": "Short headline",
                  "category": "GOVT_SUBSIDIES",
                  "summary": "2 concise sentences with practical eligibility or dates.",
                  "date_label": "Month / Upcoming / Ongoing 2026",
                  "source_name": "Publisher or Dept name",
                  "source_url": "https://..."
                }
              ]
            }
            Include 5 to 6 diverse items covering GOVT_SUBSIDIES, TRAINING_SEMINARS, and PRIVATE_MARKET.
            $langPrompt
        """.trimIndent()

        val response = runWithFallback(
            primary = primaryGroundedNewsModel,
            fallback = fallbackGroundedNewsModel
        ) { model ->
            model.generateContent(prompt)
        }

        val rawText = response.text.orEmpty()
        val jsonSlice = extractJsonObjectString(rawText)
        val parsedItems = mutableListOf<LiveNewsCandidate>()

        if (jsonSlice != null) {
            runCatching {
                val root = JSONObject(jsonSlice)
                val arr = root.optJSONArray("items")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val title = obj.optString("title", "").trim()
                        val summary = obj.optString("summary", "").trim()
                        if (title.isBlank() || summary.isBlank()) continue
                        val catRaw = obj.optString("category", "GOVT_SUBSIDIES").uppercase()
                        val category = when {
                            catRaw.contains("TRAINING") || catRaw.contains("SEMINAR") -> NewsCategory.TRAINING_SEMINARS
                            catRaw.contains("PRIVATE") || catRaw.contains("MARKET") -> NewsCategory.PRIVATE_MARKET
                            else -> NewsCategory.GOVT_SUBSIDIES
                        }
                        parsedItems += LiveNewsCandidate(
                            title = title,
                            category = category,
                            summary = summary,
                            dateLabel = obj.optString("date_label", "2026"),
                            sourceName = obj.optString("source_name", "Agri Portal"),
                            sourceUrl = obj.optString("source_url", "https://agricoop.gov.in")
                        )
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "Grounded news JSON parse warning", err)
            }
        }

        val groundingMetadata = response.candidates.firstOrNull()?.groundingMetadata
        val searchHtml = groundingMetadata?.searchEntryPoint?.renderedContent
        val webSources = groundingMetadata?.groundingChunks
            ?.mapNotNull { chunk ->
                val web = chunk.web ?: return@mapNotNull null
                val uri = web.uri?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                GroundingWebSource(
                    title = web.title?.takeIf { it.isNotBlank() } ?: uri,
                    uri = uri
                )
            }
            .orEmpty()

        return LiveKrishiNewsResult(
            items = parsedItems,
            webSources = webSources,
            searchEntryPointHtml = searchHtml
        )
    }

    private fun extractJsonObjectString(text: String): String? {
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        if (start >= 0 && end > start) {
            return text.substring(start, end + 1)
        }
        return null
    }
}
