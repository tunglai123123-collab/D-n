plugins {
    id("com.android.application")
}

android {
    namespace = "vn.tung.player.runtimeprobe"
    compileSdk = 35

    defaultConfig {
        applicationId = "vn.tung.player.runtimeprobe"
        minSdk = 28
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    sourceSets {
        getByName("main") {
            jniLibs.srcDir(layout.buildDirectory.dir("box64-probe/jniLibs"))
            assets.srcDir(layout.buildDirectory.dir("box64-probe/assets"))
        }
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
            keepDebugSymbols += setOf("**/libtung_box64_probe.so")
        }
    }
}
