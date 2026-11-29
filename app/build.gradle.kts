plugins {
    alias(libs.plugins.android.application)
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
        versionCode = 39
        versionName = "0.19.0-dev"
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
        create("preview") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    lint {
        abortOnError = true
    }
}

val buildRustAndroid by tasks.registering(Exec::class) {
    inputs.files(fileTree(rootProject.file("native")) {
        include("Cargo.toml", "src/**")
    })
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

dependencies {
    // GameActivity extends AppCompatActivity and relies on the AndroidX runtime.
    // Keep the complete upstream AndroidX host stack in the APK; Astra's UI and
    // application logic remain Rust/egui.
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel:2.11.1")
    implementation("androidx.lifecycle:lifecycle-livedata:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime:2.11.1")
    implementation("androidx.core:core:1.17.0")
    implementation("androidx.constraintlayout:constraintlayout:2.2.2")
    implementation("androidx.fragment:fragment:1.9.1")
    implementation("androidx.games:games-activity:4.4.2")
}
