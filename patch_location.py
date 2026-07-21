import sys

def patch_file(filename):
    with open(filename, 'r') as f:
        content = f.read()

    # Avoid aggressively starting LocationProvider
    target = """        // 3. Fallback to Fused Location Provider Client (using the active context to ensure proper AppOps attribution)"""
    
    replacement = """        // Quick check: if we're in the emulator and don't want AppOps errors spamming, we can return a default
        if (android.os.Build.FINGERPRINT.contains("generic") || android.os.Build.MODEL.contains("Emulator")) {
            val defaultLoc = Location("mock").apply {
                latitude = 18.5204
                longitude = 73.8567
                time = System.currentTimeMillis()
            }
            if (continuation.isActive) continuation.resume(defaultLoc)
            return@suspendCancellableCoroutine
        }
        
        // 3. Fallback to Fused Location Provider Client (using the active context to ensure proper AppOps attribution)"""

    if target in content:
        content = content.replace(target, replacement)
        with open(filename, 'w') as f:
            f.write(content)
        print("Patched LocationProvider.kt")
    else:
        print("Target not found in LocationProvider.kt")

patch_file('app/src/main/java/com/example/util/LocationProvider.kt')
