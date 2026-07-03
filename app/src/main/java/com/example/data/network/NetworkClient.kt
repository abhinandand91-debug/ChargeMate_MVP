package com.example.data.network

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object NetworkClient {

    private var baseUrl = "http://10.0.2.2:3000/"
    private var activeApiService: ChargeMateApiService? = null
    private val deviceId: String = java.util.UUID.randomUUID().toString().take(8)

    fun updateBaseUrl(newUrl: String) {
        val sanitized = if (newUrl.endsWith("/")) newUrl else "$newUrl/"
        if (baseUrl != sanitized) {
            baseUrl = sanitized
            activeApiService = null // Force recreation of Retrofit instance
            android.util.Log.d("NetworkClient", "Updated base URL to: $baseUrl")
        }
    }

    fun getActiveBaseUrl(): String = baseUrl

    fun getDeviceId(): String = deviceId

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val loggingInterceptor: HttpLoggingInterceptor by lazy {
        HttpLoggingInterceptor { message ->
            // Print HTTP logs using android.util.Log so they appear in standard logcat
            android.util.Log.d("ChargeMateNetwork", message)
        }.apply {
            level = if (com.example.BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.BASIC
            }
        }
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor { chain ->
                val original = chain.request()
                val requestBuilder = original.newBuilder()
                    .header("X-Device-Id", deviceId)
                    .header("Content-Type", "application/json")
                val request = requestBuilder.build()
                chain.proceed(request)
            }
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
