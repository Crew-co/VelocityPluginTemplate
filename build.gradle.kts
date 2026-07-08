plugins {
    alias(libs.plugins.kotlin.jvm)   // Kotlin
    alias(libs.plugins.shadow)        // Builds a fat jar (bundles the Kotlin stdlib)
    alias(libs.plugins.run.velocity)  // `./gradlew runVelocity` spins up a test proxy
}

group = providers.gradleProperty("group").get()
version = providers.gradleProperty("pluginVersion").get()

dependencies {
    // Provided by the proxy at runtime, so compileOnly.
    compileOnly(libs.velocity.api)

    // Config layer: SpongePowered Configurate (YAML). Bundled into the jar.
    implementation(libs.configurate.yaml)

    // Low-level packet handling. Bundled + relocated (see shadowJar below).
    implementation(libs.packetevents.velocity)

    // NOTE: The Kotlin stdlib is added automatically by the Kotlin plugin and is
    // bundled into the shaded jar below, since Velocity ships no Kotlin runtime.
    // Add your own runtime libraries with `implementation(...)` and they'll be shaded too.
}

kotlin {
    // Compiles with (and, via foojay, auto-downloads) JDK 17 and emits Java 17
    // bytecode, so the jar loads on any proxy running Java 17+.
    jvmToolchain(17)
}

tasks {
    // Fill in velocity-plugin.json from gradle.properties at build time.
    // Result: the plugin version lives in exactly ONE place (gradle.properties).
    processResources {
        val tokens = mapOf(
            "id" to providers.gradleProperty("pluginId").get(),
            "name" to providers.gradleProperty("pluginName").get(),
            "version" to version.toString(),
            "description" to providers.gradleProperty("pluginDescription").get(),
            "author" to providers.gradleProperty("pluginAuthor").get(),
            "main" to providers.gradleProperty("pluginMain").get(),
        )
        inputs.properties(tokens)
        filesMatching("velocity-plugin.json") {
            expand(tokens)
        }
    }

    // The plain `jar` would share a name with the shaded jar below and collide in
    // build/libs, so disable it — shadowJar is the only artifact we ship.
    jar {
        enabled = false
    }

    shadowJar {
        // Produce "<pluginId>-<version>.jar" (e.g. template-1.0.0.jar) as the
        // single output jar, with no "-all" suffix.
        archiveBaseName.set(providers.gradleProperty("pluginId").get())
        archiveClassifier.set("")

        // PacketEvents MUST be relocated: if two plugins shade it into the same
        // proxy without relocating, they clash. Use a package unique to you.
        relocate("com.github.retrooper.packetevents", "com.example.template.libs.packetevents.api")
        relocate("io.github.retrooper.packetevents", "com.example.template.libs.packetevents.impl")

        // Velocity isolates each plugin's classloader, so bundling Configurate/
        // SnakeYAML here is safe. If you still hit a clash with another plugin,
        // relocate the offending package, e.g.:
        // relocate("org.spongepowered.configurate", "com.example.template.libs.configurate")
        // relocate("org.yaml.snakeyaml", "com.example.template.libs.snakeyaml")
    }

    // `./gradlew build` should produce the shaded jar.
    build {
        dependsOn(shadowJar)
    }

    // Configure the throwaway proxy used by `./gradlew runVelocity`.
    runVelocity {
        velocityVersion(libs.versions.velocity.get())
    }
}
