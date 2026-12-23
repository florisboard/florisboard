import org.gradle.api.tasks.testing.logging.TestLogEvent
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.agp.multiplatform.library)
    alias(libs.plugins.kotlin.plugin.compose)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlinx.kover)
    alias(libs.plugins.kotest)
    alias(libs.plugins.ksp)
    alias(libs.plugins.androidx.room3)
}

kotlin {
    jvm()

    android {
        namespace = "org.florisboard.ime"
        compileSdk {
            val major = providers.gradleProperty("projectCompileSdk").map { it.toInt() }.get()
            val minor = providers.gradleProperty("projectCompileSdkMinor").map { it.toInt() }.get()
            version = release(major) { minorApiLevel = minor }
        }
        minSdk = providers.gradleProperty("projectMinSdk").get().toInt()
        androidResources.enable = true

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }

        withHostTestBuilder {}.configure {}
    }

    compilerOptions {
        freeCompilerArgs.set(listOf(
            "-opt-in=kotlin.contracts.ExperimentalContracts",
            "-Xconsistent-data-class-copy-visibility",
            "-Xname-based-destructuring=complete",
        ))
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.lib.kotlin)
            implementation(projects.lib.compose)
            implementation(projects.lib.snygg)

            implementation(libs.androidx.room3.runtime)
            implementation(libs.cache4k)
            implementation(libs.compose.multiplatform.runtime)
            implementation(libs.compose.multiplatform.foundation)
            implementation(libs.compose.multiplatform.material3)
            // TODO: remove and replace with imageVector or XML assets.
            implementation(libs.compose.multiplatform.material.icons.extended)
            implementation(libs.compose.multiplatform.ui.tooling.preview)
            api(libs.compose.multiplatform.components.resources)
            implementation(libs.k3lp.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.ktor.http)
            implementation(libs.okio)
            implementation(libs.patrickgold.jetpref.datastore.model)
        }

        commonTest.dependencies {
            implementation(libs.kotest.assertions.core)
            implementation(libs.kotest.property)
            implementation(libs.kotest.runner.junit5)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.turbine)
        }

        jvmMain.dependencies {}

        androidMain.dependencies {
            implementation(projects.lib.android)

            implementation(libs.androidx.core.ktx)
            implementation(libs.androidx.emoji2)
            implementation(libs.androidx.lifecycle.service)
            implementation(libs.androidx.lifecycle.viewmodel.ktx)
            implementation(libs.androidx.window.core)
        }
    }
}

dependencies {
    listOf(
        "kspCommonMainMetadata",
        "kspAndroid",
        "kspJvm",
    ).forEach { configuration ->
        add(configuration, libs.androidx.room3.compiler)
        add(configuration, libs.patrickgold.jetpref.datastore.model.processor)
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "org.florisboard.ime.resources"
    nameOfResClass = "ImeRes"
    generateResClass = always
}

room3 {
    schemaDirectory("$projectDir/schemas")
}

tasks.withType<Test> {
    testLogging {
        events = setOf(TestLogEvent.FAILED, TestLogEvent.PASSED, TestLogEvent.SKIPPED)
    }
    useJUnitPlatform()
}

kover {
    useJacoco()
}
