plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val rustJniLibsDir = layout.buildDirectory.dir("generated/rustJniLibs")

android {
    namespace = "dev.kumutuk.astra"
    compileSdk = 36
    ndkVersion = "28.2.13676358"

    defaultConfig {
        applicationId = "dev.kumutuk.astra"
        minSdk = 29
        targetSdk = 36
        versionCode = 36
        versionName = "0.18.6-dev"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        ndk {
            abiFilters += setOf("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
        }
    }

    sourceSets.getByName("main").jniLibs.srcDir(rustJniLibsDir.get().asFile)

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
        // Release-optimised, debug-signed build for real-device smoothness tests.
        // This variant is for testing, not distribution.
        create("preview") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    lint {
        abortOnError = true
    }
}

val buildRustAndroid by tasks.registering(Exec::class) {
    inputs.file(rootProject.file("native/Cargo.toml"))
    inputs.dir(rootProject.file("native/src"))
    inputs.file(rootProject.file("rust-toolchain.toml"))
    inputs.file(rootProject.file("scripts/build-rust-android.sh"))
    outputs.dir(rustJniLibsDir)
    commandLine(
        "bash",
        rootProject.file("scripts/build-rust-android.sh").absolutePath,
        rustJniLibsDir.get().asFile.absolutePath,
    )
}

tasks.named("preBuild").configure {
    dependsOn(buildRustAndroid)
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.metrics.performance)

    testImplementation(libs.junit)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
