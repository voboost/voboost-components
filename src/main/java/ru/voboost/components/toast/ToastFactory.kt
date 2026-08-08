package ru.voboost.components.toast

import android.content.Context
import ru.voboost.components.theme.Theme

/**
 * Builds a hidden, unattached [Toast] over the Java [Toast.Builder].
 *
 * Default duration is `ToastAnimation.DURATION_SHORT` and the close button defaults to false.
 * The returned Toast is hidden and never shown; a host such as
 * [ru.voboost.components.screen.Screen] owns attach/show and removal.
 *
 * @param context the Android context (required).
 * @param theme    the theme applied to the Toast (required).
 * @param text     the message text (required).
 * @param config   optional receiver-lambda applied to [Toast.Builder] before build.
 * @return a hidden, unattached [Toast].
 */
fun toast(
    context: Context,
    theme: Theme,
    text: String,
    config: Toast.Builder.() -> Unit = {},
): Toast = Toast.create(context, theme, text).apply(config).build()
