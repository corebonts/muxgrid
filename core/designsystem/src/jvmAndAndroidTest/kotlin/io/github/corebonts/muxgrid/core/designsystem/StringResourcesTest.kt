package io.github.corebonts.muxgrid.core.designsystem

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class StringResourcesTest {

    private data class ParsedResources(
        val strings: Map<String, String>,
        val nonTranslatable: Set<String>,
        val plurals: Map<String, Map<String, String>>,
    )

    private val formatSpecRegex = Regex("%(?:(\\d+)\\$)?[-#+ 0,(]*\\d*(?:\\.\\d+)?([a-zA-Z%])")

    private fun resDir(): File {
        val candidates = listOf(
            File("src/androidMain/res"),
            File("core/designsystem/src/androidMain/res"),
            File("src/main/res"),
            File("core/designsystem/src/main/res"),
        )
        return candidates.first { it.isDirectory }
    }

    private fun parseStringsXml(file: File): ParsedResources {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        doc.documentElement.normalize()

        val strings = LinkedHashMap<String, String>()
        val nonTranslatable = HashSet<String>()
        val plurals = LinkedHashMap<String, Map<String, String>>()

        val children = doc.documentElement.childNodes
        for (i in 0 until children.length) {
            val node = children.item(i) as? Element ?: continue
            val name = node.getAttribute("name")
            when (node.tagName) {
                "string" -> {
                    assertTrue(
                        strings.put(name, node.textContent) == null,
                        "Duplicate <string name=\"$name\"> in ${file.path}",
                    )
                    if (node.getAttribute("translatable") == "false") {
                        nonTranslatable += name
                    }
                }
                "plurals" -> {
                    val items = LinkedHashMap<String, String>()
                    val itemNodes = node.getElementsByTagName("item")
                    for (j in 0 until itemNodes.length) {
                        val item = itemNodes.item(j) as Element
                        val qty = item.getAttribute("quantity")
                        assertTrue(
                            items.put(qty, item.textContent) == null,
                            "Duplicate <item quantity=\"$qty\"> in <plurals name=\"$name\"> (${file.path})",
                        )
                    }
                    assertTrue(
                        plurals.put(name, items) == null,
                        "Duplicate <plurals name=\"$name\"> in ${file.path}",
                    )
                }
            }
        }
        return ParsedResources(strings, nonTranslatable, plurals)
    }

    private fun extractPlaceholders(value: String): List<Pair<Int?, String>> =
        formatSpecRegex.findAll(value)
            .filter { it.groupValues[2] != "%" }
            .map { match ->
                val idx = match.groupValues[1].toIntOrNull()
                val type = match.groupValues[2]
                idx to type
            }
            .toList()

    @Test
    fun `default strings xml uses positional format specifiers for multi-arg strings`() {
        val defaultFile = File(resDir(), "values/strings.xml")
        assertTrue(defaultFile.isFile, "Missing canonical values/strings.xml")
        val base = parseStringsXml(defaultFile)
        assertTrue(base.strings.isNotEmpty(), "Canonical values/strings.xml must not be empty")

        for ((name, value) in base.strings) {
            val specs = extractPlaceholders(value)
            if (specs.size >= 2) {
                assertTrue(
                    specs.all { it.first != null },
                    "Multi-arg string '$name' must use positional format specifiers (e.g. %1\$s): $value",
                )
            }
        }
    }

    @Test
    fun `all locale translations match default keys and format specifiers`() {
        val root = resDir()
        val base = parseStringsXml(File(root, "values/strings.xml"))
        val localeDirs = root.listFiles { f -> f.isDirectory && f.name.startsWith("values-") }.orEmpty()
        assertTrue(localeDirs.isNotEmpty(), "Expected at least one locale directory (e.g. values-hu)")

        for (dir in localeDirs) {
            val file = File(dir, "strings.xml")
            if (!file.isFile) continue
            val translated = parseStringsXml(file)

            for ((name, value) in translated.strings) {
                assertTrue(
                    name !in base.nonTranslatable,
                    "Non-translatable string '$name' must not appear in ${file.path}",
                )
                val baseValue = base.strings[name]
                assertTrue(
                    baseValue != null,
                    "Extra/unknown string '$name' in ${file.path} not present in values/strings.xml",
                )
                val baseSpecs = extractPlaceholders(baseValue!!).toSet()
                val transSpecs = extractPlaceholders(value).toSet()
                assertEquals(
                    baseSpecs,
                    transSpecs,
                    "Format specifier mismatch for '$name' in ${file.path}",
                )
            }

            for ((name, items) in translated.plurals) {
                val baseItems = base.plurals[name]
                assertTrue(
                    baseItems != null,
                    "Extra/unknown plural '$name' in ${file.path} not present in values/strings.xml",
                )
                val expectedSpecs = extractPlaceholders(baseItems!!.values.first()).toSet()
                for ((qty, value) in items) {
                    assertEquals(
                        expectedSpecs,
                        extractPlaceholders(value).toSet(),
                        "Format specifier mismatch for plural '$name'[$qty] in ${file.path}",
                    )
                }
            }
        }

        val expectedKeys = base.strings.keys - base.nonTranslatable
        for (locale in listOf("hu", "de", "fr", "es", "pl")) {
            val file = File(root, "values-$locale/strings.xml")
            val translated = parseStringsXml(file)
            assertEquals(expectedKeys, translated.strings.keys, "$file must translate every string")
            assertEquals(base.plurals.keys, translated.plurals.keys, "$file must translate every plural")
            if (locale == "pl") {
                translated.plurals.forEach { (name, quantities) ->
                    assertEquals(setOf("one", "few", "many", "other"), quantities.keys, "$file: $name")
                }
            }
        }
    }

    @Test
    fun `AppLanguageSupport normalizes regional tags to supported locales`() {
        assertEquals("", AppLanguageSupport.normalizeToSupportedTag(""))
        assertEquals("en", AppLanguageSupport.normalizeToSupportedTag("en-US"))
        assertEquals("hu", AppLanguageSupport.normalizeToSupportedTag("hu-HU"))
        assertEquals("hu", AppLanguageSupport.normalizeToSupportedTag("hu"))
        assertEquals("de", AppLanguageSupport.normalizeToSupportedTag("de-DE"))
        assertEquals("fr", AppLanguageSupport.normalizeToSupportedTag("fr-CA"))
        assertEquals("es", AppLanguageSupport.normalizeToSupportedTag("es-MX"))
        assertEquals("pl", AppLanguageSupport.normalizeToSupportedTag("pl-PL"))
        assertEquals("", AppLanguageSupport.normalizeToSupportedTag("ja-JP"))
    }
}
