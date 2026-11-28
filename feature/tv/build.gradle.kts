plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.jetbrains.compose)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    jvmToolchain(17)
    jvm()

    android {
        namespace = "io.github.corebonts.muxgrid.feature.tv"
        compileSdk {
            version = release(37) {
                minorApiLevel = 2
            }
        }
        minSdk = 28
        withHostTestBuilder {}
    }

    sourceSets {
        val commonMain = getByName("commonMain")
        val jvmAndAndroidMain = create("jvmAndAndroidMain") {
            dependsOn(commonMain)
            dependencies {
                implementation(project(":core:model"))
                implementation(project(":core:data"))
                implementation(project(":core:player-core"))
                implementation(project(":core:designsystem"))
                implementation(compose.runtime)
                implementation(compose.ui)
                implementation(compose.foundation)
                implementation(compose.material3)
                implementation(libs.coil.compose)
            }
        }
        getByName("androidMain") {
            dependsOn(jvmAndAndroidMain)
            dependencies {
                implementation(project(":core:player"))
                implementation(libs.androidx.activity.compose)
                implementation(libs.androidx.lifecycle.runtime.compose)
            }
        }
        getByName("jvmMain") {
            dependsOn(jvmAndAndroidMain)
        }
        val commonTest = getByName("commonTest")
        val jvmAndAndroidTest = create("jvmAndAndroidTest") {
            dependsOn(commonTest)
            dependencies {
                implementation(libs.junit.jupiter)
            }
        }
        getByName("jvmTest") {
            dependsOn(jvmAndAndroidTest)
            dependencies {
                runtimeOnly(libs.junit.platform.launcher)
            }
        }
        getByName("androidHostTest") {
            dependsOn(jvmAndAndroidTest)
            dependencies {
                runtimeOnly(libs.junit.platform.launcher)
            }
        }
    }
}

composeCompiler {
    stabilityConfigurationFiles.add(rootProject.layout.projectDirectory.file("compose_compiler_config.conf"))
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
