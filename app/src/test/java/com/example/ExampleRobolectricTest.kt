package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("MushCraft", appName)
  }

  @Test
  fun `diagnosis json roundtrip preserves 3-tier AI engine, confidence, and escalation flag`() {
    val sample = com.example.model.DiagnosisResult(
      stageDetected = "Stage 3: Active Fruiting",
      readinessOrHealthScore = 62,
      statusBadge = "Urgent Quarantine Alert",
      meterOcrReading = com.example.model.MeterOcrReading(27.5, 91.0),
      diagnosisAndYieldImpact = "Suspected bacterial blotch.",
      waterSprayRule = "Mist walls only.",
      co2VentilationInstruction = "Run exhaust 20 mins.",
      estimatedHoursToHarvest = 18,
      recommendedDailyMistingCount = 2,
      autoScheduledMilestones = emptyList(),
      climateOptimizer = com.example.model.ClimateOptimizer("Optimal", "Too Wet", "24C / 85%", "Increase exhaust"),
      pestAndDiseaseShield = com.example.model.PestAndDiseaseShield("Bacterial Blotch", "Critical", true, listOf("Isolate bag")),
      profitAndHarvestAdvisor = com.example.model.ProfitAndHarvestAdvisor("Harvest Within 12 Hours", 8.5, 1530.0, "Dry suspect caps"),
      next24hChecklist = listOf("Isolate rack B"),
      aiEngineUsed = "Deep Specialist AI Verified",
      confidenceLevel = "High",
      isSpecialistEscalated = true
    )
    val parsed = com.example.model.DiagnosisResult.fromJsonString(sample.toJsonString())
    assertEquals("Deep Specialist AI Verified", parsed.aiEngineUsed)
    assertEquals("High", parsed.confidenceLevel)
    org.junit.Assert.assertTrue(parsed.isSpecialistEscalated)
  }
}
