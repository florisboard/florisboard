import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.agp.multiplatform.library)
    alias(libs.plugins.kotlin.plugin.compose)
    alias(libs.plugins.compose.multiplatform)
}

kotlin {
    jvm()

    android {
        namespace = "org.florisboard.lib.compose"
        compileSdk {
            val major = providers.gradleProperty("projectCompileSdk").map { it.toInt() }.get()
            val minor = providers.gradleProperty("projectCompileSdkMinor").map { it.toInt() }.get()
            version = release(major) { minorApiLevel = minor }
        }
        minSdk = providers.gradleProperty("projectMinSdk").get().toInt()
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }

        withHostTestBuilder {}.configure {}
    }

    compilerOptions {
        freeCompilerArgs.set(listOf(
            "-opt-in=kotlin.contracts.ExperimentalContracts",
            "-Xname-based-destructuring=complete",
        ))
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.lib.kotlin)

            implementation(libs.compose.multiplatform.foundation)
            implementation(libs.compose.multiplatform.runtime)
            implementation(libs.compose.multiplatform.material3)
            implementation(libs.compose.multiplatform.material.icons.extended)
            implementation(libs.compose.multiplatform.ui.tooling.preview)
            implementation(libs.kotlinx.serialization.json)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test.junit5)
        }

        androidMain.dependencies {
            implementation(projects.lib.android)

            implementation(libs.androidx.core.ktx)
            implementation(libs.patrickgold.jetpref.material.ui)
        }
    }
}
