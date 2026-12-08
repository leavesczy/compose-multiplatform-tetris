import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.jetbrains.kotlin.jvm)
    alias(libs.plugins.jetbrains.compose.multiplatform)
    alias(libs.plugins.jetbrains.compose.compiler)
}

kotlin {
    jvmToolchain(21)
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
        optIn.set(
            setOf(
                "androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi"
            )
        )
    }
}

dependencies {
    implementation(projects.shared)
    implementation(libs.jetbrains.compose.desktop)
    implementation(libs.jetbrains.compose.material3)
    implementation(libs.jetbrains.compose.material3.window.size)
    implementation(libs.jetbrains.compose.components.resources)
    implementation(libs.jetbrains.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.swing)
}

enum class OS {
    Linux,
    Windows,
    MacOS;
}

val currentOS: OS by lazy {
    val os = System.getProperty("os.name")
    when {
        os.equals("Mac OS X", ignoreCase = true) -> OS.MacOS
        os.startsWith("Win", ignoreCase = true) -> OS.Windows
        os.startsWith("Linux", ignoreCase = true) -> OS.Linux
        else -> error("Unknown OS name: $os")
    }
}

compose.desktop {
    application {
        mainClass = "github.leavesczy.compose_tetris.MainKt"
        val mPackageName = "compose-multiplatform-tetris"
        nativeDistributions {
            includeAllModules = false
            modules = arrayListOf("java.desktop")
            when (currentOS) {
                OS.Windows -> {
                    // Portable folder comes from createReleaseDistributable (jlink runtime).
                    // Avoid TargetFormat.AppImage: packageReleaseAppImage embeds a full JDK.
                    targetFormats(TargetFormat.Exe)
                }

                OS.MacOS -> {
                    targetFormats(TargetFormat.Dmg)
                }

                OS.Linux -> {
                    targetFormats(TargetFormat.Deb, TargetFormat.Rpm)
                }
            }
            packageName = mPackageName
            packageVersion = "1.0.0"
            description = mPackageName
            copyright = "© 2021 leavesczy. All rights reserved."
            vendor = "leavesczy"
            val resourcesDir = project.file("src/main/resources")
            windows {
                menuGroup = packageName
                dirChooser = true
                perUserInstall = true
                shortcut = true
                menu = true
                upgradeUuid = "4932C697-C420-4993-8A48-AEDA854A8895"
                iconFile.set(resourcesDir.resolve("windows_launch_icon.ico"))
                installationPath = packageName
            }
            macOS {
                bundleID = mPackageName
                setDockNameSameAsPackageName = true
                appStore = false
                iconFile.set(resourcesDir.resolve("macos_launch_icon.icns"))
            }
            linux {
                shortcut = true
                menuGroup = packageName
                iconFile.set(resourcesDir.resolve("linux_launch_icon.png"))
            }
        }
        buildTypes.release {
            proguard {
                isEnabled.set(true)
                obfuscate.set(true)
                // Compose/Kotlin bytecode breaks under ProGuard optimize (VerifyError).
                optimize.set(false)
                joinOutputJars.set(true)
                version.set("7.7.0")
                configurationFiles.from("proguard-rules.pro")
            }
        }
    }
}
