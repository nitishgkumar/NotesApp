plugins {
    alias(libs.plugins.notes.jvm.library)
}

// Domain = business rules only. Pure Kotlin: no Android, no Room, no Retrofit.
dependencies {
    api(projects.core.model)
    api(projects.core.common)
}
