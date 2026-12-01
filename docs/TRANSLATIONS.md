# Translating MuxGrid

MuxGrid uses one XML file per language. The build uses these files for Android resources and generates the desktop string catalog from them.

## Where Strings Live

- **Canonical English source:** `core/designsystem/src/androidMain/res/values/strings.xml`
- **Existing translations:**
  - Hungarian (`hu`): `core/designsystem/src/androidMain/res/values-hu/strings.xml`
  - German (`de`): `core/designsystem/src/androidMain/res/values-de/strings.xml`
  - French (`fr`): `core/designsystem/src/androidMain/res/values-fr/strings.xml`
  - Spanish (`es`): `core/designsystem/src/androidMain/res/values-es/strings.xml`
  - Polish (`pl`): `core/designsystem/src/androidMain/res/values-pl/strings.xml`
- **Non-translatable brand name:** `app/src/main/res/values/strings.xml` (`app_name` is marked `translatable="false"` — do not translate it).

## Adding a New Language

1. Copy `core/designsystem/src/androidMain/res/values/strings.xml` to:
   ```text
   core/designsystem/src/androidMain/res/values-<locale qualifier>/strings.xml
   ```
   Examples: `values-de`, `values-fr`, `values-es`, `values-pt-rBR`, `values-pl`.
2. Translate the text inside `<string>` and `<plurals>` elements.
3. Register the new language with its **native endonym** in `AppLanguageSupport.supportedLanguages` ([AppLanguageSupport.kt](../core/designsystem/src/jvmAndAndroidMain/kotlin/io/github/corebonts/muxgrid/core/designsystem/AppLanguageSupport.kt)), e.g.:
   ```kotlin
   AppLanguageOption(tag = "de", nativeName = "Deutsch"),
   ```
   - Registering it in the shared list makes it selectable in **Settings → General → Language** on Android and desktop.
4. Add the BCP 47 tag to [`app/src/main/res/xml/locale_config.xml`](../app/src/main/res/xml/locale_config.xml) for Android 13+ per-app language settings.

## Translation Guidelines

- **Keep placeholders intact:** Preserve positional placeholders such as `%1$s`, `%2$d`, and escaped percent signs (`%%`). You may reorder `%1$s` and `%2$s` to match your language's grammar, but never change their index or type.
- **XML escaping:** Escape apostrophes as `\'`, double quotes as `\"`, and ampersands as `&amp;`.
- **Plurals:** Include the plural `<item quantity="...">` categories required by your language (see the [CLDR Plural Rules](https://cldr.unicode.org/index/cldr-spec/plural-rules)).
- **10-ft TV & compact badges:** Keep navigation tabs (`nav_*`), filter chips (`live_filter_*`), and status badges (`recordings_status_*`, `live_badge`) concise so they fit cleanly on both phones and Android TV screens.
- **What stays in English:**
  - Brand and protocol names: `MuxGrid`, `Tvheadend`, `HTSP`, `HTTP`, `EPG`, `DVR`, `PiP`.
  - **Debug Info** and **Playback Info** clipboard export text (kept in English so GitHub issue reports remain readable by maintainers).
  - Bundled third-party license texts (`LICENSE`, `licenses/gpl-3.0.txt`).

## Validating a Translation Locally

Run the JVM string resource tests and Android Lint. The tests check XML well-formedness, duplicate keys, placeholder parity, and the generated desktop catalog.

```bash
./gradlew :core:designsystem:jvmTest :app:lintDebug
```

Before opening a pull request, run the full CI check:

```bash
./gradlew test assembleDebug
```
