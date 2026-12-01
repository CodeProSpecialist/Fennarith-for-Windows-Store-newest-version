plugins {
    kotlin("jvm") version "2.2.20"
    application
}

version = "1.0.0"

repositories { mavenCentral() }

kotlin { jvmToolchain(21) }

dependencies {
    implementation("org.matheclipse:matheclipse-core:3.2.0")
    testImplementation("junit:junit:4.13.2")
}

application { mainClass.set("com.fennarith.desktop.MainKt") }

// Expose individual mathematical failures in CI instead of just the test class name.
tasks.test {
    testLogging {
        events("failed", "standardOut", "standardError")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        showStandardStreams = true
    }
}
