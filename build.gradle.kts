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

// Root build.gradle.kts

// Security floors for libraries that the Gradle plugins (AGP, Hilt, KSP) pull onto
// the build classpath. Even the latest stable AGP (9.5.3) still requests the
// vulnerable versions, so raise them here. These are minimums, not caps: a plugin
// that asks for something newer still gets it. Once AGP ships these versions
// itself, these constraints are no-ops and can be removed.
buildscript {
    dependencies {
        constraints {
            classpath("com.google.guava:guava:33.8.0-jre") {
                because("GHSA-xxph-c9ww-hj94: fixed in 33.7.2; AGP 9.5.3 requests 33.4.0-jre")
            }
            // Keep the Bouncy Castle modules on one version; mixing them is unsupported.
            classpath("org.bouncycastle:bcprov-jdk18on:1.87") {
                because("GHSA-qp49-qgx5-5m26: fixed in 1.85; AGP 9.5.3 requests 1.80.2")
            }
            classpath("org.bouncycastle:bcpkix-jdk18on:1.87") {
                because("Align with bcprov-jdk18on")
            }
            classpath("org.bouncycastle:bcutil-jdk18on:1.87") {
                because("Align with bcprov-jdk18on")
            }
        }
    }
}

// Load the plugins once on the root build classpath so the constraints above
// apply to them; :app applies them.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.hilt.gradle) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.compose.compiler) apply false
}
