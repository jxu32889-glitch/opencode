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

    signingConfigs {
        create("release") {
            val keyStorePath = providers.environmentVariable("ANDROID_KEYSTORE_PATH").orNull
            if (keyStorePath != null) {
                storeFile = file(keyStorePath)
                storePassword = providers.environmentVariable("ANDROID_KEYSTORE_PASSWORD").orNull
                keyAlias = providers.environmentVariable("ANDROID_KEY_ALIAS").orNull
                keyPassword = providers.environmentVariable("ANDROID_KEY_PASSWORD").orNull
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
}
