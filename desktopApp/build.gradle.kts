import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(project(":shared"))

    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation("net.java.dev.jna:jna:5.15.0")
    implementation("net.java.dev.jna:jna-platform:5.15.0")

    implementation(libs.compose.uiToolingPreview)
}

compose.desktop {
    application {
        mainClass = "com.nadinee.christmasmagic.desktop.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Exe)
            packageName = "Christmas Magic Desktop"
            packageVersion = "1.0.0"
            description = "Новогодний оверлей для рабочего стола"
            vendor = "Nadineenik"
            includeAllModules = true

            windows {
                menu = true
                menuGroup = "Christmas Magic Desktop"
                shortcut = true
                dirChooser = true
                perUserInstall = true
                upgradeUuid = "8b3f9d1a-4c2e-4f87-9a61-5e2b0d7c4a19"
                iconFile.set(project.file("src/main/resources/icon.ico"))
            }
        }
    }
}
