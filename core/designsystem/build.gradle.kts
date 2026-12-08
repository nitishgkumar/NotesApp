plugins {
    alias(libs.plugins.notes.android.library)
    alias(libs.plugins.notes.android.library.compose)
}

// Theme, typography and shared Compose components. Features build UI only from these,
// so the whole app looks consistent and the brand can change in one place.
dependencies {
    api(libs.androidx.compose.ui)
    api(libs.androidx.compose.material3)
    api(libs.androidx.compose.material.icons.extended)
}
