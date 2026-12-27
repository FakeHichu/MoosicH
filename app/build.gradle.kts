plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.serialization") version "1.9.23"
}

repositories {
    google()
    mavenCentral()
}

android {
    namespace = "com.moosich.player"
    compileSdk = 34
    defaultConfig {
        minSdk = 23
        targetSdk = 34
        versionCode = 2
        versionName = "0.2.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    testOptions.unitTests.isIncludeAndroidResources = true
    testOptions.unitTests.all {
        it.systemProperty("robolectric.dependency.repo.url", "https://repo.maven.apache.org/maven2")
        it.maxHeapSize = "1024m"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.13" }
    kotlinOptions { jvmTarget = "1.8" }
}

dependencies {
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.session)
    implementation(libs.core)
    implementation(libs.activity)
    implementation(libs.lifecycle.compose)
    implementation(libs.viewmodels)
    implementation(libs.lifecycle.viewmodel)
    implementation(platform(libs.compose.bom))
    implementation(libs.material3)
    implementation(libs.icons)
    implementation(libs.animation)
    implementation(libs.json)
    implementation(libs.preferences)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.ui.test)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.runner)
    androidTestImplementation(libs.ui.test)
}
