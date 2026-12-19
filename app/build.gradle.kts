/*
 * Copyright (C) 2022 The Android Open Source Project, 2025 David L. Dawes
 * Notice: As this license requires, be aware this file has been changed by David L. Dawes since cloning it from github.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.hilt.gradle)
    alias(libs.plugins.ksp)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "starship.virtualsoundnw.com"
    // Bumped from 35: several current AndroidX libraries (androidx.core 1.19.0,
    // androidx.lifecycle 2.11.0, androidx.hilt 1.4.0, etc.) require compiling
    // against API 37 or higher (enforced by AGP's AAR metadata check).
    // Raised from 37.0 to 37.1: Compose 1.13.x (BOM 2026.12.00) requires API 37.1.
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "starship.virtualsoundnw.com"
        // minSdk raised from 21 to 23: androidx.room 2.8.x (and the current AndroidX
        // ecosystem generally) requires a minSdk of 23 or higher.
        // Raised from 23 to 24: androidx.navigation 2.10.x declares minSdk 24.
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "starship.virtualsoundnw.com.HiltTestRunner"
        vectorDrawables {
            useSupportLibrary = true
        }

        // Enable room auto-migrations
        ksp {
            arg("room.schemaLocation", "$projectDir/schemas")
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    // With AGP's built-in Kotlin support, jvmTarget defaults to
    // android.compileOptions.targetCompatibility above, so no separate
    // kotlinOptions/compilerOptions jvmTarget override is needed.

    buildFeatures {
        compose = true
        aidl = false
        buildConfig = false
        renderScript = false
        shaders = false
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {

    val composeBom = platform(libs.androidx.compose.bom)
    implementation(composeBom)
    androidTestImplementation(composeBom)

    // Core Android dependencies
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)

    // Hilt Dependency Injection
    // Note: Hilt's annotation processing uses KSP rather than kapt here because the
    // org.jetbrains.kotlin.kapt plugin is incompatible with AGP 9's built-in Kotlin
    // support (confirmed by a real build failure during this migration). Dagger/Hilt
    // publishes a KSP-compatible compiler, so the same artifacts are used via ksp(...).
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    // Hilt and instrumented tests.
    androidTestImplementation(libs.hilt.android.testing)
    kspAndroidTest(libs.hilt.android.compiler)
    // Hilt and Robolectric tests.
    testImplementation(libs.hilt.android.testing)
    kspTest(libs.hilt.android.compiler)

    // Arch Components
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Compose
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    // Tooling
    debugImplementation(libs.androidx.compose.ui.tooling)
    // Instrumented tests
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    // Local tests: jUnit, coroutines, Android runner
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    // Instrumented tests: jUnit rules and runners

    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
}

// Security floors for build-time tools resolved in this module's own configurations,
// which the root buildscript constraints do not reach: the Hilt/Dagger KSP processor
// requests guava 33.6.0-jre, and AGP's lint classpath (sdk-common 32.5.3) requests
// guava 33.4.0-jre and Bouncy Castle 1.80.2. None of these ship in the APK.
// Only versions below the floor are raised; anything newer is left alone, and
// guava keeps its -jre/-android flavor.
val securityFloors = mapOf(
    "com.google.guava:guava" to "33.8.0", // GHSA for CompactHashMap deserialization: fixed in 33.7.2
    "org.bouncycastle:bcprov-jdk18on" to "1.87", // Name Constraints bypass, ASN.1 nesting guard: fixed in 1.85
    "org.bouncycastle:bcpkix-jdk18on" to "1.87", // Align with bcprov-jdk18on
    "org.bouncycastle:bcutil-jdk18on" to "1.87", // Align with bcprov-jdk18on
)

fun isBelow(version: String, floor: String): Boolean {
    val v = version.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
    val f = floor.split('.').map { it.toIntOrNull() ?: 0 }
    for (i in 0 until maxOf(v.size, f.size)) {
        val a = v.getOrElse(i) { 0 }
        val b = f.getOrElse(i) { 0 }
        if (a != b) return a < b
    }
    return false
}

configurations.configureEach {
    resolutionStrategy.eachDependency {
        val floor = securityFloors["${requested.group}:${requested.name}"] ?: return@eachDependency
        val version = requested.version ?: return@eachDependency
        if (version.isNotEmpty() && version.first().isDigit() && isBelow(version, floor)) {
            // Guava is only published with a flavor suffix (33.8.0-jre / 33.8.0-android).
            // Some lint artifacts request it with a bare version, so default to -jre:
            // these are JVM build tools.
            val flavor = version.substringAfter('-', "")
                .ifEmpty { if (requested.name == "guava") "jre" else "" }
            useVersion(if (flavor.isEmpty()) floor else "$floor-$flavor")
            because("Security floor: $floor")
        }
    }
}

// Dagger/Hilt (2.60.1 and 2.61) depend on kotlin-metadata-jvm 2.3.21, which can only
// read class metadata up to Kotlin 2.4. Building with a newer Kotlin fails in
// hiltJavaCompile with "Provided Metadata instance has version X, while maximum
// supported version is 2.4.0". kotlin-metadata-jvm is a plain (unshaded) dependency of
// the Dagger compiler, so raise it to the project's Kotlin version. As with the
// security floors, a newer version requested by Dagger itself is left alone.
val kotlinMetadataFloor = libs.versions.kotlin.get()
configurations.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.jetbrains.kotlin" && requested.name == "kotlin-metadata-jvm") {
            val version = requested.version ?: return@eachDependency
            if (version.isNotEmpty() && version.first().isDigit() && isBelow(version, kotlinMetadataFloor)) {
                useVersion(kotlinMetadataFloor)
                because("Dagger's kotlin-metadata-jvm must read Kotlin $kotlinMetadataFloor metadata")
            }
        }
    }
}
