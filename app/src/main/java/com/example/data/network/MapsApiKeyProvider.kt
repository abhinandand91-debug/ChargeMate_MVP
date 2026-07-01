package com.example.data.network

import android.content.Context
import android.content.pm.PackageManager

object MapsApiKeyProvider {
    fun getApiKey(context: Context): String {
        return try {
            val appInfo = context.packageManager.getApplicationInfo(
                context.packageName,
                PackageManager.GET_META_DATA
            )
            appInfo.metaData?.getString("com.google.android.geo.API_KEY") ?: ""
        } catch (e: Exception) {
            android.util.Log.e("MapsApiKeyProvider", "Failed to load API key from Manifest", e)
            ""
        }
    }
}
