package ru.voboost.components.panel

import androidx.compose.runtime.Composable
import androidx.compose.ui.viewinterop.AndroidView
import ru.voboost.components.i18n.Language
import ru.voboost.components.theme.Theme

/**
 * Panel component for Jetpack Compose.
 *
 * A transparent vertical container for grouping Section components. Panel does not provide
 * scrolling — vertical scrolling is the responsibility of the surrounding ScreenView in Screen.
 *
 * Note: For adding children, use the Java API or create extension functions.
 * Example:
 * ```kotlin
 * val panel = Panel(context).apply { setTheme(theme); setLanguage(language) }
 * val section = Section(context).apply { ... }
 * panel.addView(section)
 * ```
 *
 * @param theme Theme enum value
 * @param language Language enum value (default: EN)
 */
@Composable
fun Panel(
    theme: Theme,
    language: Language = Language.EN,
) {
    AndroidView(
        factory = { context ->
            ru.voboost.components.panel.Panel(context).apply {
                setTheme(theme)
                setLanguage(language)
            }
        },
        update = { panelView ->
            panelView.setTheme(theme)
            panelView.setLanguage(language)
        },
    )
}
