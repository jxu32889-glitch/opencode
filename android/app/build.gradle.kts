plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val releaseTag = providers.environmentVariable("GITHUB_REF_NAME").orNull
    ?.removePrefix("v")
    ?.takeIf { Regex("^\\d+\\.\\d+\\.\\d+$").matches(it) }
    ?: "1.0.0"
val ciVersionCode = providers.environmentVariable("GITHUB_RUN_NUMBER").orNull?.toIntOrNull() ?: 1

android {
    namespace = "dev.example.downloadcenter"
    compileSdk = 36

    defaultConfig {
        applicationId = "dev.example.downloadcenter"
        minSdk = 29
        targetSdk = 35
        versionCode = ciVersionCode
        versionName = releaseTag
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = false
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
}
