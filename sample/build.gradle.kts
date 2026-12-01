plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.msads.sample"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.msads.sample"
        minSdk = 21
        targetSdk = 34
        versionCode = 1
        versionName = "0.1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    kotlinOptions { jvmTarget = "1.8" }
}

dependencies {
    implementation(project(":msads-sdk"))
    // Optional: lets the SDK read the Advertising ID (needed for most programmatic demand).
    implementation("com.google.android.gms:play-services-ads-identifier:18.0.1")
}
