plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Aplikasi uji: membuka kamera lalu melaporkan terang gambarnya ke logcat.
android {
    namespace = "com.satriaweb.umpan"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.satriaweb.umpan"
        minSdk = 31
        targetSdk = 35
        versionCode = 1
        versionName = "1"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
