package ru.voboost.components.button

import android.content.Context
import ru.voboost.components.i18n.Language
import ru.voboost.components.theme.Theme

/**
 * Builds a configured [Button] over the Java [Button.Builder].
 *
 * The returned Button is unattached; add it to a Section via
 * `section.addButton(button)`.
 *
 * @param context  the Android context (required).
 * @param theme    the theme applied to the Button (required).
 * @param language the language applied to the Button (required).
 * @param text     the button text (required).
 * @param style    the button style (required).
 * @param config   optional receiver-lambda applied to [Button.Builder] before build.
 * @return a configured, unattached [Button].
 */
fun button(
    context: Context,
    theme: Theme,
    language: Language,
    text: String,
    style: ButtonStyle = ButtonStyle.SECONDARY,
    config: Button.Builder.() -> Unit = {},
): Button =
    Button.create(context, theme, language, text, style)
        .apply(config)
        .build()
