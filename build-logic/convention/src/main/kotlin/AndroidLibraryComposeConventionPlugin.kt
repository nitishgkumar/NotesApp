import com.android.build.api.dsl.LibraryExtension
import com.app.notesapp.buildlogic.configureAndroidCompose
import com.app.notesapp.buildlogic.libs
import com.app.notesapp.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.getByType

class AndroidLibraryComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("android-library"))
        configureAndroidCompose(extensions.getByType<LibraryExtension>())
    }
}
