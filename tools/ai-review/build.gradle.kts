plugins {
    id("org.jlleitschuh.gradle.ktlint") version "14.2.0"
    kotlin("jvm") version "2.3.10"
    application
}

repositories { mavenCentral() }

kotlin { jvmToolchain(17) }

dependencies {
    implementation("ai.koog:koog-agents:0.6.4")
    implementation("io.ktor:ktor-client-cio:3.2.2")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.10.0")
    testImplementation(kotlin("test-junit"))
}

application { mainClass.set("ReviewKt") }
