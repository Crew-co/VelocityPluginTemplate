rootProject.name = "velocity-plugin-template"

// Auto-downloads a matching JDK if you don't have the right one installed,
// so `./gradlew` and `./gradlew runVelocity` work on a clean machine.
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.8.0"
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
        // PaperMC repo hosts the Velocity API.
        maven("https://repo.papermc.io/repository/maven-public/") {
            name = "papermc"
        }
        // CodeMC hosts PacketEvents (low-level packet handling).
        maven("https://repo.codemc.io/repository/maven-releases/") {
            name = "codemc"
        }
    }
}
