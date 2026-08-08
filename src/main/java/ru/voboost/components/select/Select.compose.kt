package ru.voboost.components.select

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.viewinterop.AndroidView
import ru.voboost.components.i18n.Language
import ru.voboost.components.theme.Theme

/**
 * Select component for Jetpack Compose.
 * LinearLayout container that holds an optional title/description and delegates the
 * trigger to SelectPrimitive, which opens a 3D WheelView picker popup.
 *
 * Every nullable prop is a controlled value: non-null applies it and a later null clears or
 * resets the corresponding native state on the same View instance. The native value-change
 * listener is created once and reused across recompositions; it always reaches the latest
 * [onValueChange] lambda via `rememberUpdatedState`. [onViewCreated] is a creation lifecycle
 * callback that runs at most once per newly created native View and is never replayed on
 * recomposition.
 *
 * @param options List of SelectOption items
 * @param language Current display language
 * @param theme Theme enum value
 * @param value Currently selected value
 * @param onValueChange Callback when a new value is selected. The latest callback supplied after
 * recomposition is invoked without recreating the native view or its listener.
 * @param title Optional title text above the trigger (localized); null clears it
 * @param descriptionAbove Optional description text above the trigger, below the title (localized);
 * null clears it
 * @param description Optional description text to the right of the trigger (localized); null
 * clears it
 * @param mode Wheel rendering mode for the popup picker (FLAT or CURVED); default CURVED
 * @param confirmText Optional confirm-button text in the popup (localized); null resets to the
 * default
 * @param cancelText Optional cancel-button text in the popup (localized); null resets to the
 * default
 * @param onViewCreated Optional callback when the AndroidView is created (at most once)
 */
@Composable
fun Select(
    options: List<SelectOption>,
    language: Language,
    theme: Theme,
    value: String,
    onValueChange: (String) -> Unit,
    title: Map<String, String>? = null,
    descriptionAbove: Map<String, String>? = null,
    description: Map<String, String>? = null,
    mode: ru.voboost.components.select.Select.Mode =
        ru.voboost.components.select.Select.Mode.CURVED,
    confirmText: Map<String, String>? = null,
    cancelText: Map<String, String>? = null,
    onViewCreated: ((ru.voboost.components.select.Select) -> Unit)? = null,
) {
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val valueChangeListener =
        remember {
            ru.voboost.components.select.Select.OnValueChangeListener { newValue ->
                currentOnValueChange(newValue)
            }
        }

    AndroidView(
        factory = { context ->
            ru.voboost.components.select.Select(context).apply {
                setOptions(options)
                setLanguage(language)
                setTheme(theme)
                setTitle(title)
                setDescriptionAbove(descriptionAbove)
                setDescription(description)
                setMode(mode)
                setConfirmText(confirmText)
                setCancelText(cancelText)
                if (getSelectedValue() != value) {
                    setSelectedValue(value)
                }
                setOnValueChangeListener(valueChangeListener)
                onViewCreated?.invoke(this)
            }
        },
        update = { selectView ->
            selectView.setOptions(options)
            selectView.setLanguage(language)
            selectView.setTheme(theme)
            selectView.setTitle(title)
            selectView.setDescriptionAbove(descriptionAbove)
            selectView.setDescription(description)
            selectView.setMode(mode)
            selectView.setConfirmText(confirmText)
            selectView.setCancelText(cancelText)
            if (selectView.getSelectedValue() != value) {
                selectView.setSelectedValue(value)
            }
        },
    )
}
