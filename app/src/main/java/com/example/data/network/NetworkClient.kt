package com.example.data.network

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object NetworkClient {

    private var baseUrl = "https://plugspoint-backend-production.up.railway.app/"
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
    
    fun getWebSocketUrl(bookingId: String, token: String): String {
        val protocol = if (baseUrl.startsWith("https")) "wss" else "ws"
        val hostPart = baseUrl.substringAfter("://").substringBeforeLast("/")
        return "$protocol://$hostPart/ws?bookingId=$bookingId&token=$token"
    }

    fun getDeviceId(): String = deviceId

    val moshi: Moshi = Moshi.Builder()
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

    private fun getUnsafeOkHttpClient(): OkHttpClient.Builder {
        try {
            val trustAllCerts = arrayOf<javax.net.ssl.TrustManager>(
                object : javax.net.ssl.X509TrustManager {
                    @Throws(java.security.cert.CertificateException::class)
                    override fun checkClientTrusted(chain: Array<java.security.cert.X509Certificate>, authType: String) {}

                    @Throws(java.security.cert.CertificateException::class)
                    override fun checkServerTrusted(chain: Array<java.security.cert.X509Certificate>, authType: String) {}

                    override fun getAcceptedIssuers(): Array<java.security.cert.X509Certificate> = arrayOf()
                }
            )

            val sslContext = javax.net.ssl.SSLContext.getInstance("SSL")
            sslContext.init(null, trustAllCerts, java.security.SecureRandom())
            val sslSocketFactory = sslContext.socketFactory

            val builder = OkHttpClient.Builder()
            builder.sslSocketFactory(sslSocketFactory, trustAllCerts[0] as javax.net.ssl.X509TrustManager)
            builder.hostnameVerifier { _, _ -> true }
            return builder
        } catch (e: Exception) {
            android.util.Log.e("NetworkClient", "Failed to create unsafe client, falling back", e)
            return OkHttpClient.Builder()
        }
    }

    val okHttpClient: OkHttpClient by lazy {
        val builder = if (com.example.BuildConfig.DEBUG) {
            getUnsafeOkHttpClient()
        } else {
            OkHttpClient.Builder()
        }

        builder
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
