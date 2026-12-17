plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.nexus.nivara"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.nexus.nivara"
        minSdk = 28
        targetSdk = 36
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        versionCode = (project.findProperty("VERSION_CODE")?.toString()?.toIntOrNull() ?: 1)
        versionName = project.findProperty("VERSION_NAME")?.toString() ?: "1.0.0"
    }

    signingConfigs {
        create("release") {
            storeFile = file(System.getenv("NIVARA_KEYSTORE_FILE") ?: "missing-nivara-upload-key.p12")
            storeType = "PKCS12"
            storePassword = System.getenv("NIVARA_KEYSTORE_PASSWORD") ?: ""
            keyAlias = System.getenv("NIVARA_KEY_ALIAS") ?: "nivara-upload"
            keyPassword = System.getenv("NIVARA_KEY_PASSWORD") ?: ""
        }
    }
    buildTypes {
        getByName("release") {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.14" }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.biometric:biometric:1.1.0")
    // Fragment 1.3.0+ is required for Activity Result permission launchers in FragmentActivity.
    implementation("androidx.fragment:fragment:1.9.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:core:1.6.1")
}
