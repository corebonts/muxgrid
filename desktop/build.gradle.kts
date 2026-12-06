import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.jetbrains.compose)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    jvmToolchain(17)
}

@CacheableTask
abstract class GenerateDesktopBuildInfoTask : DefaultTask() {
    @get:Input
    abstract val versionName: Property<String>

    @get:Input
    abstract val versionCode: Property<Int>

    @get:Input
    @get:Optional
    abstract val buildSha: Property<String>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val pkgDir = outputDir.get().asFile.resolve("io/github/corebonts/muxgrid/desktop")
        pkgDir.mkdirs()
        val sha = buildSha.orNull?.trim()?.ifEmpty { "local" } ?: "local"
        val file = pkgDir.resolve("DesktopBuildInfo.kt")
        file.writeText(
            """
            package io.github.corebonts.muxgrid.desktop

            import io.github.corebonts.muxgrid.core.model.AppBuildInfo

            internal object DesktopBuildInfo {
                const val VERSION_NAME: String = "${versionName.get()}"
                const val VERSION_CODE: Int = ${versionCode.get()}
                const val BUILD_SHA: String = "$sha"

                fun asAppBuildInfo(): AppBuildInfo = AppBuildInfo(
                    versionName = VERSION_NAME,
                    versionCode = VERSION_CODE,
                    buildSha = BUILD_SHA,
                    buildType = "desktop-experimental",
                )
            }
            """.trimIndent() + "\n",
            Charsets.UTF_8,
        )
    }
}

val generateDesktopBuildInfo = tasks.register<GenerateDesktopBuildInfoTask>("generateDesktopBuildInfo") {
    versionName.set("0.10.3")
    versionCode.set(13)
    buildSha.set(
        providers.exec {
            commandLine("git", "rev-parse", "--short=7", "HEAD")
            isIgnoreExitValue = true
        }.standardOutput.asText.map { it.trim().ifEmpty { "local" } },
    )
    outputDir.set(layout.buildDirectory.dir("generated/muxgrid-desktop-info"))
}

sourceSets {
    main {
        kotlin.srcDir(generateDesktopBuildInfo.flatMap { it.outputDir })
    }
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:htsp"))
    implementation(project(":core:data"))
    implementation(project(":core:player-core"))
    implementation(project(":core:designsystem"))
    implementation(project(":feature:tv"))
    implementation(project(":desktop:player"))
    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.swing)
    implementation(libs.jna)
    implementation(libs.jna.platform)

    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

compose.desktop {
    application {
        mainClass = "io.github.corebonts.muxgrid.desktop.MainKt"
        jvmArgs(
            "-Dkotlinx.coroutines.fast.service.loader=false",
        )
        nativeDistributions {
            targetFormats(TargetFormat.Exe, TargetFormat.Msi, TargetFormat.AppImage, TargetFormat.Deb)
            packageName = "MuxGrid"
            packageVersion = "0.10.3"
            description = "MuxGrid Desktop (Experimental) — Native Tvheadend Client"
            vendor = "MuxGrid"
            appResourcesRootDir.set(layout.projectDirectory.dir("resources"))
            modules(
                "java.desktop",
                "java.logging",
                "java.management",
                "java.naming",
                "java.sql",
                "jdk.unsupported",
            )
            linux {
                iconFile.set(project.file("src/main/resources/muxgrid-icon.png"))
            }
            windows {
                iconFile.set(project.file("packaging/muxgrid.ico"))
                menuGroup = "MuxGrid"
                shortcut = true
                perUserInstall = true
                upgradeUuid = "9f43d2a4-5d81-4b97-9b63-6e2b0d89e142"
            }
        }
    }
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
