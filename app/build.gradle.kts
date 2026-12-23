plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.ayati.quranvideo"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.ayati.quranvideo"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        ndk {
            abiFilters += listOf("arm64-v8a", "x86_64")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
        jniLibs {
            useLegacyPackaging = false
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.02.00")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.10.0")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // Media3 ExoPlayer for synced per-ayah preview playback
    implementation("androidx.media3:media3-exoplayer:1.11.2")
    implementation("androidx.media3:media3-common:1.11.2")
    implementation("androidx.media3:media3-ui:1.11.2")

    // Maintained FFmpegKit drop-in fork (LGPL v3, SDK 35, 16 KB page aligned)
    // Uses MediaCodec hardware encoding (h264_mediacodec) + libass + AAC.
    // To use software libx264 instead, switch to ffmpeg-kit-full-gpl:8.1.9 (GPL-3.0).
    implementation("dev.ffmpegkit-maintained:ffmpeg-kit-full:8.1.9")

    // JSON parsing (zero extra native deps)
    implementation("org.json:json:20240303")
}
