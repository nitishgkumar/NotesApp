plugins {
    alias(libs.plugins.notes.android.library)
    alias(libs.plugins.notes.android.hilt)
}

// Implements the domain repository interfaces. Offline-first: Room is the source of
// truth, the network is synced in the background by WorkManager.
dependencies {
    api(projects.core.domain)
    implementation(projects.core.database)
    implementation(projects.core.network)
    implementation(projects.core.datastore)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)
    implementation(libs.timber)

    testImplementation(projects.core.testing)

    // Instrumented integration tests: real Room + DataStore on a device, fake network.
    androidTestImplementation(projects.core.security)
    androidTestImplementation(libs.androidx.room.runtime)
    androidTestImplementation(libs.androidx.datastore.preferences)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.kotlinx.coroutines.test)
}
