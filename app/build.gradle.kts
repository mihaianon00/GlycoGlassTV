// SPDX-License-Identifier: GPL-3.0-only
import java.util.Properties

plugins {
    id("com.android.application")
}

// Cheia de semnare stă în afara proiectului (C:\GlycoGlassTV-chei) și nu se publică niciodată.
val keys = Properties().apply {
    val f = file("C:/GlycoGlassTV-chei/keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "io.github.mihaianon00.glycoglass.tv"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.mihaianon00.glycoglass.tv"
        minSdk = 28            // Android 9: și televizoarele mai vechi
        targetSdk = 36
        versionCode = 4
        versionName = "0.2.1"
        // -Pdemo: varianta pentru pozele de prezentare, cu valori inventate; cea publicată se compilează fără
        resValue("bool", "demo", if (project.hasProperty("demo")) "true" else "false")
    }

    signingConfigs {
        if (keys.getProperty("storeFile") != null) create("release") {
            storeFile = file(keys.getProperty("storeFile"))
            storePassword = keys.getProperty("storePassword")
            keyAlias = keys.getProperty("keyAlias")
            keyPassword = keys.getProperty("keyPassword")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false   // codul rămâne la vedere, cum e și pe GitHub
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }

    buildFeatures { resValues = true }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    // fără biblioteci: numai platforma Android și Kotlin (designul, „Constrângeri”)
    testImplementation("junit:junit:4.13.2")
}
