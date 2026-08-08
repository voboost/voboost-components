package ru.voboost.components.screen

import android.content.Context
import ru.voboost.components.i18n.Language
import ru.voboost.components.panel.Panel
import ru.voboost.components.tabs.TabItem
import ru.voboost.components.tabs.tabs
import ru.voboost.components.theme.Theme

/**
 * Builds a configured, unattached [Screen] over the Java [Screen.Builder].
 *
 * The Builder validates at build time: tabs must be non-null, panel count must equal tab count.
 * The returned [Screen] is unattached.
 *
 * Before (Java Builder):
 * ```kotlin
 * val tabs = Tabs.create(context, theme, language, items)
 *     .selectedValue("settings").build()
 * val screen = Screen.create(context, theme, language)
 *     .tabs(tabs)
 *     .panels(panels.toTypedArray())
 *     .build()
 * ```
 *
 * After (Kotlin factory):
 * ```kotlin
 * val screen = screen(
 *     context, theme, language,
 *     panels = panelsList,
 *     tabItems = items,
 *     selectedTabValue = "settings",
 * ) {
 *     offsets(175, 50, 0)
 *     animationsEnabled(false)
 * }
 * ```
 *
 * @param context         the Android context (required).
 * @param theme           the theme applied to the Screen and inherited by descendants (required).
 * @param language        the language applied to the Screen and inherited by descendants (required).
 * @param panels          the Panel list (count must equal tabItems count; validated at build time).
 * @param tabItems        the TabItem list (non-empty, unique values; validated at build time).
 * @param selectedTabValue the value of the tab to select (must exist among tabItems).
 * @param onTabChange     optional tab value-change callback.
 * @param config          optional receiver-lambda applied to [Screen.Builder] before build.
 * @return a configured, unattached [Screen].
 */
fun screen(
    context: Context,
    theme: Theme,
    language: Language,
    panels: List<Panel>,
    tabItems: List<TabItem>,
    selectedTabValue: String,
    onTabChange: ((String) -> Unit)? = null,
    config: Screen.Builder.() -> Unit = {},
): Screen {
    val tabs = tabs(context, theme, language, tabItems, selectedTabValue, onTabChange)
    return Screen.create(context, theme, language)
        .tabs(tabs)
        .panels(panels.toTypedArray())
        .apply(config)
        .build()
}
