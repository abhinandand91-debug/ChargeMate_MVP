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
        
        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context.applicationContext)
        
        // 2. Try lastLocation first to avoid starting active GPS tracking unnecessarily (and avoiding AppOps mismatch logs)
        try {
            fusedLocationClient.lastLocation
                .addOnSuccessListener { lastLoc: Location? ->
                    if (lastLoc != null) {
                        android.util.Log.d("LocationProvider", "Successfully retrieved last location")
                        if (continuation.isActive) {
                            continuation.resume(lastLoc)
                        }
                    } else {
                        // 3. Fallback to getCurrentLocation only if lastLocation is null
                        requestNewCurrentLocation(fusedLocationClient, hasFine, continuation)
                    }
                }
                .addOnFailureListener { e ->
                    android.util.Log.e("LocationProvider", "Failed to get last location, trying getCurrentLocation", e)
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
