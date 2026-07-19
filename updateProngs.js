const fs = require('fs');
let content = fs.readFileSync('app/src/main/res/drawable/ic_launcher_foreground.xml', 'utf8');

// The prongs have fillColor="#1E2124", change them to "#5AB946"
// Let's replace the last two occurrences of "#1E2124" which are the prongs.
// Wait, the file has 3 occurrences of #1E2124: right pin, left prong, right prong.
// Let's replace them carefully.
content = content.replace(/<!-- Left Prong -->\s*<path\s*android:pathData="[^"]+"\s*android:fillColor="#1E2124"\/>/g, 
  content.match(/<!-- Left Prong -->\s*<path\s*android:pathData="[^"]+"\s*android:fillColor="/)[0] + '#5AB946"/>');

let matchLeft = content.match(/<!-- Left Prong -->\s*<path\s*android:pathData="[^"]+"\s*android:fillColor="#1E2124"\/>/);
if (matchLeft) {
    content = content.replace(matchLeft[0], matchLeft[0].replace('#1E2124', '#5AB946'));
}

let matchRight = content.match(/<!-- Right Prong -->\s*<path\s*android:pathData="[^"]+"\s*android:fillColor="#1E2124"\/>/);
if (matchRight) {
    content = content.replace(matchRight[0], matchRight[0].replace('#1E2124', '#5AB946'));
}

fs.writeFileSync('app/src/main/res/drawable/ic_launcher_foreground.xml', content);
console.log("Updated launcher prongs.");
