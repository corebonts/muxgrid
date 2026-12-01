package io.github.corebonts.muxgrid.core.designsystem

/**
 * One selectable app language entry shown in Settings -> Language.
 *
 * [tag] is an empty string for "System default", or a BCP-47 language tag (e.g. `"en"`, `"hu"`).
 * [nativeName] is `null` for System default (localized via string resource) and the native endonym
 * (e.g. `"English"`, `"Magyar"`) for concrete locales so users can always recognize their language.
 */
data class AppLanguageOption(
    val tag: String,
    val nativeName: String?,
)

/**
 * Platform-neutral catalog of supported per-app UI languages.
 */
object AppLanguageSupport {
    const val TAG_SYSTEM = ""

    /**
     * Supported locales in display order. When adding a new community `values-<tag>/strings.xml`,
     * append an entry here with its native endonym.
     */
    val supportedLanguages: List<AppLanguageOption> = listOf(
        AppLanguageOption(tag = TAG_SYSTEM, nativeName = null),
        AppLanguageOption(tag = "en", nativeName = "English"),
        AppLanguageOption(tag = "hu", nativeName = "Magyar"),
        AppLanguageOption(tag = "de", nativeName = "Deutsch"),
        AppLanguageOption(tag = "fr", nativeName = "Français"),
        AppLanguageOption(tag = "es", nativeName = "Español"),
        AppLanguageOption(tag = "pl", nativeName = "Polski"),
    )

    fun normalizeToSupportedTag(raw: String): String {
        if (raw.isBlank()) return TAG_SYSTEM
        val exact = supportedLanguages.firstOrNull {
            it.tag.isNotEmpty() && it.tag.equals(raw, ignoreCase = true)
        }
        if (exact != null) return exact.tag
        val primary = raw.substringBefore('-').substringBefore('_')
        return supportedLanguages.firstOrNull {
            it.tag.isNotEmpty() && it.tag.equals(primary, ignoreCase = true)
        }?.tag ?: TAG_SYSTEM
    }
}
