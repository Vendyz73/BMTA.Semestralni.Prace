plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    // PŘIDÁNO: Plugin pro JSON serializaci (verzi můžeš upravit podle svého Kotlinu, např. 2.1.0 nebo 2.0.21)
    id("org.jetbrains.kotlin.plugin.serialization") version "2.5.0"
}

android {
    namespace = "aPpp.kcalkulator"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "aPpp.kcalkulator"
        minSdk = 36
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    // PŘIDÁNO: Řeší chybu s viewModel()
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    // PŘIDÁNO: Řeší ukládání a načítání JSON souboru
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
}