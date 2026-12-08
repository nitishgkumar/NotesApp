import com.android.build.api.dsl.ApplicationExtension
import com.app.notesapp.buildlogic.configureKotlinAndroid
import com.app.notesapp.buildlogic.libs
import com.app.notesapp.buildlogic.pluginId
import com.app.notesapp.buildlogic.versionInt
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("android-application"))
        pluginManager.apply(libs.pluginId("kotlin-android"))

        extensions.configure<ApplicationExtension> {
            configureKotlinAndroid(this)
            defaultConfig.targetSdk = libs.versionInt("targetSdk")
        }
    }
}
