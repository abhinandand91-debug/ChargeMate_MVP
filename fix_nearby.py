import re

with open('app/src/main/java/com/example/data/repository/ApiChargingRepository.kt', 'r') as f:
    content = f.read()

old_get_nearby = """    override suspend fun getNearbyChargers(lat: Double, lng: Double, radius: Double?): List<ChargingStation> {
        return try {
            val response = NetworkClient.apiService.getNearbyChargers("Bearer $authToken", lat, lng, radius)
            if (response.isSuccessful && response.body() != null) {
                response.body()!!.map { apiStation ->
                    ChargingStation(
                        id = apiStation.id,
                        hostId = apiStation.hostId,
                        stationName = apiStation.stationName,
                        address = apiStation.address,
                        pricePerKwh = apiStation.pricePerKwh ?: apiStation.pricePerHour ?: 0.0,
                        isAvailable = apiStation.isAvailable,
                        chargerType = apiStation.chargerType ?: "Type 2",
                        powerKw = apiStation.powerKw ?: 11.0,
                        latitude = apiStation.latitude ?: lat,
                        longitude = apiStation.longitude ?: lng,
                        imageUrl = apiStation.imageUrl,
                        distance = apiStation.distance,
                        matchScore = apiStation.matchScore,
                        matchDetails = apiStation.matchDetails?.let {
                            com.example.data.model.chargemate.MatchDetails(
                                distanceScore = it.distanceScore,
                                ratingScore = it.ratingScore,
                                priceScore = it.priceScore,
                                reliabilityScore = it.reliabilityScore
                            )
                        },
                        reasonBadge = apiStation.reasonBadge,
                        predictedAvailability = apiStation.predictedAvailability
                    )
                }
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            android.util.Log.e("ApiChargingRepository", "getNearbyChargers failed", e)
            emptyList()
        }
    }"""

new_get_nearby = """    override suspend fun getNearbyChargers(lat: Double, lng: Double, radius: Double?): List<ChargingStation> {
        return try {
            val response = NetworkClient.apiService.getNearbyChargers("Bearer $authToken", lat, lng, radius)
            val apiList = if (response.isSuccessful && response.body() != null) {
                response.body()!!.map { apiStation ->
                    ChargingStation(
                        id = apiStation.id,
                        hostId = apiStation.hostId,
                        stationName = apiStation.stationName,
                        address = apiStation.address,
                        pricePerKwh = apiStation.pricePerKwh ?: apiStation.pricePerHour ?: 0.0,
                        isAvailable = apiStation.isAvailable,
                        chargerType = apiStation.chargerType ?: "Type 2",
                        powerKw = apiStation.powerKw ?: 11.0,
                        latitude = apiStation.latitude ?: lat,
                        longitude = apiStation.longitude ?: lng,
                        imageUrl = apiStation.imageUrl,
                        distance = apiStation.distance,
                        matchScore = apiStation.matchScore,
                        matchDetails = apiStation.matchDetails?.let {
                            com.example.data.model.chargemate.MatchDetails(
                                distanceScore = it.distanceScore,
                                ratingScore = it.ratingScore,
                                priceScore = it.priceScore,
                                reliabilityScore = it.reliabilityScore
                            )
                        },
                        reasonBadge = apiStation.reasonBadge,
                        predictedAvailability = apiStation.predictedAvailability
                    )
                }
            } else {
                emptyList()
            }
            
            // Merge with local fallback stations not present in the API response
            val apiIds = apiList.map { it.id }.toSet()
            val localOnlyStations = _stations.value.filter { it.id !in apiIds }
            apiList + localOnlyStations
        } catch (e: Exception) {
            android.util.Log.e("ApiChargingRepository", "getNearbyChargers failed", e)
            _stations.value
        }
    }"""

if old_get_nearby in content:
    content = content.replace(old_get_nearby, new_get_nearby)
    with open('app/src/main/java/com/example/data/repository/ApiChargingRepository.kt', 'w') as f:
        f.write(content)
    print("Patched getNearbyChargers")
else:
    print("old_get_nearby not found again")
