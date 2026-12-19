plugins {
    alias(libs.plugins.android.application)
    // Kotlin support is built into the Android Gradle plugin (AGP 9+),
    // so only the Compose compiler plugin is needed here.
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "io.github.freeusfromadds.flagquiz"
    compileSdk {
        // Android 17 (API 37), minor release 2. Recent Compose libraries need at least 37.1.
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "io.github.freeusfromadds.flagquiz"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    androidResources {
        // The flags are already compressed WebP images.
        noCompress += "webp"
    }
}

dependencies {
    implementation(project(":core"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.play.billing) // tips only
    debugImplementation(libs.androidx.compose.ui.tooling)
}
