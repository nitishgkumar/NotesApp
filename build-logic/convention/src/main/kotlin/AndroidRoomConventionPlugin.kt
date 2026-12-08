import androidx.room.gradle.RoomExtension
import com.app.notesapp.buildlogic.lib
import com.app.notesapp.buildlogic.libs
import com.app.notesapp.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class AndroidRoomConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("room"))
        pluginManager.apply(libs.pluginId("ksp"))

        // Exported schemas are committed to git so migrations can be reviewed and tested.
        extensions.configure<RoomExtension> {
            schemaDirectory("$projectDir/schemas")
        }

        dependencies {
            add("implementation", libs.lib("androidx-room-runtime"))
            add("implementation", libs.lib("androidx-room-ktx"))
            add("ksp", libs.lib("androidx-room-compiler"))
            add("androidTestImplementation", libs.lib("androidx-room-testing"))
        }
    }
}
