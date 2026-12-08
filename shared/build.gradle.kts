import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.jetbrains.kotlin.multiplatform)
    alias(libs.plugins.jetbrains.compose.multiplatform)
    alias(libs.plugins.jetbrains.compose.compiler)
}

kotlin {
    jvm(name = "desktop")
    jvmToolchain(jdkVersion = 21)
    tasks.withType<KotlinCompile>().configureEach {
        compilerOptions {
            jvmTarget.value(JvmTarget.JVM_21)
            optIn.addAll(
                setOf(
                    "androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi"
                )
            )
        }
    }
    android {
        namespace = "github.leavesczy.compose_tetris.base"
        compileSdk {
            version = release(version = 37) {
                minorApiLevel = 2
            }
        }
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
        }
        androidResources {
            enable = true
        }
    }
    sourceSets {
        commonMain {
            dependencies {
                implementation(libs.jetbrains.compose.components.resources)
                implementation(libs.jetbrains.compose.material3)
                implementation(libs.jetbrains.compose.material3.window.size)
                implementation(libs.jetbrains.lifecycle.viewmodel.compose)
            }
        }
        getByName("desktopMain") {
            dependencies {
                implementation(libs.jetbrains.compose.desktop)
            }
        }
    }
}

compose {
    resources {
        publicResClass = true
        packageOfResClass = "github.leavesczy.compose_tetris.resources"
        generateResClass = auto
    }
}
