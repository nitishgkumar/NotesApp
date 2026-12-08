import com.app.notesapp.buildlogic.configureKotlinJvm
import com.app.notesapp.buildlogic.libs
import com.app.notesapp.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project

/** Pure Kotlin module: no Android framework, so it is fast to test and easy to reason about. */
class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("kotlin-jvm"))
        configureKotlinJvm()
    }
}
