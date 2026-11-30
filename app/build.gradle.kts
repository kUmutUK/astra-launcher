plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "dev.kumutuk.astra"
    compileSdk = 36

    defaultConfig {
        applicationId = "dev.kumutuk.astra.rust"
        minSdk = 29
        targetSdk = 36
        versionCode = 44
        versionName = "0.24.0-rust"

        ndk {
            abiFilters += listOf("arm64-v8a", "x86_64")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }

        create("preview") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        jniLibs {
            useLegacyPackaging = false
        }
    }

    lint {
        abortOnError = true
    }
}
