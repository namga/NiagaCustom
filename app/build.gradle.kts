plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.yumy.launcher"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.yumy.launcher"
        minSdk = 23
        targetSdk = 35
        versionCode = 232
        versionName = "2.3.2"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Configure signing with YUMY_KEYSTORE_FILE, YUMY_KEYSTORE_PASSWORD,
            // YUMY_KEY_ALIAS and YUMY_KEY_PASSWORD in GitHub Actions secrets.
            val ks = System.getenv("YUMY_KEYSTORE_FILE")
            if (!ks.isNullOrBlank()) {
                signingConfig = signingConfigs.create("release") {
                    storeFile = file(ks)
                    storePassword = System.getenv("YUMY_KEYSTORE_PASSWORD")
                    keyAlias = System.getenv("YUMY_KEY_ALIAS")
                    keyPassword = System.getenv("YUMY_KEY_PASSWORD")
                }
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs += listOf(
            "-opt-in=androidx.compose.foundation.ExperimentalFoundationApi",
            "-opt-in=androidx.compose.ui.ExperimentalComposeUiApi"
        )
    }
    buildFeatures { compose = true }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("androidx.glance:glance-appwidget:1.1.1")
    implementation("androidx.glance:glance-material3:1.1.1")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("io.coil-kt:coil-compose:2.7.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
