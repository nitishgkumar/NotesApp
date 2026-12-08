plugins {
    alias(libs.plugins.notes.android.library)
}

// Shared test utilities: coroutine rules, fakes for repositories.
dependencies {
    api(projects.core.domain)
    api(libs.junit4)
    api(libs.kotlinx.coroutines.test)
    api(libs.turbine)
    api(libs.mockk)
}
