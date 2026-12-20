// Template for scripts/verify.sh - copied to the cache directory and run there.
// Resolves the same libraries as the app (via the shared version catalog) as plain
// JARs/AAR-classes so kotlinc can compile the sources on a machine without the Android SDK.
import java.io.File
import java.util.zip.ZipFile
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

val androidDeps by configurations.creating {
    isCanBeResolved = true
    isCanBeConsumed = false
    attributes {
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
        // Ask for the Android variants of Kotlin Multiplatform libraries (not desktop/jvmStubs).
        attribute(
            Attribute.of("org.jetbrains.kotlin.platform.type", KotlinPlatformType::class.java),
            KotlinPlatformType.androidJvm,
        )
    }
}

dependencies {
    androidDeps(libs.androidx.core.ktx)
    androidDeps(libs.androidx.activity.compose)
    androidDeps(libs.androidx.lifecycle.runtime.ktx)
    // KMP libraries whose root module resolves to the desktop variant in a plain JVM project:
    androidDeps("androidx.lifecycle:lifecycle-runtime-compose-android:${libs.versions.lifecycle.get()}")
    androidDeps("androidx.lifecycle:lifecycle-viewmodel-compose-android:${libs.versions.lifecycle.get()}")
    androidDeps("androidx.lifecycle:lifecycle-runtime-android:${libs.versions.lifecycle.get()}")
    androidDeps("androidx.lifecycle:lifecycle-viewmodel-android:${libs.versions.lifecycle.get()}")
    androidDeps("androidx.lifecycle:lifecycle-viewmodel-savedstate-android:${libs.versions.lifecycle.get()}")
    // Transitive KMP libraries that otherwise resolve to desktop/jvmStubs variants.
    // Bump these two versions if activity-compose is updated and compilation reports missing supertypes.
    androidDeps("androidx.savedstate:savedstate-android:1.4.0")
    androidDeps("androidx.savedstate:savedstate-compose-android:1.4.0")
    androidDeps("androidx.navigationevent:navigationevent-android:1.0.2")
    androidDeps("androidx.navigationevent:navigationevent-compose-android:1.0.2")

    androidDeps(platform(libs.androidx.compose.bom))
    androidDeps("androidx.compose.material3:material3-android") // version comes from the BOM
    androidDeps(libs.androidx.compose.ui)
    androidDeps(libs.androidx.compose.ui.graphics)
    androidDeps(libs.androidx.compose.animation)
    androidDeps(libs.androidx.media3.exoplayer)
    androidDeps(libs.androidx.media3.exoplayer.hls)
    androidDeps(libs.androidx.media3.session)
    androidDeps(libs.androidx.datastore.preferences)
    androidDeps(libs.okhttp)
    androidDeps(libs.kotlinx.serialization.json)
    androidDeps(libs.coil.compose)
    androidDeps(libs.coil.network.okhttp)
    androidDeps("org.jetbrains.kotlin:kotlin-stdlib:${libs.versions.kotlin.get()}")
}

tasks.register("extractClasses") {
    val outDir = layout.buildDirectory.dir("deps")
    doLast {
        val dir = outDir.get().asFile
        dir.deleteRecursively()
        dir.mkdirs()
        var count = 0
        androidDeps.resolvedConfiguration.resolvedArtifacts.forEach { artifact ->
            val file = artifact.file
            val id = artifact.moduleVersion.id
            val base = "${id.group}-${id.name}-${id.version}".replace('/', '_')
            when (file.extension) {
                "aar" -> {
                    ZipFile(file).use { zip ->
                        val entry = zip.getEntry("classes.jar")
                        if (entry != null) {
                            zip.getInputStream(entry).use { input ->
                                File(dir, "$base.jar").outputStream().use { output -> input.copyTo(output) }
                            }
                            count++
                        }
                    }
                }
                "jar" -> {
                    file.copyTo(File(dir, "$base.jar"), overwrite = true)
                    count++
                }
            }
        }
        println("EXTRACTED=$count DIR=${dir.absolutePath}")
    }
}
