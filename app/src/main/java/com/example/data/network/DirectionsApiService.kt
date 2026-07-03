package com.example.data.network

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class DirectionsResponse(
    val routes: List<DirectionsRoute> = emptyList(),
    val status: String = "UNKNOWN"
)

@JsonClass(generateAdapter = true)
data class DirectionsRoute(
    val legs: List<DirectionsLeg> = emptyList(),
    val overview_polyline: OverviewPolyline = OverviewPolyline("")
)

@JsonClass(generateAdapter = true)
data class DirectionsLeg(
    val distance: DistanceTextValue? = null,
    val duration: DurationTextValue? = null
)

@JsonClass(generateAdapter = true)
data class DistanceTextValue(
    val text: String = "",
    val value: Int = 0
)

@JsonClass(generateAdapter = true)
data class DurationTextValue(
    val text: String = "",
    val value: Int = 0
)

@JsonClass(generateAdapter = true)
data class OverviewPolyline(
    val points: String = ""
)

interface DirectionsApiService {
    @GET("maps/api/directions/json")
    suspend fun getDirections(
        @Query("origin") origin: String,
        @Query("destination") destination: String,
        @Query("key") apiKey: String
    ): Response<DirectionsResponse>
}

object DirectionsNetworkClient {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val loggingInterceptor: HttpLoggingInterceptor by lazy {
        HttpLoggingInterceptor { message ->
            android.util.Log.d("DirectionsNetwork", message)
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
            .addInterceptor(loggingInterceptor)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    val apiService: DirectionsApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://maps.googleapis.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(DirectionsApiService::class.java)
    }
}
