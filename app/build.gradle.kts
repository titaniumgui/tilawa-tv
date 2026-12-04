// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Hassan Khallaf
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
// Release signing details, kept out of Git. See tools/make_release_key.ps1.
val signingFile = rootProject.file("keystore.properties")

android {
    if (signingFile.exists()) signingConfigs.create("release") {
        val p = Properties().apply { signingFile.inputStream().use { load(it) } }
        storeFile = file(p.getProperty("storeFile"))
        storePassword = p.getProperty("storePassword")
        keyAlias = p.getProperty("keyAlias")
        keyPassword = p.getProperty("keyPassword")
    }
    namespace = "app.tilawa.tv"
    compileSdk = 36
    defaultConfig { applicationId = "app.tilawa.tv"; minSdk = 24; targetSdk = 36; versionCode = 15; versionName = "0.15" }
    buildTypes {
        release {
            isMinifyEnabled = true; isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }
    buildFeatures { compose = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.09.00"))
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.media3:media3-exoplayer:1.8.0")
    implementation("com.caverock:androidsvg-aar:1.4")
}
