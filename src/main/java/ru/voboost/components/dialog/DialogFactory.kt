package ru.voboost.components.dialog

import android.content.Context
import ru.voboost.components.theme.Theme

/**
 * Builds a configured [Dialog] over the Java [Dialog.Builder].
 *
 * Confirm defaults to [ru.voboost.components.button.ButtonStyle.PRIMARY] and cancel to
 * [ru.voboost.components.button.ButtonStyle.SECONDARY]; a button is absent until its
 * `confirmButton`/`cancelButton` method is called. The returned Dialog is configured but
 * `show()` is never called.
 *
 * @param context the Android context (required).
 * @param theme   the theme applied to the Dialog (required).
 * @param config  optional receiver-lambda applied to [Dialog.Builder] before build.
 * @return a configured [Dialog] that has not been shown.
 */
fun dialog(
    context: Context,
    theme: Theme,
    config: Dialog.Builder.() -> Unit = {},
): Dialog = Dialog.create(context, theme).apply(config).build()
