plugins {
    alias(libs.plugins.notes.android.library)
    alias(libs.plugins.notes.android.hilt)
}

// Android Keystore crypto (AES-256-GCM) and biometric authentication.
dependencies {
    api(libs.androidx.biometric)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.timber)
}
