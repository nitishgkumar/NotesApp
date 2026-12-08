plugins {
    alias(libs.plugins.notes.android.application)
    alias(libs.plugins.notes.android.application.compose)
    alias(libs.plugins.notes.android.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.app.notesapp"

    defaultConfig {
        applicationId = "com.app.notesapp"
        versionCode = 2
        versionName = "2.0.0"
    }

    buildFeatures {
        buildConfig = true
    }

    // Environments. `mock` runs fully offline against a fake backend (default for demos);
    // `prod` points at a real API. Both ship the same code; only config differs.
    flavorDimensions += "environment"
    productFlavors {
        create("mock") {
            dimension = "environment"
            applicationIdSuffix = ".mock"
            versionNameSuffix = "-mock"
            buildConfigField("String", "BASE_URL", "\"https://mock.notesapp.local/api/v1/\"")
            buildConfigField("boolean", "USE_MOCK_BACKEND", "true")
        }
        create("prod") {
            dimension = "environment"
            buildConfigField("String", "BASE_URL", "\"https://api.notesapp.example.com/v1/\"")
            buildConfigField("boolean", "USE_MOCK_BACKEND", "false")
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // Signed with the debug key only so the release build can be installed for review.
            // A real pipeline injects the upload key from CI secrets.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
}

dependencies {
    implementation(projects.feature.auth)
    implementation(projects.feature.notes)
    implementation(projects.feature.editor)
    implementation(projects.feature.settings)

    implementation(projects.core.common)
    implementation(projects.core.data)
    implementation(projects.core.network) // only to bind NetworkConfig from BuildConfig
    implementation(projects.core.designsystem)
    implementation(projects.core.security) // biometric app lock

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.timber)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.hilt.work)

    testImplementation(projects.core.testing)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
