plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    id("app.cash.paparazzi") version "2.0.0-alpha02"
}

android {
    namespace = "com.focuslauncher.screenshottests"
    compileSdk = 36
    buildToolsVersion = "35.0.0"

    defaultConfig {
        minSdk = 30
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:data"))
    implementation(project(":core:ui-engine"))
    implementation(project(":core:ai"))
    implementation(project(":system:alarm"))
    implementation(project(":feature:onboarding"))
    implementation(project(":feature:home"))
    implementation(project(":feature:agenda"))
    implementation(project(":feature:proofs-notes"))
    implementation(project(":feature:ai-insights"))

    testImplementation(libs.junit)
}
