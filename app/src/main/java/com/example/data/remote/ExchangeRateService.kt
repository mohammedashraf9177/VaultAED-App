package com.example.data.remote

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class LiveRatesPayload(
    val aedToInr: Double,
    val aedToUsd: Double,
    val fetchedAtMillis: Long
)

/**
 * Fetches live mid-market exchange rates for AED -> INR and AED -> USD.
 * Designed to fail gracefully when offline so the app always falls back to cached rates.
 */
class ExchangeRateService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private val endpoints = listOf(
        "https://open.er-api.com/v6/latest/AED",
        "https://api.exchangerate-api.com/v4/latest/AED"
    )

    suspend fun fetchLiveRates(): Result<LiveRatesPayload> = withContext(Dispatchers.IO) {
        var lastError: Exception? = null
        for (url in endpoints) {
            try {
                val request = Request.Builder().url(url).get().build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("HTTP ${response.code} from $url")
                    }
                    val body = response.body?.string().orEmpty()
                    val json = JSONObject(body)
                    val ratesObj = json.getJSONObject("rates")
                    val inr = ratesObj.getDouble("INR")
                    val usd = ratesObj.getDouble("USD")
                    if (inr > 0.0 && usd > 0.0) {
                        return@withContext Result.success(
                            LiveRatesPayload(
                                aedToInr = inr,
                                aedToUsd = usd,
                                fetchedAtMillis = System.currentTimeMillis()
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                Log.w("ExchangeRateService", "Failed fetching from $url: ${e.message}")
                lastError = e
            }
        }
        Result.failure(lastError ?: IllegalStateException("Unable to fetch live exchange rates"))
    }
}
