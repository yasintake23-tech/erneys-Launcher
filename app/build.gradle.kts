plugins { id("com.android.application") }

android {
    namespace = "tech.yasintake23.erneyslauncher"
    compileSdk = 35
    defaultConfig {
        applicationId = "tech.yasintake23.erneyslauncher"
        minSdk = 30
        targetSdk = 35
        versionCode = 2
        versionName = "0.2.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
