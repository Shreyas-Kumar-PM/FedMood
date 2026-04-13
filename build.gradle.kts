plugins {
    // Android Gradle Plugin (AGP)
    id("com.android.application") version "8.10.0" apply false
    id("com.android.library") version "8.10.0" apply false

    // Kotlin Plugin
    id("org.jetbrains.kotlin.android") version "1.9.24" apply false

    // KAPT for FedMood's Room Database
    id("org.jetbrains.kotlin.kapt") version "1.9.24" apply false
}