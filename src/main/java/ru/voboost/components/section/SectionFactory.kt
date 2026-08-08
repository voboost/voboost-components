package ru.voboost.components.section

import android.content.Context
import ru.voboost.components.i18n.Language
import ru.voboost.components.theme.Theme

/**
 * Builds a configured [Section] over the Java [Section.Builder].
 *
 * The returned Section is unattached; add it to a Panel via
 * `panel.addView(section)` or the Panel Builder's `addSection(section)`.
 *
 * @param context  the Android context (required).
 * @param theme    the theme applied to the Section (required).
 * @param language the language applied to the Section (required).
 * @param title    the localized title map (required).
 * @param config   optional receiver-lambda applied to [Section.Builder] before build.
 * @return a configured, unattached [Section].
 */
fun section(
    context: Context,
    theme: Theme,
    language: Language,
    title: Map<String, String>,
    config: Section.Builder.() -> Unit = {},
): Section = Section.create(context, theme, language, title).apply(config).build()
