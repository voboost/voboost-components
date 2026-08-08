package ru.voboost.components.tabs

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.viewinterop.AndroidView
import ru.voboost.components.i18n.Language
import ru.voboost.components.theme.Theme

/**
 * Tabs component for Jetpack Compose.
 *
 * Vertical navigation sidebar with animated selection indicator.
 *
 * @param items List of TabItem representing the tabs
 * @param language Language for localization (Language.EN, Language.RU)
 * @param theme Theme enum value
 * @param value Currently selected tab value
 * @param onValueChange Callback when tab selection changes. The latest callback supplied after
 * recomposition is invoked without recreating the native view.
 */
@Composable
fun Tabs(
    items: List<TabItem>,
    language: Language,
    theme: Theme,
    value: String,
    onValueChange: (String) -> Unit,
) {
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val valueChangeListener =
        remember {
            ru.voboost.components.tabs.Tabs.OnValueChangeListener { value ->
                currentOnValueChange(value)
            }
        }

    AndroidView(
        factory = { context ->
            ru.voboost.components.tabs.Tabs(context).apply {
                setTheme(theme)
                setLanguage(language)
                setItems(items)
                setSelectedValue(value)
                setOnValueChangeListener(valueChangeListener)
            }
        },
        update = { tabsView ->
            // Only update if values actually changed
            if (tabsView.getCurrentTheme() != theme) {
                tabsView.setTheme(theme)
            }
            if (tabsView.getCurrentLanguage() != language) {
                tabsView.setLanguage(language)
            }
            // Always update items and value (no cheap comparison available)
            tabsView.setItems(items)
            tabsView.setSelectedValue(value)
        },
    )
}
