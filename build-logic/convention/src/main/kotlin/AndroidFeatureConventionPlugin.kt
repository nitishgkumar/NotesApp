import com.app.notesapp.buildlogic.lib
import com.app.notesapp.buildlogic.libs
import com.app.notesapp.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/**
 * A feature module = Compose UI + ViewModels for one user-facing area.
 *
 * Architecture rule enforced here: features may depend on `domain`, `model`,
 * `common` and `designsystem` only. They never see `data`, `database` or
 * `network`, so the UI cannot bypass the use-case layer.
 */
class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("notes.android.library")
        pluginManager.apply("notes.android.library.compose")
        pluginManager.apply("notes.android.hilt")
        // Type-safe navigation routes are @Serializable classes.
        pluginManager.apply(libs.pluginId("kotlin-serialization"))

        dependencies {
            add("implementation", project(":core:model"))
            add("implementation", project(":core:domain"))
            add("implementation", project(":core:common"))
            add("implementation", project(":core:designsystem"))

            add("implementation", libs.lib("androidx-hilt-navigation-compose"))
            add("implementation", libs.lib("androidx-navigation-compose"))
            add("implementation", libs.lib("androidx-lifecycle-runtime-compose"))
            add("implementation", libs.lib("androidx-lifecycle-viewmodel-compose"))
            add("implementation", libs.lib("kotlinx-serialization-json"))

            add("testImplementation", project(":core:testing"))
            add("androidTestImplementation", libs.lib("androidx-compose-ui-test-junit4"))
            add("debugImplementation", libs.lib("androidx-compose-ui-test-manifest"))
        }
    }
}
