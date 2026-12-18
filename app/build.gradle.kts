plugins { id("com.android.application") }

android {
    namespace = "tech.yasintake23.erneyslauncher"
    compileSdk = 35
    defaultConfig {
        applicationId = "tech.yasintake23.erneyslauncher"
        minSdk = 29
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
