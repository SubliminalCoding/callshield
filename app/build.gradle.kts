plugins {
    id("com.android.application")
    id("com.google.devtools.ksp")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val callShieldVersionCode = providers.gradleProperty("CALLSHIELD_VERSION_CODE")
    .map(String::toInt)
    .getOrElse(1)
val callShieldVersionName = providers.gradleProperty("CALLSHIELD_VERSION_NAME")
    .getOrElse("0.1.0")

val releaseStoreFile = providers.gradleProperty("CALLSHIELD_RELEASE_STORE_FILE").orNull
val releaseStorePassword = providers.gradleProperty("CALLSHIELD_RELEASE_STORE_PASSWORD").orNull
val releaseKeyAlias = providers.gradleProperty("CALLSHIELD_RELEASE_KEY_ALIAS").orNull
val releaseKeyPassword = providers.gradleProperty("CALLSHIELD_RELEASE_KEY_PASSWORD").orNull
val hasReleaseSigning = listOf(
    releaseStoreFile,
    releaseStorePassword,
    releaseKeyAlias,
    releaseKeyPassword,
).all { !it.isNullOrBlank() }

android {
    namespace = "com.redwooddigital.callshield"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.redwooddigital.callshield"
        minSdk = 29
        targetSdk = 36
        versionCode = callShieldVersionCode
        versionName = callShieldVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseStoreFile!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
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

    buildFeatures {
        buildConfig = true
        compose = true
    }
}

kotlin {
    // Foojay (settings.gradle.kts) provisions this JDK automatically.
    jvmToolchain(17)
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.room:room-runtime:2.8.4")
    ksp("androidx.room:room-compiler:2.8.4")

    // Jetpack Compose + Material 3 (BOM keeps Compose artifacts version-aligned).
    val composeBom = platform("androidx.compose:compose-bom:2024.09.00")
    implementation(composeBom)
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
}
