plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.chessfloat"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.chessfloat"
        minSdk = 30
        targetSdk = 35
        versionCode = 1
        versionName = "0.1"
    }
    kotlinOptions { jvmTarget = "17" }
}
