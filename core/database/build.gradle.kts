plugins {
    alias(libs.plugins.notes.android.library)
    alias(libs.plugins.notes.android.hilt)
    alias(libs.plugins.notes.android.room)
}

// Room database, encrypted at rest with SQLCipher. The passphrase is generated once
// and protected by the Android Keystore (see :core:security).
dependencies {
    implementation(projects.core.model)
    implementation(projects.core.security)
    implementation(libs.sqlcipher.android)
    implementation(libs.androidx.sqlite.ktx)
    implementation(libs.kotlinx.datetime)

    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.kotlinx.coroutines.test)
}
