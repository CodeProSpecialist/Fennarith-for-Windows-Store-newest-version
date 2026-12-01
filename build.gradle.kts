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
