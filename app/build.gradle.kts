plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "pixelart.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "pixelart.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "0.4.0"
    }

    buildTypes {
        release {
            // Unsigned release AAB for team review; signing is a later,
            // owner-controlled step (no keystore in this repo).
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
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
    }

    // Wire the existing phase 2 core + phase 3 UI in place (single copy,
    // no duplication). The core test main is not part of the app.
    sourceSets {
        getByName("main") {
            java.srcDirs("src/main/java", "../core", "../ui")
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    debugImplementation("androidx.compose.ui:ui-tooling")
}

// The core test main is not part of the app.
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    exclude("**/EditorCoreTest.kt")
}
