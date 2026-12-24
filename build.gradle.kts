import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.jvm.toolchain.JavaToolchainService
import xyz.jpenilla.runpaper.task.RunServer

plugins {
    id("java-library")
    id("xyz.jpenilla.run-paper") version "3.1.0"
}

repositories {
    mavenCentral()
    maven("https://hub.spigotmc.org/nexus/content/groups/public/")
}

val compat: SourceSet = sourceSets.create("compat") {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
}

sourceSets.main.get().runtimeClasspath += compat.output

dependencies {
    compileOnly("org.spigotmc:spigot-api:1.8.8-R0.1-SNAPSHOT")
    "compatCompileOnly"("org.spigotmc:spigot-api:1.9.4-R0.1-SNAPSHOT")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(17))
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(8)
    options.encoding = "UTF-8"
}

tasks.named<Jar>("jar") {
    from(compat.output)
}

val targetMinecraftVersion = providers.gradleProperty("minecraft_version").get()

val serverRunDirectory = file("run/$targetMinecraftVersion")

val requiredJavaVersion: Int = when {
    targetMinecraftVersion.startsWith("26.") -> 25
    targetMinecraftVersion.startsWith("1.20.5") ||
            targetMinecraftVersion.startsWith("1.20.6") ||
            targetMinecraftVersion.startsWith("1.21.") -> 21
            targetMinecraftVersion.startsWith("1.18.") ||
            targetMinecraftVersion == "1.18" ||
            targetMinecraftVersion.startsWith("1.19.") ||
            targetMinecraftVersion == "1.19" ||
            targetMinecraftVersion.startsWith("1.20.") ||
            targetMinecraftVersion == "1.20" -> 17
            targetMinecraftVersion.startsWith("1.17.") ||
            targetMinecraftVersion == "1.17" -> 17
            targetMinecraftVersion == "1.16.5" -> 16
            targetMinecraftVersion.startsWith("1.12.") ||
            targetMinecraftVersion.startsWith("1.13.") ||
            targetMinecraftVersion.startsWith("1.14.") ||
            targetMinecraftVersion.startsWith("1.15.") ||
            targetMinecraftVersion.startsWith("1.16.") -> 11
    else -> 8
}

val toolchainService = extensions.getByType<JavaToolchainService>()

tasks.named<RunServer>("runServer") {
    minecraftVersion(targetMinecraftVersion)
    runDirectory(serverRunDirectory)

    javaLauncher.set(
        toolchainService.launcherFor {
            languageVersion.set(JavaLanguageVersion.of(requiredJavaVersion))
        }
    )

    jvmArgs("-Xms2G", "-Xmx2G", "-Dcom.mojang.eula.agree=true")
}


val resourceProperties = mapOf(
    "version" to project.version.toString(),
    "mod_id" to providers.gradleProperty("mod_id").get(),
    "mod_name" to providers.gradleProperty("mod_name").get(),
    "mod_author" to providers.gradleProperty("mod_author").get(),
    "description" to providers.gradleProperty("description").get()
)

tasks.processResources {
    inputs.properties(resourceProperties)

    filesMatching("plugin.yml") {
        expand(resourceProperties)
    }
}
