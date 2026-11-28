import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.w3c.dom.Element
import javax.xml.parsers.DocumentBuilderFactory

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.jetbrains.compose)
    alias(libs.plugins.kotlin.compose)
}

@CacheableTask
abstract class GenerateMuxGridStringsTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val resDir: DirectoryProperty

    @get:OutputDirectory
    abstract val commonOutputDir: DirectoryProperty

    @get:OutputDirectory
    abstract val androidOutputDir: DirectoryProperty

    @get:OutputDirectory
    abstract val jvmOutputDir: DirectoryProperty

    @get:OutputDirectory
    abstract val jvmResourcesOutputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val inputRoot = resDir.get().asFile
        val defaultXml = inputRoot.resolve("values/strings.xml")
        require(defaultXml.isFile) { "Missing canonical ${defaultXml.absolutePath}" }

        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(defaultXml)
        doc.documentElement.normalize()

        val stringNames = ArrayList<String>()
        val pluralNames = ArrayList<String>()
        val children = doc.documentElement.childNodes
        for (i in 0 until children.length) {
            val el = children.item(i) as? Element ?: continue
            val name = el.getAttribute("name").trim()
            if (name.isEmpty()) continue
            when (el.tagName) {
                "string" -> stringNames.add(name)
                "plurals" -> pluralNames.add(name)
            }
        }

        val pkgPath = "io/github/corebonts/muxgrid/core/designsystem"

        val commonFile = commonOutputDir.get().asFile.resolve("$pkgPath/MuxGridRes.kt")
        commonFile.parentFile.mkdirs()
        commonFile.writeText(buildCommonSource(stringNames, pluralNames), Charsets.UTF_8)

        val androidFile = androidOutputDir.get().asFile.resolve("$pkgPath/MuxGridRes.android.kt")
        androidFile.parentFile.mkdirs()
        androidFile.writeText(buildAndroidSource(stringNames, pluralNames), Charsets.UTF_8)

        val jvmFile = jvmOutputDir.get().asFile.resolve("$pkgPath/MuxGridRes.jvm.kt")
        jvmFile.parentFile.mkdirs()
        jvmFile.writeText(buildJvmSource(stringNames, pluralNames), Charsets.UTF_8)

        val jvmResRoot = jvmResourcesOutputDir.get().asFile.resolve("muxgrid_strings")
        if (jvmResRoot.exists()) jvmResRoot.deleteRecursively()
        val valueDirs = inputRoot.listFiles { f ->
            f.isDirectory && (f.name == "values" || f.name.startsWith("values-"))
        }.orEmpty()
        for (dir in valueDirs) {
            val stringsXml = dir.resolve("strings.xml")
            if (stringsXml.isFile) {
                val target = jvmResRoot.resolve("${dir.name}/strings.xml")
                target.parentFile.mkdirs()
                stringsXml.copyTo(target, overwrite = true)
            }
        }
    }

    private fun buildCommonSource(strings: List<String>, plurals: List<String>): String = buildString {
        appendLine("// Generated from androidMain/res/values/strings.xml — do not edit manually.")
        appendLine("package io.github.corebonts.muxgrid.core.designsystem")
        appendLine()
        appendLine("import androidx.compose.runtime.Composable")
        appendLine()
        appendLine("expect class MuxStringId")
        appendLine()
        appendLine("expect class MuxPluralId")
        appendLine()
        appendLine("expect object MuxGridRes {")
        appendLine("    object string {")
        strings.forEach { name -> appendLine("        val $name: MuxStringId") }
        appendLine("    }")
        appendLine("    object plurals {")
        plurals.forEach { name -> appendLine("        val $name: MuxPluralId") }
        appendLine("    }")
        appendLine("}")
        appendLine()
        appendLine("@Composable")
        appendLine("expect fun muxStringResource(id: MuxStringId): String")
        appendLine()
        appendLine("@Composable")
        appendLine("expect fun muxStringResource(id: MuxStringId, vararg formatArgs: Any): String")
        appendLine()
        appendLine("@Composable")
        appendLine("expect fun muxPluralStringResource(id: MuxPluralId, count: Int, vararg formatArgs: Any): String")
    }

    private fun buildAndroidSource(strings: List<String>, plurals: List<String>): String = buildString {
        appendLine("// Generated from androidMain/res/values/strings.xml — do not edit manually.")
        appendLine("package io.github.corebonts.muxgrid.core.designsystem")
        appendLine()
        appendLine("import androidx.compose.runtime.Composable")
        appendLine("import androidx.compose.ui.res.pluralStringResource")
        appendLine("import androidx.compose.ui.res.stringResource")
        appendLine()
        appendLine("actual typealias MuxStringId = Int")
        appendLine("actual typealias MuxPluralId = Int")
        appendLine()
        appendLine("actual object MuxGridRes {")
        appendLine("    actual object string {")
        strings.forEach { name -> appendLine("        actual val $name: MuxStringId get() = R.string.$name") }
        appendLine("    }")
        appendLine("    actual object plurals {")
        plurals.forEach { name -> appendLine("        actual val $name: MuxPluralId get() = R.plurals.$name") }
        appendLine("    }")
        appendLine("}")
        appendLine()
        appendLine("@Composable")
        appendLine("actual fun muxStringResource(id: MuxStringId): String = stringResource(id)")
        appendLine()
        appendLine("@Composable")
        appendLine("actual fun muxStringResource(id: MuxStringId, vararg formatArgs: Any): String =")
        appendLine("    stringResource(id, *formatArgs)")
        appendLine()
        appendLine("@Composable")
        appendLine("actual fun muxPluralStringResource(id: MuxPluralId, count: Int, vararg formatArgs: Any): String =")
        appendLine("    pluralStringResource(id, count, *formatArgs)")
    }

    private fun buildJvmSource(strings: List<String>, plurals: List<String>): String = buildString {
        appendLine("// Generated from androidMain/res/values/strings.xml — do not edit manually.")
        appendLine("package io.github.corebonts.muxgrid.core.designsystem")
        appendLine()
        appendLine("import androidx.compose.runtime.Composable")
        appendLine("import androidx.compose.runtime.Immutable")
        appendLine()
        appendLine("@Immutable")
        appendLine("actual class MuxStringId(val index: Int) {")
        appendLine("    override fun equals(other: Any?): Boolean = other is MuxStringId && other.index == index")
        appendLine("    override fun hashCode(): Int = index")
        appendLine("}")
        appendLine()
        appendLine("@Immutable")
        appendLine("actual class MuxPluralId(val index: Int) {")
        appendLine("    override fun equals(other: Any?): Boolean = other is MuxPluralId && other.index == index")
        appendLine("    override fun hashCode(): Int = index")
        appendLine("}")
        appendLine()
        appendLine("internal object MuxGridStringIndex {")
        appendLine("    val stringKeys: Array<String> = arrayOf(")
        strings.forEach { name -> appendLine("        \"$name\",") }
        appendLine("    )")
        appendLine("    val pluralKeys: Array<String> = arrayOf(")
        plurals.forEach { name -> appendLine("        \"$name\",") }
        appendLine("    )")
        appendLine("}")
        appendLine()
        appendLine("actual object MuxGridRes {")
        appendLine("    actual object string {")
        strings.forEachIndexed { idx, name -> appendLine("        actual val $name: MuxStringId = MuxStringId($idx)") }
        appendLine("    }")
        appendLine("    actual object plurals {")
        plurals.forEachIndexed { idx, name -> appendLine("        actual val $name: MuxPluralId = MuxPluralId($idx)") }
        appendLine("    }")
        appendLine("}")
        appendLine()
        appendLine("@Composable")
        appendLine("actual fun muxStringResource(id: MuxStringId): String =")
        appendLine("    DesktopStringResources.resolve(LocalDesktopLocaleTag.current, id)")
        appendLine()
        appendLine("@Composable")
        appendLine("actual fun muxStringResource(id: MuxStringId, vararg formatArgs: Any): String =")
        appendLine("    DesktopStringResources.resolve(LocalDesktopLocaleTag.current, id, *formatArgs)")
        appendLine()
        appendLine("@Composable")
        appendLine("actual fun muxPluralStringResource(id: MuxPluralId, count: Int, vararg formatArgs: Any): String =")
        appendLine("    DesktopStringResources.resolvePlural(LocalDesktopLocaleTag.current, id, count, *formatArgs)")
    }
}

val generateMuxGridStrings = tasks.register<GenerateMuxGridStringsTask>("generateMuxGridStrings") {
    resDir.set(layout.projectDirectory.dir("src/androidMain/res"))
    commonOutputDir.set(layout.buildDirectory.dir("generated/muxgrid-res/jvmAndAndroidMain"))
    androidOutputDir.set(layout.buildDirectory.dir("generated/muxgrid-res/androidMain"))
    jvmOutputDir.set(layout.buildDirectory.dir("generated/muxgrid-res/jvmMain"))
    jvmResourcesOutputDir.set(layout.buildDirectory.dir("generated/muxgrid-res/jvmResources"))
}

kotlin {
    jvmToolchain(17)
    jvm()

    android {
        namespace = "io.github.corebonts.muxgrid.core.designsystem"
        compileSdk {
            version = release(37) {
                minorApiLevel = 2
            }
        }
        minSdk = 28
        androidResources {
            enable = true
        }
        withHostTestBuilder {}.configure {
            isIncludeAndroidResources = true
        }
    }

    sourceSets {
        val commonMain = getByName("commonMain")
        val jvmAndAndroidMain = create("jvmAndAndroidMain") {
            dependsOn(commonMain)
            kotlin.srcDir(generateMuxGridStrings.flatMap { it.commonOutputDir })
            dependencies {
                implementation(project(":core:model"))
                api(compose.runtime)
                api(compose.ui)
                api(compose.foundation)
                api(compose.material3)
                api(libs.coil.compose)
            }
        }
        getByName("androidMain") {
            dependsOn(jvmAndAndroidMain)
            kotlin.srcDir(generateMuxGridStrings.flatMap { it.androidOutputDir })
            dependencies {
                implementation(libs.androidx.lifecycle.runtime.compose)
                implementation(libs.androidx.activity.compose)
            }
        }
        getByName("jvmMain") {
            dependsOn(jvmAndAndroidMain)
            kotlin.srcDir(generateMuxGridStrings.flatMap { it.jvmOutputDir })
            resources.srcDir(generateMuxGridStrings.flatMap { it.jvmResourcesOutputDir })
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
