const fs = require('fs');

const fg = `<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    
    <path
        android:pathData="M 54,80 C 54,80 24,65 24,54 A 30,30 0 0 1 54,24 L 54,54 Z"
        android:fillColor="#5AB946"/>
        
    <path
        android:pathData="M 54,80 C 54,80 84,65 84,54 A 30,30 0 0 0 54,24 L 54,54 Z"
        android:fillColor="#1E2124"/>

    <path
        android:pathData="M 54,54 m -18,0 a 18,18 0 1,1 36,0 a 18,18 0 1,1 -36,0"
        android:fillColor="#FFFFFF"/>

    <path
        android:pathData="M 58,40 L 46,54 L 50,54 L 46,68 L 58,52 L 54,52 Z"
        android:fillColor="#5AB946"/>

    <path
        android:pathData="M 40,48 L 43,48 A 1.5,1.5 0 0 1 44.5,49.5 L 44.5,58.5 A 1.5,1.5 0 0 1 43,60 L 40,60 A 1.5,1.5 0 0 1 38.5,58.5 L 38.5,49.5 A 1.5,1.5 0 0 1 40,48 Z"
        android:fillColor="#1E2124"/>

    <path
        android:pathData="M 65,48 L 68,48 A 1.5,1.5 0 0 1 69.5,49.5 L 69.5,58.5 A 1.5,1.5 0 0 1 68,60 L 65,60 A 1.5,1.5 0 0 1 63.5,58.5 L 63.5,49.5 A 1.5,1.5 0 0 1 65,48 Z"
        android:fillColor="#1E2124"/>
</vector>
`;

const bg = `<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path
        android:pathData="M 0,0 H 108 V 108 H 0 Z"
        android:fillColor="#FFFFFF"/>
</vector>
`;

fs.writeFileSync('app/src/main/res/drawable/ic_launcher_foreground.xml', fg);
fs.writeFileSync('app/src/main/res/drawable/ic_launcher_background.xml', bg);
console.log("Updated launcher icons.");
