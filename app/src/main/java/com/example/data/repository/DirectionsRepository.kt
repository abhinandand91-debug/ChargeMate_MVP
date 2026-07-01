package com.example.data.repository

import com.example.data.network.DirectionsNetworkClient
import com.example.data.network.PolylineDecoder
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class RouteDetails(
    val distanceText: String,
    val durationText: String,
    val polylinePoints: List<LatLng>
)

object DirectionsRepository {
    private val cache = mutableMapOf<String, RouteDetails>()

    suspend fun getRouteDetails(
        origin: LatLng,
        destination: LatLng,
        apiKey: String
    ): RouteDetails? = withContext(Dispatchers.IO) {
        val originStr = "${origin.latitude},${origin.longitude}"
        val destStr = "${destination.latitude},${destination.longitude}"
        val cacheKey = "$originStr|$destStr"

        cache[cacheKey]?.let { return@withContext it }

        try {
            val response = DirectionsNetworkClient.apiService.getDirections(
                origin = originStr,
                destination = destStr,
                apiKey = apiKey
            )
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.status == "OK" && body.routes.isNotEmpty()) {
                    val route = body.routes[0]
                    val leg = route.legs.firstOrNull()
                    val distance = leg?.distance?.text ?: "Unknown distance"
                    val duration = leg?.duration?.text ?: "Unknown duration"
                    
                    val encodedPolyline = route.overview_polyline.points
                    val decodedPoints = PolylineDecoder.decode(encodedPolyline)

                    val details = RouteDetails(
                        distanceText = distance,
                        durationText = duration,
                        polylinePoints = decodedPoints
                    )
                    cache[cacheKey] = details
                    return@withContext details
                } else {
                    android.util.Log.w("DirectionsRepository", "Directions response status: ${body.status}")
                }
            } else {
                android.util.Log.e("DirectionsRepository", "Directions response failed: ${response.code()}")
            }
            null
        } catch (e: Exception) {
            android.util.Log.e("DirectionsRepository", "Error getting directions", e)
            null
        }
    }
}
