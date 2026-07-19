const fs = require('fs');

// Fix LocationPickerScreen
let locContent = fs.readFileSync('app/src/main/java/com/example/ui/screens/chargemate/LocationPickerScreen.kt', 'utf8');
locContent = locContent.replace('state = MarkerState(position = markerLocation),', 'state = com.google.maps.android.compose.rememberMarkerState(position = markerLocation),');
fs.writeFileSync('app/src/main/java/com/example/ui/screens/chargemate/LocationPickerScreen.kt', locContent);
console.log("Fixed LocationPickerScreen");

// Fix AndroidManifest
let manContent = fs.readFileSync('app/src/main/AndroidManifest.xml', 'utf8');
if (manContent.includes('<uses-permission android:name="android.permission.CAMERA" />') && !manContent.includes('android.hardware.camera')) {
    manContent = manContent.replace('<uses-permission android:name="android.permission.CAMERA" />', '<uses-permission android:name="android.permission.CAMERA" />\n    <uses-feature android:name="android.hardware.camera" android:required="false" />');
    fs.writeFileSync('app/src/main/AndroidManifest.xml', manContent);
    console.log("Fixed AndroidManifest");
}
