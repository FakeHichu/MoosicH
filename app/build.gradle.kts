plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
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
    }
    kotlinOptions {
        jvmTarget = "1.8"
    }
}

dependencies {
    // Media3 ExoPlayer 1.2.1 (compatible version)
    implementation("androidx.media3:media3-exoplayer:1.2.1")
    implementation("androidx.media3:media3-session:1.2.1")
    implementation("androidx.media3:media3-common:1.2.1")

    // JUnit 4.13.2 for local unit tests
    testImplementation("junit:junit:4.13.2")

    // Kotlin coroutines core for Flow/StateFlow
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.7.1")
}
