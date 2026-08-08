package ru.voboost.components.panel

import ru.voboost.components.i18n.Language
import ru.voboost.components.theme.Theme

/**
 * Extension function to add a Section to Panel with DSL-style configuration.
 *
 * Usage:
 * ```kotlin
 * val panel = Panel(context).apply { setTheme(theme) }
 * panel.addSection(
 *     title = mapOf("en" to "Language", "ru" to "Язык"),
 *     theme = Theme.FREE_LIGHT,
 *     language = Language.EN
 * ) {
 *     val radio = Radio(context).apply { ... }
 *     addView(radio)
 * }
 * ```
 *
 * @param title Section title as language map
 * @param theme Theme for the section
 * @param language Language for the section
 * @param content Lambda to configure the section (add children, etc.)
 * @return The created and added Section
 */
fun ru.voboost.components.panel.Panel.addSection(
    title: Map<String, String>,
    theme: Theme,
    language: Language,
    content: ru.voboost.components.section.Section.() -> Unit,
): ru.voboost.components.section.Section {
    val section =
        ru.voboost.components.section.Section(context).apply {
            setTitle(title)
            content()
        }
    addView(section)
    // The Panel attach hook owns inherited state. The explicit arguments are fallbacks for an
    // otherwise unconfigured Panel, so the Section is never initialized twice on attachment.
    if (currentTheme == null) {
        section.setTheme(theme)
    }
    if (currentLanguage == null) {
        section.setLanguage(language)
    }
    return section
}

/**
 * Extension function to add a pre-configured Section to Panel.
 *
 * Usage:
 * ```kotlin
 * val panel = Panel(context).apply { setTheme(theme) }
 * val section = Section(context).apply { ... }
 * panel.addSection(section)
 * ```
 *
 * @param section The Section to add
 * @return The added Section
 */
fun ru.voboost.components.panel.Panel.addSection(
    section: ru.voboost.components.section.Section,
): ru.voboost.components.section.Section {
    addView(section)
    return section
}

/**
 * Adds a [Section] to this Panel via a receiver-lambda DSL over [Section.Builder].
 *
 * Required theme and language are passed directly. The optional [title] is forwarded to the
 * Builder when non-null. Everything else is configured inside [config] by calling Builder
 * methods on `this` (titleCheckbox, infoText, paddingTop, etc.).
 *
 * Before (Java Builder):
 * ```kotlin
 * val section = addSection(
 *     Section.create(context, Theme.FREE_DARK, Language.EN, titleMap)
 *         .titleCheckbox(true)
 *         .infoText(infoMap)
 *         .build(),
 * )
 * ```
 *
 * After (Kotlin DSL):
 * ```kotlin
 * val section = addSection(Theme.FREE_DARK, Language.EN, titleMap) {
 *     titleCheckbox(true)
 *     infoText(infoMap)
 * }
 * ```
 *
 * @param theme Required theme.
 * @param language Required language.
 * @param title Optional section title as a language map (Builder requires a title; null uses
 *   an empty map).
 * @param config Optional receiver-lambda applied to [Section.Builder] before build.
 * @return The built and added [Section].
 */
fun ru.voboost.components.panel.Panel.addSection(
    theme: Theme,
    language: Language,
    title: Map<String, String>? = null,
    config: ru.voboost.components.section.Section.Builder.() -> Unit = {},
): ru.voboost.components.section.Section {
    val builder =
        ru.voboost.components.section.Section.create(context, theme, language, title ?: emptyMap())
    builder.apply(config)
    val result = builder.build()
    return addSection(result)
}
