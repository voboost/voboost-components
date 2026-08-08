package ru.voboost.components.radio

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.viewinterop.AndroidView
import ru.voboost.components.i18n.Language
import ru.voboost.components.theme.Theme

/**
 * Radio component for Jetpack Compose.
 * Wraps Java LinearLayout container with optional title and descriptions.
 *
 * Every nullable prop is a controlled value: non-null applies it and a later null clears the
 * corresponding native text on the same View instance. [onViewCreated] is the one exception —
 * it is a creation lifecycle callback that runs at most once per newly created native View and
 * is never replayed on recomposition.
 *
 * @param buttons List of radio button options with localized labels
 * @param language Language enum value
 * @param theme Theme enum value
 * @param value Currently selected value
 * @param onValueChange Callback when selection changes. The latest callback supplied after
 * recomposition is invoked without recreating the native view.
 * @param title Optional title text (localized); null clears it
 * @param descriptionAbove Optional description above radio (localized); null clears it
 * @param descriptionBelow Optional description below radio (localized); null clears it
 * @param width Optional fixed total width of the radio items area in pixels; null resets to auto
 * (width sized by text)
 * @param onViewCreated Optional callback when the AndroidView is created (at most once)
 *
 * The Java Builder's per-option `on(value, Consumer<Radio>)` handlers are intentionally not
 * exposed here: they are rarely needed and [onValueChange] already covers selection. Reach for
 * the Java Builder directly if per-option UI side-effects are required.
 */
@Composable
fun Radio(
    buttons: List<RadioButton>,
    language: Language,
    theme: Theme,
    value: String,
    onValueChange: (String) -> Unit,
    title: Map<String, String>? = null,
    descriptionAbove: Map<String, String>? = null,
    descriptionBelow: Map<String, String>? = null,
    width: Int? = null,
    onViewCreated: ((Radio) -> Unit)? = null,
) {
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val valueChangeListener =
        remember {
            Radio.OnValueChangeListener { newValue -> currentOnValueChange(newValue) }
        }

    AndroidView(
        factory = { context ->
            Radio(context).apply {
                setButtons(buttons)
                setLanguage(language)
                setTheme(theme)
                setSelectedValue(value)
                setTitle(title)
                setDescriptionAbove(descriptionAbove)
                setDescription(descriptionBelow)
                applyWidth(width)
                setOnValueChangeListener(valueChangeListener)
                onViewCreated?.invoke(this)
            }
        },
        update = { radioView ->
            radioView.setButtons(buttons)
            radioView.setLanguage(language)
            radioView.setTheme(theme)
            radioView.setSelectedValue(value)
            radioView.setTitle(title)
            radioView.setDescriptionAbove(descriptionAbove)
            radioView.setDescription(descriptionBelow)
            radioView.applyWidth(width)
        },
    )
}

/**
 * Applies the current optional fixed width. Non-null pins the radio items area to that pixel
 * width; null resets it to 0 so the width is auto-sized by the button text.
 */
private fun Radio.applyWidth(width: Int?) {
    setWidth(width ?: 0)
}
