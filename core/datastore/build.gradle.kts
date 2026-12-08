plugins {
    alias(libs.plugins.notes.android.library)
    alias(libs.plugins.notes.android.hilt)
}

// User preferences + the auth session. The access token is encrypted with a
// Keystore-backed key before it is written to disk.
dependencies {
    implementation(projects.core.common)
    api(projects.core.model)
    implementation(projects.core.security)
    implementation(libs.androidx.datastore.preferences)
}
