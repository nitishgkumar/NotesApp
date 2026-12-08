import com.android.build.api.dsl.LibraryExtension
import com.app.notesapp.buildlogic.configureKotlinAndroid
import com.app.notesapp.buildlogic.libs
import com.app.notesapp.buildlogic.pluginId
import com.app.notesapp.buildlogic.versionInt
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("android-library"))
        pluginManager.apply(libs.pluginId("kotlin-android"))

        extensions.configure<LibraryExtension> {
            configureKotlinAndroid(this)
            testOptions.targetSdk = libs.versionInt("targetSdk")
            lint.targetSdk = libs.versionInt("targetSdk")
            defaultConfig.consumerProguardFiles("consumer-rules.pro")
            // Each module gets its own R class package, derived from its Gradle path,
            // e.g. :core:designsystem -> com.app.notesapp.core.designsystem
            namespace = "com.app.notesapp" + path.replace(':', '.')
        }
    }
}
