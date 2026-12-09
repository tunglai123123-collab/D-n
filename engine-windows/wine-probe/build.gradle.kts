plugins {
    id("com.android.application")
}

android {
    namespace = "vn.tung.player.wineprobe"
    compileSdk = 35
    defaultConfig {
        applicationId = "vn.tung.player.wineprobe.v2"
        minSdk = 28
        targetSdk = 35
        versionCode = 2
        versionName = "0.1.1"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    sourceSets {
        getByName("main") {
            jniLibs.srcDir(layout.buildDirectory.dir("wine-probe/jniLibs"))
            assets.srcDir(layout.buildDirectory.dir("wine-probe/assets"))
        }
    }
    androidResources {
        noCompress += "zip"
    }
    packaging {
        jniLibs {
            useLegacyPackaging = true
            keepDebugSymbols += setOf("**/libtung_box64_probe.so")
        }
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
