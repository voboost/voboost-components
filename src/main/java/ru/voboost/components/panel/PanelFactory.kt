package ru.voboost.components.panel

import android.content.Context
import ru.voboost.components.i18n.Language
import ru.voboost.components.theme.Theme

/**
 * Builds a configured, unattached [Panel] over the Java [Panel.Builder].
 *
 * The Java Builder takes ownership of the supplied Section Views at a successful build and
 * applies inherited theme/language plus bottom-margin propagation. The returned Panel is not
 * attached to any external parent.
 *
 * Before (Java Builder):
 * ```kotlin
 * val panel = Panel.create(context, Theme.FREE_DARK, Language.EN)
 *     .compact(true)
 *     .addSection(section)
 *     .build()
 * ```
 *
 * After (Kotlin factory):
 * ```kotlin
 * val panel = panel(context, Theme.FREE_DARK, Language.EN) {
 *     compact(true)
 *     addSection(section)
 * }
 * ```
 *
 * @param context  the Android context (required).
 * @param theme    the theme applied to the Panel and inherited by Sections (required).
 * @param language the language applied to the Panel and inherited by Sections (required).
 * @param config   optional receiver-lambda applied to [Panel.Builder] before build.
 * @return a configured, unattached [Panel].
 */
fun panel(
    context: Context,
    theme: Theme,
    language: Language,
    config: Panel.Builder.() -> Unit = {},
): Panel = Panel.create(context, theme, language).apply(config).build()
