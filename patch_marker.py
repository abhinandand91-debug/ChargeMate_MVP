import sys

def patch_file(filename):
    with open(filename, 'r') as f:
        content = f.read()

    # Add the new helper function
    target_helper = """private fun bitmapDescriptorFromVector(context: Context, vectorResId: Int): com.google.android.gms.maps.model.BitmapDescriptor? {"""
    
    replacement_helper = """private fun bitmapDescriptorFromImage(context: Context, resId: Int, widthDp: Int, heightDp: Int): com.google.android.gms.maps.model.BitmapDescriptor? {
    try {
        val density = context.resources.displayMetrics.density
        val width = (widthDp * density).toInt()
        val height = (heightDp * density).toInt()
        val originalBitmap = android.graphics.BitmapFactory.decodeResource(context.resources, resId) ?: return null
        val scaledBitmap = android.graphics.Bitmap.createScaledBitmap(originalBitmap, width, height, false)
        return BitmapDescriptorFactory.fromBitmap(scaledBitmap)
    } catch (e: Exception) {
        return null
    }
}

private fun bitmapDescriptorFromVector(context: Context, vectorResId: Int): com.google.android.gms.maps.model.BitmapDescriptor? {"""

    content = content.replace(target_helper, replacement_helper)

    # Change the marker logic
    target_logic = """                    val stationIcon = remember(isAvailable, isMapsInitialized) {
                        if (isMapsInitialized) {
                            try {
                                val resId = if (isAvailable) {
                                    com.example.R.drawable.ic_station_available
                                } else {
                                    com.example.R.drawable.ic_station_unavailable
                                }
                                bitmapDescriptorFromVector(context, resId)
                                    ?: BitmapDescriptorFactory.defaultMarker(
                                        if (isAvailable) BitmapDescriptorFactory.HUE_AZURE 
                                        else BitmapDescriptorFactory.HUE_RED
                                    )
                            } catch (e: Throwable) {
                                null
                            }
                        } else {
                            null
                        }
                    }"""
                    
    replacement_logic = """                    val stationIcon = remember(isAvailable, isMapsInitialized) {
                        if (isMapsInitialized) {
                            try {
                                val resId = com.example.R.drawable.map_pin
                                bitmapDescriptorFromImage(context, resId, 48, 48)
                                    ?: BitmapDescriptorFactory.defaultMarker(
                                        if (isAvailable) BitmapDescriptorFactory.HUE_AZURE 
                                        else BitmapDescriptorFactory.HUE_RED
                                    )
                            } catch (e: Throwable) {
                                null
                            }
                        } else {
                            null
                        }
                    }"""

    content = content.replace(target_logic, replacement_logic)

    with open(filename, 'w') as f:
        f.write(content)
    print("Patched marker")

patch_file('app/src/main/java/com/example/ui/screens/chargemate/StationMapScreen.kt')
