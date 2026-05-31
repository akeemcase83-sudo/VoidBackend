import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val backendUrl = providers.gradleProperty("voidBackendBaseUrl")
    .orElse(providers.environmentVariable("VOID_BACKEND_BASE_URL"))
    .orElse("http://10.0.2.2:8000")
    .get()

android {
    namespace = "com.akeem.voidapp"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.akeem.voidapp"
        minSdk = 23
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        // TODO(Android backend): Use a public HTTPS backend for release/cellular downloads.
        // Debug emulator default is http://10.0.2.2:8000. Override with:
        // ./gradlew :app:assembleDebug -PvoidBackendBaseUrl=https://your-public-backend.example.com
        buildConfigField("String", "VOID_BACKEND_BASE_URL", "\"$backendUrl\"")
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.05.00"))
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.runtime:runtime")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    // TODO(AdMob): Replace test app/ad unit IDs before publishing. Keep test IDs in debug builds.
    implementation("com.google.android.gms:play-services-ads:25.0.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
