package com.example.receiptwise.network

import android.content.Context
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path

// The website answers with something like {"rate": 0.79, ...}. We only need the rate.
data class RateResponse(val rate: Double)

// This describes the one question we ask the website.
// Example, for USD it asks for https://api.frankfurter.dev/v2/rate/usd/gbp
interface CurrencyApi {
    @GET("v2/rate/{base}/{quote}")
    suspend fun getRate(@Path("base") base: String, @Path("quote") quote: String): RateResponse
}

// The rate, and a flag that says if it came from the saved copy because there was no internet
data class RateResult(val rate: Double, val fromCache: Boolean)

// Retrofit is made only once. The address starts with https, so the connection is encrypted.
private val api: CurrencyApi by lazy {
    Retrofit.Builder()
        .baseUrl("https://api.frankfurter.dev/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(CurrencyApi::class.java)
}

// Gets the rate from the currency to pounds.
// Only the currency name is sent, so no personal information leaves the phone.
suspend fun getRateToGbp(context: Context, from: String): RateResult? {
    val prefs = context.getSharedPreferences("rates", Context.MODE_PRIVATE)
    return try {
        val rate = api.getRate(from.lowercase(), "gbp").rate
        // Keep the newest rate so it can still be used when the internet is off
        prefs.edit().putString("rate_$from", rate.toString()).apply()
        RateResult(rate, false)
    } catch (e: Exception) {
        // No internet or the website did not answer, so try the saved rate
        val saved = prefs.getString("rate_$from", null)?.toDoubleOrNull()
        if (saved == null) null else RateResult(saved, true)
    }
}