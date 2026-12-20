import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import org.gradle.api.file.ArchiveOperations
import org.gradle.api.file.FileSystemOperations
import javax.inject.Inject

buildscript {
    // Make the project's plugin task types available to this applied Kotlin script.
    dependencies {
        classpath(files(rootProject.buildscript.configurations.getByName("classpath")))
    }
}

// Project-specific customizations. Applied after the template scripts.
// With enable_shadow=true:
// tasks.named<ShadowJar>("shadowJar") {
//     relocate("org.example.library", "${providers.gradleProperty("root_package").get()}.internal.library")
// }

// Third-party notices for the build template, next to META-INF/LICENSE.
tasks.withType<Jar>().configureEach {
    from("LICENSES") { into("META-INF/licenses") }
}

// JUnit sees the same Mods as the main source set.
val sourceSets = extensions.getByType<SourceSetContainer>()
val main = sourceSets.getByName("main")
sourceSets.named("test") {
    compileClasspath += main.compileClasspath
    runtimeClasspath += main.runtimeClasspath + main.compileClasspath
}

// The old signed QuarryPlus dependency retains invalid signatures after deobfuscation.
// Only JUnit uses this unsigned copy; the original dependency and runtime jar are untouched.
abstract class PrepareQuarryTestApi : DefaultTask() {
    @get:Classpath
    abstract val apiJars: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val destination: DirectoryProperty

    @get:Inject
    abstract val archives: ArchiveOperations

    @get:Inject
    abstract val fileSystem: FileSystemOperations

    @TaskAction
    fun extract() {
        fileSystem.sync {
            from(apiJars.files.map { archives.zipTree(it) })
            exclude("META-INF/**")
            into(destination)
        }
    }
}

if (providers.gradleProperty("enable_junit_testing").get().toBoolean()) {
    val quarryTestApi = main.compileClasspath.filter {
        it.name.contains("additional-enchanted-miner-282837") && it.name.endsWith(".jar")
    }
    val prepareQuarryTestApi = tasks.register<PrepareQuarryTestApi>("prepareQuarryTestApi") {
        apiJars.from(quarryTestApi)
        destination.set(layout.buildDirectory.dir("test-integration-api/quarryplus"))
    }
    tasks.named<Test>("test") {
        dependsOn(prepareQuarryTestApi)
        classpath = classpath.minus(quarryTestApi).plus(files(prepareQuarryTestApi.flatMap { it.destination }))
    }
}

apply(from = "gradle/scripts/verify-release.gradle.kts")
