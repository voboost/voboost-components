package ru.voboost.components.buttons

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.viewinterop.AndroidView
import ru.voboost.components.i18n.Language
import ru.voboost.components.theme.Theme

/**
 * Buttons component for Jetpack Compose.
 * Multiple buttons in a row with optional text.
 *
 * Every nullable prop is a controlled value: non-null applies it and a later null clears or
 * resets the corresponding native state on the same View instance. The optional [onValueChange]
 * callback is physically cleared when null and the same remembered native listener is reinstalled
 * when it becomes non-null again, so `A -> B -> null -> A` never leaves a stale delivery path.
 * [onViewCreated] is the one exception — it is a creation lifecycle callback that runs at most
 * once per newly created native View and is never replayed on recomposition.
 *
 * @param buttons List of ButtonConfig
 * @param theme Theme enum value
 * @param title Optional title text above the buttons (localized); null clears it
 * @param descriptionAbove Optional description text above the buttons, below the title (localized);
 * null clears it
 * @param selectedValue Currently selected value; null clears the stored selection
 * @param onValueChange Callback when selection changes. The latest callback supplied after
 * recomposition is invoked without recreating the native view; null removes outward delivery.
 * @param rightText Optional text to the right of buttons (localized); null clears it
 * @param description Optional description below (localized); null clears it
 * @param language Optional language; null resets to the default ("en")
 * @param onViewCreated Optional callback when created (at most once)
 */
@Composable
fun Buttons(
    buttons: List<ButtonConfig>,
    theme: Theme,
    title: Map<String, String>? = null,
    descriptionAbove: Map<String, String>? = null,
    selectedValue: String? = null,
    onValueChange: ((String) -> Unit)? = null,
    rightText: Map<String, String>? = null,
    description: Map<String, String>? = null,
    language: Language? = null,
    onViewCreated: ((ru.voboost.components.buttons.Buttons) -> Unit)? = null,
) {
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val valueChangeListener =
        remember {
            ru.voboost.components.buttons.Buttons.OnValueChangeListener { newValue ->
                currentOnValueChange?.invoke(newValue)
            }
        }

    AndroidView(
        factory = { context ->
            ru.voboost.components.buttons.Buttons(context).apply {
                setButtons(buttons)
                setTheme(theme)
                setTitle(title)
                setDescriptionAbove(descriptionAbove)
                setSelectedValue(selectedValue)
                setRightText(rightText)
                setDescription(description)
                applyLanguage(language)
                applyValueChangeListener(onValueChange, valueChangeListener)
                onViewCreated?.invoke(this)
            }
        },
        update = { view ->
            view.setButtons(buttons)
            view.setTheme(theme)
            view.setTitle(title)
            view.setDescriptionAbove(descriptionAbove)
            view.setSelectedValue(selectedValue)
            view.setRightText(rightText)
            view.setDescription(description)
            view.applyLanguage(language)
            view.applyValueChangeListener(onValueChange, valueChangeListener)
        },
    )
}

/**
 * Applies the current optional [Language]. Non-null sets it; null resets native language state
 * so localized text falls back to the default code instead of retaining a stale language.
 */
private fun ru.voboost.components.buttons.Buttons.applyLanguage(language: Language?) {
    if (language != null) {
        setLanguage(language)
    } else {
        resetLanguage()
    }
}

/**
 * Installs or clears the native value-change listener for the optional Compose callback. When
 * [callback] is non-null the single remembered [listener] is (re)installed so the latest
 * Compose lambda is reached; when null the native listener is physically cleared so no outward
 * delivery is possible. The same [listener] instance is reused across recompositions.
 */
private fun ru.voboost.components.buttons.Buttons.applyValueChangeListener(
    callback: ((String) -> Unit)?,
    listener: ru.voboost.components.buttons.Buttons.OnValueChangeListener,
) {
    if (callback != null) {
        setOnValueChangeListener(listener)
    } else {
        setOnValueChangeListener(null)
    }
}
