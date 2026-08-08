package ru.voboost.components.section

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.viewinterop.AndroidView
import ru.voboost.components.i18n.Language
import ru.voboost.components.theme.Theme

/**
 * Data class for a single content block in the info popup.
 */
data class SectionPopupBlock(
    val title: Map<String, String>? = null,
    val text: Map<String, String>,
)

private fun ru.voboost.components.section.Section.updatePopupContent(
    infoText: Map<String, String>?,
    infoBlocks: List<SectionPopupBlock>?,
) {
    when {
        infoText != null -> setPopupText(infoText)
        infoBlocks != null ->
            setPopupText(
                infoBlocks.map { block ->
                    ru.voboost.components.section.Section.PopupBlock(block.title, block.text)
                },
            )
        else -> clearPopupText()
    }
}

/**
 * Section component for Jetpack Compose.
 *
 * A titled container with rounded corners that can contain child views.
 * Wraps the Java ViewGroup-based Section component.
 *
 * ## Usage Examples
 *
 * ### Option 1: Using the Section Compose Wrapper
 * ```kotlin
 * val theme = Theme.FREE_LIGHT
 * Section(
 *     title = mapOf("en" to "Settings", "ru" to "Настройки"),
 *     language = Language.EN,
 *     theme = Theme.FREE_LIGHT
 * ) { section ->
 *     // Add child using extension functions (recommended)
 *     section.addRadio(
 *         buttons = listOf(...),
 *         selectedValue = "en",
 *         theme = theme,
 *         language = Language.EN
 *     ) { newValue -> /* handle change */ }
 *
 *     // Or add child directly
 *     val button = Button(context).apply { ... }
 *     section.addView(button)
 * }
 * ```
 *
 * ### Option 2: Using Panel.addSection() Extension (Recommended)
 * ```kotlin
 * panel.addSection(
 *     title = mapOf("en" to "Settings"),
 *     theme = Theme.FREE_LIGHT,
 *     language = Language.EN
 * ) { section ->
 *     section.addRadio(
 *         buttons = listOf(...),
 *         selectedValue = "en",
 *         theme = theme,
 *         language = Language.EN
 *     )
 * }
 * ```
 *
 * ### Option 3: Direct Java View Creation (for special cases)
 * ```kotlin
 * val section = ru.voboost.components.section.Section(context).apply {
 *     setTheme(theme)
 *     setLanguage(language)
 *     setTitle(title)
 * }
 * section.addView(childView)
 * ```
 *
 * ## Integration with Panel
 *
 * Section components are typically added to Panel containers:
 * ```kotlin
 * Panel(context).apply {
 *     setTheme(theme)
 *     setLanguage(language)
 *     // Scrolling is provided by the surrounding Screen (via ScreenView), not by Panel
 *     addSection(title = mapOf("en" to "Section 1", "ru" to "Раздел 1"), theme = theme, language = language) { ... }
 *     addSection(title = mapOf("en" to "Section 2", "ru" to "Раздел 2"), theme = theme, language = language) { ... }
 * }
 * ```
 *
 * ## Theme and Language Propagation
 *
 * Section automatically propagates theme and language to child components:
 * ```kotlin
 * Section(
 *     title = mapOf("en" to "Settings"),
 *     language = Language.EN,
 *     theme = Theme.FREE_LIGHT
 * ) { section ->
 *     // Child components will receive theme and language from Section
 *     section.addRadio(
 *         buttons = listOf(...),
 *         selectedValue = "en",
 *         theme = Theme.FREE_LIGHT,
 *         language = Language.EN
 *     )
 * }
 * ```
 *
 * @param title Map of language code to localized title text
 * @param language Language enum value for localization (default: EN)
 * @param theme Theme enum value
 * @param titleChecked Initial checked state for title-checkbox (null = disabled)
 * @param onTitleCheckedChange Latest callback when title-checkbox is toggled; null clears it
 * @param infoText Single info text block (null = no info icon)
 * @param infoBlocks Multiple info text blocks; ignored when infoText is non-null
 * @param content Lambda that receives the Section ViewGroup to add child views
 */
@Composable
fun Section(
    title: Map<String, String>,
    language: Language,
    theme: Theme,
    titleChecked: Boolean? = null,
    onTitleCheckedChange: ((Boolean) -> Unit)? = null,
    infoText: Map<String, String>? = null,
    infoBlocks: List<SectionPopupBlock>? = null,
    content: ((ru.voboost.components.section.Section) -> Unit)? = null,
) {
    val currentOnTitleCheckedChange = rememberUpdatedState(onTitleCheckedChange)
    val titleCheckedChangeListener =
        remember {
            ru.voboost.components.section.Section.OnTitleCheckedChangeListener {
                currentOnTitleCheckedChange.value?.invoke(it)
            }
        }

    AndroidView(
        factory = { context ->
            ru.voboost.components.section.Section(context).apply {
                setTheme(theme)
                setLanguage(language)
                setTitle(title)
                updatePopupContent(infoText, infoBlocks)
                if (titleChecked != null) {
                    setTitleCheckbox(
                        titleChecked,
                        if (onTitleCheckedChange != null) titleCheckedChangeListener else null,
                    )
                }
                content?.invoke(this)
            }
        },
        update = { sectionView ->
            sectionView.setTheme(theme)
            sectionView.setLanguage(language)
            sectionView.setTitle(title)
            sectionView.updatePopupContent(infoText, infoBlocks)
            if (titleChecked != null) {
                sectionView.setOnTitleCheckedChangeListener(
                    if (onTitleCheckedChange != null) titleCheckedChangeListener else null,
                )
                if (!sectionView.hasTitleCheckbox()) {
                    sectionView.setTitleCheckbox(
                        titleChecked,
                        if (onTitleCheckedChange != null) titleCheckedChangeListener else null,
                    )
                } else if (sectionView.isTitleChecked() != titleChecked) {
                    sectionView.setTitleCheckbox(titleChecked)
                }
            } else if (sectionView.hasTitleCheckbox()) {
                sectionView.clearTitleCheckbox()
            }
        },
        onRelease = { sectionView ->
            sectionView.setOnTitleCheckedChangeListener(null)
        },
    )
}
