import com.cleanroommc.gradle.api.ext.CleanroomExtension

val cleanroom = extensions.getByType<CleanroomExtension>()

fun nonTransitiveMod(notation: String): ModuleDependency =
    (cleanroom.deobf(notation) as ModuleDependency).apply { isTransitive = false }

repositories {
    // CleanroomGradle supplies CleanroomMC, Mojang and Maven Central.
    exclusiveContent {
        forRepository { maven("https://curse.cleanroommc.com") { name = "CleanroomCurseMaven" } }
        filter { includeGroup("curse.maven") }
    }
    exclusiveContent {
        forRepository { maven("https://api.modrinth.com/maven") { name = "Modrinth" } }
        filter { includeGroup("maven.modrinth") }
    }
    exclusiveContent {
        forRepository { maven("https://mod-buildcraft.com/maven") { name = "BuildCraft" } }
        filter { includeGroup("com.mod-buildcraft") }
    }
    exclusiveContent {
        forRepository { maven("https://maven.cleanroommc.com") { name = "CleanroomHEI" } }
        filter { includeGroup("mezz") }
    }
    // CleanroomGradle's own property: lets mavenLocal() serve the groups of its exclusive repositories too.
    if (providers.gradleProperty("cg.repos.enableLocal").orElse("false").get().toBoolean()) mavenLocal()
}

dependencies {
    // SRG Mod (deobfuscated by CleanroomGradle): add("implementation", cleanroom.deobf("curse.maven:had-enough-items-557549:4543375"))
    // Local SRG Mod: add("compileOnly", cleanroom.deobf(files("libs/other-mod.jar")))
    // MCP development jar: add("implementation", "group:artifact:version:dev")
    // Ordinary library: add("implementation", "group:artifact:version")
    // Embedded jar: add("contain", "group:artifact:version")
    // Shaded library (enable_shadow=true): add("shade", "group:artifact:version")
    // Relocation rules go in extra.gradle.kts.
    add("implementation", cleanroom.deobf("mezz:jei:4.35.0@jar"))
    add("implementation", nonTransitiveMod("com.cleanroommc:modularui:3.1.6"))
    add("compileOnly", nonTransitiveMod("curse.maven:inventory-bogosorter-632327:7412409"))
    add("compileOnly", nonTransitiveMod("curse.maven:neverenoughanimation-1062347:6533650"))
    // Keep both machine integrations optional, with a standalone development variant.
    val buildcraftScope = if (providers.gradleProperty("marker_standalone").orElse("false").get().toBoolean()) {
        "compileOnly"
    } else "implementation"
    add(buildcraftScope, cleanroom.deobf("com.mod-buildcraft:buildcraft-main:7.99.24.7"))
    add("compileOnly", nonTransitiveMod("curse.maven:additional-enchanted-miner-282837:3851282"))
    providers.gradleProperty("quarryplus_dev_jar").orNull?.let { path ->
        add("runtimeOnly", cleanroom.deobf(files(path)))
        add("runtimeOnly", "org.scala-lang:scala-library:3.9.0")
        add("runtimeOnly", nonTransitiveMod("curse.maven:scalar-1012168:8800375"))
    }
}
