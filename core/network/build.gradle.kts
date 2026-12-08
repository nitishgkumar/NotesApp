plugins {
    alias(libs.plugins.notes.android.library)
    alias(libs.plugins.notes.android.hilt)
    alias(libs.plugins.kotlin.serialization)
}

// Retrofit API + DTOs. In the `mock` flavor a MockInterceptor answers requests from
// JSON assets with simulated latency and failures, so the app runs without a server.
dependencies {
    implementation(projects.core.common)
    implementation(projects.core.datastore)
    implementation(libs.retrofit.core)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp.core)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.timber)
}
