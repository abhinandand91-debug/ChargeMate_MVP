package com.example.data.network

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object NetworkClient {

    private var baseUrl = "https://tighten-crepe-tarantula.ngrok-free.dev/"
    private var activeApiService: ChargeMateApiService? = null

    fun updateBaseUrl(newUrl: String) {
        val sanitized = if (newUrl.endsWith("/")) newUrl else "$newUrl/"
        if (baseUrl != sanitized) {
            baseUrl = sanitized
            activeApiService = null // Force recreation of Retrofit instance
            android.util.Log.d("NetworkClient", "Updated base URL to: $baseUrl")
        }
    }

    fun getActiveBaseUrl(): String = baseUrl

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val loggingInterceptor: HttpLoggingInterceptor by lazy {
        HttpLoggingInterceptor { message ->
            // Print HTTP logs using android.util.Log so they appear in standard logcat
            android.util.Log.d("ChargeMateNetwork", message)
        }.apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    val apiService: ChargeMateApiService
        get() {
            var service = activeApiService
            if (service == null) {
                service = Retrofit.Builder()
                    .baseUrl(baseUrl)
                    .client(okHttpClient)
                    .addConverterFactory(MoshiConverterFactory.create(moshi))
                    .build()
                    .create(ChargeMateApiService::class.java)
                activeApiService = service
            }
            return service
        }
}
