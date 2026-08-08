package ru.voboost.components.radio

import android.content.Context
import ru.voboost.components.i18n.Language
import ru.voboost.components.theme.Theme

/**
 * Builds a configured [Radio] over the Java [Radio.Builder].
 *
 * The returned Radio is unattached; add it to a Section via
 * `section.addRadio(radio)`.
 *
 * @param context       the Android context (required).
 * @param theme         the theme applied to the Radio (required).
 * @param language      the language applied to the Radio (required).
 * @param buttons       the RadioButton list (required).
 * @param selectedValue the initially selected value (required).
 * @param config        optional receiver-lambda applied to [Radio.Builder] before build.
 * @return a configured, unattached [Radio].
 */
fun radio(
    context: Context,
    theme: Theme,
    language: Language,
    buttons: List<RadioButton>,
    selectedValue: String,
    config: Radio.Builder.() -> Unit = {},
): Radio =
    Radio.create(context, theme, language, buttons, selectedValue)
        .apply(config)
        .build()
