package com.example.util

import com.example.model.WeatherShieldReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

object WeatherService {
    // Default coordinates: Howrah / Kolkata, West Bengal
    const val DEFAULT_WB_LAT = 22.5958
    const val DEFAULT_WB_LNG = 88.2636

    suspend fun fetch48HourWeatherShield(
        latitude: Double?,
        longitude: Double?,
        locationLabel: String?
    ): Result<WeatherShieldReport> = withContext(Dispatchers.IO) {
        runCatching {
            val lat = latitude ?: DEFAULT_WB_LAT
            val lng = longitude ?: DEFAULT_WB_LNG
            val label = locationLabel?.takeIf { it.isNotBlank() } ?: "India Hub (22.6°N, 88.3°E)"

            val urlStr = String.format(
                Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,relative_humidity_2m&hourly=temperature_2m,relative_humidity_2m&forecast_days=2&timezone=Asia%%2FKolkata",
                lat,
                lng
            )
            val connection = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
            }

            try {
                val code = connection.responseCode
                if (code !in 200..299) {
                    error("Open-Meteo HTTP $code")
                }
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                parseOpenMeteoJson(body, label)
            } finally {
                connection.disconnect()
            }
        }
    }

    fun parseOpenMeteoJson(rawJson: String, locationLabel: String): WeatherShieldReport {
        val root = JSONObject(rawJson)
        val current = root.optJSONObject("current")
        val currentTemp = current?.optDouble("temperature_2m", 28.0) ?: 28.0
        val currentHum = current?.optDouble("relative_humidity_2m", 78.0) ?: 78.0

        val hourly = root.optJSONObject("hourly")
        val tempsArr = hourly?.optJSONArray("temperature_2m")
        val humsArr = hourly?.optJSONArray("relative_humidity_2m")

        var maxTemp = currentTemp
        var minTemp = currentTemp
        var maxHum = currentHum

        if (tempsArr != null) {
            for (i in 0 until minOf(48, tempsArr.length())) {
                val t = tempsArr.optDouble(i)
                if (!t.isNaN()) {
                    if (t > maxTemp) maxTemp = t
                    if (t < minTemp) minTemp = t
                }
            }
        }
        if (humsArr != null) {
            for (i in 0 until minOf(48, humsArr.length())) {
                val h = humsArr.optDouble(i)
                if (!h.isNaN() && h > maxHum) {
                    maxHum = h
                }
            }
        }

        return WeatherShieldReport(
            currentTempC = currentTemp,
            currentHumidityPct = currentHum,
            forecastMaxTempC = maxTemp,
            forecastMinTempC = minTemp,
            forecastMaxHumidityPct = maxHum,
            locationLabel = locationLabel,
            fetchedAtMillis = System.currentTimeMillis()
        )
    }
}
