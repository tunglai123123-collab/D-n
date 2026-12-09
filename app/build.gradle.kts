plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "vn.tung.player"
    compileSdk = 35
    defaultConfig {
        applicationId = "vn.tung.player"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "0.2.1"
        manifestPlaceholders["appLabel"] = "Tung Player"
    }
    buildTypes {
        debug {
            applicationIdSuffix = ".preview"
            manifestPlaceholders["appLabel"] = "Tung Player Preview"
        }
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
kotlin { jvmToolchain(17) }

dependencies {
    implementation(project(":game-library"))
    implementation(project(":engine-windows"))
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
