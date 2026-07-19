const fs = require('fs');
let content = fs.readFileSync('app/src/test/java/com/example/ChargeMateViewModelTest.kt', 'utf8');
content = content.replace("import org.robolectric.annotation.Config", "import org.robolectric.annotation.Config\nimport androidx.test.core.app.ApplicationProvider\nimport android.app.Application");
content = content.replace("viewModel = ChargeMateViewModel()", "val app = ApplicationProvider.getApplicationContext<Application>()\n        viewModel = ChargeMateViewModel(app)");
fs.writeFileSync('app/src/test/java/com/example/ChargeMateViewModelTest.kt', content);
