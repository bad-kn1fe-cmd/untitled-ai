import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    jvmToolchain(17)

    jvm("desktop") {
        compilerOptions {
            freeCompilerArgs.add("-Xexpect-actual-classes")
        }
    }

    sourceSets {
        val desktopMain by getting {
            dependencies {
                implementation(project(":shared"))
                implementation(compose.desktop.currentOs)
                implementation(libs.jetbrains.compose.material3)
                implementation(libs.jetbrains.compose.material.icons.core)
                implementation(libs.jetbrains.compose.material.icons.extended)
                implementation(libs.jetbrains.compose.components.resources)
                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.kotlinx.coroutines.swing)
                implementation(libs.org.json)
            }
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "com.example.desktop.resources"
    generateResClass = always
}

compose.desktop {
    application {
        mainClass = "com.example.desktop.MainKt"

        nativeDistributions {
            targetFormats(
                TargetFormat.Msi,
                TargetFormat.Exe,
                TargetFormat.Deb,
                TargetFormat.AppImage,
                TargetFormat.Rpm
            )
            packageName = "UntitledAI"
            packageVersion = "1.1.0"
            description = "Untitled AI - Open-source multiplatform AI roleplay engine"
            vendor = "UntitledAI"
            copyright = "Copyright (c) 2026 UntitledAI"

            modules("java.sql", "java.desktop", "java.net.http", "java.logging", "jdk.crypto.ec")

            windows {
                menuGroup = "Untitled AI"
                upgradeUuid = "8f4b2c1d-5e6a-4b9c-8d7e-1a2b3c4d5e6f"
                shortcut = true
                dirChooser = true
            }

            linux {
                packageName = "untitled-ai"
                debMaintainer = "untitled-ai@example.com"
                menuGroup = "Utility"
                appCategory = "Utility"
                shortcut = true
            }
        }
    }
}
