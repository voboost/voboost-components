package ru.voboost.components.tabs

import android.content.Context
import ru.voboost.components.i18n.Language
import ru.voboost.components.theme.Theme

/**
 * Builds a configured, unattached [Tabs] View over the Java [Tabs.Builder].
 *
 * The Builder validates at build time: items must be non-empty with unique values, and
 * [selectedValue] must exist among them. On success an unattached [Tabs] is returned.
 *
 * Before (Java Builder):
 * ```kotlin
 * val tabs = Tabs.create(context, theme, language, items)
 *     .selectedValue("settings")
 *     .topPadding(50)
 *     .build()
 * ```
 *
 * After (Kotlin factory):
 * ```kotlin
 * val tabs = tabs(context, theme, language, items, selectedValue = "settings") {
 *     topPadding(50)
 *     animationsEnabled(false)
 * }
 * ```
 *
 * @param context        the Android context (required).
 * @param theme          the theme applied to the Tabs (required).
 * @param language       the language applied to the Tabs (required).
 * @param items          the TabItem list (non-empty, unique values; validated at build time).
 * @param selectedValue  the value of the tab to select (must exist among items).
 * @param onValueChange  optional consumer value-change callback.
 * @param config         optional receiver-lambda applied to [Tabs.Builder] before build.
 * @return a configured, unattached [Tabs].
 */
fun tabs(
    context: Context,
    theme: Theme,
    language: Language,
    items: List<TabItem>,
    selectedValue: String,
    onValueChange: ((String) -> Unit)? = null,
    config: Tabs.Builder.() -> Unit = {},
): Tabs {
    val builder =
        Tabs.create(context, theme, language, items)
            .selectedValue(selectedValue)
    if (onValueChange != null) {
        builder.onValueChange { value -> onValueChange(value) }
    }
    builder.apply(config)
    return builder.build()
}
