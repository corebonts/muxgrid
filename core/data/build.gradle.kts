plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
}

kotlin {
    jvmToolchain(17)
    jvm()

    android {
        namespace = "io.github.corebonts.muxgrid.core.data"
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
                api(project(":core:model"))
                implementation(project(":core:htsp"))
                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.androidx.datastore.preferences.core)
                implementation(libs.coil.compose)
                implementation(libs.coil.network.okhttp)
            }
        }
        getByName("androidMain") {
            dependsOn(jvmAndAndroidMain)
            dependencies {
                implementation(libs.kotlinx.coroutines.android)
                implementation(libs.androidx.datastore.preferences)
                implementation(libs.tink.android)
            }
        }
        getByName("jvmMain") {
            dependsOn(jvmAndAndroidMain)
            dependencies {
                implementation(libs.tink)
                implementation(libs.jna)
                implementation(libs.jna.platform)
            }
        }
        val commonTest = getByName("commonTest")
        val jvmAndAndroidTest = create("jvmAndAndroidTest") {
            dependsOn(commonTest)
            dependencies {
                implementation(libs.junit.jupiter)
                implementation(libs.kotlinx.coroutines.test)
            }
        }
        getByName("jvmTest") {
            dependsOn(jvmAndAndroidTest)
            dependencies {
                implementation(libs.tink)
                runtimeOnly(libs.junit.platform.launcher)
            }
        }
        getByName("androidHostTest") {
            dependsOn(jvmAndAndroidTest)
            dependencies {
                implementation(libs.tink.android)
                runtimeOnly(libs.junit.platform.launcher)
            }
        }
    }
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
