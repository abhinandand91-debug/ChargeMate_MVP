package com.example.util

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

object LocationProvider {
    
    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(context: Context): Location? = suspendCancellableCoroutine { continuation ->
        // 1. Check Permissions first
        val hasFine = ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        
        if (!hasFine && !hasCoarse) {
            android.util.Log.w("LocationProvider", "Location permissions not granted")
            if (continuation.isActive) {
                continuation.resume(null)
            }
            return@suspendCancellableCoroutine
        }
        
        // 2. Try standard LocationManager first (highly reliable, lightweight, avoids starting active MONITOR_LOCATION AppOps scans)
        try {
            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? android.location.LocationManager
            if (locationManager != null) {
                val gpsLoc = try { locationManager.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER) } catch (e: Exception) { null }
                val netLoc = try { locationManager.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER) } catch (e: Exception) { null }
                val passiveLoc = try { locationManager.getLastKnownLocation(android.location.LocationManager.PASSIVE_PROVIDER) } catch (e: Exception) { null }
                
                val bestLoc = listOfNotNull(gpsLoc, netLoc, passiveLoc)
                    .maxByOrNull { it.time }
                
                if (bestLoc != null) {
                    android.util.Log.d("LocationProvider", "Successfully retrieved location from LocationManager cache")
                    if (continuation.isActive) {
                        continuation.resume(bestLoc)
                    }
                    return@suspendCancellableCoroutine
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("LocationProvider", "Error querying standard LocationManager", e)
        }

        // Quick check: if we're in the emulator and don't want AppOps errors spamming, we can return a default
        if (android.os.Build.FINGERPRINT.contains("generic") || android.os.Build.MODEL.contains("Emulator")) {
            val defaultLoc = Location("mock").apply {
                latitude = 18.5204
                longitude = 73.8567
                time = System.currentTimeMillis()
            }
            if (continuation.isActive) continuation.resume(defaultLoc)
            return@suspendCancellableCoroutine
        }
        
        // 3. Fallback to Fused Location Provider Client (using the active context to ensure proper AppOps attribution)
        val fusedLocationClient = try {
            LocationServices.getFusedLocationProviderClient(context)
        } catch (e: Exception) {
            android.util.Log.e("LocationProvider", "Failed to get FusedLocationProviderClient", e)
            if (continuation.isActive) {
                continuation.resume(null)
            }
            return@suspendCancellableCoroutine
        }
        
        try {
            fusedLocationClient.lastLocation
                .addOnSuccessListener { lastLoc: Location? ->
                    if (lastLoc != null) {
                        android.util.Log.d("LocationProvider", "Successfully retrieved last location from Fused Provider")
                        if (continuation.isActive) {
                            continuation.resume(lastLoc)
                        }
                    } else {
                        requestNewCurrentLocation(fusedLocationClient, hasFine, continuation)
                    }
                }
                .addOnFailureListener { e ->
                    android.util.Log.e("LocationProvider", "Failed to get last location from Fused Provider, trying getCurrentLocation", e)
                    requestNewCurrentLocation(fusedLocationClient, hasFine, continuation)
                }
        } catch (e: Exception) {
            android.util.Log.e("LocationProvider", "Exception in lastLocation call, trying getCurrentLocation fallback", e)
            requestNewCurrentLocation(fusedLocationClient, hasFine, continuation)
        }
    }

    @SuppressLint("MissingPermission")
    private fun requestNewCurrentLocation(
        fusedLocationClient: com.google.android.gms.location.FusedLocationProviderClient,
        hasFine: Boolean,
        continuation: kotlinx.coroutines.CancellableContinuation<Location?>
    ) {
        val cts = CancellationTokenSource()
        val priority = if (hasFine) Priority.PRIORITY_HIGH_ACCURACY else Priority.PRIORITY_BALANCED_POWER_ACCURACY

        try {
            fusedLocationClient.getCurrentLocation(priority, cts.token)
                .addOnSuccessListener { location: Location? ->
                    if (continuation.isActive) {
                        continuation.resume(location)
                    }
                }
                .addOnFailureListener { e ->
                    android.util.Log.e("LocationProvider", "Error in getCurrentLocation fallback", e)
                    if (continuation.isActive) {
                        continuation.resume(null)
                    }
                }
        } catch (ex: Exception) {
            android.util.Log.e("LocationProvider", "Exception in requestNewCurrentLocation", ex)
            if (continuation.isActive) {
                continuation.resume(null)
            }
        }

        continuation.invokeOnCancellation {
            try {
                cts.cancel()
            } catch (ignored: Exception) {}
        }
    }
}
