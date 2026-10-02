import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

/*
 * The shared module holds almost all of Pidgin: domain, data and UI. It compiles once per
 * platform. commonMain is used everywhere; androidMain, iosMain and jvmMain (desktop)
 * only hold the few things that differ, such as where the database file lives.
 */
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinxSerialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

kotlin {
    android {
        namespace = "ca.uwaterloo.cs346.pidgin.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions { jvmTarget = JvmTarget.JVM_11 }
        // Needed so Compose resources (our fonts) are packaged into the Android app.
        androidResources { enable = true }
    }

    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    // Desktop (Windows, macOS, Linux) runs on the JVM.
    jvm()

    compilerOptions {
        optIn.addAll(
            "kotlin.time.ExperimentalTime",
            "kotlin.uuid.ExperimentalUuidApi"
        )
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.material3)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.navigation.compose)

            implementation(libs.androidx.room.runtime)
            implementation(libs.androidx.sqlite.bundled)

            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.compose.viewmodel)

            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)

            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.datetime)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
        androidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.android)
        }
        jvmMain.dependencies {
            implementation(libs.ktor.client.okhttp)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
    }
}

// Room generates database code for each platform with KSP.
dependencies {
    listOf("kspAndroid", "kspJvm", "kspIosArm64", "kspIosSimulatorArm64").forEach {
        add(it, libs.androidx.room.compiler)
    }
    androidRuntimeClasspath(libs.compose.uiTooling)
}

room3 {
    schemaDirectory("$projectDir/schemas")
}

// Supabase credentials live in local.properties (never committed). Without them the
// app runs local-only. See docs/supabase.md. They are written into a generated Kotlin
// file so every platform can read them.
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val generateBuildConfig by tasks.registering {
    val url = localProperties.getProperty("supabase.url", "")
    val key = localProperties.getProperty("supabase.anonKey", "")
    val outputDir = layout.buildDirectory.dir("generated/buildconfig/commonMain/kotlin")
    inputs.property("url", url)
    inputs.property("key", key)
    outputs.dir(outputDir)
    doLast {
        val file = outputDir.get().file("ca/uwaterloo/cs346/pidgin/BuildConfig.kt").asFile
        file.parentFile.mkdirs()
        file.writeText(
            """
            |package ca.uwaterloo.cs346.pidgin
            |
            |// Generated from local.properties by shared/build.gradle.kts. Do not edit.
            |internal object BuildConfig {
            |    const val SUPABASE_URL: String = "$url"
            |    const val SUPABASE_ANON_KEY: String = "$key"
            |}
            |
            """.trimMargin()
        )
    }
}
kotlin.sourceSets.commonMain {
    kotlin.srcDir(generateBuildConfig)
}

compose.resources {
    publicResClass = false
    packageOfResClass = "ca.uwaterloo.cs346.pidgin.resources"
}

// Generated code is not ours to format.
// KSP registers Room's generated code as part of every source set, which made ktlint wait
// for a full compile (all platforms) before checking anything: slow, and heavy enough to
// fail CI runners. Point each ktlint task at only our own files in src/<sourceSet>/.
tasks.withType<org.jlleitschuh.gradle.ktlint.tasks.BaseKtLintCheckTask>().configureEach {
    val sourceSetName = name
        .removePrefix("runKtlintCheckOver")
        .removePrefix("runKtlintFormatOver")
        .removeSuffix("SourceSet")
        .replaceFirstChar { it.lowercase() }
    setSource(fileTree("src/$sourceSetName") { include("**/*.kt", "**/*.kts") })
}
